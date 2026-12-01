package com.campus.trade.web.filter;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.campus.trade.common.ApiResponse;
import com.campus.trade.common.BusinessException;
import com.campus.trade.config.Db;
import com.campus.trade.dao.UserDao;
import com.campus.trade.model.User;
import com.campus.trade.util.JwtUtil;
import com.campus.trade.util.RequestUtil;
import com.campus.trade.web.WebUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Set;

/**
 * 解析 Authorization: Bearer &lt;JWT&gt;，加载当前用户并放入 request attribute。
 * 无 token 时放行（公开接口）；token 无效 / 用户被禁用时直接返回 JSON 错误。
 *
 * <p>登录、注册、找回密码、OAuth 回调等公开接口即使携带了过期 token 也放行，
 * 避免前端残留 token 导致无法重新登录。</p>
 */
public class AuthFilter implements Filter {

    public static final String CURRENT_USER = "currentUser";

    private static final Set<String> TOKEN_OPTIONAL_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/logout",
            "/api/auth/email-code",
            "/api/auth/password/reset"
    );

    private final UserDao userDao = new UserDao();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String token = RequestUtil.bearerToken(req);
        if (token != null && !isTokenOptional(req)) {
            try {
                DecodedJWT jwt = JwtUtil.verify(token);
                long userId = JwtUtil.userId(jwt);
                User user = Db.withConnection(conn -> userDao.findById(conn, userId));
                if (user == null) {
                    throw BusinessException.unauthorized("账号不存在，请重新登录");
                }
                if (!user.isActive()) {
                    throw BusinessException.forbidden("账号已被禁用，请联系管理员");
                }
                req.setAttribute(CURRENT_USER, user);
            } catch (BusinessException e) {
                WebUtil.writeJson(resp, e.getStatus(), ApiResponse.error(e.getStatus(), e.getMessage()));
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private boolean isTokenOptional(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (TOKEN_OPTIONAL_PATHS.contains(path)) {
            return true;
        }
        return path.startsWith("/api/auth/oauth/") && path.endsWith("/callback");
    }
}
