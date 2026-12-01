package com.campus.trade.dto;

/**
 * 管理后台近 7 天趋势点。
 */
public record TrendPoint(String date, long items, long users) {
}
