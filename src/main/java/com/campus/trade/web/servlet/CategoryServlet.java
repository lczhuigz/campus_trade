package com.campus.trade.web.servlet;

import com.campus.trade.service.CategoryService;
import com.campus.trade.web.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 分类接口：/api/categories。
 */
@WebServlet("/api/categories")
public class CategoryServlet extends BaseServlet {

    private final CategoryService categoryService = new CategoryService();

    @Override
    protected Object handleGet(HttpServletRequest request, HttpServletResponse response) {
        return categoryService.list(true);
    }
}
