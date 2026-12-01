package com.campus.trade.dto;

/**
 * purpose 取 REGISTER 或 RESET。
 */
public record EmailCodeRequest(String email, String purpose) {
}
