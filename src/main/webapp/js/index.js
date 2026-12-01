/*!
 * 校园集市 · 首页
 * 依赖：api.js、common.js
 */
(function (window, document) {
  'use strict';

  var state = {
    keyword: '',
    categoryId: '',
    minPrice: '',
    maxPrice: '',
    condition: '',
    campus: '',
    sort: 'latest',
    page: 1,
    size: 12
  };

  var categories = [];
  var elements = {};
  var requestSeq = 0;

  var SORT_VALUES = ['latest', 'price_asc', 'price_desc', 'popular'];
  var CONDITION_VALUES = ['NEW', 'LIKE_NEW', 'GOOD', 'FAIR'];

  document.addEventListener('DOMContentLoaded', init);

  function init() {
    App.initChrome('home');
    elements = {
      heroForm: document.getElementById('hero-search-form'),
      heroKeyword: document.getElementById('hero-keyword'),
      categoryBar: document.getElementById('category-bar'),
      filterForm: document.getElementById('filter-form'),
      minPrice: document.getElementById('filter-min-price'),
      maxPrice: document.getElementById('filter-max-price'),
      condition: document.getElementById('filter-condition'),
      campus: document.getElementById('filter-campus'),
      sort: document.getElementById('filter-sort'),
      reset: document.getElementById('filter-reset'),
      grid: document.getElementById('item-grid'),
      count: document.getElementById('result-count'),
      pagination: document.getElementById('pagination')
    };

    readUrlState();
    bindEvents();
    App.skeletonChips(elements.categoryBar, 7);
    loadCategories();
    loadStats();
    search();
  }

  /* ---------------- URL 状态 ---------------- */

  function readUrlState() {
    var params;
    try {
      params = new window.URLSearchParams(window.location.search);
    } catch (e) {
      return;
    }
    var keyword = (params.get('keyword') || '').trim();
    var categoryId = params.get('categoryId') || '';
    var minPrice = params.get('minPrice') || '';
    var maxPrice = params.get('maxPrice') || '';
    var condition = params.get('condition') || '';
    var campus = (params.get('campus') || '').trim();
    var sort = params.get('sort') || 'latest';
    var page = parseInt(params.get('page'), 10);

    state.keyword = keyword.slice(0, 50);
    state.categoryId = /^\d+$/.test(categoryId) ? categoryId : '';
    state.minPrice = /^\d+(\.\d{1,2})?$/.test(minPrice) ? minPrice : '';
    state.maxPrice = /^\d+(\.\d{1,2})?$/.test(maxPrice) ? maxPrice : '';
    state.condition = CONDITION_VALUES.indexOf(condition) >= 0 ? condition : '';
    state.campus = campus.slice(0, 50);
    state.sort = SORT_VALUES.indexOf(sort) >= 0 ? sort : 'latest';
    state.page = page && page > 0 ? page : 1;

    if (elements.heroKeyword) {
      elements.heroKeyword.value = state.keyword;
    }
    if (elements.minPrice) {
      elements.minPrice.value = state.minPrice;
    }
    if (elements.maxPrice) {
      elements.maxPrice.value = state.maxPrice;
    }
    if (elements.condition) {
      elements.condition.value = state.condition;
    }
    if (elements.campus) {
      elements.campus.value = state.campus;
    }
    if (elements.sort) {
      elements.sort.value = state.sort;
    }
  }

  function updateUrl() {
    var params = new window.URLSearchParams();
    if (state.keyword) {
      params.set('keyword', state.keyword);
    }
    if (state.categoryId) {
      params.set('categoryId', state.categoryId);
    }
    if (state.minPrice) {
      params.set('minPrice', state.minPrice);
    }
    if (state.maxPrice) {
      params.set('maxPrice', state.maxPrice);
    }
    if (state.condition) {
      params.set('condition', state.condition);
    }
    if (state.campus) {
      params.set('campus', state.campus);
    }
    if (state.sort && state.sort !== 'latest') {
      params.set('sort', state.sort);
    }
    if (state.page > 1) {
      params.set('page', String(state.page));
    }
    var query = params.toString();
    var url = window.location.pathname + (query ? '?' + query : '');
    try {
      window.history.replaceState(null, '', url);
    } catch (e) {
      /* 忽略不支持 history 的极端环境 */
    }
  }

  /* ---------------- 事件 ---------------- */

  function bindEvents() {
    elements.heroForm.addEventListener('submit', function (event) {
      event.preventDefault();
      state.keyword = elements.heroKeyword.value.trim().slice(0, 50);
      state.page = 1;
      updateUrl();
      App.scrollTo(document.getElementById('results-section'), 100);
      search();
    });

    elements.filterForm.addEventListener('submit', function (event) {
      event.preventDefault();
      applyFilters();
    });

    elements.condition.addEventListener('change', applyFilters);
    elements.sort.addEventListener('change', applyFilters);

    elements.reset.addEventListener('click', resetFilters);

    elements.categoryBar.addEventListener('click', function (event) {
      var chip = event.target.closest('[data-category-id]');
      if (!chip) {
        return;
      }
      state.categoryId = chip.getAttribute('data-category-id') || '';
      state.page = 1;
      updateCategoryChips();
      updateUrl();
      search();
    });

    document.querySelectorAll('[data-quick-keyword]').forEach(function (button) {
      button.addEventListener('click', function () {
        state.keyword = button.getAttribute('data-quick-keyword') || '';
        state.page = 1;
        elements.heroKeyword.value = state.keyword;
        updateUrl();
        App.scrollTo(document.getElementById('results-section'), 100);
        search();
      });
    });
  }

  function applyFilters() {
    var minPrice = elements.minPrice.value.trim();
    var maxPrice = elements.maxPrice.value.trim();
    var campus = elements.campus.value.trim();

    if (minPrice && !/^\d+(\.\d{1,2})?$/.test(minPrice)) {
      App.fieldError(elements.minPrice, '请输入正确的价格，最多两位小数');
      elements.minPrice.focus();
      return;
    }
    if (maxPrice && !/^\d+(\.\d{1,2})?$/.test(maxPrice)) {
      App.fieldError(elements.maxPrice, '请输入正确的价格，最多两位小数');
      elements.maxPrice.focus();
      return;
    }
    if (minPrice && maxPrice && Number(minPrice) > Number(maxPrice)) {
      App.fieldError(elements.maxPrice, '最高价格不能低于最低价格');
      elements.maxPrice.focus();
      return;
    }
    App.fieldError(elements.minPrice, '');
    App.fieldError(elements.maxPrice, '');

    state.keyword = elements.heroKeyword.value.trim().slice(0, 50);
    state.minPrice = minPrice;
    state.maxPrice = maxPrice;
    state.condition = elements.condition.value;
    state.campus = campus.slice(0, 50);
    state.sort = elements.sort.value;
    state.page = 1;
    updateUrl();
    search();
  }

  function resetFilters() {
    state.keyword = '';
    state.categoryId = '';
    state.minPrice = '';
    state.maxPrice = '';
    state.condition = '';
    state.campus = '';
    state.sort = 'latest';
    state.page = 1;
    elements.heroKeyword.value = '';
    elements.minPrice.value = '';
    elements.maxPrice.value = '';
    elements.condition.value = '';
    elements.campus.value = '';
    elements.sort.value = 'latest';
    App.fieldError(elements.minPrice, '');
    App.fieldError(elements.maxPrice, '');
    updateCategoryChips();
    updateUrl();
    search();
  }

  /* ---------------- 分类 ---------------- */

  function loadCategories() {
    API.get('/categories').then(function (list) {
      categories = Array.isArray(list) ? list : [];
      renderCategoryChips();
      var stat = document.querySelector('[data-stat="categories"]');
      if (stat) {
        stat.textContent = String(categories.length);
      }
    }).catch(function (error) {
      elements.categoryBar.innerHTML = '<button type="button" class="chip" data-retry-categories>分类加载失败，点击重试</button>';
      var retry = elements.categoryBar.querySelector('[data-retry-categories]');
      if (retry) {
        retry.addEventListener('click', function () {
          App.skeletonChips(elements.categoryBar, 7);
          loadCategories();
        });
      }
      App.toastError(error);
    });
  }

  function renderCategoryChips() {
    var html = '<button type="button" class="chip' + (state.categoryId === '' ? ' is-active' : '')
      + '" data-category-id=""' + (state.categoryId === '' ? ' aria-pressed="true"' : ' aria-pressed="false"') + '>'
      + '<span class="chip-icon">🛍️</span><span>全部闲置</span></button>';
    categories.forEach(function (category) {
      var active = String(category.id) === state.categoryId;
      html += '<button type="button" class="chip' + (active ? ' is-active' : '') + '"'
        + ' data-category-id="' + App.esc(category.id) + '" aria-pressed="' + (active ? 'true' : 'false') + '">'
        + '<span class="chip-icon">' + App.esc(category.icon || '📦') + '</span>'
        + '<span>' + App.esc(category.name) + '</span>'
        + (category.itemCount !== null && category.itemCount !== undefined
          ? '<span class="chip-count">' + App.count(category.itemCount) + '</span>'
          : '')
        + '</button>';
    });
    elements.categoryBar.innerHTML = html;
  }

  function updateCategoryChips() {
    elements.categoryBar.querySelectorAll('[data-category-id]').forEach(function (chip) {
      var active = (chip.getAttribute('data-category-id') || '') === state.categoryId;
      chip.classList.toggle('is-active', active);
      chip.setAttribute('aria-pressed', active ? 'true' : 'false');
    });
  }

  /* ---------------- 统计 ---------------- */

  function loadStats() {
    API.get('/items', { size: 1 }).then(function (data) {
      var stat = document.querySelector('[data-stat="items"]');
      if (stat) {
        stat.textContent = App.count(data && data.total);
      }
    }).catch(function () {
      var stat = document.querySelector('[data-stat="items"]');
      if (stat) {
        stat.textContent = '—';
      }
    });
  }

  /* ---------------- 列表 ---------------- */

  function buildQuery() {
    return {
      keyword: state.keyword || undefined,
      categoryId: state.categoryId || undefined,
      minPrice: state.minPrice || undefined,
      maxPrice: state.maxPrice || undefined,
      condition: state.condition || undefined,
      campus: state.campus || undefined,
      sort: state.sort,
      page: state.page,
      size: state.size
    };
  }

  function search() {
    var requestId = ++requestSeq;
    App.skeletonCards(elements.grid, 8);
    elements.count.textContent = '正在加载闲置…';
    elements.pagination.innerHTML = '';

    API.get('/items', buildQuery()).then(function (data) {
      if (requestId !== requestSeq) {
        return;
      }
      var items = (data && data.list) || [];
      if (!items.length) {
        elements.count.textContent = '共 0 件闲置';
        elements.pagination.innerHTML = '';
        App.emptyState(elements.grid, {
          title: '没有找到匹配的闲置',
          desc: '试试更换关键词，或放宽价格、成色、校区条件。',
          actionText: '清空筛选条件',
          onAction: resetFilters
        });
        return;
      }
      App.renderItems(elements.grid, items);
      elements.count.innerHTML = '共 <strong>' + App.count(data.total) + '</strong> 件闲置';
      App.pagination(elements.pagination, data, function (page) {
        state.page = page;
        updateUrl();
        App.scrollTo(document.getElementById('results-section'), 100);
        search();
      });
    }).catch(function (error) {
      if (requestId !== requestSeq) {
        return;
      }
      elements.count.textContent = '加载失败';
      App.errorState(elements.grid, error.message, search);
    });
  }
})(window, document);
