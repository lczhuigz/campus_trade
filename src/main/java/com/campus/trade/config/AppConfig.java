package com.campus.trade.config;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 应用配置读取器。
 *
 * <p>读取 classpath 下的 application.properties，并按以下优先级覆盖：
 * JVM 系统属性 &gt; 环境变量 &gt; 配置文件。环境变量名为 key 转大写、点号替换为下划线，
 * 例如 db.url 对应 DB_URL。</p>
 */
public final class AppConfig {

    private static final Properties PROPS = new Properties();
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^}]+)}");

    static {
        try (InputStream in = AppConfig.class.getResourceAsStream("/application.properties")) {
            if (in != null) {
                PROPS.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            throw new IllegalStateException("读取 application.properties 失败", e);
        }
    }

    private AppConfig() {
    }

    public static String get(String key) {
        return get(key, null);
    }

    public static String get(String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null) {
            value = System.getenv(envName(key));
        }
        if (value == null) {
            value = PROPS.getProperty(key);
        }
        if (value == null) {
            return defaultValue;
        }
        return resolve(value.trim());
    }

    public static String getRequired(String key) {
        String value = get(key);
        if (isBlank(value)) {
            throw new IllegalStateException("缺少必需配置项: " + key);
        }
        return value;
    }

    public static int getInt(String key, int defaultValue) {
        String value = get(key);
        if (isBlank(value)) {
            return defaultValue;
        }
        return Integer.parseInt(value);
    }

    public static long getLong(String key, long defaultValue) {
        String value = get(key);
        if (isBlank(value)) {
            return defaultValue;
        }
        return Long.parseLong(value);
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key);
        if (isBlank(value)) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value);
    }

    /**
     * 解析 ${catalina.base} 一类的占位符，最多递归 5 层。
     */
    private static String resolve(String value) {
        String result = value;
        for (int i = 0; i < 5; i++) {
            Matcher matcher = PLACEHOLDER.matcher(result);
            if (!matcher.find()) {
                break;
            }
            StringBuffer sb = new StringBuffer();
            do {
                String name = matcher.group(1);
                String replacement = System.getProperty(name);
                if (isBlank(replacement)) {
                    replacement = System.getenv(name);
                }
                if (isBlank(replacement)) {
                    if ("catalina.base".equals(name)) {
                        replacement = System.getProperty("user.dir");
                    } else if ("catalina.home".equals(name)) {
                        replacement = System.getProperty("user.dir");
                    } else {
                        replacement = matcher.group(0);
                    }
                }
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            } while (matcher.find());
            matcher.appendTail(sb);
            String next = sb.toString();
            if (next.equals(result)) {
                break;
            }
            result = next;
        }
        return result;
    }

    private static String envName(String key) {
        return key.toUpperCase(Locale.ROOT).replace('.', '_').replace('-', '_');
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
