package com.campus.trade.web.servlet;

import com.campus.trade.common.BusinessException;
import com.campus.trade.dto.AuditRequest;
import com.campus.trade.dto.ItemQuery;
import com.campus.trade.dto.StatusRequest;
import com.campus.trade.model.User;
import com.campus.trade.service.ItemService;
import com.campus.trade.util.RequestUtil;
import com.campus.trade.web.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

/**
 * 管理后台物品管理：/api/admin/items/*。
 */
@WebServlet("/api/admin/items/*")
public class AdminItemServlet extends BaseServlet {

    private final ItemService itemService = new ItemService();

    @Override
    protected Object handleGet(HttpServletRequest request, HttpServletResponse response) {
        if (!segments(request).isEmpty()) {
            throw BusinessException.notFound("接口不存在");
        }
        ItemQuery query = new ItemQuery(
                RequestUtil.param(request, "keyword"),
                RequestUtil.longParam(request, "categoryId"),
                RequestUtil.decimalParam(request, "minPrice"),
                RequestUtil.decimalParam(request, "maxPrice"),
                RequestUtil.param(request, "condition"),
                RequestUtil.param(request, "campus"),
                "latest",
                RequestUtil.intParam(request, "page", 1),
                RequestUtil.intParam(request, "size", 10),
                RequestUtil.param(request, "status"),
                RequestUtil.param(request, "auditStatus"),
                null);
        return itemService.adminSearch(query);
    }

    @Override
    protected Object handlePut(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.size() != 2) {
            throw BusinessException.notFound("接口不存在");
        }
        long itemId = parseId(segments.get(0));
        User admin = requireUser(request);
        return switch (segments.get(1)) {
            case "audit" -> itemService.audit(admin.getId(), itemId,
                    readJson(request, AuditRequest.class), clientIp(request));
            case "status" -> itemService.changeStatus(admin.getId(), true, itemId,
                    readJson(request, StatusRequest.class).status(), clientIp(request));
            default -> throw BusinessException.notFound("接口不存在");
        };
    }

    @Override
    protected Object handleDelete(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.size() != 1) {
            throw BusinessException.notFound("接口不存在");
        }
        User admin = requireUser(request);
        itemService.delete(admin.getId(), true, parseId(segments.get(0)), clientIp(request));
        return null;
    }

    private long parseId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("物品 ID 不合法");
        }
    }
}
