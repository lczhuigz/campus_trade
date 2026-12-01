package com.campus.trade.dto;

import com.campus.trade.model.User;

public record LoginResult(String token, User user) {
}
