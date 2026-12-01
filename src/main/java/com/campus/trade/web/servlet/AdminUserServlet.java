package com.campus.trade.web.servlet;

import com.campus.trade.common.BusinessException;
import com.campus.trade.dto.ResetPasswordRequest;
import com.campus.trade.dto.RoleRequest;
import com.campus.trade.dto.StatusRequest;
import com.campus.trade.dto.UserQuery;
import com.campus.trade.model.User;
import com.campus.trade.service.UserService;
import com.campus.trade.util.RequestUtil;
import com.campus.trade.web.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

/**
 * 管理后台用户管理：/api/admin/users/*。
 */
@WebServlet("/api/admin/users/*")
public class AdminUserServlet extends BaseServlet {

    private final UserService userService = new UserService();

    @Override
    protected Object handleGet(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.isEmpty()) {
            UserQuery query = new UserQuery(
                    RequestUtil.param(request, "keyword"),
                    RequestUtil.param(request, "status"),
                    RequestUtil.param(request, "role"),
                    RequestUtil.intParam(request, "page", 1),
                    RequestUtil.intParam(request, "size", 10));
            return userService.search(query);
        }
        if (segments.size() == 1) {
            return userService.get(parseId(segments.get(0)));
        }
        throw BusinessException.notFound("接口不存在");
    }

    @Override
    protected Object handlePut(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.size() != 2) {
            throw BusinessException.notFound("接口不存在");
        }
        long userId = parseId(segments.get(0));
        User admin = requireUser(request);
        return switch (segments.get(1)) {
            case "status" -> userService.updateStatus(admin.getId(), userId,
                    readJson(request, StatusRequest.class).status(), clientIp(request));
            case "role" -> userService.updateRole(admin.getId(), userId,
                    readJson(request, RoleRequest.class).role(), clientIp(request));
            case "password" -> {
                userService.resetPassword(admin.getId(), userId,
                        readJson(request, ResetPasswordRequest.class).newPassword(), clientIp(request));
                yield null;
            }
            default -> throw BusinessException.notFound("接口不存在");
        };
    }

    private long parseId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("用户 ID 不合法");
        }
    }
}
