/*!
 * 校园集市 · 管理后台
 * 依赖：../js/api.js、../js/common.js
 */
(function (window, document) {
  'use strict';

  var SECTIONS = {
    dashboard: '数据概览',
    items: '物品管理',
    users: '用户管理',
    categories: '分类管理',
    logs: '操作日志'
  };
  var SECTION_KEYS = Object.keys(SECTIONS);

  var ITEM_PAGE_SIZE = 8;
  var USER_PAGE_SIZE = 10;
  var LOG_PAGE_SIZE = 10;
  var PASSWORD_PATTERN = /^(?=.*[A-Za-z])(?=.*\d)[\x21-\x7E]{8,32}$/;

  var state = {
    me: null,
    section: 'dashboard',
    dashboardLoaded: false,
    dashboardDirty: false,
    categories: [],
    categoriesLoaded: false,
    items: { page: 1 },
    users: { page: 1 },
    logs: { page: 1 }
  };
  var elements = {};

  document.addEventListener('DOMContentLoaded', init);

  function init() {
    App.initChrome('');
    cacheElements();
    bindEvents();
    if (!API.isLoggedIn()) {
      API.goLogin();
      return;
    }
    API.get('/auth/me').then(function (user) {
      if (!user || user.role !== 'ADMIN') {
        // 已登录但不是管理员：清理普通用户登录态并回登录页（不带回跳，避免循环）
        API.clearAuth();
        App.toast('需要管理员权限，请使用管理员账号登录', 'error', 3600);
        window.setTimeout(function () {
          window.location.href = '../login.html';
        }, 900);
        return;
      }
      state.me = user;
      renderAdminUser(user);
      activateSection(readHashSection(), false);
    }).catch(function (error) {
      if (error && error.status === 401) {
        return;
      }
      if (error && error.status === 403) {
        API.clearAuth();
        App.toast(error.message || '需要管理员权限', 'error', 3600);
        window.setTimeout(function () {
          window.location.href = '../login.html';
        }, 900);
        return;
      }
      App.toastError(error);
    });
  }

  function cacheElements() {
    elements = {
      sidebar: document.getElementById('admin-sidebar'),
      backdrop: document.getElementById('admin-backdrop'),
      menuToggle: document.getElementById('admin-menu-toggle'),
      pageTitle: document.getElementById('admin-page-title'),
      refresh: document.getElementById('admin-refresh'),
      logout: document.getElementById('admin-logout'),
      adminUser: document.getElementById('admin-user'),
      topbarUser: document.getElementById('admin-topbar-user'),
      navLinks: Array.prototype.slice.call(document.querySelectorAll('.admin-nav-link')),
      sections: {
        dashboard: document.getElementById('section-dashboard'),
        items: document.getElementById('section-items'),
        users: document.getElementById('section-users'),
        categories: document.getElementById('section-categories'),
        logs: document.getElementById('section-logs')
      },
      statGrid: document.getElementById('stat-grid'),
      trendChart: document.getElementById('trend-chart'),
      categoryChart: document.getElementById('category-chart'),
      recentLogs: document.getElementById('recent-logs'),
      gotoLogs: document.getElementById('goto-logs'),
      itemsFilter: document.getElementById('items-filter'),
      itemsKeyword: document.getElementById('items-keyword'),
      itemsAudit: document.getElementById('items-audit'),
      itemsStatus: document.getElementById('items-status'),
      itemsCategory: document.getElementById('items-category'),
      itemsReset: document.getElementById('items-reset'),
      itemsTbody: document.getElementById('items-tbody'),
      itemsCount: document.getElementById('items-count'),
      itemsPagination: document.getElementById('items-pagination'),
      usersFilter: document.getElementById('users-filter'),
      usersKeyword: document.getElementById('users-keyword'),
      usersStatus: document.getElementById('users-status'),
      usersRole: document.getElementById('users-role'),
      usersReset: document.getElementById('users-reset'),
      usersTbody: document.getElementById('users-tbody'),
      usersCount: document.getElementById('users-count'),
      usersPagination: document.getElementById('users-pagination'),
      categoryAdd: document.getElementById('category-add'),
      categoriesTbody: document.getElementById('categories-tbody'),
      logsFilter: document.getElementById('logs-filter'),
      logsAction: document.getElementById('logs-action'),
      logsReset: document.getElementById('logs-reset'),
      logsTbody: document.getElementById('logs-tbody'),
      logsPagination: document.getElementById('logs-pagination')
    };
  }

  /* ---------------- 事件 ---------------- */

  function bindEvents() {
    elements.navLinks.forEach(function (link) {
      link.addEventListener('click', function (event) {
        event.preventDefault();
        activateSection(link.getAttribute('data-section'), true);
      });
    });

    window.addEventListener('hashchange', function () {
      activateSection(readHashSection(), false);
    });

    elements.menuToggle.addEventListener('click', function () {
      if (elements.sidebar.classList.contains('is-open')) {
        closeSidebar();
      } else {
        openSidebar();
      }
    });
    elements.backdrop.addEventListener('click', closeSidebar);
    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape') {
        closeSidebar();
      }
    });

    elements.logout.addEventListener('click', logout);
    elements.refresh.addEventListener('click', refreshCurrent);
    elements.gotoLogs.addEventListener('click', function () {
      activateSection('logs', true);
    });

    /* 物品筛选 */
    elements.itemsFilter.addEventListener('submit', function (event) {
      event.preventDefault();
      loadItems(1);
    });
    elements.itemsReset.addEventListener('click', function () {
      elements.itemsKeyword.value = '';
      elements.itemsAudit.value = '';
      elements.itemsStatus.value = '';
      elements.itemsCategory.value = '';
      loadItems(1);
    });
    [elements.itemsAudit, elements.itemsStatus, elements.itemsCategory].forEach(function (select) {
      select.addEventListener('change', function () {
        loadItems(1);
      });
    });

    /* 用户筛选 */
    elements.usersFilter.addEventListener('submit', function (event) {
      event.preventDefault();
      loadUsers(1);
    });
    elements.usersReset.addEventListener('click', function () {
      elements.usersKeyword.value = '';
      elements.usersStatus.value = '';
      elements.usersRole.value = '';
      loadUsers(1);
    });
    [elements.usersStatus, elements.usersRole].forEach(function (select) {
      select.addEventListener('change', function () {
        loadUsers(1);
      });
    });

    /* 日志筛选 */
    elements.logsFilter.addEventListener('submit', function (event) {
      event.preventDefault();
      loadLogs(1);
    });
    elements.logsReset.addEventListener('click', function () {
      elements.logsAction.value = '';
      loadLogs(1);
    });
    elements.logsAction.addEventListener('change', function () {
      loadLogs(1);
    });

    /* 表格操作委托 */
    elements.itemsTbody.addEventListener('click', handleItemAction);
    elements.usersTbody.addEventListener('click', handleUserAction);
    elements.categoriesTbody.addEventListener('click', handleCategoryAction);
    elements.categoryAdd.addEventListener('click', function () {
      openCategoryDialog(null);
    });
  }

  function readHashSection() {
    var hash = (window.location.hash || '').replace('#', '');
    return SECTION_KEYS.indexOf(hash) >= 0 ? hash : 'dashboard';
  }

  function openSidebar() {
    elements.sidebar.classList.add('is-open');
    elements.backdrop.hidden = false;
    elements.menuToggle.setAttribute('aria-expanded', 'true');
  }

  function closeSidebar() {
    elements.sidebar.classList.remove('is-open');
    elements.backdrop.hidden = true;
    elements.menuToggle.setAttribute('aria-expanded', 'false');
  }

  function renderAdminUser(user) {
    var avatar = App.avatarHTML(user, 'avatar-sm');
    elements.adminUser.innerHTML = avatar
      + '<div class="admin-user-info"><strong>' + App.esc(user.nickname || '管理员')
      + '</strong><small>' + App.esc(user.email || '') + '</small></div>';
    elements.topbarUser.innerHTML = avatar
      + '<div class="admin-user-info"><strong>' + App.esc(user.nickname || '管理员')
      + '</strong><small>管理员</small></div>';
  }

  function activateSection(section, pushHash) {
    var target = SECTION_KEYS.indexOf(section) >= 0 ? section : 'dashboard';
    state.section = target;

    elements.navLinks.forEach(function (link) {
      var active = link.getAttribute('data-section') === target;
      link.classList.toggle('is-active', active);
      if (active) {
        link.setAttribute('aria-current', 'page');
      } else {
        link.removeAttribute('aria-current');
      }
    });
    SECTION_KEYS.forEach(function (key) {
      var sectionEl = elements.sections[key];
      if (sectionEl) {
        sectionEl.hidden = key !== target;
        sectionEl.classList.toggle('is-active', key === target);
      }
    });
    elements.pageTitle.textContent = SECTIONS[target];
    document.title = SECTIONS[target] + ' · 校园集市管理后台';
    if (pushHash && window.location.hash !== '#' + target) {
      try {
        window.history.replaceState(null, '', '#' + target);
      } catch (e) {
        /* ignore */
      }
    }
    closeSidebar();

    if (target === 'dashboard') {
      loadDashboard(state.dashboardDirty);
    } else if (target === 'items') {
      ensureCategories(function () {
        loadItems(state.items.page);
      });
    } else if (target === 'users') {
      loadUsers(state.users.page);
    } else if (target === 'categories') {
      loadCategoriesPage();
    } else if (target === 'logs') {
      loadLogs(state.logs.page);
    }
  }

  function refreshCurrent() {
    if (state.section === 'dashboard') {
      loadDashboard(true);
    } else if (state.section === 'items') {
      loadItems(state.items.page);
    } else if (state.section === 'users') {
      loadUsers(state.users.page);
    } else if (state.section === 'categories') {
      loadCategoriesPage();
    } else if (state.section === 'logs') {
      loadLogs(state.logs.page);
    }
  }

  function logout() {
    API.post('/auth/logout').catch(function () {
      /* 忽略 */
    }).then(function () {
      API.clearAuth();
      App.toast('已退出登录', 'success');
      window.setTimeout(function () {
        window.location.href = '../login.html';
      }, 260);
    });
  }

  /* ==================== 数据概览 ==================== */

  function loadDashboard(force) {
    if (!force && state.dashboardLoaded && !state.dashboardDirty) {
      return;
    }
    state.dashboardDirty = false;
    renderDashboardSkeleton();

    API.get('/admin/dashboard').then(function (stats) {
      renderStats(stats || {});
      renderTrend(stats && stats.trend);
      renderCategoryChart(stats && stats.categoryStats);
      state.dashboardLoaded = true;
    }).catch(function (error) {
      elements.trendChart.innerHTML = '<div class="chart-empty">趋势数据加载失败</div>';
      elements.categoryChart.innerHTML = '<div class="chart-empty">分类数据加载失败</div>';
      App.errorState(elements.statGrid, error.message, function () {
        loadDashboard(true);
      });
      App.toastError(error);
    });

    API.get('/admin/logs', { page: 1, size: 5 }).then(function (data) {
      renderRecentLogs((data && data.list) || []);
    }).catch(function () {
      elements.recentLogs.innerHTML = '<div class="chart-empty">最新日志加载失败</div>';
    });
  }

  function renderDashboardSkeleton() {
    var html = '';
    for (var i = 0; i < 6; i += 1) {
      html += '<div class="stat-card" aria-hidden="true">'
        + '<div class="stat-card-top"><span class="skeleton" style="width:36px;height:36px;border-radius:11px"></span></div>'
        + '<span class="skeleton skeleton-line w-60"></span>'
        + '<span class="skeleton skeleton-line w-40" style="height:24px"></span>'
        + '</div>';
    }
    elements.statGrid.innerHTML = html;
    elements.trendChart.innerHTML = '<div class="chart-empty">正在加载趋势数据…</div>';
    elements.categoryChart.innerHTML = '<div class="chart-empty">正在加载分类数据…</div>';
    elements.recentLogs.innerHTML = '<div class="chart-empty">正在加载最新日志…</div>';
  }

  function percent(part, total) {
    if (!total) {
      return '0%';
    }
    return Math.round((Number(part) / Number(total)) * 100) + '%';
  }

  function renderStats(stats) {
    var cards = [
      {
        label: '用户总数',
        value: stats.userTotal,
        icon: 'users',
        tone: '',
        chip: '今日 +' + App.count(stats.userToday),
        foot: '活跃用户 ' + App.count(stats.userActive) + ' 人'
      },
      {
        label: '在售物品',
        value: stats.itemOnSale,
        icon: 'tag',
        tone: '',
        chip: '物品总数 ' + App.count(stats.itemTotal),
        foot: '占物品总数 ' + percent(stats.itemOnSale, stats.itemTotal)
      },
      {
        label: '待审核物品',
        value: stats.itemPending,
        icon: 'clock',
        tone: 'is-accent',
        chip: stats.itemPending > 0 ? '待处理' : '已清空',
        foot: '今日新增物品 ' + App.count(stats.itemToday) + ' 件'
      },
      {
        label: '累计收藏',
        value: stats.favoriteTotal,
        icon: 'heart',
        tone: 'is-danger',
        chip: '互动数据',
        foot: '来自全部用户的收藏行为'
      },
      {
        label: '活跃用户',
        value: stats.userActive,
        icon: 'user',
        tone: 'is-blue',
        chip: percent(stats.userActive, stats.userTotal),
        foot: '未禁用账号数量'
      },
      {
        label: '物品总数',
        value: stats.itemTotal,
        icon: 'box',
        tone: 'is-violet',
        chip: '含下架 / 已售',
        foot: '全部状态的物品数量'
      }
    ];

    elements.statGrid.innerHTML = cards.map(function (card) {
      return '<article class="stat-card ' + card.tone + '">'
        + '<div class="stat-card-top"><span class="stat-icon">' + App.icon(card.icon) + '</span>'
        + '<span class="stat-chip">' + App.esc(card.chip) + '</span></div>'
        + '<p class="stat-label">' + App.esc(card.label) + '</p>'
        + '<p class="stat-value">' + App.count(card.value) + '</p>'
        + '<p class="stat-foot">' + App.esc(card.foot) + '</p>'
        + '</article>';
    }).join('');
  }

  function renderTrend(trend) {
    var points = Array.isArray(trend) ? trend : [];
    if (!points.length) {
      elements.trendChart.innerHTML = '<div class="chart-empty">暂无趋势数据</div>';
      return;
    }
    var max = 1;
    points.forEach(function (point) {
      max = Math.max(max, Number(point.items) || 0, Number(point.users) || 0);
    });
    var html = '';
    points.forEach(function (point) {
      var itemsValue = Number(point.items) || 0;
      var usersValue = Number(point.users) || 0;
      var itemsHeight = itemsValue > 0 ? Math.max(5, Math.round((itemsValue / max) * 100)) : 0;
      var usersHeight = usersValue > 0 ? Math.max(5, Math.round((usersValue / max) * 100)) : 0;
      var date = String(point.date || '');
      var label = date.length >= 10 ? date.slice(5) : date;
      html += '<div class="bar-group" title="' + App.esc(date) + '：新增物品 ' + itemsValue + '，新增用户 ' + usersValue + '">'
        + '<div class="bar-pair">'
        + '<div class="bar-column"><span class="bar-value">' + itemsValue + '</span>'
        + '<span class="bar bar-items" style="height:' + itemsHeight + '%"></span></div>'
        + '<div class="bar-column"><span class="bar-value">' + usersValue + '</span>'
        + '<span class="bar bar-users" style="height:' + usersHeight + '%"></span></div>'
        + '</div>'
        + '<span class="bar-group-label">' + App.esc(label) + '</span>'
        + '</div>';
    });
    elements.trendChart.innerHTML = html;
  }

  function renderCategoryChart(stats) {
    var list = Array.isArray(stats) ? stats : [];
    if (!list.length) {
      elements.categoryChart.innerHTML = '<div class="chart-empty">暂无分类数据</div>';
      return;
    }
    var total = 0;
    var max = 1;
    list.forEach(function (item) {
      total += Number(item.count) || 0;
      max = Math.max(max, Number(item.count) || 0);
    });
    elements.categoryChart.innerHTML = list.map(function (item) {
      var count = Number(item.count) || 0;
      var width = Math.max(4, Math.round((count / max) * 100));
      return '<div class="cat-row">'
        + '<span class="cat-name" title="' + App.esc(item.name) + '">' + App.esc(item.name) + '</span>'
        + '<span class="cat-track"><span class="cat-fill" style="display:block;width:' + width + '%"></span></span>'
        + '<span class="cat-count">' + count + ' 件 · ' + percent(count, total) + '</span>'
        + '</div>';
    }).join('');
  }

  function toneByAction(action) {
    if (!action) {
      return 'neutral';
    }
    if (action.indexOf('DELETE') >= 0) {
      return 'danger';
    }
    if (action === 'ITEM_AUDIT' || action === 'USER_PASSWORD') {
      return 'warning';
    }
    if (action === 'CATEGORY_CREATE') {
      return 'success';
    }
    if (action === 'ITEM_STATUS' || action === 'USER_STATUS' || action === 'USER_ROLE') {
      return 'info';
    }
    return 'neutral';
  }

  function renderRecentLogs(logs) {
    if (!logs.length) {
      elements.recentLogs.innerHTML = '<div class="chart-empty">暂无操作记录</div>';
      return;
    }
    elements.recentLogs.innerHTML = logs.map(function (log) {
      return '<div class="log-row">'
        + '<span class="log-icon">' + App.icon('shield') + '</span>'
        + '<div class="log-body">'
        + '<p class="log-title">' + App.esc(log.detail || App.actionLabel(log.action)) + '</p>'
        + '<div class="log-meta">'
        + '<span>' + App.esc(log.adminNickname || '管理员') + '</span>'
        + '<span>' + App.esc(App.actionLabel(log.action)) + '</span>'
        + '<span>' + App.esc(App.timeAgo(log.createdAt)) + '</span>'
        + '</div></div></div>';
    }).join('');
  }

  /* ==================== 分类（共用） ==================== */

  function fetchCategories() {
    return API.get('/admin/categories').then(function (list) {
      state.categories = Array.isArray(list) ? list : [];
      state.categoriesLoaded = true;
      renderCategoryFilterOptions();
      return state.categories;
    });
  }

  function ensureCategories(callback) {
    if (state.categoriesLoaded) {
      callback();
      return;
    }
    fetchCategories().then(callback).catch(function (error) {
      App.toastError(error);
      callback();
    });
  }

  function renderCategoryFilterOptions() {
    if (!elements.itemsCategory) {
      return;
    }
    var current = elements.itemsCategory.value;
    var html = '<option value="">全部分类</option>';
    state.categories.forEach(function (category) {
      html += '<option value="' + App.esc(category.id) + '">'
        + App.esc((category.icon ? category.icon + ' ' : '') + category.name)
        + (category.status === 'DISABLED' ? '（停用）' : '')
        + '</option>';
    });
    elements.itemsCategory.innerHTML = html;
    if (current) {
      elements.itemsCategory.value = current;
    }
  }

  /* ==================== 物品管理 ==================== */

  function loadItems(page) {
    state.items.page = page || 1;
    App.skeletonTable(elements.itemsTbody, 6, 8);
    elements.itemsCount.textContent = '';
    elements.itemsPagination.innerHTML = '';

    API.get('/admin/items', {
      keyword: elements.itemsKeyword.value.trim() || undefined,
      auditStatus: elements.itemsAudit.value || undefined,
      status: elements.itemsStatus.value || undefined,
      categoryId: elements.itemsCategory.value || undefined,
      page: state.items.page,
      size: ITEM_PAGE_SIZE
    }).then(function (data) {
      var items = (data && data.list) || [];
      if (!items.length) {
        if (state.items.page > 1) {
          loadItems(state.items.page - 1);
          return;
        }
        tableEmpty(elements.itemsTbody, 8, '没有符合条件的物品', '试试调整关键词、审核状态或物品状态。');
        elements.itemsCount.textContent = '共 0 件物品';
        return;
      }
      elements.itemsTbody.innerHTML = items.map(itemRowHTML).join('');
      elements.itemsCount.textContent = '共 ' + data.total + ' 件物品';
      App.pagination(elements.itemsPagination, data, function (targetPage) {
        loadItems(targetPage);
        App.scrollTo(elements.itemsTbody, 120);
      });
    }).catch(function (error) {
      tableError(elements.itemsTbody, 8, error.message, function () {
        loadItems(state.items.page);
      });
      App.toastError(error);
    });
  }

  function itemRowHTML(item) {
    var title = item.title || '未命名物品';
    var detailUrl = '../item.html?id=' + encodeURIComponent(item.id);
    var cover = item.coverImage || '/assets/empty.svg';
    var auditButtons = '';
    if (item.auditStatus !== 'APPROVED') {
      auditButtons += '<button type="button" class="btn btn-soft" data-item-action="approve">通过</button>';
    }
    if (item.auditStatus !== 'REJECTED') {
      auditButtons += '<button type="button" class="btn btn-danger-ghost" data-item-action="reject">驳回</button>';
    }
    var statusButton = '';
    if (item.status === 'ON_SALE') {
      statusButton = '<button type="button" class="btn btn-ghost" data-item-action="status" data-status="OFF_SHELF">下架</button>';
    } else if (item.status === 'OFF_SHELF' && item.auditStatus === 'APPROVED') {
      statusButton = '<button type="button" class="btn btn-ghost" data-item-action="status" data-status="ON_SALE">上架</button>';
    }
    var remark = item.auditStatus === 'REJECTED' && item.auditRemark
      ? '<span class="cell-remark" title="' + App.esc(item.auditRemark) + '">原因：' + App.esc(item.auditRemark) + '</span>'
      : '';

    return '<tr data-item-id="' + App.esc(item.id) + '">'
      + '<td><img class="cell-thumb" src="' + App.esc(API.asset(cover)) + '" alt="' + App.esc(title) + ' 封面"></td>'
      + '<td><div class="cell-item"><div><a class="cell-title" href="' + detailUrl + '" target="_blank" rel="noopener">'
      + App.esc(title) + '</a><div class="cell-sub">' + App.esc(item.categoryName || '未分类') + '</div></div></div></td>'
      + '<td><div class="cell-user">' + App.avatarHTML({ nickname: item.sellerNickname || '同学', avatar: item.sellerAvatar }, 'avatar-xs')
      + '<span>' + App.esc(item.sellerNickname || '同学') + '</span></div></td>'
      + '<td class="cell-price">' + App.esc(App.price(item.price)) + '</td>'
      + '<td>' + App.itemStatusBadge(item.status) + '</td>'
      + '<td>' + App.auditBadge(item.auditStatus) + remark + '</td>'
      + '<td class="cell-time">' + App.esc(App.formatDateTime(item.createdAt)) + '</td>'
      + '<td><div class="table-actions">' + auditButtons + statusButton
      + '<button type="button" class="btn btn-danger-ghost" data-item-action="delete">删除</button>'
      + '</div></td>'
      + '</tr>';
  }

  function handleItemAction(event) {
    var button = event.target.closest('[data-item-action]');
    if (!button) {
      return;
    }
    var row = button.closest('[data-item-id]');
    if (!row) {
      return;
    }
    var itemId = row.getAttribute('data-item-id');
    var action = button.getAttribute('data-item-action');
    if (action === 'approve') {
      approveItem(itemId);
    } else if (action === 'reject') {
      rejectItem(itemId);
    } else if (action === 'status') {
      changeItemStatus(itemId, button.getAttribute('data-status'));
    } else if (action === 'delete') {
      deleteItem(itemId);
    }
  }

  function afterItemChange() {
    state.dashboardDirty = true;
    loadItems(state.items.page);
  }

  function approveItem(itemId) {
    App.confirm({
      title: '审核通过',
      message: '通过审核后，物品将出现在用户端首页列表。确定通过吗？',
      confirmText: '通过审核'
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.put('/admin/items/' + encodeURIComponent(itemId) + '/audit', {
        auditStatus: 'APPROVED',
        remark: null
      }).then(function () {
        App.toast('已通过审核', 'success');
        afterItemChange();
      }).catch(App.toastError);
    });
  }

  function rejectItem(itemId) {
    App.prompt({
      title: '驳回物品',
      label: '驳回原因（必填）',
      placeholder: '请说明驳回原因，例如：图片与描述不符、信息不完整',
      help: '驳回原因会展示给发布者，最多 200 字。',
      textarea: true,
      maxlength: 200,
      confirmText: '确认驳回',
      danger: true,
      required: true,
      requiredMessage: '请填写驳回原因'
    }).then(function (remark) {
      if (!remark) {
        return;
      }
      API.put('/admin/items/' + encodeURIComponent(itemId) + '/audit', {
        auditStatus: 'REJECTED',
        remark: remark
      }).then(function () {
        App.toast('已驳回该物品', 'success');
        afterItemChange();
      }).catch(App.toastError);
    });
  }

  function changeItemStatus(itemId, status) {
    var isShelf = status === 'OFF_SHELF';
    App.confirm({
      title: isShelf ? '强制下架' : '恢复上架',
      message: isShelf ? '下架后物品将不再展示在用户端首页，确定操作吗？' : '上架前请确认物品审核已通过，确定恢复上架吗？',
      confirmText: isShelf ? '确认下架' : '确认上架',
      danger: isShelf
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.put('/admin/items/' + encodeURIComponent(itemId) + '/status', { status: status })
        .then(function () {
          App.toast('物品状态已更新', 'success');
          afterItemChange();
        })
        .catch(App.toastError);
    });
  }

  function deleteItem(itemId) {
    App.confirm({
      title: '删除物品',
      message: '删除后无法恢复，物品的收藏记录也会失效。确定删除吗？',
      confirmText: '确认删除',
      danger: true
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.del('/admin/items/' + encodeURIComponent(itemId)).then(function () {
        App.toast('物品已删除', 'success');
        afterItemChange();
      }).catch(App.toastError);
    });
  }

  /* ==================== 用户管理 ==================== */

  function loadUsers(page) {
    state.users.page = page || 1;
    App.skeletonTable(elements.usersTbody, 6, 7);
    elements.usersCount.textContent = '';
    elements.usersPagination.innerHTML = '';

    API.get('/admin/users', {
      keyword: elements.usersKeyword.value.trim() || undefined,
      status: elements.usersStatus.value || undefined,
      role: elements.usersRole.value || undefined,
      page: state.users.page,
      size: USER_PAGE_SIZE
    }).then(function (data) {
      var users = (data && data.list) || [];
      if (!users.length) {
        if (state.users.page > 1) {
          loadUsers(state.users.page - 1);
          return;
        }
        tableEmpty(elements.usersTbody, 7, '没有符合条件的用户', '试试调整关键词、状态或角色筛选。');
        elements.usersCount.textContent = '共 0 位用户';
        return;
      }
      elements.usersTbody.innerHTML = users.map(userRowHTML).join('');
      elements.usersCount.textContent = '共 ' + data.total + ' 位用户';
      App.pagination(elements.usersPagination, data, function (targetPage) {
        loadUsers(targetPage);
        App.scrollTo(elements.usersTbody, 120);
      });
    }).catch(function (error) {
      tableError(elements.usersTbody, 7, error.message, function () {
        loadUsers(state.users.page);
      });
      App.toastError(error);
    });
  }

  function userRowHTML(user) {
    var isSelf = !!(state.me && user.id === state.me.id);
    var disableTip = isSelf ? ' title="不能操作自己的账号"' : '';
    var statusButton = user.status === 'ACTIVE'
      ? '<button type="button" class="btn btn-danger-ghost" data-user-action="status" data-status="DISABLED"' + (isSelf ? ' disabled' : '') + disableTip + '>禁用</button>'
      : '<button type="button" class="btn btn-soft" data-user-action="status" data-status="ACTIVE"' + (isSelf ? ' disabled' : '') + disableTip + '>启用</button>';
    return '<tr data-user-id="' + App.esc(user.id) + '" data-user-role="' + App.esc(user.role) + '">'
      + '<td><div class="cell-user">' + App.avatarHTML(user, 'avatar-xs')
      + '<div><div class="cell-title">' + App.esc(user.nickname || '未设置昵称') + (isSelf ? '（我）' : '') + '</div>'
      + '<div class="cell-sub">ID ' + App.esc(user.id) + '</div></div></div></td>'
      + '<td>' + App.esc(user.email || '—') + '</td>'
      + '<td>' + App.roleBadge(user.role) + '</td>'
      + '<td>' + App.userStatusBadge(user.status) + '</td>'
      + '<td><div>' + App.esc(user.campus || '未填写') + '</div><div class="cell-sub">' + App.esc(user.phone || '未填写手机号') + '</div></td>'
      + '<td class="cell-time">' + App.esc(App.formatDateTime(user.createdAt)) + '</td>'
      + '<td><div class="table-actions">'
      + statusButton
      + '<button type="button" class="btn btn-ghost" data-user-action="role"' + (isSelf ? ' disabled' : '') + disableTip + '>改角色</button>'
      + '<button type="button" class="btn btn-ghost" data-user-action="password">重置密码</button>'
      + '</div></td></tr>';
  }

  function handleUserAction(event) {
    var button = event.target.closest('[data-user-action]');
    if (!button || button.disabled) {
      return;
    }
    var row = button.closest('[data-user-id]');
    if (!row) {
      return;
    }
    var userId = row.getAttribute('data-user-id');
    var action = button.getAttribute('data-user-action');
    if (action === 'status') {
      changeUserStatus(userId, button.getAttribute('data-status'));
    } else if (action === 'role') {
      changeUserRole(userId, row.getAttribute('data-user-role') || 'USER');
    } else if (action === 'password') {
      resetUserPassword(userId);
    }
  }

  function afterUserChange() {
    state.dashboardDirty = true;
    loadUsers(state.users.page);
  }

  function changeUserStatus(userId, status) {
    var disabled = status === 'DISABLED';
    App.confirm({
      title: disabled ? '禁用账号' : '启用账号',
      message: disabled
        ? '禁用后该用户将无法登录和发布物品，确定禁用吗？'
        : '启用后该用户可以正常登录，确定启用吗？',
      confirmText: disabled ? '确认禁用' : '确认启用',
      danger: disabled
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.put('/admin/users/' + encodeURIComponent(userId) + '/status', { status: status })
        .then(function () {
          App.toast('用户状态已更新', 'success');
          afterUserChange();
        })
        .catch(App.toastError);
    });
  }

  function changeUserRole(userId, currentRole) {
    App.modal({
      title: '修改用户角色',
      body: '<form class="modal-form" novalidate>'
        + '<label class="form-label" for="admin-role-select">选择新角色</label>'
        + '<select class="form-input" id="admin-role-select">'
        + '<option value="USER"' + (currentRole === 'USER' ? ' selected' : '') + '>普通用户</option>'
        + '<option value="ADMIN"' + (currentRole === 'ADMIN' ? ' selected' : '') + '>管理员</option>'
        + '</select>'
        + '<p class="form-hint">管理员拥有后台全部权限，请谨慎授予。</p>'
        + '</form>',
      confirmText: '保存角色',
      focusSelector: '#admin-role-select',
      onConfirm: function (ctx) {
        var select = ctx.form.querySelector('#admin-role-select');
        var role = select ? select.value : '';
        if (role !== 'USER' && role !== 'ADMIN') {
          ctx.showError('请选择角色');
          return false;
        }
        return API.put('/admin/users/' + encodeURIComponent(userId) + '/role', { role: role })
          .then(function () {
            App.toast('用户角色已更新', 'success');
            afterUserChange();
            return true;
          });
      }
    });
  }

  function resetUserPassword(userId) {
    App.prompt({
      title: '重置用户密码',
      label: '新密码',
      placeholder: '8-32 位，需同时包含字母和数字',
      help: '重置后请通过其他方式通知用户使用新密码登录。',
      maxlength: 32,
      confirmText: '重置密码',
      required: true,
      requiredMessage: '请输入新密码',
      validate: function (value) {
        return PASSWORD_PATTERN.test(value) ? '' : '密码需为 8-32 位，且同时包含字母和数字';
      }
    }).then(function (password) {
      if (!password) {
        return;
      }
      API.put('/admin/users/' + encodeURIComponent(userId) + '/password', { newPassword: password })
        .then(function () {
          App.toast('密码已重置', 'success');
        })
        .catch(App.toastError);
    });
  }

  /* ==================== 分类管理 ==================== */

  function loadCategoriesPage() {
    App.skeletonTable(elements.categoriesTbody, 5, 7);
    fetchCategories().then(function (list) {
      renderCategoriesTable(list);
    }).catch(function (error) {
      tableError(elements.categoriesTbody, 7, error.message, loadCategoriesPage);
      App.toastError(error);
    });
  }

  function renderCategoriesTable(list) {
    if (!list.length) {
      tableEmpty(elements.categoriesTbody, 7, '还没有分类', '点击右上角「新增分类」创建第一个物品分类。');
      return;
    }
    elements.categoriesTbody.innerHTML = list.map(function (category) {
      var statusBadge = category.status === 'ENABLED'
        ? App.badge('启用', 'success')
        : App.badge('停用', 'neutral');
      return '<tr data-category-id="' + App.esc(category.id) + '">'
        + '<td><span style="font-size:20px" aria-hidden="true">' + App.esc(category.icon || '📦') + '</span></td>'
        + '<td><span class="cell-title">' + App.esc(category.name) + '</span></td>'
        + '<td>' + App.esc(category.sortOrder === null || category.sortOrder === undefined ? 0 : category.sortOrder) + '</td>'
        + '<td>' + statusBadge + '</td>'
        + '<td>' + App.count(category.itemCount) + ' 件</td>'
        + '<td class="cell-time">' + App.esc(App.formatDateTime(category.createdAt)) + '</td>'
        + '<td><div class="table-actions">'
        + '<button type="button" class="btn btn-ghost" data-category-action="edit">编辑</button>'
        + '<button type="button" class="btn btn-danger-ghost" data-category-action="delete">删除</button>'
        + '</div></td></tr>';
    }).join('');
  }

  function findCategory(categoryId) {
    for (var i = 0; i < state.categories.length; i += 1) {
      if (String(state.categories[i].id) === String(categoryId)) {
        return state.categories[i];
      }
    }
    return null;
  }

  function handleCategoryAction(event) {
    var button = event.target.closest('[data-category-action]');
    if (!button) {
      return;
    }
    var row = button.closest('[data-category-id]');
    if (!row) {
      return;
    }
    var category = findCategory(row.getAttribute('data-category-id'));
    if (!category) {
      App.toast('分类信息已过期，请刷新后重试', 'warning');
      return;
    }
    if (button.getAttribute('data-category-action') === 'edit') {
      openCategoryDialog(category);
    } else {
      deleteCategory(category);
    }
  }

  function openCategoryDialog(category) {
    var isEdit = !!category;
    var body = '<form class="modal-form" novalidate>'
      + '<div class="field">'
      + '<label class="form-label" for="cat-name">分类名称 <span class="required-mark">*</span></label>'
      + '<input class="form-input" id="cat-name" type="text" maxlength="20" placeholder="如：运动户外" value="'
      + App.esc(category ? category.name : '') + '">'
      + '</div>'
      + '<div class="field">'
      + '<label class="form-label" for="cat-icon">分类图标</label>'
      + '<input class="form-input" id="cat-icon" type="text" maxlength="20" placeholder="输入一个 emoji，如 🏸" value="'
      + App.esc(category ? category.icon || '' : '') + '">'
      + '</div>'
      + '<div class="field">'
      + '<label class="form-label" for="cat-sort">排序值</label>'
      + '<input class="form-input" id="cat-sort" type="number" min="0" max="999" step="1" placeholder="0-999，越小越靠前" value="'
      + App.esc(category && category.sortOrder !== null && category.sortOrder !== undefined ? category.sortOrder : 0) + '">'
      + '</div>'
      + '<div class="field">'
      + '<label class="form-label" for="cat-status">状态</label>'
      + '<select class="form-input" id="cat-status">'
      + '<option value="ENABLED"' + (category && category.status === 'DISABLED' ? '' : ' selected') + '>启用</option>'
      + '<option value="DISABLED"' + (category && category.status === 'DISABLED' ? ' selected' : '') + '>停用</option>'
      + '</select>'
      + '</div>'
      + '</form>';
    App.modal({
      title: isEdit ? '编辑分类' : '新增分类',
      body: body,
      confirmText: '保存',
      focusSelector: '#cat-name',
      onConfirm: function (ctx) {
        var nameInput = ctx.form.querySelector('#cat-name');
        var iconInput = ctx.form.querySelector('#cat-icon');
        var sortInput = ctx.form.querySelector('#cat-sort');
        var statusSelect = ctx.form.querySelector('#cat-status');
        var name = nameInput.value.trim();
        var icon = iconInput.value.trim();
        var sortRaw = sortInput.value.trim();
        if (!name) {
          ctx.showError('请填写分类名称');
          nameInput.focus();
          return false;
        }
        if (name.length > 20) {
          ctx.showError('分类名称不能超过 20 个字符');
          nameInput.focus();
          return false;
        }
        if (sortRaw && (!/^\d+$/.test(sortRaw) || Number(sortRaw) > 999)) {
          ctx.showError('排序值需为 0-999 的整数');
          sortInput.focus();
          return false;
        }
        var payload = {
          name: name,
          icon: icon || null,
          sortOrder: sortRaw ? Number(sortRaw) : 0,
          status: statusSelect.value
        };
        var request = isEdit
          ? API.put('/admin/categories/' + encodeURIComponent(category.id), payload)
          : API.post('/admin/categories', payload);
        return request.then(function () {
          App.toast(isEdit ? '分类已更新' : '分类已新增', 'success');
          state.dashboardDirty = true;
          loadCategoriesPage();
          return true;
        });
      }
    });
  }

  function deleteCategory(category) {
    App.confirm({
      title: '删除分类',
      message: '确定要删除分类「' + category.name + '」吗？分类下仍有物品时无法删除。',
      confirmText: '确认删除',
      danger: true
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.del('/admin/categories/' + encodeURIComponent(category.id)).then(function () {
        App.toast('分类已删除', 'success');
        state.dashboardDirty = true;
        loadCategoriesPage();
      }).catch(function (error) {
        // 删除失败（如 409 分类下仍有物品）时展示后端 message
        App.toast(error.message, 'error', 6000);
      });
    });
  }

  /* ==================== 操作日志 ==================== */

  function loadLogs(page) {
    state.logs.page = page || 1;
    App.skeletonTable(elements.logsTbody, 6, 6);
    elements.logsPagination.innerHTML = '';

    API.get('/admin/logs', {
      action: elements.logsAction.value || undefined,
      page: state.logs.page,
      size: LOG_PAGE_SIZE
    }).then(function (data) {
      var logs = (data && data.list) || [];
      if (!logs.length) {
        tableEmpty(elements.logsTbody, 6, '暂无操作日志', '管理员审核、上下架、用户与分类操作都会记录在这里。');
        return;
      }
      elements.logsTbody.innerHTML = logs.map(function (log) {
        return '<tr>'
          + '<td class="cell-time">' + App.esc(App.formatDateTime(log.createdAt)) + '</td>'
          + '<td>' + App.badge(App.actionLabel(log.action), toneByAction(log.action)) + '</td>'
          + '<td>' + App.esc(log.detail || '—') + '</td>'
          + '<td>' + App.esc(log.adminNickname || '管理员') + '</td>'
          + '<td class="cell-time">' + App.esc((log.targetType || '—') + (log.targetId ? ' #' + log.targetId : '')) + '</td>'
          + '<td class="cell-time">' + App.esc(log.ip || '—') + '</td>'
          + '</tr>';
      }).join('');
      App.pagination(elements.logsPagination, data, function (targetPage) {
        loadLogs(targetPage);
        App.scrollTo(elements.logsTbody, 120);
      });
    }).catch(function (error) {
      tableError(elements.logsTbody, 6, error.message, function () {
        loadLogs(state.logs.page);
      });
      App.toastError(error);
    });
  }

  /* ==================== 表格辅助 ==================== */

  function tableEmpty(tbody, cols, title, desc) {
    tbody.innerHTML = '<tr><td colspan="' + cols + '"><div class="table-empty">'
      + '<strong>' + App.esc(title) + '</strong><span>' + App.esc(desc) + '</span>'
      + '</div></td></tr>';
  }

  function tableError(tbody, cols, message, retry) {
    tbody.innerHTML = '<tr><td colspan="' + cols + '"><div class="table-error">'
      + '<strong>加载失败</strong><span>' + App.esc(message || '请稍后重试') + '</span>'
      + '<button type="button" class="btn btn-ghost btn-sm" data-table-retry>重新加载</button>'
      + '</div></td></tr>';
    var button = tbody.querySelector('[data-table-retry]');
    if (button) {
      button.addEventListener('click', retry);
    }
  }
})(window, document);
