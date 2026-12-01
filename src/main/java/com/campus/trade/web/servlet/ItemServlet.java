package com.campus.trade.web.servlet;

import com.campus.trade.common.BusinessException;
import com.campus.trade.dto.ItemQuery;
import com.campus.trade.dto.ItemRequest;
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
 * 物品接口：/api/items/*。
 */
@WebServlet("/api/items/*")
public class ItemServlet extends BaseServlet {

    private final ItemService itemService = new ItemService();

    @Override
    protected Object handleGet(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        User viewer = currentUser(request);
        Long viewerId = viewer == null ? null : viewer.getId();

        if (segments.isEmpty()) {
            return itemService.search(parseQuery(request), viewerId);
        }
        if ("mine".equals(segments.get(0))) {
            User user = requireUser(request);
            return itemService.mine(user.getId(),
                    RequestUtil.param(request, "status"),
                    RequestUtil.intParam(request, "page", 1),
                    RequestUtil.intParam(request, "size", 12));
        }
        if (segments.size() == 1) {
            return itemService.detail(parseId(segments.get(0)), viewerId, isAdmin(request));
        }
        throw BusinessException.notFound("接口不存在");
    }

    @Override
    protected Object handlePost(HttpServletRequest request, HttpServletResponse response) {
        if (!segments(request).isEmpty()) {
            throw BusinessException.notFound("接口不存在");
        }
        User user = requireUser(request);
        return itemService.create(user.getId(), readJson(request, ItemRequest.class));
    }

    @Override
    protected Object handlePut(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        User user = requireUser(request);
        if (segments.size() == 1) {
            return itemService.update(user.getId(), isAdmin(request), parseId(segments.get(0)),
                    readJson(request, ItemRequest.class));
        }
        if (segments.size() == 2 && "status".equals(segments.get(1))) {
            StatusRequest body = readJson(request, StatusRequest.class);
            return itemService.changeStatus(user.getId(), isAdmin(request),
                    parseId(segments.get(0)), body.status(), clientIp(request));
        }
        throw BusinessException.notFound("接口不存在");
    }

    @Override
    protected Object handleDelete(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.size() != 1) {
            throw BusinessException.notFound("接口不存在");
        }
        User user = requireUser(request);
        itemService.delete(user.getId(), isAdmin(request), parseId(segments.get(0)), clientIp(request));
        return null;
    }

    private ItemQuery parseQuery(HttpServletRequest request) {
        return new ItemQuery(
                RequestUtil.param(request, "keyword"),
                RequestUtil.longParam(request, "categoryId"),
                RequestUtil.decimalParam(request, "minPrice"),
                RequestUtil.decimalParam(request, "maxPrice"),
                RequestUtil.param(request, "condition"),
                RequestUtil.param(request, "campus"),
                RequestUtil.param(request, "sort"),
                RequestUtil.intParam(request, "page", 1),
                RequestUtil.intParam(request, "size", 12),
                null, null, null);
    }

    private long parseId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("物品 ID 不合法");
        }
    }
}
