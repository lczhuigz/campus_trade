/*!
 * 校园集市 · 个人中心
 * 依赖：api.js、common.js
 */
(function (window, document) {
  'use strict';

  var TABS = ['profile', 'items', 'favorites', 'security'];
  var PASSWORD_PATTERN = /^(?=.*[A-Za-z])(?=.*\d)[\x21-\x7E]{8,32}$/;
  var MINE_PAGE_SIZE = 6;
  var FAV_PAGE_SIZE = 6;

  var me = null;
  var avatarUrl = '';
  var state = {
    tab: 'profile',
    mineStatus: '',
    minePage: 1,
    favPage: 1
  };
  var elements = {};

  document.addEventListener('DOMContentLoaded', init);

  function init() {
    if (!App.requireLogin()) {
      return;
    }
    App.initChrome('user');
    cacheElements();
    bindEvents();
    loadMe();
  }

  function cacheElements() {
    elements = {
      profileCard: document.getElementById('profile-card'),
      tabs: document.querySelector('.user-tabs'),
      tabButtons: Array.prototype.slice.call(document.querySelectorAll('[data-tab]')),
      panels: {
        profile: document.getElementById('tab-profile'),
        items: document.getElementById('tab-items'),
        favorites: document.getElementById('tab-favorites'),
        security: document.getElementById('tab-security')
      },
      profileForm: document.getElementById('profile-form'),
      avatarPreview: document.getElementById('avatar-preview'),
      avatarButton: document.getElementById('avatar-button'),
      avatarInput: document.getElementById('avatar-input'),
      nickname: document.getElementById('profile-nickname'),
      phone: document.getElementById('profile-phone'),
      campus: document.getElementById('profile-campus'),
      email: document.getElementById('profile-email'),
      profileSave: document.getElementById('profile-save'),
      mineFilters: document.getElementById('mine-filters'),
      mineList: document.getElementById('mine-list'),
      minePagination: document.getElementById('mine-pagination'),
      favGrid: document.getElementById('fav-grid'),
      favPagination: document.getElementById('fav-pagination'),
      passwordForm: document.getElementById('password-form'),
      oldPassword: document.getElementById('password-old'),
      newPassword: document.getElementById('password-new'),
      confirmPassword: document.getElementById('password-confirm'),
      passwordSubmit: document.getElementById('password-submit'),
      oauthBindings: document.getElementById('oauth-bindings'),
      oauthRefresh: document.getElementById('oauth-refresh'),
      oauthHint: document.getElementById('oauth-hint')
    };
  }

  /* ---------------- 事件 ---------------- */

  function bindEvents() {
    elements.tabs.addEventListener('click', function (event) {
      var button = event.target.closest('[data-tab]');
      if (button) {
        activateTab(button.getAttribute('data-tab'), true);
      }
    });

    elements.tabs.addEventListener('keydown', function (event) {
      var key = event.key;
      if (['ArrowRight', 'ArrowDown', 'ArrowLeft', 'ArrowUp', 'Home', 'End'].indexOf(key) < 0) {
        return;
      }
      event.preventDefault();
      var current = document.activeElement && document.activeElement.getAttribute
        ? document.activeElement.getAttribute('data-tab')
        : null;
      var index = TABS.indexOf(current);
      if (index < 0) {
        index = TABS.indexOf(state.tab);
      }
      if (key === 'ArrowRight' || key === 'ArrowDown') {
        index = (index + 1) % TABS.length;
      } else if (key === 'ArrowLeft' || key === 'ArrowUp') {
        index = (index - 1 + TABS.length) % TABS.length;
      } else if (key === 'Home') {
        index = 0;
      } else {
        index = TABS.length - 1;
      }
      activateTab(TABS[index], true);
      var next = document.getElementById('tab-btn-' + TABS[index]);
      if (next) {
        next.focus();
      }
    });

    window.addEventListener('hashchange', function () {
      activateTab(readHashTab(), false);
    });

    elements.profileForm.addEventListener('submit', saveProfile);
    elements.avatarButton.addEventListener('click', function () {
      elements.avatarInput.click();
    });
    elements.avatarInput.addEventListener('change', uploadAvatar);

    elements.mineFilters.addEventListener('click', function (event) {
      var button = event.target.closest('[data-status]');
      if (!button) {
        return;
      }
      state.mineStatus = button.getAttribute('data-status') || '';
      elements.mineFilters.querySelectorAll('[data-status]').forEach(function (item) {
        item.classList.toggle('is-active', item === button);
      });
      state.minePage = 1;
      loadMine(1);
    });

    elements.mineList.addEventListener('click', handleMineAction);

    elements.passwordForm.addEventListener('submit', changePassword);

    elements.oauthRefresh.addEventListener('click', loadBindings);
    elements.oauthBindings.addEventListener('click', function (event) {
      var bindButton = event.target.closest('[data-bind-provider]');
      if (bindButton) {
        bindProvider(bindButton);
        return;
      }
      var unbindButton = event.target.closest('[data-unbind-provider]');
      if (unbindButton) {
        unbindProvider(unbindButton);
      }
    });

    window.addEventListener('app:favorite-changed', function (event) {
      if (!event.detail || event.detail.favorited !== false) {
        return;
      }
      loadStats();
      if (state.tab === 'favorites') {
        loadFavorites(state.favPage);
      }
    });
  }

  /* ---------------- 当前用户 ---------------- */

  function loadMe() {
    API.get('/auth/me').then(function (user) {
      me = user;
      API.setUser(user);
      avatarUrl = user.avatar || '';
      renderProfileCard();
      fillProfileForm();
      loadStats();
      activateTab(readHashTab(), false);
    }).catch(function (error) {
      if (error && error.status === 401) {
        return;
      }
      if (error && error.status === 403) {
        API.clearAuth();
        App.toast(error.message, 'error', 4000);
        window.setTimeout(function () {
          window.location.href = API.loginUrl();
        }, 1200);
        return;
      }
      App.toastError(error);
    });
  }

  function readHashTab() {
    var hash = (window.location.hash || '').replace('#', '');
    return TABS.indexOf(hash) >= 0 ? hash : 'profile';
  }

  function activateTab(tab, updateHash) {
    var target = TABS.indexOf(tab) >= 0 ? tab : 'profile';
    state.tab = target;
    elements.tabButtons.forEach(function (button) {
      var active = button.getAttribute('data-tab') === target;
      button.classList.toggle('is-active', active);
      button.setAttribute('aria-selected', active ? 'true' : 'false');
      button.setAttribute('tabindex', active ? '0' : '-1');
    });
    Object.keys(elements.panels).forEach(function (key) {
      var panel = elements.panels[key];
      if (panel) {
        panel.hidden = key !== target;
      }
    });
    if (updateHash && window.location.hash !== '#' + target) {
      try {
        window.history.replaceState(null, '', '#' + target);
      } catch (e) {
        /* ignore */
      }
    }
    if (target === 'items') {
      loadMine(state.minePage);
    } else if (target === 'favorites') {
      loadFavorites(state.favPage);
    } else if (target === 'security') {
      loadBindings();
    }
  }

  /* ---------------- 资料卡 / 统计 ---------------- */

  function renderProfileCard() {
    if (!me || !elements.profileCard) {
      return;
    }
    elements.profileCard.innerHTML = '<div class="profile-avatar-wrap">'
      + App.avatarHTML(me, 'avatar-xl')
      + '</div>'
      + '<h2>' + App.esc(me.nickname || '同学') + '</h2>'
      + '<p class="profile-email">' + App.esc(me.email || '') + '</p>'
      + '<div class="profile-meta">'
      + App.roleBadge(me.role)
      + (me.campus ? App.badge(me.campus, 'neutral') : '')
      + App.userStatusBadge(me.status)
      + '</div>'
      + '<div class="profile-stats">'
      + '<div class="profile-stat"><strong data-profile-stat="items">—</strong><span>我的发布</span></div>'
      + '<div class="profile-stat"><strong data-profile-stat="favorites">—</strong><span>我的收藏</span></div>'
      + '</div>';
  }

  function loadStats() {
    Promise.all([
      API.get('/items/mine', { size: 1 }),
      API.get('/favorites', { size: 1 })
    ]).then(function (results) {
      var itemTotal = (results[0] && results[0].total) || 0;
      var favoriteTotal = (results[1] && results[1].total) || 0;
      var itemEl = document.querySelector('[data-profile-stat="items"]');
      var favEl = document.querySelector('[data-profile-stat="favorites"]');
      if (itemEl) {
        itemEl.textContent = App.count(itemTotal);
      }
      if (favEl) {
        favEl.textContent = App.count(favoriteTotal);
      }
    }).catch(function () {
      /* 统计失败不打断页面 */
    });
  }

  /* ---------------- 个人资料 ---------------- */

  function fillProfileForm() {
    if (!me) {
      return;
    }
    elements.nickname.value = me.nickname || '';
    elements.phone.value = me.phone || '';
    elements.campus.value = me.campus || '';
    elements.email.value = me.email || '';
    avatarUrl = me.avatar || '';
    renderAvatarPreview();
  }

  function renderAvatarPreview() {
    elements.avatarPreview.innerHTML = App.avatarHTML(
      { nickname: (me && me.nickname) || '同学', avatar: avatarUrl },
      'avatar-xl'
    );
  }

  function uploadAvatar() {
    var file = elements.avatarInput.files && elements.avatarInput.files[0];
    elements.avatarInput.value = '';
    if (!file) {
      return;
    }
    if (['image/jpeg', 'image/png', 'image/webp', 'image/gif'].indexOf(file.type) < 0) {
      App.toast('头像仅支持 jpg / png / webp / gif 格式', 'error');
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      App.toast('头像不能超过 5MB', 'error');
      return;
    }
    App.setLoading(elements.avatarButton, true, '上传中…');
    API.upload(file).then(function (data) {
      if (data && data.url) {
        avatarUrl = data.url;
        renderAvatarPreview();
        App.toast('头像已上传，点击「保存资料」后生效', 'success');
      }
    }).catch(App.toastError).then(function () {
      App.setLoading(elements.avatarButton, false);
    });
  }

  function saveProfile(event) {
    event.preventDefault();
    if (!me) {
      return;
    }
    App.clearFormErrors(elements.profileForm);
    var nickname = elements.nickname.value.trim();
    var phone = elements.phone.value.trim();
    var campus = elements.campus.value.trim();
    var firstInvalid = null;

    if (nickname.length < 2 || nickname.length > 20) {
      App.fieldError(elements.nickname, '昵称长度需为 2-20 个字符');
      firstInvalid = firstInvalid || elements.nickname;
    }
    if (phone && !/^1[3-9]\d{9}$/.test(phone)) {
      App.fieldError(elements.phone, '手机号格式不正确');
      firstInvalid = firstInvalid || elements.phone;
    }
    if (campus.length > 50) {
      App.fieldError(elements.campus, '校区不能超过 50 个字符');
      firstInvalid = firstInvalid || elements.campus;
    }
    if (firstInvalid) {
      firstInvalid.focus();
      return;
    }

    App.setLoading(elements.profileSave, true, '保存中…');
    API.put('/auth/me', {
      nickname: nickname,
      phone: phone || null,
      campus: campus || null,
      avatar: avatarUrl || null
    }).then(function (updated) {
      me = updated;
      API.setUser(updated);
      avatarUrl = updated.avatar || '';
      renderProfileCard();
      fillProfileForm();
      App.refreshHeader();
      App.toast('个人资料已保存', 'success');
      loadStats();
    }).catch(function (error) {
      App.formError(elements.profileForm, error.message);
      App.toastError(error);
    }).then(function () {
      App.setLoading(elements.profileSave, false);
    });
  }

  /* ---------------- 我的发布 ---------------- */

  function renderMineSkeleton() {
    var html = '';
    for (var i = 0; i < 3; i += 1) {
      html += '<div class="mine-row" aria-hidden="true">'
        + '<div class="skeleton" style="aspect-ratio:4/3;border-radius:12px"></div>'
        + '<div><div class="skeleton skeleton-line w-80"></div><div class="skeleton skeleton-line w-30"></div>'
        + '<div class="skeleton skeleton-line w-60"></div></div>'
        + '<div class="skeleton skeleton-line w-40"></div>'
        + '</div>';
    }
    elements.mineList.innerHTML = html;
  }

  function loadMine(page) {
    state.minePage = page || 1;
    renderMineSkeleton();
    elements.minePagination.innerHTML = '';
    API.get('/items/mine', {
      status: state.mineStatus || undefined,
      page: state.minePage,
      size: MINE_PAGE_SIZE
    }).then(function (data) {
      var items = (data && data.list) || [];
      if (!items.length) {
        if (state.minePage > 1) {
          loadMine(state.minePage - 1);
          return;
        }
        App.emptyState(elements.mineList, {
          title: state.mineStatus ? '这个状态下还没有物品' : '还没有发布过闲置',
          desc: state.mineStatus ? '切换其他状态看看，或发布一件新的闲置。' : '把用不上的好物发布出来，让它遇见需要的同学。',
          actionText: '发布闲置',
          onAction: function () {
            window.location.href = 'publish.html';
          }
        });
        return;
      }
      elements.mineList.innerHTML = items.map(mineRowHTML).join('');
      App.pagination(elements.minePagination, data, function (targetPage) {
        loadMine(targetPage);
        App.scrollTo(elements.mineList, 120);
      });
    }).catch(function (error) {
      App.errorState(elements.mineList, error.message, function () {
        loadMine(state.minePage);
      });
    });
  }

  function mineRowHTML(item) {
    var id = App.esc(item.id);
    var title = item.title || '未命名物品';
    var cover = item.coverImage || '/assets/empty.svg';
    var detailUrl = 'item.html?id=' + encodeURIComponent(item.id);
    var actions = '';
    if (item.status !== 'SOLD') {
      actions += '<a class="btn btn-ghost btn-sm" href="publish.html?id=' + encodeURIComponent(item.id) + '">编辑</a>';
    }
    if (item.status === 'ON_SALE') {
      actions += '<button type="button" class="btn btn-ghost btn-sm" data-mine-action="status" data-status="OFF_SHELF">下架</button>';
    }
    if (item.status === 'OFF_SHELF' && item.auditStatus === 'APPROVED') {
      actions += '<button type="button" class="btn btn-ghost btn-sm" data-mine-action="status" data-status="ON_SALE">重新上架</button>';
    }
    if (item.status !== 'SOLD') {
      actions += '<button type="button" class="btn btn-ghost btn-sm" data-mine-action="status" data-status="SOLD">标记已售</button>';
    }
    actions += '<button type="button" class="btn btn-danger-ghost btn-sm" data-mine-action="delete">删除</button>';

    var remark = item.auditStatus === 'REJECTED' && item.auditRemark
      ? '<p class="mine-remark">驳回原因：' + App.esc(item.auditRemark) + '</p>'
      : '';

    return '<article class="mine-row" data-item-id="' + id + '">'
      + '<a class="mine-cover" href="' + detailUrl + '" aria-label="查看《' + App.esc(title) + '》详情">'
      + '<img src="' + App.esc(API.asset(cover)) + '" alt="' + App.esc(title) + ' 封面图" loading="lazy"></a>'
      + '<div class="mine-body">'
      + '<a class="mine-title" href="' + detailUrl + '">' + App.esc(title) + '</a>'
      + '<p class="mine-price">' + App.esc(App.price(item.price)) + '</p>'
      + '<div class="mine-badges">' + App.itemStatusBadge(item.status) + App.auditBadge(item.auditStatus)
      + App.badge(App.conditionLabel(item.conditionLevel), 'neutral') + '</div>'
      + remark
      + '<p class="mine-time">发布：' + App.esc(App.formatDateTime(item.createdAt)) + '</p>'
      + '</div>'
      + '<div class="mine-actions">' + actions + '</div>'
      + '</article>';
  }

  function handleMineAction(event) {
    var button = event.target.closest('[data-mine-action]');
    if (!button) {
      return;
    }
    var row = button.closest('[data-item-id]');
    if (!row) {
      return;
    }
    var itemId = row.getAttribute('data-item-id');
    var action = button.getAttribute('data-mine-action');
    if (action === 'delete') {
      deleteMineItem(itemId);
      return;
    }
    if (action === 'status') {
      changeMineStatus(itemId, button.getAttribute('data-status'));
    }
  }

  function deleteMineItem(itemId) {
    App.confirm({
      title: '删除物品',
      message: '确定要删除这件闲置吗？删除后无法恢复。',
      confirmText: '确认删除',
      danger: true
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.del('/items/' + encodeURIComponent(itemId)).then(function () {
        App.toast('物品已删除', 'success');
        refreshMine();
      }).catch(App.toastError);
    });
  }

  function changeMineStatus(itemId, status) {
    var configs = {
      OFF_SHELF: { title: '下架物品', message: '下架后，物品将不再展示在首页，你可以随时重新上架。', confirmText: '确认下架', danger: false },
      ON_SALE: { title: '重新上架', message: '上架后，物品会再次出现在首页列表中。', confirmText: '确认上架', danger: false },
      SOLD: { title: '标记已售', message: '标记已售后，物品将不再展示在首页，且无法再编辑。确认已经卖出吗？', confirmText: '确认已售', danger: true }
    };
    var config = configs[status];
    if (!config) {
      return;
    }
    App.confirm({
      title: config.title,
      message: config.message,
      confirmText: config.confirmText,
      danger: config.danger
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.put('/items/' + encodeURIComponent(itemId) + '/status', { status: status })
        .then(function () {
          App.toast('操作成功', 'success');
          refreshMine();
        })
        .catch(App.toastError);
    });
  }

  function refreshMine() {
    loadMine(state.minePage);
    loadStats();
  }

  /* ---------------- 我的收藏 ---------------- */

  function loadFavorites(page) {
    state.favPage = page || 1;
    App.skeletonCards(elements.favGrid, 4);
    elements.favPagination.innerHTML = '';
    API.get('/favorites', {
      page: state.favPage,
      size: FAV_PAGE_SIZE
    }).then(function (data) {
      var items = (data && data.list) || [];
      if (!items.length) {
        if (state.favPage > 1) {
          loadFavorites(state.favPage - 1);
          return;
        }
        App.emptyState(elements.favGrid, {
          title: '还没有收藏好物',
          desc: '在首页看到心仪的闲置，点击心形按钮即可收藏到这里。',
          actionText: '去首页逛逛',
          onAction: function () {
            window.location.href = 'index.html';
          }
        });
        return;
      }
      App.renderItems(elements.favGrid, items);
      App.pagination(elements.favPagination, data, function (targetPage) {
        loadFavorites(targetPage);
        App.scrollTo(elements.favGrid, 120);
      });
    }).catch(function (error) {
      if (error && error.status === 401) {
        return;
      }
      App.errorState(elements.favGrid, error.message, function () {
        loadFavorites(state.favPage);
      });
    });
  }

  /* ---------------- 修改密码 ---------------- */

  function changePassword(event) {
    event.preventDefault();
    App.clearFormErrors(elements.passwordForm);
    var oldPassword = elements.oldPassword.value;
    var newPassword = elements.newPassword.value;
    var confirmPassword = elements.confirmPassword.value;
    var firstInvalid = null;

    if (!oldPassword) {
      App.fieldError(elements.oldPassword, '请输入当前密码');
      firstInvalid = firstInvalid || elements.oldPassword;
    }
    if (!PASSWORD_PATTERN.test(newPassword)) {
      App.fieldError(elements.newPassword, '新密码需为 8-32 位，且同时包含字母和数字');
      firstInvalid = firstInvalid || elements.newPassword;
    } else if (newPassword === oldPassword) {
      App.fieldError(elements.newPassword, '新密码不能与当前密码相同');
      firstInvalid = firstInvalid || elements.newPassword;
    }
    if (confirmPassword !== newPassword) {
      App.fieldError(elements.confirmPassword, '两次输入的新密码不一致');
      firstInvalid = firstInvalid || elements.confirmPassword;
    }
    if (firstInvalid) {
      firstInvalid.focus();
      return;
    }

    App.setLoading(elements.passwordSubmit, true, '更新中…');
    API.put('/auth/password', { oldPassword: oldPassword, newPassword: newPassword })
      .then(function () {
        App.toast('密码已更新，请牢记新密码', 'success');
        elements.passwordForm.reset();
        App.clearFormErrors(elements.passwordForm);
      })
      .catch(function (error) {
        App.formError(elements.passwordForm, error.message);
        App.toastError(error);
        if (error && error.status === 400) {
          elements.oldPassword.focus();
        }
      })
      .then(function () {
        App.setLoading(elements.passwordSubmit, false);
      });
  }

  /* ---------------- 第三方绑定 ---------------- */

  function loadBindings() {
    elements.oauthBindings.innerHTML = '<p class="form-hint">正在加载第三方绑定信息…</p>';
    API.get('/auth/oauth/bindings').then(function (list) {
      renderBindings(Array.isArray(list) ? list : []);
    }).catch(function (error) {
      elements.oauthBindings.innerHTML = '<p class="form-hint">绑定状态加载失败，请稍后点击「刷新绑定状态」重试。</p>';
      App.toastError(error);
    });
  }

  function renderBindings(list) {
    if (!list.length) {
      App.emptyState(elements.oauthBindings, {
        title: '暂无可绑定的第三方账号',
        desc: '平台暂未开放微信 / QQ 绑定。'
      });
      return;
    }
    var html = '';
    list.forEach(function (binding) {
      var provider = String(binding.provider || '').toLowerCase();
      var isWechat = binding.provider === 'WECHAT';
      var emoji = isWechat ? '💬' : '🐧';
      var status = '';
      var actions = '';
      if (!binding.configured) {
        status = '<span class="badge badge-neutral">未配置</span>'
          + '<p class="binding-status">平台尚未配置' + App.esc(binding.providerName || '第三方') + '开放平台参数，暂时无法绑定。</p>';
        actions = '<button type="button" class="btn btn-ghost btn-sm" disabled>暂不可用</button>';
      } else if (binding.bound) {
        status = '<span class="badge badge-success">已绑定</span>'
          + '<p class="binding-status">已绑定' + App.esc(binding.providerName || '第三方') + '账号'
          + (binding.nickname ? '：' + App.esc(binding.nickname) : '')
          + (binding.boundAt ? '<br>绑定时间：' + App.esc(App.formatDateTime(binding.boundAt)) : '')
          + '</p>';
        actions = '<button type="button" class="btn btn-danger-ghost btn-sm" data-unbind-provider="' + App.esc(provider) + '">解除绑定</button>';
      } else {
        status = '<span class="badge badge-warning">未绑定</span>'
          + '<p class="binding-status">绑定' + App.esc(binding.providerName || '第三方') + '账号后，可使用第三方快捷登录。</p>';
        actions = '<button type="button" class="btn btn-primary btn-sm" data-bind-provider="' + App.esc(provider) + '">立即绑定</button>';
      }
      html += '<article class="binding-card">'
        + '<div class="binding-head">'
        + '<span class="binding-logo" aria-hidden="true">' + emoji + '</span>'
        + '<div><strong>' + App.esc(binding.providerName || '第三方账号') + '</strong>'
        + (binding.bound && binding.nickname ? '<div class="form-hint">' + App.esc(binding.nickname) + '</div>' : '')
        + '</div></div>'
        + status
        + '<div class="binding-actions">' + actions + '</div>'
        + '</article>';
    });
    elements.oauthBindings.innerHTML = html;
  }

  function bindProvider(button) {
    var provider = button.getAttribute('data-bind-provider');
    if (!provider) {
      return;
    }
    var popup = window.open('', '_blank', 'width=540,height=680');
    if (!popup) {
      App.toast('浏览器拦截了弹窗，请允许本站打开弹窗后重试', 'warning', 4000);
      return;
    }
    popup.document.title = '正在打开授权页面…';
    try {
      popup.document.body.innerHTML = '<p style="font-family:sans-serif;padding:24px;color:#475569">正在打开授权页面，请稍候…</p>';
    } catch (e) {
      /* ignore */
    }
    button.disabled = true;
    API.get('/auth/oauth/' + encodeURIComponent(provider) + '/authorize').then(function (data) {
      if (!data || !data.url) {
        throw new Error('未获取到授权地址');
      }
      popup.location.href = data.url;
      App.toast('已打开授权窗口，完成后请点击「刷新绑定状态」', 'info', 5000);
    }).catch(function (error) {
      try {
        popup.close();
      } catch (e) {
        /* ignore */
      }
      App.toastError(error);
      if (error && error.status === 503) {
        loadBindings();
      }
    }).then(function () {
      button.disabled = false;
    });
  }

  function unbindProvider(button) {
    var provider = button.getAttribute('data-unbind-provider');
    if (!provider) {
      return;
    }
    App.confirm({
      title: '解除绑定',
      message: '确定要解除该第三方账号的绑定吗？解除后需重新授权才能再次绑定。',
      confirmText: '解除绑定',
      danger: true
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.del('/auth/oauth/' + encodeURIComponent(provider)).then(function () {
        App.toast('已解除绑定', 'success');
        loadBindings();
      }).catch(App.toastError);
    });
  }
})(window, document);
