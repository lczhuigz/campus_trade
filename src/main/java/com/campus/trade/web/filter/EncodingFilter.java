package com.campus.trade.web.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import java.io.IOException;

/**
 * 统一请求体 UTF-8 编码。
 *
 * <p>响应编码由各响应类型自行声明：JSON / HTML 在 WebUtil 中设置，
 * 图片等二进制响应不设置 charset，避免 Content-Type 被追加 ";charset=UTF-8"。</p>
 */
public class EncodingFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        chain.doFilter(request, response);
    }
}
