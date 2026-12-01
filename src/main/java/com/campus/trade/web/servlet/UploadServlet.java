package com.campus.trade.web.servlet;

import com.campus.trade.common.BusinessException;
import com.campus.trade.dto.UploadResult;
import com.campus.trade.util.UploadUtil;
import com.campus.trade.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * 图片上传接口：/api/upload（multipart/form-data，字段名 file）。
 */
@WebServlet("/api/upload")
@MultipartConfig(maxFileSize = 5L * 1024 * 1024, maxRequestSize = 6L * 1024 * 1024, fileSizeThreshold = 1024 * 1024)
public class UploadServlet extends BaseServlet {

    @Override
    protected Object handlePost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        requireUser(request);
        String contentType = request.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("multipart/")) {
            throw BusinessException.badRequest("请使用 multipart/form-data 上传图片");
        }
        Part part;
        try {
            part = request.getPart("file");
        } catch (ServletException | IllegalStateException e) {
            throw BusinessException.badRequest("上传文件过大或格式不正确");
        }
        if (part == null || part.getSize() <= 0) {
            throw BusinessException.badRequest("请选择要上传的图片");
        }
        if (part.getSize() > UploadUtil.maxSizeBytes()) {
            throw BusinessException.badRequest("图片不能超过 "
                    + (UploadUtil.maxSizeBytes() / 1024 / 1024) + "MB");
        }
        String ext = UploadUtil.extension(part.getSubmittedFileName());
        if (!UploadUtil.allowedExtensions().contains(ext)) {
            throw BusinessException.badRequest("仅支持 " + String.join(" / ", UploadUtil.allowedExtensions()) + " 格式");
        }
        String fileContentType = part.getContentType();
        if (fileContentType != null && !fileContentType.toLowerCase().startsWith("image/")) {
            throw BusinessException.badRequest("只能上传图片文件");
        }

        Path root = UploadUtil.root();
        Files.createDirectories(root);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path target = root.resolve(filename).normalize();
        if (!target.startsWith(root)) {
            throw BusinessException.badRequest("文件名不合法");
        }
        try (InputStream in = part.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return new UploadResult("/uploads/" + filename);
    }
}
