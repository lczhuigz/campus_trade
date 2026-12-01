package com.campus.trade.util;

import com.campus.trade.common.BusinessException;

import java.math.BigDecimal;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 请求参数校验工具。所有校验失败均抛出 400 业务异常。
 */
public final class ValidateUtil {

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern PASSWORD = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)[\\x21-\\x7E]{8,32}$");

    public static final Set<String> CONDITIONS = Set.of("NEW", "LIKE_NEW", "GOOD", "FAIR");
    public static final Set<String> ITEM_STATUS = Set.of("ON_SALE", "SOLD", "OFF_SHELF");
    public static final Set<String> AUDIT_STATUS = Set.of("PENDING", "APPROVED", "REJECTED");
    public static final Set<String> USER_STATUS = Set.of("ACTIVE", "DISABLED");
    public static final Set<String> ROLES = Set.of("USER", "ADMIN");

    private ValidateUtil() {
    }

    public static String required(String value, String field, int maxLength) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            throw BusinessException.badRequest(field + "不能为空");
        }
        if (text.length() > maxLength) {
            throw BusinessException.badRequest(field + "长度不能超过 " + maxLength + " 个字符");
        }
        return text;
    }

    public static String optional(String value, String field, int maxLength) {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        if (text.isEmpty()) {
            return null;
        }
        if (text.length() > maxLength) {
            throw BusinessException.badRequest(field + "长度不能超过 " + maxLength + " 个字符");
        }
        return text;
    }

    public static String email(String value) {
        String email = required(value, "邮箱", 120).toLowerCase();
        if (!EMAIL.matcher(email).matches()) {
            throw BusinessException.badRequest("邮箱格式不正确");
        }
        return email;
    }

    public static String password(String value, String field) {
        if (value == null || !PASSWORD.matcher(value).matches()) {
            throw BusinessException.badRequest(field + "需为 8-32 位，且同时包含字母和数字");
        }
        return value;
    }

    public static String nickname(String value) {
        String nickname = required(value, "昵称", 20);
        if (nickname.length() < 2) {
            throw BusinessException.badRequest("昵称长度不能少于 2 个字符");
        }
        return nickname;
    }

    public static String phone(String value) {
        String phone = optional(value, "手机号", 20);
        if (phone != null && !PHONE.matcher(phone).matches()) {
            throw BusinessException.badRequest("手机号格式不正确");
        }
        return phone;
    }

    public static BigDecimal price(BigDecimal value, String field) {
        if (value == null) {
            throw BusinessException.badRequest(field + "不能为空");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest(field + "必须大于 0");
        }
        if (value.compareTo(new BigDecimal("999999.99")) > 0) {
            throw BusinessException.badRequest(field + "不能超过 999999.99");
        }
        if (value.scale() > 2) {
            throw BusinessException.badRequest(field + "最多保留两位小数");
        }
        return value;
    }

    public static String oneOf(String value, Set<String> allowed, String field) {
        if (value == null || !allowed.contains(value)) {
            throw BusinessException.badRequest(field + "取值不合法");
        }
        return value;
    }

    public static int page(Integer page) {
        if (page == null || page < 1) {
            return 1;
        }
        return Math.min(page, 10_000);
    }

    public static int size(Integer size) {
        if (size == null || size < 1) {
            return 12;
        }
        return Math.min(size, 50);
    }

    public static long id(Long id, String field) {
        if (id == null || id <= 0) {
            throw BusinessException.badRequest(field + "不合法");
        }
        return id;
    }

    public static String imageUrl(String value, String field) {
        String url = optional(value, field, 255);
        if (url == null) {
            return null;
        }
        boolean safe = url.startsWith("/uploads/") || url.startsWith("/assets/")
                || url.startsWith("https://") || url.startsWith("http://");
        if (!safe || url.contains("..")) {
            throw BusinessException.badRequest(field + "地址不合法");
        }
        return url;
    }
}
