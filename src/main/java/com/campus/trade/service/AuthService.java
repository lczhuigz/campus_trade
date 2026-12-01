package com.campus.trade.service;

import com.campus.trade.common.BusinessException;
import com.campus.trade.config.AppConfig;
import com.campus.trade.config.Db;
import com.campus.trade.dao.EmailCodeDao;
import com.campus.trade.dao.ThirdPartyAccountDao;
import com.campus.trade.dao.UserDao;
import com.campus.trade.dto.EmailCodeRequest;
import com.campus.trade.dto.EmailCodeResult;
import com.campus.trade.dto.LoginRequest;
import com.campus.trade.dto.LoginResult;
import com.campus.trade.dto.OAuthBindResult;
import com.campus.trade.dto.OAuthBindingView;
import com.campus.trade.dto.PasswordChangeRequest;
import com.campus.trade.dto.PasswordResetRequest;
import com.campus.trade.dto.ProfileRequest;
import com.campus.trade.dto.RegisterRequest;
import com.campus.trade.model.EmailCode;
import com.campus.trade.model.ThirdPartyAccount;
import com.campus.trade.model.User;
import com.campus.trade.util.JwtUtil;
import com.campus.trade.util.PasswordUtil;
import com.campus.trade.util.ValidateUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * 认证业务：邮箱注册、登录、个人资料、密码、邮箱验证码与第三方绑定。
 */
public class AuthService {

    private static final Logger LOG = Logger.getLogger(AuthService.class.getName());
    private static final boolean REQUIRE_EMAIL_CODE = AppConfig.getBoolean("app.register.require-email-code", false);
    private static final boolean MAIL_DEV_MODE = AppConfig.getBoolean("app.mail.dev-mode", true);
    private static final int CODE_EXPIRE_MINUTES = AppConfig.getInt("app.email-code.expire-minutes", 10);
    private static final int CODE_INTERVAL_SECONDS = AppConfig.getInt("app.email-code.interval-seconds", 60);

    private final UserDao userDao = new UserDao();
    private final EmailCodeDao emailCodeDao = new EmailCodeDao();
    private final ThirdPartyAccountDao thirdPartyAccountDao = new ThirdPartyAccountDao();

    public LoginResult register(RegisterRequest request) {
        String email = ValidateUtil.email(request.email());
        String password = ValidateUtil.password(request.password(), "密码");
        String nickname = ValidateUtil.nickname(request.nickname());

        return Db.inTransaction(conn -> {
            if (userDao.existsByEmail(conn, email)) {
                throw BusinessException.conflict("该邮箱已注册，请直接登录");
            }
            boolean verified = false;
            if (REQUIRE_EMAIL_CODE) {
                verifyEmailCode(conn, email, "REGISTER", request.code());
                verified = true;
            }
            User user = new User();
            user.setEmail(email);
            user.setPasswordHash(PasswordUtil.hash(password));
            user.setNickname(nickname);
            user.setRole("USER");
            user.setStatus("ACTIVE");
            user.setEmailVerified(verified);
            userDao.insert(conn, user);
            return new LoginResult(JwtUtil.generate(user.getId(), user.getRole()), user);
        });
    }

    public LoginResult login(LoginRequest request) {
        String email = ValidateUtil.email(request.email());
        String password = request.password() == null ? "" : request.password();

        return Db.withConnection(conn -> {
            User user = userDao.findByEmail(conn, email);
            if (user == null || !PasswordUtil.matches(password, user.getPasswordHash())) {
                throw BusinessException.unauthorized("邮箱或密码错误");
            }
            if (!user.isActive()) {
                throw BusinessException.forbidden("账号已被禁用，请联系管理员");
            }
            userDao.updateLastLogin(conn, user.getId());
            user.setLastLoginAt(LocalDateTime.now());
            return new LoginResult(JwtUtil.generate(user.getId(), user.getRole()), user);
        });
    }

    public User me(long userId) {
        return Db.withConnection(conn -> {
            User user = userDao.findById(conn, userId);
            if (user == null) {
                throw BusinessException.unauthorized("账号不存在，请重新登录");
            }
            if (!user.isActive()) {
                throw BusinessException.forbidden("账号已被禁用，请联系管理员");
            }
            return user;
        });
    }

    public User updateProfile(long userId, ProfileRequest request) {
        String nickname = ValidateUtil.nickname(request.nickname());
        String phone = ValidateUtil.phone(request.phone());
        String campus = ValidateUtil.optional(request.campus(), "校区", 50);
        String avatar = ValidateUtil.imageUrl(request.avatar(), "头像");

        return Db.inTransaction(conn -> {
            User user = userDao.findById(conn, userId);
            if (user == null) {
                throw BusinessException.notFound("用户不存在");
            }
            userDao.updateProfile(conn, userId, nickname, phone, campus, avatar);
            return userDao.findById(conn, userId);
        });
    }

    public void changePassword(long userId, PasswordChangeRequest request) {
        String oldPassword = request.oldPassword() == null ? "" : request.oldPassword();
        String newPassword = ValidateUtil.password(request.newPassword(), "新密码");
        if (oldPassword.equals(newPassword)) {
            throw BusinessException.badRequest("新密码不能与原密码相同");
        }
        Db.inTransaction(conn -> {
            User user = userDao.findById(conn, userId);
            if (user == null) {
                throw BusinessException.notFound("用户不存在");
            }
            if (!PasswordUtil.matches(oldPassword, user.getPasswordHash())) {
                throw BusinessException.badRequest("原密码不正确");
            }
            userDao.updatePassword(conn, userId, PasswordUtil.hash(newPassword));
            return null;
        });
    }

    public EmailCodeResult sendEmailCode(EmailCodeRequest request) {
        String email = ValidateUtil.email(request.email());
        String purpose = request.purpose() == null ? "REGISTER" : request.purpose().trim().toUpperCase();
        if (!"REGISTER".equals(purpose) && !"RESET".equals(purpose)) {
            throw BusinessException.badRequest("验证码用途不合法");
        }

        return Db.withConnection(conn -> {
            boolean exists = userDao.existsByEmail(conn, email);
            if ("REGISTER".equals(purpose) && exists) {
                throw BusinessException.conflict("该邮箱已注册，请直接登录");
            }
            if ("RESET".equals(purpose) && !exists) {
                throw BusinessException.notFound("该邮箱尚未注册");
            }
            EmailCode latest = emailCodeDao.findLatest(conn, email, purpose);
            if (latest != null && latest.getCreatedAt() != null
                    && latest.getCreatedAt().plusSeconds(CODE_INTERVAL_SECONDS).isAfter(LocalDateTime.now())) {
                throw BusinessException.tooManyRequests("验证码发送过于频繁，请 " + CODE_INTERVAL_SECONDS + " 秒后再试");
            }
            String code = PasswordUtil.randomCode();
            emailCodeDao.insert(conn, email, code, purpose,
                    LocalDateTime.now().plusMinutes(CODE_EXPIRE_MINUTES));
            LOG.info("邮箱验证码 email=" + email + " purpose=" + purpose + " code=" + code);
            return new EmailCodeResult(true, MAIL_DEV_MODE ? code : null, CODE_EXPIRE_MINUTES);
        });
    }

    public void resetPassword(PasswordResetRequest request) {
        String email = ValidateUtil.email(request.email());
        String newPassword = ValidateUtil.password(request.newPassword(), "新密码");

        Db.inTransaction(conn -> {
            User user = userDao.findByEmail(conn, email);
            if (user == null) {
                throw BusinessException.notFound("该邮箱尚未注册");
            }
            verifyEmailCode(conn, email, "RESET", request.code());
            userDao.updatePassword(conn, user.getId(), PasswordUtil.hash(newPassword));
            return null;
        });
    }

    public List<OAuthBindingView> bindings(long userId) {
        return Db.withConnection(conn -> {
            List<ThirdPartyAccount> accounts = thirdPartyAccountDao.findByUser(conn, userId);
            Map<String, ThirdPartyAccount> byProvider = new HashMap<>();
            for (ThirdPartyAccount account : accounts) {
                byProvider.put(account.getProvider(), account);
            }
            List<OAuthBindingView> views = new ArrayList<>();
            for (String provider : List.of("WECHAT", "QQ")) {
                ThirdPartyAccount account = byProvider.get(provider);
                views.add(new OAuthBindingView(
                        provider,
                        OAuthService.providerName(provider),
                        OAuthService.isConfigured(provider),
                        account != null,
                        account == null ? null : account.getNickname(),
                        account == null ? null : account.getAvatar(),
                        account == null ? null : account.getCreatedAt()));
            }
            return views;
        });
    }

    public String authorizeUrl(long userId, String provider) {
        String normalized = OAuthService.normalize(provider);
        ThirdPartyAccount existing = Db.withConnection(conn -> {
            for (ThirdPartyAccount account : thirdPartyAccountDao.findByUser(conn, userId)) {
                if (account.getProvider().equals(normalized)) {
                    return account;
                }
            }
            return null;
        });
        if (existing != null) {
            throw BusinessException.conflict("已绑定" + OAuthService.providerName(normalized) + "账号，请先解绑");
        }
        return OAuthService.authorizeUrl(userId, normalized);
    }

    public OAuthBindResult bind(String provider, String code, String state) {
        return OAuthService.handleCallback(OAuthService.normalize(provider), code, state);
    }

    public void unbind(long userId, String provider) {
        String normalized = OAuthService.normalize(provider);
        Db.inTransaction(conn -> {
            List<ThirdPartyAccount> accounts = thirdPartyAccountDao.findByUser(conn, userId);
            boolean bound = accounts.stream().anyMatch(a -> a.getProvider().equals(normalized));
            if (!bound) {
                throw BusinessException.notFound("尚未绑定" + OAuthService.providerName(normalized) + "账号");
            }
            thirdPartyAccountDao.delete(conn, userId, normalized);
            return null;
        });
    }

    private void verifyEmailCode(java.sql.Connection conn, String email, String purpose, String code) {
        if (code == null || !code.trim().matches("\\d{6}")) {
            throw BusinessException.badRequest("请输入 6 位邮箱验证码");
        }
        EmailCode latest = emailCodeDao.findLatest(conn, email, purpose);
        if (latest == null) {
            throw BusinessException.badRequest("请先获取邮箱验证码");
        }
        if (Boolean.TRUE.equals(latest.getUsed())) {
            throw BusinessException.badRequest("验证码已使用，请重新获取");
        }
        if (latest.getExpiresAt() == null || latest.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw BusinessException.badRequest("验证码已过期，请重新获取");
        }
        if (!latest.getCode().equals(code.trim())) {
            throw BusinessException.badRequest("验证码不正确");
        }
        emailCodeDao.markUsed(conn, latest.getId());
    }
}
