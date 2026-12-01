package com.campus.trade.web.servlet;

import com.campus.trade.common.BusinessException;
import com.campus.trade.model.User;
import com.campus.trade.service.FavoriteService;
import com.campus.trade.util.RequestUtil;
import com.campus.trade.web.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

/**
 * 收藏接口：/api/favorites/*。
 */
@WebServlet("/api/favorites/*")
public class FavoriteServlet extends BaseServlet {

    private final FavoriteService favoriteService = new FavoriteService();

    @Override
    protected Object handleGet(HttpServletRequest request, HttpServletResponse response) {
        User user = requireUser(request);
        List<String> segments = segments(request);
        if (segments.isEmpty()) {
            return favoriteService.list(user.getId(),
                    RequestUtil.intParam(request, "page", 1),
                    RequestUtil.intParam(request, "size", 12));
        }
        if (segments.size() == 1 && "status".equals(segments.get(0))) {
            Long itemId = RequestUtil.longParam(request, "itemId");
            if (itemId == null || itemId <= 0) {
                throw BusinessException.badRequest("物品 ID 不合法");
            }
            return favoriteService.status(user.getId(), itemId);
        }
        throw BusinessException.notFound("接口不存在");
    }

    @Override
    protected Object handlePost(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.size() != 1) {
            throw BusinessException.notFound("接口不存在");
        }
        User user = requireUser(request);
        return favoriteService.add(user.getId(), parseId(segments.get(0)));
    }

    @Override
    protected Object handleDelete(HttpServletRequest request, HttpServletResponse response) {
        List<String> segments = segments(request);
        if (segments.size() != 1) {
            throw BusinessException.notFound("接口不存在");
        }
        User user = requireUser(request);
        return favoriteService.remove(user.getId(), parseId(segments.get(0)));
    }

    private long parseId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("物品 ID 不合法");
        }
    }
}
