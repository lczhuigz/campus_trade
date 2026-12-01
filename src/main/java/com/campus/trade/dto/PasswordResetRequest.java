package com.campus.trade.dto;

public record PasswordResetRequest(String email, String code, String newPassword) {
}
