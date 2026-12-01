package com.campus.trade.dto;

/**
 * 邮箱验证码发送结果。devCode 仅在开发模式（app.mail.dev-mode=true）返回。
 */
public record EmailCodeResult(boolean sent, String devCode, int expireMinutes) {
}
