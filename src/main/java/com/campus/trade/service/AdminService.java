package com.campus.trade.service;

import com.campus.trade.common.PageResult;
import com.campus.trade.config.Db;
import com.campus.trade.dao.AuditLogDao;
import com.campus.trade.dao.FavoriteDao;
import com.campus.trade.dao.ItemDao;
import com.campus.trade.dao.UserDao;
import com.campus.trade.dto.DashboardStats;
import com.campus.trade.dto.NameCount;
import com.campus.trade.dto.TrendPoint;
import com.campus.trade.model.AuditLog;
import com.campus.trade.util.ValidateUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 管理后台统计与操作日志。
 */
public class AdminService {

    private final UserDao userDao = new UserDao();
    private final ItemDao itemDao = new ItemDao();
    private final FavoriteDao favoriteDao = new FavoriteDao();
    private final AuditLogDao auditLogDao = new AuditLogDao();

    public DashboardStats dashboard() {
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime weekStart = today.minusDays(6).atStartOfDay();

        return Db.withConnection(conn -> {
            long userTotal = userDao.countAll(conn);
            long userActive = userDao.countByStatus(conn, "ACTIVE");
            long userToday = userDao.countCreatedSince(conn, todayStart);
            long itemTotal = itemDao.countAll(conn);
            long itemOnSale = itemDao.countOnline(conn);
            long itemPending = itemDao.countByAudit(conn, "PENDING");
            long itemToday = itemDao.countCreatedSince(conn, todayStart);
            long favoriteTotal = favoriteDao.countAll(conn);

            List<NameCount> categoryStats = itemDao.categoryStats(conn, 8);
            Map<String, Long> itemDaily = itemDao.dailyCreatedSince(conn, weekStart);
            Map<String, Long> userDaily = userDao.dailyCreatedSince(conn, weekStart);

            List<TrendPoint> trend = new ArrayList<>();
            for (int i = 6; i >= 0; i--) {
                String date = today.minusDays(i).toString();
                trend.add(new TrendPoint(date,
                        itemDaily.getOrDefault(date, 0L),
                        userDaily.getOrDefault(date, 0L)));
            }
            return new DashboardStats(userTotal, userActive, userToday, itemTotal, itemOnSale,
                    itemPending, itemToday, favoriteTotal, categoryStats, trend);
        });
    }

    public PageResult<AuditLog> logs(String action, Integer pageParam, Integer sizeParam) {
        int page = ValidateUtil.page(pageParam);
        int size = ValidateUtil.size(sizeParam);
        String normalized = action == null || action.isBlank() ? null : action.trim();
        return Db.withConnection(conn -> {
            long total = auditLogDao.countSearch(conn, normalized);
            List<AuditLog> list = total == 0 ? List.of() : auditLogDao.search(conn, normalized, page, size);
            return PageResult.of(list, total, page, size);
        });
    }
}
