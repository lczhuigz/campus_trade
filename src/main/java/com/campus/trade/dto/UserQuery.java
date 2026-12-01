package com.campus.trade.dto;

public record UserQuery(String keyword, String status, String role, Integer page, Integer size) {
}
