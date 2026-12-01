package com.campus.trade.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.campus.trade.common.BusinessException;
import com.campus.trade.config.AppConfig;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * JWT 签发与校验（HS256）。
 */
public final class JwtUtil {

    private static final String SECRET = AppConfig.get("app.jwt.secret",
            "campus-trade-dev-secret-change-me-9f2c7a1e4b6d8f0a");
    private static final String ISSUER = AppConfig.get("app.jwt.issuer", "campus-trade");
    private static final Algorithm ALGORITHM = Algorithm.HMAC256(SECRET);
    private static final long EXPIRE_HOURS = AppConfig.getLong("app.jwt.expire-hours", 168);

    private JwtUtil() {
    }

    public static String generate(long userId, String role) {
        Instant now = Instant.now();
        return JWT.create()
                .withIssuer(ISSUER)
                .withSubject(String.valueOf(userId))
                .withClaim("role", role)
                .withIssuedAt(now)
                .withExpiresAt(now.plus(EXPIRE_HOURS, ChronoUnit.HOURS))
                .sign(ALGORITHM);
    }

    /**
     * 校验 token 并返回解码结果；无效或过期抛出 401。
     */
    public static DecodedJWT verify(String token) {
        try {
            return JWT.require(ALGORITHM)
                    .withIssuer(ISSUER)
                    .build()
                    .verify(token);
        } catch (JWTVerificationException | IllegalArgumentException e) {
            throw BusinessException.unauthorized("登录状态已失效，请重新登录");
        }
    }

    public static long userId(DecodedJWT jwt) {
        try {
            return Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw BusinessException.unauthorized("登录状态无效，请重新登录");
        }
    }
}
