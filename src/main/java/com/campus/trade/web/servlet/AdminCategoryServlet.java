package com.campus.trade.web.servlet;

import com.campus.trade.common.BusinessException;
import com.campus.trade.dto.CategoryRequest;
import com.campus.trade.model.User;
import com.campus.trade.service.CategoryService;
import com.campus.trade.web.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

/**
 * 管理后台分类管理：/api/admin/categories/*。
 */
@WebServlet("/api/admin/categories/*")
public class AdminCategoryServlet extends BaseServlet {

    private final CategoryService categoryService = new CategoryService();

    @Override
    protected Object handleGet(HttpServletRequest request, HttpServletResponse response) {
        if (!segments(request).isEmpty()) {
            throw BusinessException.notFound("接口不存在");
        }
        return categoryService.list(false);
    }

    @Override
    protected Object handlePost(HttpServletRequest request, HttpServletResponse response) {
        if (!segments(request).isEmpty()) {
            throw BusinessException.notFound("接口不存在");
        }
        User admin = requireUser(request);
        return categoryService.create(admin.getId(), readJson(request, CategoryRequest.class), clientIp(request));
    }

    @Override
    protected Object handlePut(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.size() != 1) {
            throw BusinessException.notFound("接口不存在");
        }
        User admin = requireUser(request);
        return categoryService.update(admin.getId(), parseId(segments.get(0)),
                readJson(request, CategoryRequest.class), clientIp(request));
    }

    @Override
    protected Object handleDelete(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.size() != 1) {
            throw BusinessException.notFound("接口不存在");
        }
        User admin = requireUser(request);
        categoryService.delete(admin.getId(), parseId(segments.get(0)), clientIp(request));
        return null;
    }

    private long parseId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("分类 ID 不合法");
        }
    }
}
