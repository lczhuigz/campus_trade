package com.campus.trade.util;

import com.campus.trade.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidateUtilTest {

    @Test
    void emailShouldBeNormalizedAndValidated() {
        assertEquals("student@campus.edu.cn", ValidateUtil.email("  Student@Campus.edu.cn "));
        assertThrows(BusinessException.class, () -> ValidateUtil.email("not-an-email"));
        assertThrows(BusinessException.class, () -> ValidateUtil.email(null));
    }

    @Test
    void passwordShouldRequireLetterAndDigit() {
        assertEquals("Abc12345", ValidateUtil.password("Abc12345", "密码"));
        assertThrows(BusinessException.class, () -> ValidateUtil.password("12345678", "密码"));
        assertThrows(BusinessException.class, () -> ValidateUtil.password("abcdefgh", "密码"));
        assertThrows(BusinessException.class, () -> ValidateUtil.password("Ab1", "密码"));
    }

    @Test
    void priceShouldRejectInvalidValues() {
        assertEquals(new BigDecimal("19.90"), ValidateUtil.price(new BigDecimal("19.90"), "价格"));
        assertThrows(BusinessException.class, () -> ValidateUtil.price(BigDecimal.ZERO, "价格"));
        assertThrows(BusinessException.class, () -> ValidateUtil.price(new BigDecimal("-1"), "价格"));
        assertThrows(BusinessException.class, () -> ValidateUtil.price(new BigDecimal("1.999"), "价格"));
    }

    @Test
    void paginationShouldBeClamped() {
        assertEquals(1, ValidateUtil.page(null));
        assertEquals(1, ValidateUtil.page(-5));
        assertEquals(12, ValidateUtil.size(null));
        assertEquals(50, ValidateUtil.size(1000));
    }

    @Test
    void imageUrlShouldRejectTraversal() {
        assertEquals("/uploads/a.jpg", ValidateUtil.imageUrl("/uploads/a.jpg", "图片"));
        assertThrows(BusinessException.class, () -> ValidateUtil.imageUrl("../../etc/passwd", "图片"));
        assertThrows(BusinessException.class, () -> ValidateUtil.imageUrl("javascript:alert(1)", "图片"));
    }
}
