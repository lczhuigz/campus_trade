package com.campus.trade.dto;

/**
 * 注册请求。code 为可选的邮箱验证码。
 */
public record RegisterRequest(String email, String password, String nickname, String code) {
}
