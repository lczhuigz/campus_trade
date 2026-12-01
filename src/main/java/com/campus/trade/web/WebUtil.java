package com.campus.trade.web;

import com.campus.trade.util.JsonUtil;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 直接向响应写 JSON / HTML 的底层工具，供 Servlet 与 Filter 共用。
 */
public final class WebUtil {

    private WebUtil() {
    }

    public static void writeJson(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(JsonUtil.toJson(body));
    }

    public static void writeHtml(HttpServletResponse response, int status, String html) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write(html);
        // 主动提交，避免 BaseServlet 在 HTML 之后继续追加 JSON
        response.flushBuffer();
    }
}
