package com.campus.trade.service;

import com.campus.trade.common.BusinessException;
import com.campus.trade.common.PageResult;
import com.campus.trade.config.Db;
import com.campus.trade.dao.FavoriteDao;
import com.campus.trade.dao.ItemDao;
import com.campus.trade.dto.FavoriteResult;
import com.campus.trade.model.Item;
import com.campus.trade.util.ValidateUtil;

import java.util.List;

/**
 * 收藏业务。
 */
public class FavoriteService {

    private final FavoriteDao favoriteDao = new FavoriteDao();
    private final ItemDao itemDao = new ItemDao();

    public FavoriteResult add(long userId, long itemId) {
        return Db.inTransaction(conn -> {
            Item item = itemDao.findById(conn, itemId);
            if (item == null || !"APPROVED".equals(item.getAuditStatus()) || !"ON_SALE".equals(item.getStatus())) {
                throw BusinessException.notFound("物品不存在或已下架");
            }
            if (item.getUserId().equals(userId)) {
                throw BusinessException.badRequest("不能收藏自己发布的物品");
            }
            favoriteDao.insert(conn, userId, itemId);
            itemDao.refreshFavoriteCount(conn, itemId);
            return new FavoriteResult(true, (int) favoriteDao.countByItem(conn, itemId));
        });
    }

    public FavoriteResult remove(long userId, long itemId) {
        return Db.inTransaction(conn -> {
            favoriteDao.delete(conn, userId, itemId);
            itemDao.refreshFavoriteCount(conn, itemId);
            return new FavoriteResult(false, (int) favoriteDao.countByItem(conn, itemId));
        });
    }

    public PageResult<Item> list(long userId, Integer pageParam, Integer sizeParam) {
        int page = ValidateUtil.page(pageParam);
        int size = ValidateUtil.size(sizeParam);
        return Db.withConnection(conn -> {
            long total = favoriteDao.countByUser(conn, userId);
            List<Item> items = total == 0 ? List.of() : favoriteDao.findItems(conn, userId, page, size);
            for (Item item : items) {
                item.setFavorited(true);
            }
            return PageResult.of(items, total, page, size);
        });
    }

    public FavoriteResult status(long userId, long itemId) {
        return Db.withConnection(conn -> new FavoriteResult(
                favoriteDao.exists(conn, userId, itemId),
                (int) favoriteDao.countByItem(conn, itemId)));
    }
}
