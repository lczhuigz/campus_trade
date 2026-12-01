package com.campus.trade.web.filter;

import com.campus.trade.common.ApiResponse;
import com.campus.trade.model.User;
import com.campus.trade.web.WebUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 管理后台接口鉴权：必须登录且角色为 ADMIN。
 */
public class AdminFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        User user = (User) req.getAttribute(AuthFilter.CURRENT_USER);
        if (user == null) {
            WebUtil.writeJson(resp, 401, ApiResponse.error(401, "请先登录管理员账号"));
            return;
        }
        if (!user.isAdmin()) {
            WebUtil.writeJson(resp, 403, ApiResponse.error(403, "需要管理员权限"));
            return;
        }
        chain.doFilter(request, response);
    }
}
