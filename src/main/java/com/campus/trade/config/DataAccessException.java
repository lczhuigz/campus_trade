package com.campus.trade.config;

/**
 * 数据访问异常：把受检 SQLException 收敛为运行时异常，避免 Service 层到处 catch。
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
