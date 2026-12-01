package com.campus.trade.web;

import com.campus.trade.common.ApiResponse;
import com.campus.trade.common.BusinessException;
import com.campus.trade.config.DataAccessException;
import com.campus.trade.model.User;
import com.campus.trade.util.RequestUtil;
import com.campus.trade.web.filter.AuthFilter;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 控制器基类：统一请求分发、登录态读取、异常转 JSON 与响应输出。
 */
public abstract class BaseServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(BaseServlet.class.getName());

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Object result = switch (request.getMethod()) {
                case "GET" -> handleGet(request, response);
                case "POST" -> handlePost(request, response);
                case "PUT" -> handlePut(request, response);
                case "DELETE" -> handleDelete(request, response);
                case "OPTIONS" -> null;
                default -> throw new BusinessException(405, "不支持的请求方法");
            };
            if (response.isCommitted()) {
                return;
            }
            if ("OPTIONS".equals(request.getMethod())) {
                response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                return;
            }
            WebUtil.writeJson(response, 200, ApiResponse.ok(result));
        } catch (BusinessException e) {
            WebUtil.writeJson(response, e.getStatus(), ApiResponse.error(e.getStatus(), e.getMessage()));
        } catch (DataAccessException e) {
            LOG.log(Level.SEVERE, "数据库访问失败: " + e.getMessage(), e);
            WebUtil.writeJson(response, 500, ApiResponse.error(500, "数据库访问失败，请稍后重试"));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "服务器内部错误", e);
            WebUtil.writeJson(response, 500, ApiResponse.error(500, "服务器内部错误"));
        }
    }

    protected Object handleGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        throw new BusinessException(405, "不支持的请求方法");
    }

    protected Object handlePost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        throw new BusinessException(405, "不支持的请求方法");
    }

    protected Object handlePut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        throw new BusinessException(405, "不支持的请求方法");
    }

    protected Object handleDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        throw new BusinessException(405, "不支持的请求方法");
    }

    protected <T> T readJson(HttpServletRequest request, Class<T> type) {
        return RequestUtil.readJson(request, type);
    }

    protected List<String> segments(HttpServletRequest request) {
        return RequestUtil.segments(request);
    }

    protected long pathId(HttpServletRequest request, int index) {
        List<String> segments = segments(request);
        if (segments.size() <= index) {
            throw BusinessException.badRequest("缺少路径参数");
        }
        try {
            return Long.parseLong(segments.get(index));
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("路径参数必须是数字");
        }
    }

    protected User currentUser(HttpServletRequest request) {
        return (User) request.getAttribute(AuthFilter.CURRENT_USER);
    }

    protected User requireUser(HttpServletRequest request) {
        User user = currentUser(request);
        if (user == null) {
            throw BusinessException.unauthorized("请先登录");
        }
        return user;
    }

    protected boolean isAdmin(HttpServletRequest request) {
        User user = currentUser(request);
        return user != null && user.isAdmin();
    }

    protected String clientIp(HttpServletRequest request) {
        return RequestUtil.clientIp(request);
    }

    protected void writeHtml(HttpServletResponse response, int status, String html) throws IOException {
        WebUtil.writeHtml(response, status, html);
    }
}
