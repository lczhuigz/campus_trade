package com.campus.trade.dto;

import java.time.LocalDateTime;

/**
 * 第三方账号绑定状态视图（不暴露 openId）。
 */
public record OAuthBindingView(String provider,
                               String providerName,
                               boolean configured,
                               boolean bound,
                               String nickname,
                               String avatar,
                               LocalDateTime boundAt) {
}
