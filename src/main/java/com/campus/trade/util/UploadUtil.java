package com.campus.trade.util;

import com.campus.trade.config.AppConfig;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 上传目录与文件类型工具。
 */
public final class UploadUtil {

    private UploadUtil() {
    }

    public static Path root() {
        String dir = AppConfig.get("app.upload.dir",
                System.getProperty("java.io.tmpdir") + "/campus-trade-uploads");
        return Path.of(dir).toAbsolutePath().normalize();
    }

    public static Set<String> allowedExtensions() {
        return Arrays.stream(AppConfig.get("app.upload.allowed-ext", "jpg,jpeg,png,webp,gif").split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public static long maxSizeBytes() {
        return AppConfig.getLong("app.upload.max-size-bytes", 5L * 1024 * 1024);
    }

    public static String extension(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase();
    }
}
