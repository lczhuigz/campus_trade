/*!
 * 校园集市 · 发布 / 编辑闲置
 * 依赖：api.js、common.js
 */
(function (window, document) {
  'use strict';

  var MAX_IMAGES = 5;
  var MAX_FILE_SIZE = 5 * 1024 * 1024;
  var ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];

  var elements = {};
  var currentUser = null;
  var editingId = '';
  var editingItem = null;
  var images = [];
  var uploading = 0;
  var submitting = false;
  var formReady = false;

  document.addEventListener('DOMContentLoaded', init);

  function init() {
    if (!App.requireLogin()) {
      return;
    }
    App.initChrome('publish');
    currentUser = API.getUser();
    elements = {
      form: document.getElementById('publish-form'),
      fieldset: document.getElementById('publish-fieldset'),
      status: document.getElementById('publish-status'),
      layout: document.getElementById('publish-layout'),
      pageTitle: document.getElementById('publish-page-title'),
      pageSub: document.getElementById('publish-page-sub'),
      category: document.getElementById('publish-category'),
      title: document.getElementById('publish-item-title'),
      description: document.getElementById('publish-description'),
      titleCount: document.getElementById('title-count'),
      descriptionCount: document.getElementById('description-count'),
      price: document.getElementById('publish-price'),
      originalPrice: document.getElementById('publish-original-price'),
      condition: document.getElementById('publish-condition'),
      campus: document.getElementById('publish-campus'),
      location: document.getElementById('publish-location'),
      imageInput: document.getElementById('image-input'),
      uploadGrid: document.getElementById('upload-grid'),
      imageError: document.getElementById('image-error'),
      submit: document.getElementById('publish-submit'),
      cancel: document.getElementById('publish-cancel')
    };

    editingId = /^\d+$/.test(App.queryParam('id')) ? App.queryParam('id') : '';
    if (elements.fieldset) {
      elements.fieldset.disabled = true;
    }
    if (currentUser && currentUser.campus && elements.campus) {
      elements.campus.value = currentUser.campus;
    }

    bindEvents();
    updateCounters();
    renderUploads();

    if (editingId) {
      elements.pageTitle.textContent = '编辑闲置';
      elements.pageSub.textContent = '修改物品信息后会重新进入审核，审核通过前不会公开展示。';
      elements.submit.textContent = '保存修改';
      document.title = '编辑闲置 · 校园集市';
      elements.cancel.href = 'item.html?id=' + encodeURIComponent(editingId);
    } else {
      elements.pageTitle.textContent = '发布你的闲置';
      document.title = '发布闲置 · 校园集市';
    }

    Promise.all([loadCategories(), editingId ? API.get('/items/' + editingId) : Promise.resolve(null)])
      .then(function (results) {
        var item = results[1];
        if (editingId) {
          var error = checkEditable(item);
          if (error) {
            showStatus(error.title, error.desc);
            return;
          }
          editingItem = item;
          fillForm(item);
        }
        formReady = true;
        if (elements.fieldset) {
          elements.fieldset.disabled = false;
        }
      })
      .catch(function (error) {
        if (error && error.status === 404) {
          showStatus('物品不存在或已下架', '无法编辑该物品，可能已被删除。');
          return;
        }
        showStatus('加载失败', error.message || '物品信息加载失败，请稍后重试。');
      });
  }

  function checkEditable(item) {
    if (!item) {
      return { title: '物品不存在', desc: '该物品可能已被删除。' };
    }
    var isOwner = currentUser && String(item.userId) === String(currentUser.id);
    var isAdmin = currentUser && currentUser.role === 'ADMIN';
    if (!isOwner && !isAdmin) {
      return { title: '无权编辑该物品', desc: '只有发布者本人或管理员可以编辑物品。' };
    }
    if (item.status === 'SOLD') {
      return { title: '已售出的物品不能编辑', desc: '如需修改信息，请重新发布一件新的闲置。' };
    }
    return null;
  }

  function showStatus(title, desc) {
    if (elements.layout) {
      elements.layout.hidden = true;
    }
    if (!elements.status) {
      return;
    }
    elements.status.hidden = false;
    App.emptyState(elements.status, {
      title: title,
      desc: desc,
      actionText: '返回首页',
      onAction: function () {
        window.location.href = 'index.html';
      }
    });
  }

  /* ---------------- 分类 ---------------- */

  function loadCategories() {
    return API.get('/categories').then(function (list) {
      var categories = Array.isArray(list) ? list : [];
      var html = '<option value="">请选择物品分类</option>';
      categories.forEach(function (category) {
        html += '<option value="' + App.esc(category.id) + '">'
          + App.esc((category.icon ? category.icon + ' ' : '') + category.name)
          + '</option>';
      });
      elements.category.innerHTML = html;
      if (editingItem && editingItem.categoryId) {
        elements.category.value = String(editingItem.categoryId);
      }
    }).catch(function (error) {
      elements.category.innerHTML = '<option value="">分类加载失败，请刷新页面重试</option>';
      App.toastError(error);
    });
  }

  function fillForm(item) {
    elements.title.value = item.title || '';
    elements.description.value = item.description || '';
    elements.price.value = item.price !== null && item.price !== undefined ? String(item.price) : '';
    elements.originalPrice.value = item.originalPrice !== null && item.originalPrice !== undefined ? String(item.originalPrice) : '';
    elements.condition.value = item.conditionLevel || '';
    elements.campus.value = item.campus || (currentUser && currentUser.campus) || '';
    elements.location.value = item.location || '';
    elements.category.value = item.categoryId ? String(item.categoryId) : '';

    var collected = [];
    (item.images || []).forEach(function (image) {
      var url = image && image.url;
      if (url && collected.indexOf(url) < 0) {
        collected.push(url);
      }
    });
    if (item.coverImage && collected.indexOf(item.coverImage) < 0
      && item.coverImage !== '/assets/covers/default.svg') {
      collected.unshift(item.coverImage);
    }
    images = collected.slice(0, MAX_IMAGES);
    renderUploads();
    updateCounters();
  }

  /* ---------------- 事件 ---------------- */

  function bindEvents() {
    elements.title.addEventListener('input', updateCounters);
    elements.description.addEventListener('input', updateCounters);

    elements.imageInput.addEventListener('change', function () {
      handleFiles(elements.imageInput.files);
    });

    elements.uploadGrid.addEventListener('click', function (event) {
      var remove = event.target.closest('[data-remove-image]');
      if (!remove) {
        return;
      }
      var index = Number(remove.getAttribute('data-remove-image'));
      if (index >= 0 && index < images.length) {
        images.splice(index, 1);
        renderUploads();
      }
    });

    elements.form.addEventListener('submit', function (event) {
      event.preventDefault();
      submitForm();
    });
  }

  function updateCounters() {
    if (elements.titleCount) {
      var titleLength = elements.title.value.length;
      elements.titleCount.textContent = titleLength + ' / 60';
    }
    if (elements.descriptionCount) {
      var descriptionLength = elements.description.value.length;
      elements.descriptionCount.textContent = descriptionLength + ' / 2000';
      elements.descriptionCount.classList.toggle('is-over', descriptionLength > 2000);
    }
  }

  /* ---------------- 图片上传 ---------------- */

  function renderUploads() {
    if (!elements.uploadGrid) {
      return;
    }
    var html = '';
    images.forEach(function (url, index) {
      html += '<div class="upload-tile">'
        + '<img src="' + App.esc(API.asset(url)) + '" alt="物品图片 ' + (index + 1) + '">'
        + (index === 0 ? '<span class="upload-cover-tag">封面</span>' : '')
        + '<button type="button" class="upload-remove" data-remove-image="' + index
        + '" aria-label="删除第 ' + (index + 1) + ' 张图片">' + App.icon('close') + '</button>'
        + '</div>';
    });
    for (var i = 0; i < uploading; i += 1) {
      html += '<div class="upload-tile is-loading" aria-label="图片上传中"></div>';
    }
    if (images.length + uploading < MAX_IMAGES) {
      html += '<label class="upload-add" for="image-input">' + App.icon('plus')
        + '<span>添加图片</span><small>' + (MAX_IMAGES - images.length - uploading) + ' 张余量</small></label>';
    }
    elements.uploadGrid.innerHTML = html;
  }

  function validateFile(file) {
    if (!file) {
      return '图片文件无效';
    }
    if (ALLOWED_TYPES.indexOf(file.type) < 0) {
      return '仅支持 jpg / png / webp / gif 格式';
    }
    if (file.size > MAX_FILE_SIZE) {
      return '图片「' + file.name + '」超过 5MB';
    }
    return '';
  }

  function handleFiles(fileList) {
    var files = Array.prototype.slice.call(fileList || []);
    if (elements.imageInput) {
      elements.imageInput.value = '';
    }
    if (!files.length) {
      return;
    }
    if (images.length >= MAX_IMAGES) {
      App.toast('最多上传 ' + MAX_IMAGES + ' 张图片', 'warning');
      return;
    }
    App.fieldError(elements.imageError, '');

    var validFiles = [];
    for (var i = 0; i < files.length; i += 1) {
      var error = validateFile(files[i]);
      if (error) {
        App.toast(error, 'error');
        continue;
      }
      validFiles.push(files[i]);
    }
    if (!validFiles.length) {
      return;
    }
    var remaining = MAX_IMAGES - images.length;
    if (validFiles.length > remaining) {
      validFiles = validFiles.slice(0, remaining);
      App.toast('最多上传 ' + MAX_IMAGES + ' 张图片，多出的文件已忽略', 'warning');
    }

    (function uploadNext(position) {
      if (position >= validFiles.length) {
        renderUploads();
        return;
      }
      if (images.length >= MAX_IMAGES) {
        renderUploads();
        return;
      }
      uploading += 1;
      renderUploads();
      API.upload(validFiles[position]).then(function (data) {
        if (data && data.url) {
          images.push(data.url);
        }
      }).catch(function (error) {
        App.toastError(error);
      }).then(function () {
        uploading -= 1;
        renderUploads();
        uploadNext(position + 1);
      });
    })(0);
  }

  /* ---------------- 提交 ---------------- */

  function validatePrice(value, required, label) {
    if (!value) {
      return required ? '请输入' + label : '';
    }
    if (!/^\d+(\.\d{1,2})?$/.test(value)) {
      return label + '需为数字，最多两位小数';
    }
    var number = Number(value);
    if (!(number > 0)) {
      return label + '必须大于 0';
    }
    if (number > 999999.99) {
      return label + '不能超过 999999.99';
    }
    return '';
  }

  function submitForm() {
    if (submitting || !formReady) {
      return;
    }
    if (uploading > 0) {
      App.toast('图片还在上传中，请稍候', 'warning');
      return;
    }
    App.clearFormErrors(elements.form);
    App.fieldError(elements.imageError, '');

    var title = elements.title.value.trim();
    var description = elements.description.value.trim();
    var categoryId = elements.category.value;
    var price = elements.price.value.trim();
    var originalPrice = elements.originalPrice.value.trim();
    var condition = elements.condition.value;
    var campus = elements.campus.value.trim();
    var location = elements.location.value.trim();
    var firstInvalid = null;

    if (!categoryId) {
      App.fieldError(elements.category, '请选择物品分类');
      firstInvalid = firstInvalid || elements.category;
    }
    if (title.length < 4) {
      App.fieldError(elements.title, '标题至少 4 个字符');
      firstInvalid = firstInvalid || elements.title;
    } else if (title.length > 60) {
      App.fieldError(elements.title, '标题不能超过 60 个字符');
      firstInvalid = firstInvalid || elements.title;
    }
    if (description.length < 10) {
      App.fieldError(elements.description, '物品描述至少 10 个字符');
      firstInvalid = firstInvalid || elements.description;
    } else if (description.length > 2000) {
      App.fieldError(elements.description, '物品描述不能超过 2000 个字符');
      firstInvalid = firstInvalid || elements.description;
    }
    var priceError = validatePrice(price, true, '价格');
    if (priceError) {
      App.fieldError(elements.price, priceError);
      firstInvalid = firstInvalid || elements.price;
    }
    var originalError = validatePrice(originalPrice, false, '原价');
    if (originalError) {
      App.fieldError(elements.originalPrice, originalError);
      firstInvalid = firstInvalid || elements.originalPrice;
    }
    if (!condition) {
      App.fieldError(elements.condition, '请选择成色');
      firstInvalid = firstInvalid || elements.condition;
    }
    if (campus.length > 50) {
      App.fieldError(elements.campus, '校区不能超过 50 个字符');
      firstInvalid = firstInvalid || elements.campus;
    }
    if (location.length > 100) {
      App.fieldError(elements.location, '交易地点不能超过 100 个字符');
      firstInvalid = firstInvalid || elements.location;
    }
    if (images.length > MAX_IMAGES) {
      App.fieldError(elements.imageError, '最多上传 ' + MAX_IMAGES + ' 张图片');
      firstInvalid = firstInvalid || elements.imageInput;
    }
    if (firstInvalid) {
      App.formError(elements.form, '请检查标红的表单项后再提交');
      App.toast('请检查表单填写是否完整', 'warning');
      if (typeof firstInvalid.focus === 'function') {
        firstInvalid.focus();
      }
      return;
    }

    var payload = {
      title: title,
      description: description,
      categoryId: Number(categoryId),
      price: Number(price),
      originalPrice: originalPrice ? Number(originalPrice) : null,
      conditionLevel: condition,
      campus: campus || null,
      location: location || null,
      coverImage: images.length ? images[0] : null,
      images: images.slice()
    };

    submitting = true;
    App.setLoading(elements.submit, true, editingId ? '保存中…' : '发布中…');
    if (elements.fieldset) {
      elements.fieldset.disabled = true;
    }

    var request = editingId
      ? API.put('/items/' + encodeURIComponent(editingId), payload)
      : API.post('/items', payload);

    request.then(function (item) {
      App.toast(editingId ? '修改已提交，等待管理员重新审核' : '发布成功，等待管理员审核', 'success', 3800);
      var targetId = item && item.id ? item.id : editingId;
      window.setTimeout(function () {
        if (targetId) {
          window.location.href = 'item.html?id=' + encodeURIComponent(targetId);
        } else {
          window.location.href = 'user.html#items';
        }
      }, 600);
    }).catch(function (error) {
      submitting = false;
      App.setLoading(elements.submit, false);
      if (elements.fieldset) {
        elements.fieldset.disabled = false;
      }
      App.formError(elements.form, error.message);
      App.toastError(error);
    });
  }
})(window, document);
