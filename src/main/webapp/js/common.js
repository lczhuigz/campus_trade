/*!
 * 校园集市 · 公共 UI 能力
 * 顶部导航、登录态、用户下拉、toast、确认弹窗、分页、空状态、骨架屏、物品卡片等。
 * 依赖：js/api.js
 * 暴露：window.App
 */
(function (window, document) {
  'use strict';

  var API = window.API;
  if (!API) {
    throw new Error('api.js 必须先于 common.js 加载');
  }

  var App = window.App = {};

  /* ==================== 文案枚举 ==================== */

  var CONDITION_LABELS = {
    NEW: '全新',
    LIKE_NEW: '几乎全新',
    GOOD: '成色良好',
    FAIR: '正常使用'
  };

  var ITEM_STATUS_LABELS = {
    ON_SALE: '在售',
    SOLD: '已售出',
    OFF_SHELF: '已下架'
  };

  var AUDIT_LABELS = {
    PENDING: '待审核',
    APPROVED: '已通过',
    REJECTED: '已驳回'
  };

  var ROLE_LABELS = {
    USER: '普通用户',
    ADMIN: '管理员'
  };

  var USER_STATUS_LABELS = {
    ACTIVE: '正常',
    DISABLED: '已禁用'
  };

  var ACTION_LABELS = {
    ITEM_AUDIT: '物品审核',
    ITEM_STATUS: '物品状态',
    ITEM_DELETE: '删除物品',
    ITEM_UPDATE: '编辑物品',
    USER_STATUS: '用户状态',
    USER_ROLE: '用户角色',
    USER_PASSWORD: '重置密码',
    CATEGORY_CREATE: '新增分类',
    CATEGORY_UPDATE: '修改分类',
    CATEGORY_DELETE: '删除分类'
  };

  App.labels = {
    condition: CONDITION_LABELS,
    itemStatus: ITEM_STATUS_LABELS,
    audit: AUDIT_LABELS,
    role: ROLE_LABELS,
    userStatus: USER_STATUS_LABELS,
    action: ACTION_LABELS
  };

  /* ==================== 基础工具 ==================== */

  var ESCAPE_MAP = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };

  function esc(value) {
    if (value === null || value === undefined) {
      return '';
    }
    return String(value).replace(/[&<>"']/g, function (char) {
      return ESCAPE_MAP[char];
    });
  }

  App.escapeHtml = esc;
  App.esc = esc;

  function pad(value) {
    return value < 10 ? '0' + value : String(value);
  }

  App.asset = API.asset;
  App.assetUrl = API.asset;

  App.money = function (value) {
    var number = Number(value);
    if (!isFinite(number)) {
      return '—';
    }
    var text = Math.abs(number).toFixed(2).replace(/\.00$/, '').replace(/(\.\d)0$/, '$1');
    var parts = text.split('.');
    parts[0] = parts[0].replace(/\B(?=(\d{3})+(?!\d))/g, ',');
    return (number < 0 ? '-' : '') + parts.join('.');
  };

  App.price = function (value) {
    var number = Number(value);
    if (!isFinite(number)) {
      return '面议';
    }
    return '¥' + App.money(number);
  };

  App.count = function (value) {
    var number = Number(value);
    return isFinite(number) ? String(number) : '0';
  };

  App.formatDateTime = function (value) {
    if (!value) {
      return '—';
    }
    var text = String(value);
    if (/^\d{4}-\d{2}-\d{2}[ T]\d{2}:\d{2}/.test(text)) {
      return text.slice(0, 16).replace('T', ' ');
    }
    var date = new Date(text);
    if (isNaN(date.getTime())) {
      return text;
    }
    return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate())
      + ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes());
  };

  App.formatDate = function (value) {
    if (!value) {
      return '—';
    }
    var text = String(value);
    if (/^\d{4}-\d{2}-\d{2}/.test(text)) {
      return text.slice(0, 10);
    }
    var date = new Date(text);
    if (isNaN(date.getTime())) {
      return text;
    }
    return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate());
  };

  App.timeAgo = function (value) {
    if (!value) {
      return '—';
    }
    var date = new Date(String(value).replace(' ', 'T'));
    if (isNaN(date.getTime())) {
      return App.formatDateTime(value);
    }
    var diff = Date.now() - date.getTime();
    if (diff < 0) {
      return App.formatDateTime(value);
    }
    var minute = 60 * 1000;
    var hour = 60 * minute;
    var day = 24 * hour;
    if (diff < minute) {
      return '刚刚';
    }
    if (diff < hour) {
      return Math.floor(diff / minute) + ' 分钟前';
    }
    if (diff < day) {
      return Math.floor(diff / hour) + ' 小时前';
    }
    if (diff < 7 * day) {
      return Math.floor(diff / day) + ' 天前';
    }
    return App.formatDate(value);
  };

  App.conditionLabel = function (value) {
    return CONDITION_LABELS[value] || value || '—';
  };
  App.itemStatusLabel = function (value) {
    return ITEM_STATUS_LABELS[value] || value || '—';
  };
  App.auditLabel = function (value) {
    return AUDIT_LABELS[value] || value || '—';
  };
  App.roleLabel = function (value) {
    return ROLE_LABELS[value] || value || '—';
  };
  App.userStatusLabel = function (value) {
    return USER_STATUS_LABELS[value] || value || '—';
  };
  App.actionLabel = function (value) {
    return ACTION_LABELS[value] || value || '—';
  };

  App.queryParam = function (name) {
    try {
      return new window.URLSearchParams(window.location.search).get(name) || '';
    } catch (e) {
      return '';
    }
  };

  App.debounce = function (fn, wait) {
    var timer = null;
    return function () {
      var args = arguments;
      var context = this;
      clearTimeout(timer);
      timer = setTimeout(function () {
        fn.apply(context, args);
      }, wait || 300);
    };
  };

  /* ==================== 内联图标 ==================== */

  var ICONS = {
    search: '<circle cx="11" cy="11" r="7"/><path d="m20 20-3.6-3.6"/>',
    heart: '<path d="M12 20.3 10.8 19.2C6.4 15.2 3 12.2 3 8.6 3 6 5 4.1 7.5 4.1c1.4 0 2.8.7 3.7 1.8l.8 1 .8-1c.9-1.1 2.3-1.8 3.7-1.8C19 4.1 21 6 21 8.6c0 3.6-3.4 6.6-7.8 10.6L12 20.3Z"/>',
    heartFilled: '<path d="M12 20.3 10.8 19.2C6.4 15.2 3 12.2 3 8.6 3 6 5 4.1 7.5 4.1c1.4 0 2.8.7 3.7 1.8l.8 1 .8-1c.9-1.1 2.3-1.8 3.7-1.8C19 4.1 21 6 21 8.6c0 3.6-3.4 6.6-7.8 10.6L12 20.3Z" fill="currentColor" stroke="none"/>',
    location: '<path d="M12 21s7-5.4 7-11a7 7 0 1 0-14 0c0 5.6 7 11 7 11Z"/><circle cx="12" cy="10" r="2.6"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4.5 20c1.2-3.4 4-5 7.5-5s6.3 1.6 7.5 5"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    edit: '<path d="M4 20h4l10-10-4-4L4 16v4Z"/><path d="m14 6 4 4"/>',
    trash: '<path d="M4 7h16M9 7V4h6v3M7 7l1 13h8l1-13"/>',
    eye: '<path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6S2 12 2 12Z"/><circle cx="12" cy="12" r="3"/>',
    chevronDown: '<path d="m6 9 6 6 6-6"/>',
    chevronLeft: '<path d="m15 6-6 6 6 6"/>',
    chevronRight: '<path d="m9 6 6 6-6 6"/>',
    close: '<path d="M6 6l12 12M18 6 6 18"/>',
    menu: '<path d="M4 7h16M4 12h16M4 17h16"/>',
    check: '<path d="m5 12.5 4.5 4.5L19 7"/>',
    warning: '<path d="M12 3 2.8 20h18.4L12 3Z"/><path d="M12 9v5M12 17.2v.2"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.2v.2"/>',
    clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
    logout: '<path d="M10 5H5v14h5M14 8l4 4-4 4M9 12h9"/>',
    dashboard: '<rect x="3" y="3" width="8" height="8" rx="2"/><rect x="13" y="3" width="8" height="5" rx="2"/><rect x="13" y="10" width="8" height="11" rx="2"/><rect x="3" y="13" width="8" height="8" rx="2"/>',
    box: '<path d="M12 3 3 7.5v9L12 21l9-4.5v-9L12 3Z"/><path d="M3 7.5 12 12l9-4.5M12 12v9"/>',
    users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c.9-3 3.2-4.6 6.5-4.6s5.6 1.6 6.5 4.6"/><path d="M16 5.2a3.5 3.5 0 0 1 0 6.6M18 15.7c2 .7 3.2 2.1 3.7 4.3"/>',
    tag: '<path d="M20 13 13 20 4 11V4h7l9 9Z"/><circle cx="8" cy="8" r="1.4"/>',
    list: '<path d="M8 6h13M8 12h13M8 18h13M3.5 6h.1M3.5 12h.1M3.5 18h.1"/>',
    shield: '<path d="M12 3 5 6v5c0 4.6 3 7.6 7 10 4-2.4 7-5.4 7-10V6l-7-3Z"/><path d="m9 12 2 2 4-4"/>',
    camera: '<path d="M4 8h3l1.5-2h7L17 8h3v11H4V8Z"/><circle cx="12" cy="13" r="3.2"/>',
    image: '<rect x="3" y="4" width="18" height="16" rx="3"/><path d="m4 17 5-5 4 4 3-3 4 4"/><circle cx="8.5" cy="9" r="1.4"/>',
    phone: '<path d="M7 3h10v18H7z"/><path d="M10 18h4"/>',
    mail: '<rect x="3" y="5" width="18" height="14" rx="3"/><path d="m4 7 8 6 8-6"/>',
    calendar: '<rect x="3" y="5" width="18" height="16" rx="3"/><path d="M8 3v4M16 3v4M3 10h18"/>',
    copy: '<rect x="9" y="9" width="11" height="11" rx="2"/><path d="M5 15V5h10"/>',
    upload: '<path d="M12 16V4M7 9l5-5 5 5"/><path d="M4 16v3h16v-3"/>',
    refresh: '<path d="M20 11a8 8 0 0 0-14-4L4 9"/><path d="M4 4v5h5"/><path d="M4 13a8 8 0 0 0 14 4l2-2"/><path d="M20 20v-5h-5"/>',
    filter: '<path d="M4 6h16M7 12h10M10 18h4"/>',
    arrowLeft: '<path d="M19 12H5M11 6l-6 6 6 6"/>',
    sparkle: '<path d="m12 3 2.2 5.8L20 11l-5.8 2.2L12 19l-2.2-5.8L4 11l5.8-2.2L12 3Z"/>'
  };

  App.icon = function (name, className) {
    var paths = ICONS[name] || ICONS.info;
    return '<svg class="icon' + (className ? ' ' + className : '') + '" viewBox="0 0 24 24" fill="none"'
      + ' stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"'
      + ' aria-hidden="true" focusable="false">' + paths + '</svg>';
  };

  /* ==================== 头像 / 徽章 ==================== */

  App.avatarHTML = function (user, extraClass) {
    var data = user || {};
    var name = data.nickname || data.sellerNickname || '同学';
    var source = data.avatar || data.sellerAvatar || '';
    var initial = String(name).charAt(0).toUpperCase();
    return '<span class="avatar' + (extraClass ? ' ' + extraClass : '') + '">'
      + '<span class="avatar-initial" aria-hidden="true">' + esc(initial) + '</span>'
      + (source ? '<img src="' + esc(API.asset(source)) + '" alt="' + esc(name) + '的头像" loading="lazy">' : '')
      + '</span>';
  };

  App.badge = function (text, tone) {
    var tones = {
      success: 'badge-success',
      warning: 'badge-warning',
      danger: 'badge-danger',
      info: 'badge-info',
      brand: 'badge-brand',
      accent: 'badge-accent',
      neutral: 'badge-neutral'
    };
    return '<span class="badge ' + (tones[tone] || tones.neutral) + '">' + esc(text) + '</span>';
  };

  App.itemStatusBadge = function (status) {
    var tone = status === 'ON_SALE' ? 'success' : (status === 'SOLD' ? 'info' : 'neutral');
    return App.badge(App.itemStatusLabel(status), tone);
  };

  App.auditBadge = function (status) {
    var tone = status === 'APPROVED' ? 'success' : (status === 'PENDING' ? 'warning' : 'danger');
    return App.badge(App.auditLabel(status), tone);
  };

  App.userStatusBadge = function (status) {
    return App.badge(App.userStatusLabel(status), status === 'ACTIVE' ? 'success' : 'danger');
  };

  App.roleBadge = function (role) {
    return App.badge(App.roleLabel(role), role === 'ADMIN' ? 'brand' : 'neutral');
  };

  /* ==================== Toast ==================== */

  function ensureToastRoot() {
    var root = document.getElementById('toast-root');
    if (!root) {
      root = document.createElement('div');
      root.id = 'toast-root';
      root.className = 'toast-root';
      root.setAttribute('role', 'status');
      root.setAttribute('aria-live', 'polite');
      document.body.appendChild(root);
    }
    return root;
  }

  var TOAST_ICONS = { success: 'check', error: 'warning', warning: 'warning', info: 'info' };

  App.toast = function (message, type, duration) {
    if (!message) {
      return;
    }
    var root = ensureToastRoot();
    var tone = type || 'info';
    var element = document.createElement('div');
    element.className = 'toast toast-' + tone;
    element.setAttribute('role', tone === 'error' ? 'alert' : 'status');
    element.innerHTML = '<span class="toast-icon">' + App.icon(TOAST_ICONS[tone] || 'info') + '</span>'
      + '<span class="toast-text"></span>'
      + '<button type="button" class="toast-close" aria-label="关闭提示">' + App.icon('close') + '</button>';
    element.querySelector('.toast-text').textContent = message;
    root.appendChild(element);
    window.requestAnimationFrame(function () {
      element.classList.add('is-show');
    });
    var timer = window.setTimeout(remove, duration || (tone === 'error' ? 4200 : 3000));
    function remove() {
      window.clearTimeout(timer);
      element.classList.remove('is-show');
      window.setTimeout(function () {
        if (element.parentNode) {
          element.parentNode.removeChild(element);
        }
      }, 220);
    }
    element.querySelector('.toast-close').addEventListener('click', remove);
  };

  App.toastError = function (error) {
    App.toast((error && error.message) || '操作失败，请稍后重试', 'error');
  };

  /* ==================== 弹窗 ==================== */

  var modalSeq = 0;

  function getFocusable(overlay) {
    var selector = 'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]),'
      + ' textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';
    return Array.prototype.slice.call(overlay.querySelectorAll(selector)).filter(function (element) {
      return element.offsetParent !== null;
    });
  }

  /**
   * 通用弹窗。options: { title, body(HTML，调用方负责转义), confirmText, cancelText,
   *   danger, wide, showCancel, focusSelector, onConfirm(ctx) }
   * onConfirm 返回 false 保持打开；返回 Promise 时自动进入 loading；抛错则展示错误信息。
   * resolve: null（取消）或 { confirmed: true, value }
   */
  App.modal = function (options) {
    return new Promise(function (resolve) {
      var opts = options || {};
      var overlay = document.createElement('div');
      overlay.className = 'modal-overlay';
      var titleId = 'app-modal-title-' + (++modalSeq);
      var bodyHtml = opts.body || '';
      var footHtml = '';
      if (opts.showCancel !== false) {
        footHtml += '<button type="button" class="btn btn-ghost" data-modal-cancel>' + esc(opts.cancelText || '取消') + '</button>';
      }
      footHtml += '<button type="button" class="btn ' + (opts.danger ? 'btn-danger' : 'btn-primary')
        + '" data-modal-confirm>' + esc(opts.confirmText || '确定') + '</button>';

      overlay.innerHTML = '<div class="modal' + (opts.wide ? ' modal-wide' : '') + '" role="dialog" aria-modal="true"'
        + ' aria-labelledby="' + titleId + '">'
        + '<div class="modal-head"><h2 id="' + titleId + '">' + esc(opts.title || '提示') + '</h2>'
        + '<button type="button" class="modal-close" data-modal-close aria-label="关闭">' + App.icon('close') + '</button></div>'
        + '<div class="modal-body">' + bodyHtml + '</div>'
        + '<p class="form-error modal-error" data-modal-error role="alert" hidden></p>'
        + '<div class="modal-foot">' + footHtml + '</div>'
        + '</div>';

      var form = overlay.querySelector('form');
      var errorEl = overlay.querySelector('[data-modal-error]');
      var confirmBtn = overlay.querySelector('[data-modal-confirm]');
      var previousFocus = document.activeElement;
      var busy = false;
      var closed = false;

      function setError(message) {
        errorEl.textContent = message || '';
        errorEl.hidden = !message;
      }

      function setBusy(value) {
        busy = value;
        confirmBtn.disabled = value;
        confirmBtn.classList.toggle('is-loading', value);
        overlay.querySelectorAll('[data-modal-cancel], [data-modal-close]').forEach(function (button) {
          button.disabled = value;
        });
      }

      function close(result) {
        if (closed) {
          return;
        }
        closed = true;
        overlay.classList.remove('is-open');
        document.body.classList.remove('modal-open');
        document.removeEventListener('keydown', onKeydown, true);
        window.setTimeout(function () {
          if (overlay.parentNode) {
            overlay.parentNode.removeChild(overlay);
          }
        }, 200);
        if (previousFocus && typeof previousFocus.focus === 'function') {
          try {
            previousFocus.focus();
          } catch (e) {
            /* ignore */
          }
        }
        resolve(result);
      }

      function handleConfirm() {
        if (busy) {
          return;
        }
        setError('');
        var ctx = { form: form, overlay: overlay, close: close, showError: setError, setBusy: setBusy };
        var result;
        try {
          result = opts.onConfirm ? opts.onConfirm(ctx) : true;
        } catch (error) {
          setError((error && error.message) || '操作失败，请稍后重试');
          return;
        }
        if (result && typeof result.then === 'function') {
          setBusy(true);
          result.then(function (value) {
            setBusy(false);
            if (closed || value === false) {
              return;
            }
            close({ confirmed: true, value: value === undefined ? true : value });
          }, function (error) {
            setBusy(false);
            setError((error && error.message) || '操作失败，请稍后重试');
          });
          return;
        }
        if (result === false) {
          return;
        }
        close({ confirmed: true, value: result === undefined ? true : result });
      }

      function onKeydown(event) {
        if (event.key === 'Escape') {
          event.preventDefault();
          if (!busy) {
            close(null);
          }
          return;
        }
        if (event.key !== 'Tab') {
          return;
        }
        var nodes = getFocusable(overlay);
        if (!nodes.length) {
          return;
        }
        var first = nodes[0];
        var last = nodes[nodes.length - 1];
        if (event.shiftKey && (document.activeElement === first || !overlay.contains(document.activeElement))) {
          event.preventDefault();
          last.focus();
        } else if (!event.shiftKey && (document.activeElement === last || !overlay.contains(document.activeElement))) {
          event.preventDefault();
          first.focus();
        }
      }

      overlay.addEventListener('click', function (event) {
        if (event.target === overlay && !busy) {
          close(null);
        }
      });
      overlay.querySelector('[data-modal-close]').addEventListener('click', function () {
        if (!busy) {
          close(null);
        }
      });
      var cancelBtn = overlay.querySelector('[data-modal-cancel]');
      if (cancelBtn) {
        cancelBtn.addEventListener('click', function () {
          if (!busy) {
            close(null);
          }
        });
      }
      confirmBtn.addEventListener('click', handleConfirm);
      if (form) {
        form.addEventListener('submit', function (event) {
          event.preventDefault();
          handleConfirm();
        });
      }

      document.addEventListener('keydown', onKeydown, true);
      document.body.appendChild(overlay);
      document.body.classList.add('modal-open');
      window.requestAnimationFrame(function () {
        overlay.classList.add('is-open');
      });
      var focusTarget = opts.focusSelector ? overlay.querySelector(opts.focusSelector) : (form ? form.querySelector('input, textarea, select') : confirmBtn);
      window.setTimeout(function () {
        if (!focusTarget) {
          return;
        }
        try {
          focusTarget.focus();
          if (typeof focusTarget.select === 'function' && focusTarget.tagName === 'INPUT') {
            focusTarget.select();
          }
        } catch (e) {
          /* ignore */
        }
      }, 60);
    });
  };

  App.confirm = function (options) {
    var opts = options || {};
    var body = '<p class="modal-text">' + esc(opts.message || '确定要执行该操作吗？') + '</p>';
    if (opts.detail) {
      body += '<p class="modal-detail">' + esc(opts.detail) + '</p>';
    }
    return App.modal({
      title: opts.title || '请确认',
      body: body,
      confirmText: opts.confirmText || '确定',
      cancelText: opts.cancelText || '取消',
      danger: !!opts.danger
    }).then(function (result) {
      return !!result;
    });
  };

  App.alert = function (options) {
    var opts = options || {};
    return App.modal({
      title: opts.title || '提示',
      body: '<p class="modal-text">' + esc(opts.message || '') + '</p>',
      confirmText: opts.confirmText || '知道了',
      showCancel: false
    }).then(function () {
      return undefined;
    });
  };

  App.prompt = function (options) {
    var opts = options || {};
    var inputId = 'app-prompt-' + (++modalSeq);
    var field = opts.textarea
      ? '<textarea class="form-input" id="' + inputId + '" rows="3" maxlength="' + (opts.maxlength || 200)
        + '" placeholder="' + esc(opts.placeholder || '') + '">' + esc(opts.value || '') + '</textarea>'
      : '<input class="form-input" id="' + inputId + '" type="' + esc(opts.type || 'text')
        + '" maxlength="' + (opts.maxlength || 100) + '" autocomplete="off" placeholder="'
        + esc(opts.placeholder || '') + '" value="' + esc(opts.value || '') + '">';
    var body = '<form class="modal-form" novalidate>'
      + (opts.label ? '<label class="form-label" for="' + inputId + '">' + esc(opts.label) + '</label>' : '')
      + field
      + (opts.help ? '<p class="form-hint">' + esc(opts.help) + '</p>' : '')
      + '</form>';
    return App.modal({
      title: opts.title || '请输入',
      body: body,
      confirmText: opts.confirmText || '确定',
      danger: !!opts.danger,
      focusSelector: '#' + inputId,
      onConfirm: function (ctx) {
        var input = ctx.form.querySelector('#' + inputId);
        var value = input.value.trim();
        if (opts.required !== false && !value) {
          ctx.showError(opts.requiredMessage || '请填写内容');
          input.focus();
          return false;
        }
        if (typeof opts.validate === 'function') {
          var message = opts.validate(value);
          if (message) {
            ctx.showError(message);
            input.focus();
            return false;
          }
        }
        return value;
      }
    }).then(function (result) {
      return result ? result.value : null;
    });
  };

  /* ==================== 表单辅助 ==================== */

  App.fieldError = function (target, message) {
    var input = typeof target === 'string' ? document.getElementById(target) : target;
    if (!input) {
      return;
    }
    var field = input.closest('.field') || input.parentNode;
    var errorEl = field ? field.querySelector('.field-error') : null;
    if (message) {
      input.setAttribute('aria-invalid', 'true');
      if (errorEl) {
        errorEl.textContent = message;
        errorEl.hidden = false;
      }
    } else {
      input.removeAttribute('aria-invalid');
      if (errorEl) {
        errorEl.textContent = '';
        errorEl.hidden = true;
      }
    }
  };

  App.clearFormErrors = function (form) {
    if (!form) {
      return;
    }
    form.querySelectorAll('[aria-invalid="true"]').forEach(function (element) {
      element.removeAttribute('aria-invalid');
    });
    form.querySelectorAll('.field-error').forEach(function (element) {
      element.textContent = '';
      element.hidden = true;
    });
    var summary = form.querySelector('[data-form-error]');
    if (summary) {
      summary.textContent = '';
      summary.hidden = true;
    }
  };

  App.formError = function (form, message) {
    if (!form) {
      return;
    }
    var summary = form.querySelector('[data-form-error]');
    if (!summary) {
      return;
    }
    summary.textContent = message || '';
    summary.hidden = !message;
  };

  App.setLoading = function (button, loading, loadingText) {
    if (!button) {
      return;
    }
    if (loading) {
      button.dataset.originalText = button.textContent;
      button.disabled = true;
      button.classList.add('is-loading');
      if (loadingText) {
        button.textContent = loadingText;
      }
    } else {
      button.disabled = false;
      button.classList.remove('is-loading');
      if (button.dataset.originalText) {
        button.textContent = button.dataset.originalText;
      }
    }
  };

  /* ==================== 顶部导航 / 页脚 ==================== */

  function logout() {
    API.post('/auth/logout').catch(function () {
      /* 即使退出接口失败也清理本地登录态 */
    }).then(function () {
      API.clearAuth();
      App.toast('已退出登录', 'success');
      window.setTimeout(function () {
        window.location.href = 'index.html';
      }, 260);
    });
  }

  function closeHeaderPanels(header) {
    var nav = header.querySelector('.site-nav');
    var toggle = header.querySelector('.nav-toggle');
    if (nav) {
      nav.classList.remove('is-open');
    }
    if (toggle) {
      toggle.setAttribute('aria-expanded', 'false');
    }
    closeUserMenu(header);
  }

  function closeUserMenu(header) {
    var menu = header.querySelector('.user-menu');
    var trigger = header.querySelector('.user-menu-btn');
    if (menu) {
      menu.classList.remove('is-open');
    }
    if (trigger) {
      trigger.setAttribute('aria-expanded', 'false');
    }
  }

  function bindHeader(header) {
    if (header.dataset.bound === '1') {
      return;
    }
    header.dataset.bound = '1';

    header.addEventListener('click', function (event) {
      var target = event.target;
      var navToggle = target.closest('.nav-toggle');
      if (navToggle) {
        var nav = header.querySelector('.site-nav');
        var open = nav.classList.toggle('is-open');
        navToggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        return;
      }
      var menuTrigger = target.closest('.user-menu-btn');
      if (menuTrigger) {
        var menu = header.querySelector('.user-menu');
        var isOpen = menu.classList.toggle('is-open');
        menuTrigger.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
        return;
      }
      if (target.closest('[data-logout]')) {
        event.preventDefault();
        logout();
        return;
      }
      if (!target.closest('.user-menu')) {
        closeUserMenu(header);
      }
      if (target.closest('.site-nav a')) {
        var siteNav = header.querySelector('.site-nav');
        var siteToggle = header.querySelector('.nav-toggle');
        if (siteNav) {
          siteNav.classList.remove('is-open');
        }
        if (siteToggle) {
          siteToggle.setAttribute('aria-expanded', 'false');
        }
      }
    });

    document.addEventListener('click', function (event) {
      if (!event.target.closest('.site-header')) {
        closeHeaderPanels(header);
      }
    });

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape') {
        closeHeaderPanels(header);
      }
    });
  }

  function renderHeader(active) {
    var header = document.getElementById('site-header');
    if (!header) {
      return;
    }
    var user = API.getUser();
    var logged = API.isLoggedIn() && !!user;
    var activeKey = active !== undefined ? active : (header.getAttribute('data-active') || '');
    header.setAttribute('data-active', activeKey);

    var navItems = [
      { key: 'home', label: '首页', href: 'index.html' },
      { key: 'publish', label: '发布闲置', href: 'publish.html' }
    ];
    if (logged) {
      navItems.push({ key: 'favorites', label: '我的收藏', href: 'user.html#favorites' });
    }

    var navHtml = navItems.map(function (item) {
      var isActive = item.key === activeKey
        || (item.key === 'home' && activeKey === 'home');
      return '<a class="nav-link' + (isActive ? ' is-active' : '') + '" href="' + item.href + '"'
        + (isActive ? ' aria-current="page"' : '') + '>' + item.label + '</a>';
    }).join('');

    var actionsHtml;
    if (logged) {
      actionsHtml = '<div class="user-menu">'
        + '<button type="button" class="user-menu-btn" aria-haspopup="true" aria-expanded="false" aria-controls="user-dropdown">'
        + App.avatarHTML(user, 'avatar-sm')
        + '<span class="user-menu-name">' + esc(user.nickname || '同学') + '</span>'
        + App.icon('chevronDown', 'icon-sm')
        + '</button>'
        + '<div class="user-dropdown" id="user-dropdown" role="menu" aria-label="账号菜单">'
        + '<div class="user-dropdown-head">' + App.avatarHTML(user, 'avatar-md')
        + '<div class="user-dropdown-info"><strong>' + esc(user.nickname || '同学') + '</strong>'
        + '<small>' + esc(user.email || '') + '</small>'
        + (user.role === 'ADMIN' ? App.badge('管理员', 'brand') : '')
        + '</div></div>'
        + '<div class="user-dropdown-links">'
        + '<a role="menuitem" href="user.html">' + App.icon('user') + '<span>个人中心</span></a>'
        + '<a role="menuitem" href="user.html#items">' + App.icon('box') + '<span>我的发布</span></a>'
        + '<a role="menuitem" href="user.html#favorites">' + App.icon('heart') + '<span>我的收藏</span></a>'
        + (user.role === 'ADMIN'
          ? '<a role="menuitem" href="admin/index.html">' + App.icon('shield') + '<span>管理后台</span></a>'
          : '')
        + '</div>'
        + '<div class="user-dropdown-divider"></div>'
        + '<button type="button" class="user-dropdown-logout" role="menuitem" data-logout>'
        + App.icon('logout') + '<span>退出登录</span></button>'
        + '</div></div>';
    } else {
      actionsHtml = '<a class="btn btn-ghost btn-sm" href="login.html">登录</a>'
        + '<a class="btn btn-primary btn-sm" href="register.html">免费注册</a>';
    }

    header.innerHTML = '<div class="container header-inner">'
      + '<a class="brand" href="index.html" aria-label="校园集市 · 返回首页">'
      + '<img class="brand-logo" src="' + esc(API.asset('/assets/logo.svg')) + '" alt="" width="42" height="42">'
      + '<span class="brand-text"><strong>校园集市</strong><small>CAMPUS MARKET</small></span>'
      + '</a>'
      + '<button type="button" class="nav-toggle" aria-label="打开导航菜单" aria-expanded="false" aria-controls="site-nav">'
      + App.icon('menu') + '</button>'
      + '<nav id="site-nav" class="site-nav" aria-label="主导航">' + navHtml + '</nav>'
      + '<div class="header-actions">' + actionsHtml + '</div>'
      + '</div>';

    bindHeader(header);
  }

  function renderFooter() {
    var footer = document.getElementById('site-footer');
    if (!footer) {
      return;
    }
    footer.innerHTML = '<div class="footer-main container">'
      + '<div class="footer-brand">'
      + '<a class="brand brand-light" href="index.html">'
      + '<img class="brand-logo" src="' + esc(API.asset('/assets/logo.svg')) + '" alt="" width="40" height="40">'
      + '<span class="brand-text"><strong>校园集市</strong><small>CAMPUS MARKET</small></span></a>'
      + '<p>把不用的好物，交给需要的同学。<br>校园内当面交易，让闲置继续发光。</p>'
      + '</div>'
      + '<div class="footer-column">'
      + '<h3>逛一逛</h3>'
      + '<a href="index.html">全部闲置</a>'
      + '<a href="publish.html">发布闲置</a>'
      + '</div>'
      + '<div class="footer-column">'
      + '<h3>我的</h3>'
      + '<a href="user.html">个人中心</a>'
      + '<a href="user.html#items">我的发布</a>'
      + '<a href="user.html#favorites">我的收藏</a>'
      + '</div>'
      + '<div class="footer-column footer-safety">'
      + '<h3>安全交易</h3>'
      + '<p>建议在教学楼、图书馆、食堂等校内公共区域当面验货交易，谨防线上转账诈骗。</p>'
      + '</div>'
      + '</div>'
      + '<div class="footer-bottom container">'
      + '<span>© <span data-year></span> 校园集市 · CAMPUS MARKET</span>'
      + '<span>校园二手 · 让好物被再次看见</span>'
      + '</div>';
    var yearEl = footer.querySelector('[data-year]');
    if (yearEl) {
      yearEl.textContent = new Date().getFullYear();
    }
  }

  App.initChrome = function (active) {
    ensureToastRoot();
    renderHeader(active);
    renderFooter();
  };

  App.refreshHeader = function () {
    renderHeader();
  };

  /* ==================== 骨架屏 / 空状态 ==================== */

  App.skeletonCards = function (container, count) {
    if (!container) {
      return;
    }
    var html = '';
    for (var i = 0; i < (count || 8); i += 1) {
      html += '<div class="skeleton-card" aria-hidden="true">'
        + '<div class="skeleton skeleton-cover"></div>'
        + '<div class="skeleton-body">'
        + '<div class="skeleton skeleton-line w-30"></div>'
        + '<div class="skeleton skeleton-line"></div>'
        + '<div class="skeleton skeleton-line w-60"></div>'
        + '<div class="skeleton skeleton-line w-40"></div>'
        + '</div></div>';
    }
    container.innerHTML = html;
  };

  App.skeletonChips = function (container, count) {
    if (!container) {
      return;
    }
    var html = '';
    for (var i = 0; i < (count || 6); i += 1) {
      html += '<span class="skeleton skeleton-chip" aria-hidden="true"></span>';
    }
    container.innerHTML = html;
  };

  App.skeletonTable = function (tbody, rows, cols) {
    if (!tbody) {
      return;
    }
    var html = '';
    for (var r = 0; r < (rows || 6); r += 1) {
      html += '<tr aria-hidden="true">';
      for (var c = 0; c < (cols || 5); c += 1) {
        html += '<td><span class="skeleton skeleton-line' + (c === 0 ? ' w-60' : '') + '"></span></td>';
      }
      html += '</tr>';
    }
    tbody.innerHTML = html;
  };

  App.emptyState = function (container, options) {
    if (!container) {
      return;
    }
    var opts = options || {};
    container.innerHTML = '<div class="empty-state">'
      + '<img class="empty-illustration" src="' + esc(API.asset('/assets/empty.svg')) + '" alt="" width="180" height="135">'
      + '<h3>' + esc(opts.title || '这里还没有内容') + '</h3>'
      + '<p>' + esc(opts.desc || '换个筛选条件试试，或去首页看看其他好物。') + '</p>'
      + (opts.actionText ? '<button type="button" class="btn btn-primary" data-empty-action>' + esc(opts.actionText) + '</button>' : '')
      + '</div>';
    var button = container.querySelector('[data-empty-action]');
    if (button && typeof opts.onAction === 'function') {
      button.addEventListener('click', opts.onAction);
    }
  };

  App.errorState = function (container, message, retry) {
    if (!container) {
      return;
    }
    container.innerHTML = '<div class="empty-state error-state">'
      + '<span class="empty-state-icon">' + App.icon('warning') + '</span>'
      + '<h3>加载失败</h3>'
      + '<p>' + esc(message || '数据加载失败，请稍后重试。') + '</p>'
      + (typeof retry === 'function'
        ? '<button type="button" class="btn btn-ghost" data-retry-action>重新加载</button>'
        : '')
      + '</div>';
    var button = container.querySelector('[data-retry-action]');
    if (button && typeof retry === 'function') {
      button.addEventListener('click', retry);
    }
  };

  /* ==================== 分页 ==================== */

  App.pagination = function (container, data, onChange) {
    if (!container) {
      return;
    }
    var page = Number(data && data.page) || 1;
    var totalPages = Number(data && data.totalPages) || 0;
    var total = Number(data && data.total) || 0;
    if (!totalPages || totalPages <= 1) {
      container.innerHTML = total > 0
        ? '<p class="pagination-summary">共 ' + total + ' 条</p>'
        : '';
      return;
    }
    var pages = [1];
    for (var index = page - 1; index <= page + 1; index += 1) {
      if (index > 1 && index < totalPages) {
        pages.push(index);
      }
    }
    pages.push(totalPages);
    pages = pages.filter(function (value, position) {
      return pages.indexOf(value) === position;
    }).sort(function (a, b) {
      return a - b;
    });

    var html = '<p class="pagination-summary">共 ' + total + ' 条 · 第 ' + page + ' / ' + totalPages + ' 页</p>'
      + '<div class="pagination-pages">'
      + '<button type="button" class="page-btn page-arrow" data-page="' + (page - 1) + '"'
      + (page <= 1 ? ' disabled' : '') + ' aria-label="上一页">' + App.icon('chevronLeft') + '</button>';
    var previous = 0;
    pages.forEach(function (value) {
      if (value - previous > 1) {
        html += '<span class="page-ellipsis" aria-hidden="true">…</span>';
      }
      html += '<button type="button" class="page-btn' + (value === page ? ' is-active' : '') + '"'
        + ' data-page="' + value + '"' + (value === page ? ' aria-current="page"' : '') + '>' + value + '</button>';
      previous = value;
    });
    html += '<button type="button" class="page-btn page-arrow" data-page="' + (page + 1) + '"'
      + (page >= totalPages ? ' disabled' : '') + ' aria-label="下一页">' + App.icon('chevronRight') + '</button>'
      + '</div>';
    container.innerHTML = html;

    container.querySelectorAll('[data-page]').forEach(function (button) {
      button.addEventListener('click', function () {
        var targetPage = Number(button.getAttribute('data-page'));
        if (button.disabled || !targetPage || targetPage === page) {
          return;
        }
        onChange(targetPage);
      });
    });
  };

  /* ==================== 物品卡片 ==================== */

  App.itemCard = function (item) {
    var card = document.createElement('article');
    card.className = 'item-card';
    var currentUser = API.getUser();
    var isOwner = !!(currentUser && item && currentUser.id === item.userId);
    var favorited = !!item.favorited;
    var cover = item.coverImage || '/assets/empty.svg';
    var title = item.title || '未命名物品';
    var detailUrl = 'item.html?id=' + encodeURIComponent(item.id);
    var statusHtml = item.status && item.status !== 'ON_SALE'
      ? '<span class="card-status">' + esc(App.itemStatusLabel(item.status)) + '</span>'
      : '';
    var favHtml = '';
    if (!isOwner) {
      favHtml = '<button type="button" class="card-fav' + (favorited ? ' is-active' : '') + '"'
        + ' data-favorite-id="' + esc(item.id) + '" aria-pressed="' + (favorited ? 'true' : 'false') + '"'
        + ' aria-label="' + (favorited ? '取消收藏' : '收藏该物品') + '">'
        + App.icon(favorited ? 'heartFilled' : 'heart') + '</button>';
    }

    card.innerHTML = '<a class="card-cover" href="' + detailUrl + '" aria-label="查看《' + esc(title) + '》详情">'
      + '<img src="' + esc(API.asset(cover)) + '" alt="' + esc(title) + ' 封面图" loading="lazy">'
      + '<span class="card-condition">' + esc(App.conditionLabel(item.conditionLevel)) + '</span>'
      + statusHtml
      + '</a>'
      + favHtml
      + '<div class="card-body">'
      + '<p class="card-category">' + esc(item.categoryName || '校园闲置') + '</p>'
      + '<h3 class="card-title"><a href="' + detailUrl + '">' + esc(title) + '</a></h3>'
      + '<div class="card-price-row">'
      + '<span class="price">' + esc(App.price(item.price)) + '</span>'
      + (item.originalPrice ? '<span class="price-original">' + esc(App.price(item.originalPrice)) + '</span>' : '')
      + '</div>'
      + '<div class="card-meta">'
      + '<span class="card-seller">' + App.avatarHTML({ nickname: item.sellerNickname || '同学', avatar: item.sellerAvatar }, 'avatar-xs')
      + '<span class="card-seller-name">' + esc(item.sellerNickname || '同学') + '</span></span>'
      + '<span class="card-campus">' + App.icon('location', 'icon-xs') + esc(item.campus || '校区面议') + '</span>'
      + '</div>'
      + '</div>';
    return card;
  };

  App.renderItems = function (container, items) {
    if (!container) {
      return;
    }
    container.innerHTML = '';
    var fragment = document.createDocumentFragment();
    (items || []).forEach(function (item) {
      fragment.appendChild(App.itemCard(item));
    });
    container.appendChild(fragment);
  };

  /* ==================== 收藏交互（全局委托） ==================== */

  function toggleFavorite(button) {
    if (button.disabled) {
      return;
    }
    if (!API.isLoggedIn()) {
      API.goLogin();
      return;
    }
    var itemId = button.getAttribute('data-favorite-id');
    var active = button.getAttribute('aria-pressed') === 'true';
    button.disabled = true;
    var request = active ? API.del('/favorites/' + encodeURIComponent(itemId)) : API.post('/favorites/' + encodeURIComponent(itemId));
    request.then(function (result) {
      var nowFavorited = result && typeof result.favorited === 'boolean' ? result.favorited : !active;
      button.setAttribute('aria-pressed', nowFavorited ? 'true' : 'false');
      button.setAttribute('aria-label', nowFavorited ? '取消收藏' : '收藏该物品');
      button.classList.toggle('is-active', nowFavorited);
      var icon = button.querySelector('.fav-icon');
      if (icon) {
        icon.innerHTML = App.icon(nowFavorited ? 'heartFilled' : 'heart');
      } else if (!button.querySelector('.fav-text')) {
        button.innerHTML = App.icon(nowFavorited ? 'heartFilled' : 'heart');
      }
      var label = button.querySelector('.fav-text');
      if (label) {
        label.textContent = nowFavorited ? '已收藏' : '收藏';
      }
      var countEl = button.querySelector('.fav-count');
      if (countEl && result && result.favoriteCount !== undefined && result.favoriteCount !== null) {
        countEl.textContent = App.count(result.favoriteCount);
      }
      var pageCount = document.querySelector('[data-detail-fav-count]');
      if (pageCount && result && result.favoriteCount !== undefined && result.favoriteCount !== null) {
        pageCount.textContent = App.count(result.favoriteCount);
      }
      App.toast(nowFavorited ? '已加入收藏' : '已取消收藏', 'success');
      window.dispatchEvent(new window.CustomEvent('app:favorite-changed', {
        detail: {
          itemId: Number(itemId),
          favorited: nowFavorited,
          favoriteCount: result ? result.favoriteCount : null
        }
      }));
    }).catch(function (error) {
      App.toastError(error);
    }).then(function () {
      button.disabled = false;
    });
  }

  document.addEventListener('click', function (event) {
    var button = event.target.closest ? event.target.closest('[data-favorite-id]') : null;
    if (!button) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    toggleFavorite(button);
  });

  /* ==================== 图片兜底 ==================== */

  document.addEventListener('error', function (event) {
    var image = event.target;
    if (!image || image.tagName !== 'IMG' || image.dataset.fallbackApplied === '1') {
      return;
    }
    image.dataset.fallbackApplied = '1';
    if (image.closest('.avatar')) {
      image.style.display = 'none';
      return;
    }
    image.src = API.asset('/assets/empty.svg');
  }, true);

  /* ==================== 其他 ==================== */

  App.requireLogin = function () {
    if (!API.isLoggedIn()) {
      API.goLogin();
      return false;
    }
    return true;
  };

  App.scrollTo = function (element, offset) {
    if (!element) {
      return;
    }
    var top = element.getBoundingClientRect().top + window.pageYOffset - (offset || 88);
    window.scrollTo({ top: top, behavior: 'smooth' });
  };

  document.addEventListener('DOMContentLoaded', function () {
    ensureToastRoot();
  });
})(window, document);
