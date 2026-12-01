package com.campus.trade.web.servlet;

import com.campus.trade.service.AdminService;
import com.campus.trade.util.RequestUtil;
import com.campus.trade.web.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 管理后台概览统计与操作日志：/api/admin/dashboard、/api/admin/logs。
 */
@WebServlet(urlPatterns = {"/api/admin/dashboard", "/api/admin/logs"})
public class AdminDashboardServlet extends BaseServlet {

    private final AdminService adminService = new AdminService();

    @Override
    protected Object handleGet(HttpServletRequest request, HttpServletResponse response) {
        String path = request.getServletPath();
        if (path.endsWith("/dashboard")) {
            return adminService.dashboard();
        }
        if (path.endsWith("/logs")) {
            return adminService.logs(
                    RequestUtil.param(request, "action"),
                    RequestUtil.intParam(request, "page", 1),
                    RequestUtil.intParam(request, "size", 15));
        }
        throw com.campus.trade.common.BusinessException.notFound("接口不存在");
    }
}
