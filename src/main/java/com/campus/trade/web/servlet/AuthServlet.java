package com.campus.trade.web.servlet;

import com.campus.trade.common.BusinessException;
import com.campus.trade.dto.EmailCodeRequest;
import com.campus.trade.dto.LoginRequest;
import com.campus.trade.dto.OAuthBindResult;
import com.campus.trade.dto.PasswordChangeRequest;
import com.campus.trade.dto.PasswordResetRequest;
import com.campus.trade.dto.ProfileRequest;
import com.campus.trade.dto.RegisterRequest;
import com.campus.trade.model.User;
import com.campus.trade.service.AuthService;
import com.campus.trade.web.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 认证相关接口：/api/auth/*。
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends BaseServlet {

    private final AuthService authService = new AuthService();

    @Override
    protected Object handleGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        List<String> segments = segments(request);
        if (segments.isEmpty()) {
            throw BusinessException.notFound("接口不存在");
        }
        if ("me".equals(segments.get(0))) {
            return authService.me(requireUser(request).getId());
        }
        if ("oauth".equals(segments.get(0))) {
            if (segments.size() == 2 && "bindings".equals(segments.get(1))) {
                return authService.bindings(requireUser(request).getId());
            }
            if (segments.size() >= 3 && "authorize".equals(segments.get(2))) {
                String url = authService.authorizeUrl(requireUser(request).getId(), segments.get(1));
                return Map.of("url", url);
            }
            if (segments.size() >= 3 && "callback".equals(segments.get(2))) {
                return oauthCallback(request, response, segments.get(1));
            }
        }
        throw BusinessException.notFound("接口不存在");
    }

    @Override
    protected Object handlePost(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.isEmpty()) {
            throw BusinessException.notFound("接口不存在");
        }
        return switch (segments.get(0)) {
            case "register" -> authService.register(readJson(request, RegisterRequest.class));
            case "login" -> authService.login(readJson(request, LoginRequest.class));
            case "logout" -> null;
            case "email-code" -> authService.sendEmailCode(readJson(request, EmailCodeRequest.class));
            case "password" -> {
                if (segments.size() >= 2 && "reset".equals(segments.get(1))) {
                    authService.resetPassword(readJson(request, PasswordResetRequest.class));
                    yield null;
                }
                throw BusinessException.notFound("接口不存在");
            }
            default -> throw BusinessException.notFound("接口不存在");
        };
    }

    @Override
    protected Object handlePut(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.isEmpty()) {
            throw BusinessException.notFound("接口不存在");
        }
        User user = requireUser(request);
        if ("me".equals(segments.get(0))) {
            return authService.updateProfile(user.getId(), readJson(request, ProfileRequest.class));
        }
        if ("password".equals(segments.get(0))) {
            authService.changePassword(user.getId(), readJson(request, PasswordChangeRequest.class));
            return null;
        }
        throw BusinessException.notFound("接口不存在");
    }

    @Override
    protected Object handleDelete(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.size() == 2 && "oauth".equals(segments.get(0))) {
            authService.unbind(requireUser(request).getId(), segments.get(1));
            return null;
        }
        throw BusinessException.notFound("接口不存在");
    }

    private Object oauthCallback(HttpServletRequest request, HttpServletResponse response, String provider)
            throws IOException {
        try {
            OAuthBindResult result = authService.bind(provider,
                    request.getParameter("code"), request.getParameter("state"));
            writeHtml(response, 200, page(true, "绑定成功",
                    "已成功绑定" + result.providerName() + "账号：" + escape(result.nickname())));
        } catch (BusinessException e) {
            writeHtml(response, e.getStatus(), page(false, "绑定失败", escape(e.getMessage())));
        }
        return null;
    }

    private String page(boolean success, String title, String message) {
        String color = success ? "#0f766e" : "#dc2626";
        String icon = success ? "✓" : "!";
        return "<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>" + title + "</title><style>"
                + "body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;"
                + "background:#f4f7f6;font-family:-apple-system,'Microsoft YaHei',sans-serif;color:#0f172a}"
                + ".card{background:#fff;padding:40px 48px;border-radius:20px;box-shadow:0 20px 50px rgba(15,23,42,.12);"
                + "text-align:center;max-width:420px}"
                + ".icon{width:56px;height:56px;line-height:56px;border-radius:50%;margin:0 auto 18px;"
                + "background:" + color + ";color:#fff;font-size:30px;font-weight:700}"
                + "h1{font-size:20px;margin:0 0 10px}p{color:#475569;line-height:1.7;margin:0 0 18px}"
                + "a{color:" + color + ";text-decoration:none;font-weight:600}"
                + "</style></head><body><div class=\"card\"><div class=\"icon\">" + icon + "</div>"
                + "<h1>" + title + "</h1><p>" + message + "</p>"
                + "<p style=\"font-size:13px;color:#94a3b8\">本窗口将在 3 秒后自动关闭</p>"
                + "<a href=\"javascript:window.close()\">关闭窗口</a></div>"
                + "<script>setTimeout(function(){window.close()},3000)</script></body></html>";
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
