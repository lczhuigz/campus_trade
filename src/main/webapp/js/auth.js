/*!
 * 校园集市 · 登录 / 注册
 * 依赖：api.js、common.js
 */
(function (window, document) {
  'use strict';

  var EMAIL_PATTERN = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
  var PASSWORD_PATTERN = /^(?=.*[A-Za-z])(?=.*\d)[\x21-\x7E]{8,32}$/;

  document.addEventListener('DOMContentLoaded', function () {
    bindPasswordToggles();
    var loginForm = document.getElementById('login-form');
    var registerForm = document.getElementById('register-form');
    if (loginForm) {
      initLogin(loginForm);
    }
    if (registerForm) {
      initRegister(registerForm);
    }
  });

  /* ---------------- 公共：密码显示切换 ---------------- */

  function bindPasswordToggles() {
    document.querySelectorAll('.password-toggle').forEach(function (button) {
      button.addEventListener('click', function () {
        var input = document.getElementById(button.getAttribute('data-target'));
        if (!input) {
          return;
        }
        var visible = input.type === 'text';
        input.type = visible ? 'password' : 'text';
        button.textContent = visible ? '显示' : '隐藏';
        button.setAttribute('aria-label', visible ? '显示密码' : '隐藏密码');
      });
    });
  }

  function goAfterAuth(user, redirect) {
    var safe = API.safeRedirect(redirect);
    if (safe) {
      window.location.href = safe;
      return;
    }
    if (user && user.role === 'ADMIN') {
      window.location.href = 'admin/index.html';
      return;
    }
    window.location.href = 'index.html';
  }

  function validateEmail(value) {
    if (!value) {
      return '请输入邮箱';
    }
    if (!EMAIL_PATTERN.test(value)) {
      return '邮箱格式不正确';
    }
    return '';
  }

  /* ==================== 登录 ==================== */

  function initLogin(form) {
    var emailInput = document.getElementById('login-email');
    var passwordInput = document.getElementById('login-password');
    var submitButton = document.getElementById('login-submit');
    var redirect = App.queryParam('redirect');

    document.querySelectorAll('[data-demo-email]').forEach(function (button) {
      button.addEventListener('click', function () {
        emailInput.value = button.getAttribute('data-demo-email') || '';
        passwordInput.value = button.getAttribute('data-demo-password') || '';
        App.fieldError(emailInput, '');
        App.fieldError(passwordInput, '');
        App.formError(form, '');
        App.toast('已填入演示账号，点击登录即可体验', 'info');
        submitButton.focus();
      });
    });

    form.addEventListener('submit', function (event) {
      event.preventDefault();
      if (submitButton.disabled) {
        return;
      }
      App.clearFormErrors(form);
      var email = emailInput.value.trim();
      var password = passwordInput.value;

      var emailError = validateEmail(email);
      if (emailError) {
        App.fieldError(emailInput, emailError);
        emailInput.focus();
        return;
      }
      if (!password) {
        App.fieldError(passwordInput, '请输入密码');
        passwordInput.focus();
        return;
      }

      App.setLoading(submitButton, true, '登录中…');
      API.post('/auth/login', { email: email, password: password }, { authRedirect: false })
        .then(function (data) {
          if (!data || !data.token || !data.user) {
            throw new Error('登录响应异常，请稍后重试');
          }
          API.saveAuth(data.token, data.user);
          App.toast('登录成功，欢迎回来', 'success');
          window.setTimeout(function () {
            goAfterAuth(data.user, redirect);
          }, 220);
        })
        .catch(function (error) {
          App.setLoading(submitButton, false);
          // 密码错误返回 401：在表单内提示，而不是跳转登录页
          App.formError(form, error.message);
          App.toastError(error);
          if (error && error.status === 401) {
            passwordInput.focus();
          }
        });
    });
  }

  /* ==================== 注册 ==================== */

  function initRegister(form) {
    var emailInput = document.getElementById('register-email');
    var nicknameInput = document.getElementById('register-nickname');
    var passwordInput = document.getElementById('register-password');
    var confirmInput = document.getElementById('register-confirm');
    var codeInput = document.getElementById('register-code');
    var sendCodeButton = document.getElementById('send-code');
    var submitButton = document.getElementById('register-submit');
    var countdownTimer = null;
    var countdown = 0;

    function updateSendButton() {
      if (countdown > 0) {
        sendCodeButton.disabled = true;
        sendCodeButton.textContent = countdown + 's 后重发';
      } else {
        sendCodeButton.disabled = false;
        sendCodeButton.textContent = '获取验证码';
      }
    }

    function startCountdown(seconds) {
      window.clearInterval(countdownTimer);
      countdown = seconds || 60;
      updateSendButton();
      countdownTimer = window.setInterval(function () {
        countdown -= 1;
        if (countdown <= 0) {
          window.clearInterval(countdownTimer);
          countdown = 0;
        }
        updateSendButton();
      }, 1000);
    }

    sendCodeButton.addEventListener('click', function () {
      if (sendCodeButton.disabled) {
        return;
      }
      var email = emailInput.value.trim();
      var emailError = validateEmail(email);
      if (emailError) {
        App.fieldError(emailInput, emailError);
        emailInput.focus();
        return;
      }
      App.fieldError(emailInput, '');
      sendCodeButton.disabled = true;
      sendCodeButton.textContent = '发送中…';
      API.post('/auth/email-code', { email: email, purpose: 'REGISTER' }, { authRedirect: false })
        .then(function (data) {
          startCountdown(60);
          if (data && data.devCode) {
            codeInput.value = data.devCode;
            App.toast('开发模式验证码：' + data.devCode + '（已自动填入）', 'info', 6000);
          } else {
            App.toast('验证码已发送，请查收邮箱', 'success');
          }
        })
        .catch(function (error) {
          App.toastError(error);
          if (error && error.status === 429) {
            startCountdown(60);
          } else {
            updateSendButton();
          }
        });
    });

    form.addEventListener('submit', function (event) {
      event.preventDefault();
      if (submitButton.disabled) {
        return;
      }
      App.clearFormErrors(form);
      var email = emailInput.value.trim();
      var nickname = nicknameInput.value.trim();
      var password = passwordInput.value;
      var confirm = confirmInput.value;
      var code = codeInput.value.trim();
      var firstInvalid = null;

      var emailError = validateEmail(email);
      if (emailError) {
        App.fieldError(emailInput, emailError);
        firstInvalid = firstInvalid || emailInput;
      }
      if (!nickname) {
        App.fieldError(nicknameInput, '请输入昵称');
        firstInvalid = firstInvalid || nicknameInput;
      } else if (nickname.length < 2 || nickname.length > 20) {
        App.fieldError(nicknameInput, '昵称长度需为 2-20 个字符');
        firstInvalid = firstInvalid || nicknameInput;
      }
      if (!PASSWORD_PATTERN.test(password)) {
        App.fieldError(passwordInput, '密码需为 8-32 位，且同时包含字母和数字');
        firstInvalid = firstInvalid || passwordInput;
      }
      if (confirm !== password) {
        App.fieldError(confirmInput, '两次输入的密码不一致');
        firstInvalid = firstInvalid || confirmInput;
      }
      if (code && !/^\d{6}$/.test(code)) {
        App.fieldError(codeInput, '验证码应为 6 位数字');
        firstInvalid = firstInvalid || codeInput;
      }
      if (firstInvalid) {
        firstInvalid.focus();
        return;
      }

      var payload = {
        email: email,
        password: password,
        nickname: nickname
      };
      if (code) {
        payload.code = code;
      }

      App.setLoading(submitButton, true, '注册中…');
      API.post('/auth/register', payload, { authRedirect: false })
        .then(function (data) {
          if (!data || !data.token || !data.user) {
            throw new Error('注册响应异常，请稍后重试');
          }
          API.saveAuth(data.token, data.user);
          App.toast('注册成功，已自动登录', 'success');
          window.setTimeout(function () {
            goAfterAuth(data.user, '');
          }, 260);
        })
        .catch(function (error) {
          App.setLoading(submitButton, false);
          App.formError(form, error.message);
          App.toastError(error);
        });
    });
  }
})(window, document);
