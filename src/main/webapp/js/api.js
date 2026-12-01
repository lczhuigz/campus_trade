/*!
 * 校园集市 · API 请求封装
 * 原生 fetch，统一处理应用上下文、JWT、响应格式与 401/403。
 * 依赖：无
 * 暴露：window.API
 */
(function (window) {
  'use strict';

  var TOKEN_KEY = 'ct_token';
  var USER_KEY = 'ct_user';

  /* ---------------- 应用上下文路径 ---------------- */

  /**
   * 计算 WAR 上下文路径。
   * /campus-trade/index.html      -> /campus-trade
   * /campus-trade/admin/index.html-> /campus-trade
   * /admin/index.html             -> ''
   * /index.html                   -> ''
   */
  function computeContextPath() {
    var path = window.location.pathname || '/';
    path = path.replace(/\/+$/, '');
    if (!path) {
      return '';
    }
    var parts = path.split('/');
    var last = parts.pop() || '';
    // 目录形式（无扩展名）时把最后一段还回去
    if (last && !/\.[A-Za-z0-9]{1,8}$/.test(last)) {
      parts.push(last);
    }
    var ctx = parts.join('/');
    // 后台页面去掉 /admin 一层
    ctx = ctx.replace(/\/admin$/, '');
    if (ctx === '/') {
      ctx = '';
    }
    return ctx;
  }

  var APP_CTX = computeContextPath();
  var API_BASE = APP_CTX + '/api';

  /**
   * 拼接图片/静态资源地址：以 /uploads/ 或 /assets/ 开头的加应用上下文。
   */
  function asset(url) {
    if (url === null || url === undefined) {
      return '';
    }
    var value = String(url).trim();
    if (!value) {
      return '';
    }
    if (/^(https?:)?\/\//i.test(value) || /^data:/i.test(value) || /^blob:/i.test(value)) {
      return value;
    }
    if (value.charAt(0) === '/') {
      return APP_CTX + value;
    }
    return value;
  }

  /* ---------------- 本地登录态 ---------------- */

  function getToken() {
    try {
      return window.localStorage.getItem(TOKEN_KEY) || '';
    } catch (e) {
      return '';
    }
  }

  function getUser() {
    try {
      var raw = window.localStorage.getItem(USER_KEY);
      if (!raw) {
        return null;
      }
      var user = JSON.parse(raw);
      return user && typeof user === 'object' ? user : null;
    } catch (e) {
      return null;
    }
  }

  function setUser(user) {
    try {
      if (user) {
        window.localStorage.setItem(USER_KEY, JSON.stringify(user));
      } else {
        window.localStorage.removeItem(USER_KEY);
      }
    } catch (e) {
      /* 忽略隐私模式下的存储异常 */
    }
  }

  function saveAuth(token, user) {
    try {
      window.localStorage.setItem(TOKEN_KEY, token || '');
    } catch (e) {
      /* ignore */
    }
    setUser(user || null);
  }

  function clearAuth() {
    try {
      window.localStorage.removeItem(TOKEN_KEY);
      window.localStorage.removeItem(USER_KEY);
    } catch (e) {
      /* ignore */
    }
  }

  function isLoggedIn() {
    return !!getToken();
  }

  function isAdmin() {
    var user = getUser();
    return !!user && user.role === 'ADMIN';
  }

  /* ---------------- 登录跳转 ---------------- */

  function currentPagePath() {
    return (window.location.pathname || '') + (window.location.search || '');
  }

  function loginUrl(redirect) {
    var url = APP_CTX + '/login.html';
    var target = redirect || currentPagePath();
    if (target) {
      url += '?redirect=' + encodeURIComponent(target);
    }
    return url;
  }

  function goLogin(redirect) {
    window.location.href = loginUrl(redirect);
  }

  var redirecting = false;

  function handleUnauthorized(options) {
    clearAuth();
    if (options && options.authRedirect === false) {
      return;
    }
    if (redirecting) {
      return;
    }
    var path = window.location.pathname || '';
    if (/\/(login|register)\.html?$/i.test(path)) {
      return;
    }
    redirecting = true;
    window.location.href = loginUrl(currentPagePath());
  }

  /** 只允许站内相对地址作为登录回跳目标 */
  function safeRedirect(value) {
    if (!value || typeof value !== 'string') {
      return '';
    }
    if (/[\r\n]/.test(value)) {
      return '';
    }
    try {
      var resolved = new window.URL(value, window.location.href);
      if (resolved.origin !== window.location.origin) {
        return '';
      }
      // 允许相对路径与同源绝对路径，拒绝 "javascript:" 等伪协议
      if (/^[a-zA-Z][a-zA-Z0-9+.-]*:/.test(value) && !/^https?:/i.test(value)) {
        return '';
      }
      return value;
    } catch (e) {
      return '';
    }
  }

  /* ---------------- fetch 封装 ---------------- */

  function ApiError(status, code, message) {
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.message = message || '请求失败，请稍后重试';
  }
  ApiError.prototype = Object.create(Error.prototype);
  ApiError.prototype.constructor = ApiError;

  var STATUS_MESSAGES = {
    400: '请求参数不正确',
    401: '请先登录',
    403: '没有操作权限',
    404: '请求的内容不存在',
    405: '请求方式不被支持',
    409: '操作存在冲突，请刷新后重试',
    429: '操作过于频繁，请稍后再试',
    500: '服务器开小差了，请稍后重试',
    503: '服务暂不可用'
  };

  function buildQuery(params) {
    if (!params) {
      return '';
    }
    var pairs = [];
    Object.keys(params).forEach(function (key) {
      var value = params[key];
      if (value === null || value === undefined || value === '') {
        return;
      }
      pairs.push(encodeURIComponent(key) + '=' + encodeURIComponent(value));
    });
    return pairs.length ? '?' + pairs.join('&') : '';
  }

  function request(method, path, options) {
    options = options || {};
    var url = API_BASE + path + buildQuery(options.query);
    var headers = { Accept: 'application/json' };
    var token = getToken();
    if (token) {
      headers.Authorization = 'Bearer ' + token;
    }

    var body;
    if (options.form) {
      body = options.form;
    } else if (Object.prototype.hasOwnProperty.call(options, 'body') && options.body !== undefined) {
      headers['Content-Type'] = 'application/json; charset=UTF-8';
      body = JSON.stringify(options.body);
    }

    var init = {
      method: method,
      headers: headers
    };
    if (method !== 'GET' && method !== 'HEAD') {
      init.body = body;
    }
    init.credentials = 'same-origin';

    return window.fetch(url, init).then(function (response) {
      return response.text().then(function (text) {
        var payload = null;
        if (text) {
          try {
            payload = JSON.parse(text);
          } catch (e) {
            payload = null;
          }
        }
        if (payload && payload.code === 0) {
          return payload.data;
        }
        var status = response.status;
        var code = payload && payload.code !== undefined && payload.code !== null ? payload.code : status;
        var message = (payload && payload.message) || STATUS_MESSAGES[status] || ('请求失败（' + status + '）');
        var error = new ApiError(status, code, message);
        if (status === 401) {
          handleUnauthorized(options);
        }
        throw error;
      });
    }).catch(function (error) {
      if (error instanceof ApiError) {
        throw error;
      }
      throw new ApiError(0, 0, '网络连接失败，请检查网络后重试');
    });
  }

  /* ---------------- 对外接口 ---------------- */

  var API = {
    CTX: APP_CTX,
    BASE: API_BASE,
    TokenKey: TOKEN_KEY,
    UserKey: USER_KEY,
    ApiError: ApiError,
    asset: asset,
    assetUrl: asset,
    query: buildQuery,
    request: request,
    getToken: getToken,
    getUser: getUser,
    setUser: setUser,
    saveAuth: saveAuth,
    clearAuth: clearAuth,
    isLoggedIn: isLoggedIn,
    isAdmin: isAdmin,
    loginUrl: loginUrl,
    goLogin: goLogin,
    safeRedirect: safeRedirect,
    currentPagePath: currentPagePath
  };

  API.get = function (path, query, options) {
    var opts = {};
    if (options) {
      Object.keys(options).forEach(function (key) { opts[key] = options[key]; });
    }
    opts.query = query || {};
    return request('GET', path, opts);
  };

  API.post = function (path, body, options) {
    var opts = {};
    if (options) {
      Object.keys(options).forEach(function (key) { opts[key] = options[key]; });
    }
    opts.body = body === undefined ? null : body;
    return request('POST', path, opts);
  };

  API.put = function (path, body, options) {
    var opts = {};
    if (options) {
      Object.keys(options).forEach(function (key) { opts[key] = options[key]; });
    }
    opts.body = body === undefined ? null : body;
    return request('PUT', path, opts);
  };

  API.del = function (path, options) {
    var opts = {};
    if (options) {
      Object.keys(options).forEach(function (key) { opts[key] = options[key]; });
    }
    return request('DELETE', path, opts);
  };

  /** 上传单张图片（字段名 file），返回 { url } */
  API.upload = function (file) {
    var form = new window.FormData();
    form.append('file', file);
    return request('POST', '/upload', { form: form });
  };

  window.API = API;
})(window);
