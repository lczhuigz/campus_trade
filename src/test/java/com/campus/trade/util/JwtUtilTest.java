package com.campus.trade.util;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.campus.trade.common.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    @Test
    void shouldIssueAndVerifyToken() {
        String token = JwtUtil.generate(42L, "ADMIN");
        DecodedJWT jwt = JwtUtil.verify(token);

        assertEquals(42L, JwtUtil.userId(jwt));
        assertEquals("ADMIN", jwt.getClaim("role").asString());
        assertEquals("campus-trade", jwt.getIssuer());
    }

    @Test
    void shouldRejectTamperedToken() {
        String token = JwtUtil.generate(7L, "USER");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        BusinessException error = assertThrows(BusinessException.class, () -> JwtUtil.verify(tampered));
        assertEquals(401, error.getStatus());
    }

    @Test
    void shouldRejectGarbageToken() {
        assertThrows(BusinessException.class, () -> JwtUtil.verify("not-a-jwt"));
    }
}
