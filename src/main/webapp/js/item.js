/*!
 * 校园集市 · 物品详情
 * 依赖：api.js、common.js
 */
(function (window, document) {
  'use strict';

  var itemId = '';
  var detailEl = null;
  var currentItem = null;

  document.addEventListener('DOMContentLoaded', function () {
    App.initChrome('');
    detailEl = document.getElementById('item-detail');
    itemId = parseItemId();
    if (!itemId) {
      showNotFound('链接中的物品编号不正确');
      return;
    }
    load();
  });

  function parseItemId() {
    var value = App.queryParam('id');
    return /^\d+$/.test(value) ? value : '';
  }

  function showNotFound(message) {
    App.emptyState(detailEl, {
      title: '物品不存在或已下架',
      desc: message || '它可能已被删除、下架或尚未通过审核，去首页看看其他好物吧。',
      actionText: '返回首页逛逛',
      onAction: function () {
        window.location.href = 'index.html';
      }
    });
  }

  /* ---------------- 加载 ---------------- */

  function load() {
    renderSkeleton();
    API.get('/items/' + itemId).then(function (item) {
      if (!item) {
        showNotFound();
        return;
      }
      currentItem = item;
      document.title = item.title + ' · 校园集市';
      var crumb = document.getElementById('crumb-category');
      if (crumb) {
        crumb.textContent = item.categoryName || '物品详情';
      }
      render(item);
      loadRelated(item);
    }).catch(function (error) {
      if (error && error.status === 404) {
        showNotFound(error.message);
        return;
      }
      App.errorState(detailEl, error.message, load);
    });
  }

  function renderSkeleton() {
    detailEl.innerHTML = '<div class="detail-grid">'
      + '<div class="skeleton" style="aspect-ratio:4/3;border-radius:20px" aria-hidden="true"></div>'
      + '<div class="detail-side" aria-hidden="true">'
      + '<div class="skeleton skeleton-line w-30"></div>'
      + '<div class="skeleton" style="height:32px;width:78%;border-radius:10px"></div>'
      + '<div class="skeleton" style="height:40px;width:42%;border-radius:10px"></div>'
      + '<div class="skeleton skeleton-line w-60"></div>'
      + '<div class="skeleton" style="height:120px;border-radius:16px"></div>'
      + '<div class="skeleton" style="height:88px;border-radius:16px"></div>'
      + '</div></div>';
  }

  /* ---------------- 渲染 ---------------- */

  function collectImages(item) {
    var raw = [item.coverImage];
    (item.images || []).forEach(function (image) {
      raw.push(image && image.url);
    });
    var list = [];
    raw.forEach(function (url) {
      if (url && list.indexOf(url) < 0) {
        list.push(url);
      }
    });
    if (!list.length) {
      list.push('/assets/empty.svg');
    }
    return list;
  }

  function render(item) {
    var user = API.getUser();
    var isOwner = !!(user && item.userId !== null && item.userId !== undefined && String(user.id) === String(item.userId));
    var isAdmin = !!(user && user.role === 'ADMIN');
    var canManage = isOwner || isAdmin;
    var images = collectImages(item);
    var title = item.title || '未命名物品';
    var description = item.description || '卖家还没有填写物品描述。';
    var favorited = !!item.favorited;

    var badges = '<span class="badge badge-brand">' + App.esc(item.categoryName || '校园闲置') + '</span>'
      + '<span class="badge badge-neutral">' + App.esc(App.conditionLabel(item.conditionLevel)) + '</span>'
      + App.itemStatusBadge(item.status);
    if (canManage) {
      badges += App.auditBadge(item.auditStatus);
    }

    var saveTip = '';
    if (item.originalPrice && Number(item.originalPrice) > Number(item.price)) {
      saveTip = '<span class="detail-save-tip">比原价省 ' + App.esc(App.price(Number(item.originalPrice) - Number(item.price))) + '</span>';
    }

    var galleryHtml = '<div class="gallery">'
      + '<div class="gallery-main"><img id="gallery-main" src="' + App.esc(API.asset(images[0])) + '" alt="' + App.esc(title) + ' 图片 1"></div>';
    if (images.length > 1) {
      galleryHtml += '<div class="gallery-thumbs" id="gallery-thumbs" role="group" aria-label="物品图片">';
      images.forEach(function (url, index) {
        galleryHtml += '<button type="button" class="gallery-thumb' + (index === 0 ? ' is-active' : '') + '"'
          + ' data-image-index="' + index + '" data-image-src="' + App.esc(API.asset(url)) + '"'
          + ' aria-label="查看第 ' + (index + 1) + ' 张图片" aria-pressed="' + (index === 0 ? 'true' : 'false') + '">'
          + '<img src="' + App.esc(API.asset(url)) + '" alt="" loading="lazy"></button>';
      });
      galleryHtml += '</div>';
    }
    galleryHtml += '</div>';

    var auditBanner = renderAuditBanner(item, canManage);
    var ownerPanel = '';
    if (canManage) {
      var statusButtons = '';
      if (item.status === 'ON_SALE') {
        statusButtons += '<button type="button" class="btn btn-ghost btn-sm" data-item-action="status" data-status="OFF_SHELF">下架</button>';
      }
      if (item.status === 'OFF_SHELF' && item.auditStatus === 'APPROVED') {
        statusButtons += '<button type="button" class="btn btn-ghost btn-sm" data-item-action="status" data-status="ON_SALE">重新上架</button>';
      }
      if (item.status !== 'SOLD') {
        statusButtons += '<button type="button" class="btn btn-ghost btn-sm" data-item-action="status" data-status="SOLD">标记已售</button>';
      }
      var editButton = item.status === 'SOLD'
        ? ''
        : '<a class="btn btn-ghost btn-sm" href="publish.html?id=' + encodeURIComponent(item.id) + '">编辑物品</a>';
      ownerPanel = '<section class="owner-panel" aria-label="物品管理">'
        + '<p class="owner-panel-title">' + (isOwner ? '管理我的物品' : '管理员操作') + '</p>'
        + '<div class="owner-actions" data-owner-actions>'
        + editButton
        + statusButtons
        + '<button type="button" class="btn btn-danger-ghost btn-sm" data-item-action="delete">删除物品</button>'
        + '<button type="button" class="btn btn-ghost btn-sm" data-copy-link>复制链接</button>'
        + '</div>'
        + '<p class="form-hint">'
        + (isOwner
          ? (item.status === 'SOLD' ? '物品已售出，无法再编辑；如有需要可删除物品。' : '下架后物品不再展示在首页；标记已售后将无法再编辑。')
          : '管理员操作会记录到后台操作日志。')
        + '</p>'
        + '</section>';
    }

    var buyerActions = '';
    if (!canManage) {
      buyerActions = '<div class="detail-actions">'
        + '<button type="button" class="btn btn-favorite' + (favorited ? ' is-active' : '') + '"'
        + ' data-favorite-id="' + App.esc(item.id) + '" aria-pressed="' + (favorited ? 'true' : 'false') + '">'
        + '<span class="fav-icon">' + App.icon(favorited ? 'heartFilled' : 'heart') + '</span>'
        + '<span class="fav-text">' + (favorited ? '已收藏' : '收藏') + '</span>'
        + '<span class="fav-count">' + App.count(item.favoriteCount) + '</span>'
        + '</button>'
        + '<button type="button" class="btn btn-primary" data-contact-seller>联系卖家</button>'
        + '<button type="button" class="btn btn-ghost" data-copy-link>' + App.icon('copy', 'icon-sm') + '复制链接</button>'
        + '</div>';
    }

    var html = '<div class="detail-grid">'
      + galleryHtml
      + '<div class="detail-side">'
      + '<div class="detail-main-info">'
      + '<div class="detail-badges">' + badges + '</div>'
      + '<h1 class="detail-title">' + App.esc(title) + '</h1>'
      + '<div class="detail-price-row">'
      + '<strong class="detail-price">' + App.esc(App.price(item.price)) + '</strong>'
      + (item.originalPrice ? '<span class="detail-original">原价 ' + App.esc(App.price(item.originalPrice)) + '</span>' : '')
      + saveTip
      + '</div>'
      + '<div class="detail-stats">'
      + '<span class="stat-pill">' + App.icon('eye') + App.count(item.viewCount) + ' 次浏览</span>'
      + '<span class="stat-pill">' + App.icon('heart') + '<span data-detail-fav-count>' + App.count(item.favoriteCount) + '</span> 人收藏</span>'
      + '<span class="stat-pill">' + App.icon('clock') + App.esc(App.timeAgo(item.createdAt)) + '发布</span>'
      + '</div>'
      + '</div>'
      + auditBanner
      + '<section class="detail-card" aria-labelledby="detail-desc-title">'
      + '<h2 id="detail-desc-title">' + App.icon('list') + '物品描述</h2>'
      + '<p class="description-text">' + App.esc(description) + '</p>'
      + '</section>'
      + '<section class="detail-card" aria-labelledby="detail-meta-title">'
      + '<h2 id="detail-meta-title">' + App.icon('location') + '交易信息</h2>'
      + '<div class="meta-grid">'
      + '<div class="meta-item">' + App.icon('location') + '<div><small>校区</small><strong>' + App.esc(item.campus || '未填写') + '</strong></div></div>'
      + '<div class="meta-item">' + App.icon('tag') + '<div><small>交易地点</small><strong>' + App.esc(item.location || '可协商') + '</strong></div></div>'
      + '<div class="meta-item">' + App.icon('sparkle') + '<div><small>成色</small><strong>' + App.esc(App.conditionLabel(item.conditionLevel)) + '</strong></div></div>'
      + '<div class="meta-item">' + App.icon('calendar') + '<div><small>发布时间</small><strong>' + App.esc(App.formatDateTime(item.createdAt)) + '</strong></div></div>'
      + '</div>'
      + '</section>'
      + '<div class="seller-card">'
      + App.avatarHTML({ nickname: item.sellerNickname || '校园卖家', avatar: item.sellerAvatar }, 'avatar-lg')
      + '<div class="seller-info"><strong>' + App.esc(item.sellerNickname || '校园卖家') + '</strong>'
      + '<span>' + (isOwner ? '这是你发布的物品' : '校园卖家 · ' + App.esc(item.campus || '校区面议')) + '</span></div>'
      + (isOwner ? '<span class="badge badge-brand">我的物品</span>' : '')
      + '</div>'
      + ownerPanel
      + buyerActions
      + '<div class="safety-card">'
      + '<h2>' + App.icon('shield') + '安全交易提示</h2>'
      + '<p>平台不提供站内聊天与线上支付。请与卖家在校内公共区域当面验货、当面交易。</p>'
      + '<ul>'
      + '<li>交易前确认物品成色、配件与功能是否正常。</li>'
      + '<li>不要向陌生人提前转账或提供验证码。</li>'
      + '<li>建议约在图书馆、食堂、宿舍楼下等有人流的地点。</li>'
      + '</ul>'
      + '</div>'
      + '</div></div>';

    detailEl.innerHTML = html;
    bindGallery(images);
    bindActions(item, isOwner, canManage, title);
  }

  function renderAuditBanner(item, canManage) {
    if (!canManage) {
      return '';
    }
    if (item.auditStatus === 'PENDING') {
      return '<div class="audit-banner">' + App.icon('clock')
        + '<div><b>审核中</b>管理员审核通过后，物品才会出现在首页列表。审核期间你可以继续编辑。</div></div>';
    }
    if (item.auditStatus === 'REJECTED') {
      return '<div class="audit-banner is-danger">' + App.icon('warning')
        + '<div><b>审核未通过</b>驳回原因：' + App.esc(item.auditRemark || '未填写驳回原因')
        + '。你可以修改物品信息后重新提交审核。</div></div>';
    }
    if (item.status === 'OFF_SHELF') {
      return '<div class="audit-banner">' + App.icon('info')
        + '<div><b>已下架</b>该物品当前不会展示在首页，重新上架后会恢复公开展示。</div></div>';
    }
    if (item.status === 'SOLD') {
      return '<div class="audit-banner">' + App.icon('check')
        + '<div><b>已售出</b>该物品已标记为售出，感谢你让闲置继续发光。</div></div>';
    }
    return '';
  }

  /* ---------------- 图片画廊 ---------------- */

  function bindGallery(images) {
    var thumbs = document.getElementById('gallery-thumbs');
    var main = document.getElementById('gallery-main');
    if (!thumbs || !main) {
      return;
    }
    thumbs.addEventListener('click', function (event) {
      var button = event.target.closest('[data-image-index]');
      if (!button) {
        return;
      }
      main.src = button.getAttribute('data-image-src');
      var index = Number(button.getAttribute('data-image-index')) + 1;
      var title = (currentItem && currentItem.title) || '物品';
      main.alt = title + ' 图片 ' + index;
      thumbs.querySelectorAll('[data-image-index]').forEach(function (thumb) {
        var active = thumb === button;
        thumb.classList.toggle('is-active', active);
        thumb.setAttribute('aria-pressed', active ? 'true' : 'false');
      });
    });
  }

  /* ---------------- 操作 ---------------- */

  function bindActions(item, isOwner, canManage, title) {
    var ownerActions = detailEl.querySelector('[data-owner-actions]');
    if (ownerActions) {
      ownerActions.addEventListener('click', function (event) {
        var button = event.target.closest('[data-item-action]');
        if (!button) {
          return;
        }
        var action = button.getAttribute('data-item-action');
        if (action === 'status') {
          changeStatus(button.getAttribute('data-status'), title);
        } else if (action === 'delete') {
          deleteItem(title, isOwner);
        }
      });
    }

    var contact = detailEl.querySelector('[data-contact-seller]');
    if (contact) {
      contact.addEventListener('click', function () {
        App.alert({
          title: '联系卖家 · 安全提示',
          message: '卖家：' + (item.sellerNickname || '校园卖家') + '\n'
            + '校区：' + (item.campus || '未填写') + '\n'
            + '交易地点：' + (item.location || '可协商') + '\n\n'
            + '平台暂不提供站内聊天功能。建议在校园内公共区域当面验货交易，'
            + '不要提前转账，不要向陌生人提供验证码。',
          confirmText: '我知道了'
        });
      });
    }

    detailEl.querySelectorAll('[data-copy-link]').forEach(function (button) {
      button.addEventListener('click', copyLink);
    });
  }

  function changeStatus(status, title) {
    var labels = {
      OFF_SHELF: { title: '下架物品', message: '下架后，物品将不再展示在首页，你可以随时重新上架。', confirmText: '确认下架' },
      ON_SALE: { title: '重新上架', message: '重新上架后，物品会再次出现在首页列表中。', confirmText: '确认上架' },
      SOLD: { title: '标记已售', message: '标记已售后，物品将不再展示在首页，且无法再编辑。确定物品已经卖出吗？', confirmText: '确认已售' }
    };
    var config = labels[status];
    if (!config) {
      return;
    }
    App.confirm({
      title: config.title,
      message: '物品《' + title + '》' + config.message,
      confirmText: config.confirmText,
      danger: status !== 'ON_SALE'
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.put('/items/' + encodeURIComponent(itemId) + '/status', { status: status })
        .then(function () {
          App.toast('操作成功', 'success');
          load();
        })
        .catch(App.toastError);
    });
  }

  function deleteItem(title, isOwner) {
    var user = API.getUser();
    var isAdmin = !!(user && user.role === 'ADMIN');
    App.confirm({
      title: '删除物品',
      message: '确定要删除《' + title + '》吗？删除后无法恢复，相关收藏也会一并失效。',
      confirmText: '确认删除',
      danger: true
    }).then(function (confirmed) {
      if (!confirmed) {
        return;
      }
      API.del('/items/' + encodeURIComponent(itemId)).then(function () {
        App.toast('物品已删除', 'success');
        window.setTimeout(function () {
          if (isAdmin && !isOwner) {
            window.location.href = 'admin/index.html#items';
          } else {
            window.location.href = 'user.html#items';
          }
        }, 300);
      }).catch(App.toastError);
    });
  }

  function copyLink() {
    var text = window.location.href;
    function fallback() {
      var input = document.createElement('textarea');
      input.value = text;
      input.setAttribute('readonly', 'readonly');
      input.style.position = 'fixed';
      input.style.opacity = '0';
      document.body.appendChild(input);
      input.select();
      var ok = false;
      try {
        ok = document.execCommand('copy');
      } catch (e) {
        ok = false;
      }
      document.body.removeChild(input);
      App.toast(ok ? '物品链接已复制' : '复制失败，请手动复制地址栏链接', ok ? 'success' : 'error');
    }
    if (window.navigator.clipboard && window.navigator.clipboard.writeText) {
      window.navigator.clipboard.writeText(text).then(function () {
        App.toast('物品链接已复制', 'success');
      }).catch(fallback);
    } else {
      fallback();
    }
  }

  /* ---------------- 同类推荐 ---------------- */

  function loadRelated(item) {
    var section = document.getElementById('related-section');
    var grid = document.getElementById('related-grid');
    if (!section || !grid || !item.categoryId) {
      return;
    }
    API.get('/items', { categoryId: item.categoryId, size: 6 }).then(function (data) {
      var list = ((data && data.list) || []).filter(function (entry) {
        return String(entry.id) !== String(item.id);
      }).slice(0, 4);
      if (!list.length) {
        return;
      }
      App.renderItems(grid, list);
      section.hidden = false;
    }).catch(function () {
      /* 推荐区加载失败不打扰用户 */
    });
  }
})(window, document);
