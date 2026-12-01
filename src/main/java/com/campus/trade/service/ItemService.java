package com.campus.trade.service;

import com.campus.trade.common.BusinessException;
import com.campus.trade.common.PageResult;
import com.campus.trade.config.Db;
import com.campus.trade.dao.AuditLogDao;
import com.campus.trade.dao.CategoryDao;
import com.campus.trade.dao.FavoriteDao;
import com.campus.trade.dao.ItemDao;
import com.campus.trade.dao.ItemImageDao;
import com.campus.trade.dao.UserDao;
import com.campus.trade.dto.AuditRequest;
import com.campus.trade.dto.ItemQuery;
import com.campus.trade.dto.ItemRequest;
import com.campus.trade.model.Category;
import com.campus.trade.model.Item;
import com.campus.trade.model.User;
import com.campus.trade.util.ValidateUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 二手物品业务：发布、编辑、上下架、搜索、审核。
 */
public class ItemService {

    private static final String DEFAULT_COVER = "/assets/covers/default.svg";
    private static final int MAX_IMAGES = 5;
    private static final Set<String> SORTS = Set.of("latest", "price_asc", "price_desc", "popular");

    private final ItemDao itemDao = new ItemDao();
    private final ItemImageDao itemImageDao = new ItemImageDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final FavoriteDao favoriteDao = new FavoriteDao();
    private final UserDao userDao = new UserDao();
    private final AuditLogDao auditLogDao = new AuditLogDao();

    // ==================== 查询 ====================

    public PageResult<Item> search(ItemQuery query, Long viewerId) {
        ItemQuery normalized = normalize(query, false);
        int page = ValidateUtil.page(normalized.page());
        int size = ValidateUtil.size(normalized.size());
        return Db.withConnection(conn -> {
            long total = itemDao.countSearch(conn, normalized, true);
            List<Item> list = total == 0 ? List.of() : itemDao.search(conn, normalized, true, page, size);
            fillFavorited(conn, list, viewerId);
            return PageResult.of(list, total, page, size);
        });
    }

    public PageResult<Item> mine(long userId, String status, Integer pageParam, Integer sizeParam) {
        int page = ValidateUtil.page(pageParam);
        int size = ValidateUtil.size(sizeParam);
        String normalizedStatus = null;
        if (status != null && !status.isBlank()) {
            normalizedStatus = ValidateUtil.oneOf(status, ValidateUtil.ITEM_STATUS, "物品状态");
        }
        String finalStatus = normalizedStatus;
        return Db.withConnection(conn -> {
            ItemQuery q = new ItemQuery(null, null, null, null, null, null, "latest",
                    page, size, finalStatus, null, userId);
            long total = itemDao.countSearch(conn, q, false);
            List<Item> list = total == 0 ? List.of() : itemDao.search(conn, q, false, page, size);
            return PageResult.of(list, total, page, size);
        });
    }

    public PageResult<Item> adminSearch(ItemQuery query) {
        ItemQuery normalized = normalize(query, true);
        int page = ValidateUtil.page(normalized.page());
        int size = ValidateUtil.size(normalized.size());
        return Db.withConnection(conn -> {
            long total = itemDao.countSearch(conn, normalized, false);
            List<Item> list = total == 0 ? List.of() : itemDao.search(conn, normalized, false, page, size);
            return PageResult.of(list, total, page, size);
        });
    }

    public Item detail(long itemId, Long viewerId, boolean admin) {
        return Db.withConnection(conn -> {
            Item item = itemDao.findById(conn, itemId);
            if (item == null) {
                throw BusinessException.notFound("物品不存在");
            }
            boolean owner = viewerId != null && viewerId.equals(item.getUserId());
            boolean visible = "APPROVED".equals(item.getAuditStatus()) && "ON_SALE".equals(item.getStatus());
            if (!visible && !owner && !admin) {
                throw BusinessException.notFound("物品不存在或已下架");
            }
            item.setImages(itemImageDao.findByItemId(conn, itemId));
            item.setFavorited(viewerId != null && favoriteDao.exists(conn, viewerId, itemId));
            if (visible && !owner) {
                itemDao.incrementView(conn, itemId);
                item.setViewCount(item.getViewCount() + 1);
            }
            return item;
        });
    }

    // ==================== 发布 / 编辑 / 删除 ====================

    public Item create(long userId, ItemRequest request) {
        return Db.inTransaction(conn -> {
            User user = userDao.findById(conn, userId);
            if (user == null) {
                throw BusinessException.unauthorized("账号不存在，请重新登录");
            }
            Prepared prepared = prepare(conn, user, request);
            Item item = new Item();
            item.setUserId(userId);
            item.setCategoryId(prepared.categoryId());
            item.setTitle(prepared.title());
            item.setDescription(prepared.description());
            item.setPrice(prepared.price());
            item.setOriginalPrice(prepared.originalPrice());
            item.setConditionLevel(prepared.conditionLevel());
            item.setCampus(prepared.campus());
            item.setLocation(prepared.location());
            item.setCoverImage(prepared.coverImage());
            item.setStatus("ON_SALE");
            item.setAuditStatus("PENDING");
            itemDao.insert(conn, item);
            saveImages(conn, item.getId(), prepared.images());
            return loadDetail(conn, item.getId());
        });
    }

    public Item update(long operatorId, boolean admin, long itemId, ItemRequest request) {
        return Db.inTransaction(conn -> {
            Item item = itemDao.findById(conn, itemId);
            if (item == null) {
                throw BusinessException.notFound("物品不存在");
            }
            if (!admin && !item.getUserId().equals(operatorId)) {
                throw BusinessException.forbidden("只能编辑自己发布的物品");
            }
            if ("SOLD".equals(item.getStatus())) {
                throw BusinessException.conflict("已售出的物品不能编辑");
            }
            User user = userDao.findById(conn, item.getUserId());
            Prepared prepared = prepare(conn, user, request);
            item.setCategoryId(prepared.categoryId());
            item.setTitle(prepared.title());
            item.setDescription(prepared.description());
            item.setPrice(prepared.price());
            item.setOriginalPrice(prepared.originalPrice());
            item.setConditionLevel(prepared.conditionLevel());
            item.setCampus(prepared.campus());
            item.setLocation(prepared.location());
            item.setCoverImage(prepared.coverImage());
            itemDao.update(conn, item);
            if (request.images() != null) {
                itemImageDao.deleteByItemId(conn, itemId);
                saveImages(conn, itemId, prepared.images());
            }
            if (admin) {
                auditLogDao.insert(conn, operatorId, "ITEM_UPDATE", "ITEM", itemId,
                        "管理员编辑物品：" + item.getTitle(), null);
            }
            return loadDetail(conn, itemId);
        });
    }

    public void delete(long operatorId, boolean admin, long itemId, String ip) {
        Db.inTransaction(conn -> {
            Item item = itemDao.findById(conn, itemId);
            if (item == null) {
                throw BusinessException.notFound("物品不存在");
            }
            if (!admin && !item.getUserId().equals(operatorId)) {
                throw BusinessException.forbidden("只能删除自己发布的物品");
            }
            itemDao.delete(conn, itemId);
            if (admin) {
                auditLogDao.insert(conn, operatorId, "ITEM_DELETE", "ITEM", itemId,
                        "删除物品：" + item.getTitle(), ip);
            }
            return null;
        });
    }

    /**
     * 用户或管理员修改物品状态。管理员可以强制下架 / 上架。
     */
    public Item changeStatus(long operatorId, boolean admin, long itemId, String status, String ip) {
        if (status == null || !ValidateUtil.ITEM_STATUS.contains(status)) {
            throw BusinessException.badRequest("物品状态不合法");
        }
        return Db.inTransaction(conn -> {
            Item item = itemDao.findById(conn, itemId);
            if (item == null) {
                throw BusinessException.notFound("物品不存在");
            }
            if (!admin && !item.getUserId().equals(operatorId)) {
                throw BusinessException.forbidden("只能操作自己发布的物品");
            }
            if ("ON_SALE".equals(status) && !"APPROVED".equals(item.getAuditStatus())) {
                throw BusinessException.conflict("物品审核通过后才能上架");
            }
            itemDao.updateStatus(conn, itemId, status);
            if (admin) {
                auditLogDao.insert(conn, operatorId, "ITEM_STATUS", "ITEM", itemId,
                        "管理员将物品状态改为 " + status + "：" + item.getTitle(), ip);
            }
            return loadDetail(conn, itemId);
        });
    }

    // ==================== 审核 ====================

    public Item audit(long adminId, long itemId, AuditRequest request, String ip) {
        String auditStatus = ValidateUtil.oneOf(request.auditStatus(),
                Set.of("APPROVED", "REJECTED"), "审核结果");
        String remark = ValidateUtil.optional(request.remark(), "审核备注", 200);
        if ("REJECTED".equals(auditStatus) && remark == null) {
            throw BusinessException.badRequest("驳回时必须填写审核备注");
        }
        return Db.inTransaction(conn -> {
            Item item = itemDao.findById(conn, itemId);
            if (item == null) {
                throw BusinessException.notFound("物品不存在");
            }
            itemDao.updateAudit(conn, itemId, auditStatus, remark);
            auditLogDao.insert(conn, adminId, "ITEM_AUDIT", "ITEM", itemId,
                    ("APPROVED".equals(auditStatus) ? "审核通过" : "审核驳回") + "：" + item.getTitle()
                            + (remark == null ? "" : "（" + remark + "）"), ip);
            return loadDetail(conn, itemId);
        });
    }

    // ==================== 内部方法 ====================

    private ItemQuery normalize(ItemQuery query, boolean admin) {
        if (query == null) {
            return new ItemQuery(null, null, null, null, null, null, "latest", 1, 12, null, null, null);
        }
        String keyword = query.keyword() == null ? null : query.keyword().trim();
        if (keyword != null && keyword.length() > 50) {
            throw BusinessException.badRequest("搜索关键词不能超过 50 个字符");
        }
        String condition = null;
        if (query.condition() != null && !query.condition().isBlank()) {
            condition = ValidateUtil.oneOf(query.condition(), ValidateUtil.CONDITIONS, "成色");
        }
        String sort = query.sort() == null || !SORTS.contains(query.sort()) ? "latest" : query.sort();
        if (query.minPrice() != null && query.minPrice().signum() < 0) {
            throw BusinessException.badRequest("最低价格不能为负数");
        }
        if (query.maxPrice() != null && query.maxPrice().signum() < 0) {
            throw BusinessException.badRequest("最高价格不能为负数");
        }
        if (query.minPrice() != null && query.maxPrice() != null
                && query.minPrice().compareTo(query.maxPrice()) > 0) {
            throw BusinessException.badRequest("最低价格不能高于最高价格");
        }
        String status = null;
        if (query.status() != null && !query.status().isBlank()) {
            status = ValidateUtil.oneOf(query.status(), ValidateUtil.ITEM_STATUS, "物品状态");
        }
        String auditStatus = null;
        if (admin && query.auditStatus() != null && !query.auditStatus().isBlank()) {
            auditStatus = ValidateUtil.oneOf(query.auditStatus(), ValidateUtil.AUDIT_STATUS, "审核状态");
        }
        String campus = query.campus() == null ? null : ValidateUtil.optional(query.campus(), "校区", 50);
        Long categoryId = query.categoryId() != null && query.categoryId() > 0 ? query.categoryId() : null;
        return new ItemQuery(keyword, categoryId, query.minPrice(), query.maxPrice(), condition, campus,
                sort, ValidateUtil.page(query.page()), ValidateUtil.size(query.size()),
                status, auditStatus, query.userId());
    }

    private Prepared prepare(Connection conn, User user, ItemRequest request) {
        String title = ValidateUtil.required(request.title(), "标题", 60);
        if (title.length() < 4) {
            throw BusinessException.badRequest("标题至少 4 个字符");
        }
        String description = ValidateUtil.required(request.description(), "描述", 2000);
        if (description.length() < 10) {
            throw BusinessException.badRequest("物品描述至少 10 个字符");
        }
        long categoryId = ValidateUtil.id(request.categoryId(), "分类");
        Category category = categoryDao.findById(conn, categoryId);
        if (category == null || !"ENABLED".equals(category.getStatus())) {
            throw BusinessException.badRequest("所选分类不存在或已停用");
        }
        BigDecimal price = ValidateUtil.price(request.price(), "价格");
        BigDecimal originalPrice = request.originalPrice() == null
                ? null : ValidateUtil.price(request.originalPrice(), "原价");
        String condition = ValidateUtil.oneOf(request.conditionLevel(), ValidateUtil.CONDITIONS, "成色");
        String campus = ValidateUtil.optional(request.campus(), "校区", 50);
        if (campus == null) {
            campus = user.getCampus();
        }
        String location = ValidateUtil.optional(request.location(), "交易地点", 100);

        List<String> images = new ArrayList<>();
        if (request.images() != null) {
            if (request.images().size() > MAX_IMAGES) {
                throw BusinessException.badRequest("最多上传 " + MAX_IMAGES + " 张图片");
            }
            for (String image : request.images()) {
                String url = ValidateUtil.imageUrl(image, "图片");
                if (url != null && !images.contains(url)) {
                    images.add(url);
                }
            }
        }
        String cover = ValidateUtil.imageUrl(request.coverImage(), "封面图");
        if (cover == null && !images.isEmpty()) {
            cover = images.get(0);
        }
        if (cover == null) {
            cover = DEFAULT_COVER;
        }
        return new Prepared(title, description, categoryId, price, originalPrice, condition,
                campus, location, cover, images);
    }

    private void saveImages(Connection conn, long itemId, List<String> images) {
        if (images == null) {
            return;
        }
        for (int i = 0; i < images.size(); i++) {
            itemImageDao.insert(conn, itemId, images.get(i), i);
        }
    }

    private Item loadDetail(Connection conn, long itemId) {
        Item item = itemDao.findById(conn, itemId);
        if (item != null) {
            item.setImages(itemImageDao.findByItemId(conn, itemId));
            item.setFavorited(false);
        }
        return item;
    }

    private void fillFavorited(Connection conn, List<Item> items, Long viewerId) {
        if (viewerId == null || items == null || items.isEmpty()) {
            return;
        }
        List<Long> ids = items.stream().map(Item::getId).toList();
        Set<Long> favorited = favoriteDao.findFavoritedItemIds(conn, viewerId, ids);
        for (Item item : items) {
            item.setFavorited(favorited.contains(item.getId()));
        }
    }

    private record Prepared(String title, String description, long categoryId, BigDecimal price,
                            BigDecimal originalPrice, String conditionLevel, String campus,
                            String location, String coverImage, List<String> images) {
    }
}
