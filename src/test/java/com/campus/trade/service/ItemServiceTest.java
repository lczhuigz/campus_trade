package com.campus.trade.service;

import com.campus.trade.TestDatabase;
import com.campus.trade.TestFixtures;
import com.campus.trade.common.BusinessException;
import com.campus.trade.common.PageResult;
import com.campus.trade.dto.AuditRequest;
import com.campus.trade.dto.FavoriteResult;
import com.campus.trade.dto.ItemQuery;
import com.campus.trade.dto.ItemRequest;
import com.campus.trade.model.Category;
import com.campus.trade.model.Item;
import com.campus.trade.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemServiceTest {

    private ItemService itemService;
    private FavoriteService favoriteService;
    private User seller;
    private User buyer;
    private User admin;
    private Category category;

    @BeforeEach
    void setUp() {
        TestDatabase.reset();
        itemService = new ItemService();
        favoriteService = new FavoriteService();
        seller = TestFixtures.user("seller@campus.local", "卖家", "USER");
        buyer = TestFixtures.user("buyer@campus.local", "买家", "USER");
        admin = TestFixtures.user("admin@campus.local", "管理员", "ADMIN");
        category = TestFixtures.category("数码电子");
    }

    @Test
    void publishShouldStartAsPendingAndBeVisibleOnlyAfterApproval() {
        Item item = itemService.create(seller.getId(), request("九成新 iPad 平板", "1280.00"));
        assertEquals("PENDING", item.getAuditStatus());
        assertEquals("ON_SALE", item.getStatus());
        assertEquals(1, item.getImages().size());

        PageResult<Item> publicResult = itemService.search(query(null), null);
        assertEquals(0, publicResult.getTotal(), "未审核物品不应出现在公开列表");

        PageResult<Item> adminResult = itemService.adminSearch(query("PENDING"));
        assertEquals(1, adminResult.getTotal());

        itemService.audit(admin.getId(), item.getId(), new AuditRequest("APPROVED", null), "127.0.0.1");
        PageResult<Item> approved = itemService.search(query(null), null);
        assertEquals(1, approved.getTotal());
        assertEquals("APPROVED", approved.getList().get(0).getAuditStatus());
    }

    @Test
    void searchShouldSupportKeywordCategoryAndPriceFilters() {
        Item item = publishAndApprove("索尼降噪耳机 WH-1000XM4", "899.00", category.getId());
        Item second = itemService.create(seller.getId(), request("高等数学教材 第七版", "25.00"));
        itemService.audit(admin.getId(), second.getId(), new AuditRequest("APPROVED", null), "127.0.0.1");

        ItemQuery keywordQuery = new ItemQuery("降噪", null, null, null, null, null,
                "latest", 1, 12, null, null, null);
        assertEquals(1, itemService.search(keywordQuery, null).getTotal());
        assertEquals(2, itemService.search(query(null), null).getTotal());

        ItemQuery priceQuery = new ItemQuery(null, null, new BigDecimal("500"), new BigDecimal("1000"),
                null, null, "price_asc", 1, 12, null, null, null);
        PageResult<Item> priceResult = itemService.search(priceQuery, null);
        assertEquals(1, priceResult.getTotal());
        assertEquals(item.getId(), priceResult.getList().get(0).getId());
    }

    @Test
    void detailShouldIncreaseViewAndShowFavoriteState() {
        Item item = publishAndApprove("机械键盘 87 键", "260.00", category.getId());

        Item detail = itemService.detail(item.getId(), buyer.getId(), false);
        assertEquals(1, detail.getViewCount());
        assertFalse(detail.getFavorited());

        FavoriteResult favorite = favoriteService.add(buyer.getId(), item.getId());
        assertTrue(favorite.favorited());
        assertEquals(1, favorite.favoriteCount());

        Item again = itemService.detail(item.getId(), buyer.getId(), false);
        assertTrue(again.getFavorited());
        assertEquals(2, again.getViewCount());
        assertEquals(1, favoriteService.list(buyer.getId(), 1, 10).getTotal());
    }

    @Test
    void sellerCannotFavoriteOwnItemAndOthersCannotEdit() {
        Item item = publishAndApprove("宿舍折叠桌", "60.00", category.getId());

        BusinessException own = assertThrows(BusinessException.class,
                () -> favoriteService.add(seller.getId(), item.getId()));
        assertEquals(400, own.getStatus());

        BusinessException forbidden = assertThrows(BusinessException.class,
                () -> itemService.update(buyer.getId(), false, item.getId(), request("被篡改的标题", "1.00")));
        assertEquals(403, forbidden.getStatus());
    }

    @Test
    void editShouldResetAuditAndBlockUnapprovedRelisting() {
        Item item = publishAndApprove("罗技无线鼠标", "180.00", category.getId());

        Item updated = itemService.update(seller.getId(), false, item.getId(),
                request("罗技无线鼠标 全新", "200.00"));
        assertEquals("PENDING", updated.getAuditStatus());
        assertEquals("罗技无线鼠标 全新", updated.getTitle());

        BusinessException relist = assertThrows(BusinessException.class,
                () -> itemService.changeStatus(seller.getId(), false, item.getId(), "ON_SALE", "127.0.0.1"));
        assertEquals(409, relist.getStatus());
    }

    @Test
    void statusAndDeleteShouldRespectOwnership() {
        Item item = publishAndApprove("小米充电宝 20000mAh", "85.00", category.getId());

        Item sold = itemService.changeStatus(seller.getId(), false, item.getId(), "SOLD", "127.0.0.1");
        assertEquals("SOLD", sold.getStatus());

        BusinessException deleteByBuyer = assertThrows(BusinessException.class,
                () -> itemService.delete(buyer.getId(), false, item.getId(), "127.0.0.1"));
        assertEquals(403, deleteByBuyer.getStatus());

        itemService.delete(seller.getId(), false, item.getId(), "127.0.0.1");
        BusinessException missing = assertThrows(BusinessException.class,
                () -> itemService.detail(item.getId(), null, false));
        assertEquals(404, missing.getStatus());
    }

    @Test
    void adminShouldBeAbleToRejectWithRemark() {
        Item item = itemService.create(seller.getId(), request("无实拍图的物品", "10.00"));
        Item rejected = itemService.audit(admin.getId(), item.getId(),
                new AuditRequest("REJECTED", "请补充实拍图"), "127.0.0.1");
        assertEquals("REJECTED", rejected.getAuditStatus());
        assertEquals("请补充实拍图", rejected.getAuditRemark());

        assertThrows(BusinessException.class, () -> itemService.audit(admin.getId(), item.getId(),
                new AuditRequest("REJECTED", null), "127.0.0.1"));
    }

    private Item publishAndApprove(String title, String price, long categoryId) {
        Item item = itemService.create(seller.getId(), request(title, price, categoryId));
        itemService.audit(admin.getId(), item.getId(), new AuditRequest("APPROVED", null), "127.0.0.1");
        assertNotNull(item.getId());
        return itemService.detail(item.getId(), seller.getId(), false);
    }

    private ItemRequest request(String title, String price) {
        return request(title, price, category.getId());
    }

    private ItemRequest request(String title, String price, long categoryId) {
        return new ItemRequest(title, "这是一段足够长的物品描述，用于测试发布与编辑流程。", categoryId,
                new BigDecimal(price), new BigDecimal("999.00"), "GOOD", "东校区", "图书馆门口",
                "/assets/covers/book.svg", List.of("/assets/covers/book.svg"));
    }

    private ItemQuery query(String auditStatus) {
        return new ItemQuery(null, null, null, null, null, null, "latest", 1, 12, null, auditStatus, null);
    }
}
