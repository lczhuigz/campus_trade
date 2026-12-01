package com.campus.trade.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 发布 / 编辑物品请求。
 */
public record ItemRequest(String title,
                          String description,
                          Long categoryId,
                          BigDecimal price,
                          BigDecimal originalPrice,
                          String conditionLevel,
                          String campus,
                          String location,
                          String coverImage,
                          List<String> images) {
}
