package com.campus.trade.service;

import com.campus.trade.common.BusinessException;
import com.campus.trade.config.AppConfig;
import com.campus.trade.config.Db;
import com.campus.trade.dao.ThirdPartyAccountDao;
import com.campus.trade.dto.OAuthBindResult;
import com.campus.trade.model.ThirdPartyAccount;
import com.campus.trade.util.JsonUtil;
import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 微信 / QQ 第三方账号绑定。
 *
 * <p>只有在 application.properties 中配置了对应平台的 app-id / app-secret 后才会启用；
 * 未配置时接口返回 503，前端展示为“未配置”。绑定采用 OAuth2 授权码模式，
 * state 与当前登录用户绑定，有效期 10 分钟，防止 CSRF。</p>
 */
public final class OAuthService {

    private static final String WECHAT = "WECHAT";
    private static final String QQ = "QQ";
    private static final long STATE_TTL_SECONDS = 600;

    private static final Map<String, StateEntry> STATES = new ConcurrentHashMap<>();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private static final ThirdPartyAccountDao ACCOUNT_DAO = new ThirdPartyAccountDao();

    private OAuthService() {
    }

    public static String providerName(String provider) {
        return switch (provider) {
            case WECHAT -> "微信";
            case QQ -> "QQ";
            default -> provider;
        };
    }

    public static String normalize(String provider) {
        if (provider == null) {
            throw BusinessException.badRequest("第三方平台不能为空");
        }
        return switch (provider.toLowerCase()) {
            case "wechat", "weixin" -> WECHAT;
            case "qq" -> QQ;
            default -> throw BusinessException.badRequest("不支持的第三方平台");
        };
    }

    public static boolean isConfigured(String provider) {
        String key = provider.equals(WECHAT) ? "wechat" : "qq";
        return !isBlank(AppConfig.get("oauth." + key + ".app-id"))
                && !isBlank(AppConfig.get("oauth." + key + ".app-secret"));
    }

    public static String authorizeUrl(long userId, String provider) {
        if (!isConfigured(provider)) {
            throw BusinessException.serviceUnavailable(providerName(provider) + "绑定未配置，请联系管理员");
        }
        String state = UUID.randomUUID().toString().replace("-", "");
        STATES.put(state, new StateEntry(userId, provider, Instant.now().plusSeconds(STATE_TTL_SECONDS)));

        String key = provider.equals(WECHAT) ? "wechat" : "qq";
        String appId = AppConfig.getRequired("oauth." + key + ".app-id");
        String redirect = URLEncoder.encode(AppConfig.getRequired("oauth." + key + ".redirect-uri"),
                StandardCharsets.UTF_8);
        if (provider.equals(WECHAT)) {
            return "https://open.weixin.qq.com/connect/qrconnect?appid=" + appId
                    + "&redirect_uri=" + redirect
                    + "&response_type=code&scope=snsapi_login&state=" + state + "#wechat_redirect";
        }
        return "https://graph.qq.com/oauth2.0/authorize?response_type=code&client_id=" + appId
                + "&redirect_uri=" + redirect + "&state=" + state;
    }

    public static OAuthBindResult handleCallback(String provider, String code, String state) {
        if (isBlank(code) || isBlank(state)) {
            throw BusinessException.badRequest("授权回调参数缺失");
        }
        StateEntry entry = STATES.remove(state);
        if (entry == null || entry.expiresAt().isBefore(Instant.now()) || !entry.provider().equals(provider)) {
            throw BusinessException.badRequest("授权状态已失效，请重新发起绑定");
        }
        ProviderProfile profile = provider.equals(WECHAT) ? wechatProfile(code) : qqProfile(code);

        ThirdPartyAccount existing = Db.withConnection(conn ->
                ACCOUNT_DAO.findByProviderAndOpenId(conn, provider, profile.openId()));
        if (existing != null && existing.getUserId() != entry.userId()) {
            throw BusinessException.conflict("该" + providerName(provider) + "账号已绑定其他用户");
        }
        Db.inTransaction(conn -> {
            ACCOUNT_DAO.delete(conn, entry.userId(), provider);
            ThirdPartyAccount account = new ThirdPartyAccount();
            account.setUserId(entry.userId());
            account.setProvider(provider);
            account.setOpenId(profile.openId());
            account.setUnionId(profile.unionId());
            account.setNickname(profile.nickname());
            account.setAvatar(profile.avatar());
            ACCOUNT_DAO.insert(conn, account);
            return null;
        });
        return new OAuthBindResult(providerName(provider), profile.nickname());
    }

    private static ProviderProfile wechatProfile(String code) {
        String key = "wechat";
        String tokenUrl = "https://api.weixin.qq.com/sns/oauth2/access_token?appid="
                + AppConfig.getRequired("oauth." + key + ".app-id")
                + "&secret=" + AppConfig.getRequired("oauth." + key + ".app-secret")
                + "&code=" + url(code) + "&grant_type=authorization_code";
        JsonNode token = readJson(get(tokenUrl));
        ensureNoProviderError(token, "微信");
        String accessToken = token.path("access_token").asText();
        String openId = token.path("openid").asText();
        String unionId = token.hasNonNull("unionid") ? token.get("unionid").asText() : null;

        JsonNode info = readJson(get("https://api.weixin.qq.com/sns/userinfo?access_token="
                + url(accessToken) + "&openid=" + url(openId) + "&lang=zh_CN"));
        ensureNoProviderError(info, "微信");
        return new ProviderProfile(openId, unionId,
                info.path("nickname").asText("微信用户"), info.path("headimgurl").asText(null));
    }

    private static ProviderProfile qqProfile(String code) {
        String key = "qq";
        String redirect = AppConfig.getRequired("oauth." + key + ".redirect-uri");
        String tokenUrl = "https://graph.qq.com/oauth2.0/token?grant_type=authorization_code"
                + "&client_id=" + AppConfig.getRequired("oauth." + key + ".app-id")
                + "&client_secret=" + AppConfig.getRequired("oauth." + key + ".app-secret")
                + "&code=" + url(code) + "&redirect_uri=" + url(redirect) + "&fmt=json";
        JsonNode token = readJson(get(tokenUrl));
        String accessToken = token.path("access_token").asText();
        if (isBlank(accessToken)) {
            throw BusinessException.badRequest("QQ 授权失败: " + token.toString());
        }
        JsonNode me = readJson(get("https://graph.qq.com/oauth2.0/me?access_token=" + url(accessToken) + "&fmt=json"));
        String openId = me.path("openid").asText();
        if (isBlank(openId)) {
            throw BusinessException.badRequest("QQ 授权失败：未获取到 openid");
        }
        JsonNode info = readJson(get("https://graph.qq.com/user/get_user_info?access_token=" + url(accessToken)
                + "&oauth_consumer_key=" + url(AppConfig.getRequired("oauth." + key + ".app-id"))
                + "&openid=" + url(openId) + "&fmt=json"));
        return new ProviderProfile(openId, null,
                info.path("nickname").asText("QQ 用户"), info.path("figureurl_qq_2").asText(null));
    }

    private static String get(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw BusinessException.serviceUnavailable("第三方服务暂不可用（HTTP " + response.statusCode() + "）");
            }
            return response.body();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw BusinessException.serviceUnavailable("连接第三方服务失败: " + e.getMessage());
        }
    }

    private static JsonNode readJson(String body) {
        try {
            return JsonUtil.MAPPER.readTree(body);
        } catch (Exception e) {
            throw BusinessException.serviceUnavailable("第三方服务返回数据异常");
        }
    }

    private static void ensureNoProviderError(JsonNode node, String provider) {
        int errcode = node.path("errcode").asInt(0);
        if (errcode != 0) {
            throw BusinessException.badRequest(provider + "授权失败: " + node.path("errmsg").asText("未知错误"));
        }
    }

    private static String url(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private record StateEntry(long userId, String provider, Instant expiresAt) {
    }

    private record ProviderProfile(String openId, String unionId, String nickname, String avatar) {
    }
}
