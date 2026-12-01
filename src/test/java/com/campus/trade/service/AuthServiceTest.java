package com.campus.trade.service;

import com.campus.trade.TestDatabase;
import com.campus.trade.TestFixtures;
import com.campus.trade.common.BusinessException;
import com.campus.trade.config.Db;
import com.campus.trade.dao.UserDao;
import com.campus.trade.dto.EmailCodeRequest;
import com.campus.trade.dto.EmailCodeResult;
import com.campus.trade.dto.LoginRequest;
import com.campus.trade.dto.LoginResult;
import com.campus.trade.dto.PasswordChangeRequest;
import com.campus.trade.dto.PasswordResetRequest;
import com.campus.trade.dto.ProfileRequest;
import com.campus.trade.dto.RegisterRequest;
import com.campus.trade.model.User;
import com.campus.trade.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    private AuthService authService;

    @BeforeEach
    void setUp() {
        TestDatabase.reset();
        authService = new AuthService();
    }

    @Test
    void registerShouldCreateUserAndIssueToken() {
        LoginResult result = authService.register(
                new RegisterRequest("new@campus.local", "Passw0rd", "新同学", null));

        assertNotNull(result.token());
        assertEquals(1L, JwtUtil.userId(JwtUtil.verify(result.token())));
        assertEquals("new@campus.local", result.user().getEmail());
        assertEquals("USER", result.user().getRole());
        assertEquals("ACTIVE", result.user().getStatus());
        assertTrue(result.user().getEmailVerified() == null || !result.user().getEmailVerified());

        User me = authService.me(result.user().getId());
        assertEquals("新同学", me.getNickname());
    }

    @Test
    void registerShouldRejectDuplicateEmailAndBadPassword() {
        authService.register(new RegisterRequest("dup@campus.local", "Passw0rd", "重复邮箱", null));

        BusinessException duplicate = assertThrows(BusinessException.class, () -> authService.register(
                new RegisterRequest("dup@campus.local", "Passw0rd", "重复邮箱", null)));
        assertEquals(409, duplicate.getStatus());

        assertThrows(BusinessException.class, () -> authService.register(
                new RegisterRequest("weak@campus.local", "12345678", "弱密码", null)));
    }

    @Test
    void loginShouldCheckPasswordAndStatus() {
        User user = TestFixtures.user("login@campus.local", "登录用户", "USER");

        LoginResult result = authService.login(new LoginRequest("login@campus.local", "123456"));
        assertEquals(user.getId(), result.user().getId());

        BusinessException wrong = assertThrows(BusinessException.class,
                () -> authService.login(new LoginRequest("login@campus.local", "wrong-password")));
        assertEquals(401, wrong.getStatus());

        Db.inTransaction(conn -> {
            new UserDao().updateStatus(conn, user.getId(), "DISABLED");
            return null;
        });
        BusinessException disabled = assertThrows(BusinessException.class,
                () -> authService.login(new LoginRequest("login@campus.local", "123456")));
        assertEquals(403, disabled.getStatus());
    }

    @Test
    void profileAndPasswordShouldBeUpdated() {
        User user = TestFixtures.user("profile@campus.local", "旧昵称", "USER");

        User updated = authService.updateProfile(user.getId(),
                new ProfileRequest("新昵称", "13812345678", "西校区", "/uploads/avatar.png"));
        assertEquals("新昵称", updated.getNickname());
        assertEquals("西校区", updated.getCampus());
        assertEquals("/uploads/avatar.png", updated.getAvatar());

        authService.changePassword(user.getId(), new PasswordChangeRequest("123456", "NewPass1"));
        assertNotNull(authService.login(new LoginRequest("profile@campus.local", "NewPass1")));

        BusinessException error = assertThrows(BusinessException.class,
                () -> authService.changePassword(user.getId(), new PasswordChangeRequest("bad-old", "Another1")));
        assertEquals(400, error.getStatus());
    }

    @Test
    void emailCodeShouldResetPassword() {
        User user = TestFixtures.user("reset@campus.local", "找回密码", "USER");

        EmailCodeResult code = authService.sendEmailCode(new EmailCodeRequest("reset@campus.local", "RESET"));
        assertTrue(code.sent());
        assertEquals(6, code.devCode().length());

        BusinessException wrongCode = assertThrows(BusinessException.class, () -> authService.resetPassword(
                new PasswordResetRequest("reset@campus.local", "000000", "Reset123")));
        assertEquals(400, wrongCode.getStatus());

        authService.resetPassword(new PasswordResetRequest("reset@campus.local", code.devCode(), "Reset123"));
        User loggedIn = authService.login(new LoginRequest("reset@campus.local", "Reset123")).user();
        assertEquals(user.getId(), loggedIn.getId());

        BusinessException reused = assertThrows(BusinessException.class, () -> authService.resetPassword(
                new PasswordResetRequest("reset@campus.local", code.devCode(), "Reset456")));
        assertEquals(400, reused.getStatus());
    }

    @Test
    void sendCodeShouldRespectPurposeRules() {
        TestFixtures.user("exists@campus.local", "已注册", "USER");

        BusinessException registered = assertThrows(BusinessException.class,
                () -> authService.sendEmailCode(new EmailCodeRequest("exists@campus.local", "REGISTER")));
        assertEquals(409, registered.getStatus());

        BusinessException notFound = assertThrows(BusinessException.class,
                () -> authService.sendEmailCode(new EmailCodeRequest("missing@campus.local", "RESET")));
        assertEquals(404, notFound.getStatus());
    }
}
