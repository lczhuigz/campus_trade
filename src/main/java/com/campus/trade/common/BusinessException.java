package com.campus.trade.common;

/**
 * 业务异常：由控制器统一捕获并转换为 JSON 错误响应。
 */
public class BusinessException extends RuntimeException {

    private final int status;

    public BusinessException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public static BusinessException badRequest(String message) {
        return new BusinessException(400, message);
    }

    public static BusinessException unauthorized(String message) {
        return new BusinessException(401, message);
    }

    public static BusinessException forbidden(String message) {
        return new BusinessException(403, message);
    }

    public static BusinessException notFound(String message) {
        return new BusinessException(404, message);
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(409, message);
    }

    public static BusinessException tooManyRequests(String message) {
        return new BusinessException(429, message);
    }

    public static BusinessException serviceUnavailable(String message) {
        return new BusinessException(503, message);
    }
}
