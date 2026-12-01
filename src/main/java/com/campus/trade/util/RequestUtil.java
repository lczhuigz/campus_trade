package com.campus.trade.util;

import com.campus.trade.common.BusinessException;
import jakarta.servlet.http.HttpServletRequest;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 原生 Servlet 请求参数读取工具。
 */
public final class RequestUtil {

    private static final int MAX_BODY_CHARS = 1_000_000;

    private RequestUtil() {
    }

    public static String readBody(HttpServletRequest request) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            char[] buffer = new char[2048];
            int len;
            while ((len = reader.read(buffer)) != -1) {
                sb.append(buffer, 0, len);
                if (sb.length() > MAX_BODY_CHARS) {
                    throw BusinessException.badRequest("请求体过大");
                }
            }
        } catch (IOException e) {
            throw BusinessException.badRequest("读取请求体失败");
        }
        return sb.toString();
    }

    public static <T> T readJson(HttpServletRequest request, Class<T> type) {
        return JsonUtil.fromJson(readBody(request), type);
    }

    public static String param(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static Integer intParam(HttpServletRequest request, String name, Integer defaultValue) {
        String value = param(request, name);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("参数 " + name + " 必须是整数");
        }
    }

    public static Long longParam(HttpServletRequest request, String name) {
        String value = param(request, name);
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("参数 " + name + " 必须是整数");
        }
    }

    public static BigDecimal decimalParam(HttpServletRequest request, String name) {
        String value = param(request, name);
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("参数 " + name + " 必须是数字");
        }
    }

    /**
     * 返回 pathInfo 拆分后的片段，例如 /api/items/12 -&gt; ["12"]。
     */
    public static List<String> segments(HttpServletRequest request) {
        String path = request.getPathInfo();
        List<String> segments = new ArrayList<>();
        if (path == null || path.isBlank() || "/".equals(path)) {
            return segments;
        }
        for (String part : path.split("/")) {
            if (!part.isBlank()) {
                segments.add(part);
            }
        }
        return segments;
    }

    public static String bearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null) {
            return null;
        }
        String trimmed = header.trim();
        if (trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = trimmed.substring(7).trim();
            return token.isEmpty() ? null : token;
        }
        return null;
    }

    public static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
