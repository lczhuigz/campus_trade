package com.campus.trade.dto;

import java.util.List;

public record DashboardStats(long userTotal,
                             long userActive,
                             long userToday,
                             long itemTotal,
                             long itemOnSale,
                             long itemPending,
                             long itemToday,
                             long favoriteTotal,
                             List<NameCount> categoryStats,
                             List<TrendPoint> trend) {
}
