package com.campus.trade.dto;

public record PasswordChangeRequest(String oldPassword, String newPassword) {
}
