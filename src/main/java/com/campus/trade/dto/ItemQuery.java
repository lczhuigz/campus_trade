package com.campus.trade.dto;

import java.math.BigDecimal;

/**
 * 物品查询条件。公共列表只使用前 9 个字段，后台 / 我的发布复用 status、auditStatus、userId。
 */
public record ItemQuery(String keyword,
                        Long categoryId,
                        BigDecimal minPrice,
                        BigDecimal maxPrice,
                        String condition,
                        String campus,
                        String sort,
                        Integer page,
                        Integer size,
                        String status,
                        String auditStatus,
                        Long userId) {
}
