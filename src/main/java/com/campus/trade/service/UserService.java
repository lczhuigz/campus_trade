package com.campus.trade.service;

import com.campus.trade.common.BusinessException;
import com.campus.trade.common.PageResult;
import com.campus.trade.config.Db;
import com.campus.trade.dao.AuditLogDao;
import com.campus.trade.dao.UserDao;
import com.campus.trade.dto.UserQuery;
import com.campus.trade.model.User;
import com.campus.trade.util.PasswordUtil;
import com.campus.trade.util.ValidateUtil;

import java.util.List;

/**
 * 管理后台用户管理业务。
 */
public class UserService {

    private final UserDao userDao = new UserDao();
    private final AuditLogDao auditLogDao = new AuditLogDao();

    public PageResult<User> search(UserQuery query) {
        int page = ValidateUtil.page(query.page());
        int size = ValidateUtil.size(query.size());
        String status = null;
        if (query.status() != null && !query.status().isBlank()) {
            status = ValidateUtil.oneOf(query.status(), ValidateUtil.USER_STATUS, "用户状态");
        }
        String role = null;
        if (query.role() != null && !query.role().isBlank()) {
            role = ValidateUtil.oneOf(query.role(), ValidateUtil.ROLES, "用户角色");
        }
        String keyword = query.keyword() == null ? null : query.keyword().trim();
        UserQuery normalized = new UserQuery(keyword, status, role, page, size);
        return Db.withConnection(conn -> {
            long total = userDao.countSearch(conn, normalized);
            List<User> list = total == 0 ? List.of() : userDao.search(conn, normalized, page, size);
            return PageResult.of(list, total, page, size);
        });
    }

    public User get(long userId) {
        return Db.withConnection(conn -> {
            User user = userDao.findById(conn, userId);
            if (user == null) {
                throw BusinessException.notFound("用户不存在");
            }
            return user;
        });
    }

    public User updateStatus(long adminId, long userId, String status, String ip) {
        String normalized = ValidateUtil.oneOf(status, ValidateUtil.USER_STATUS, "用户状态");
        if (adminId == userId && "DISABLED".equals(normalized)) {
            throw BusinessException.forbidden("不能禁用自己的账号");
        }
        return Db.inTransaction(conn -> {
            User user = userDao.findById(conn, userId);
            if (user == null) {
                throw BusinessException.notFound("用户不存在");
            }
            if ("ADMIN".equals(user.getRole()) && "DISABLED".equals(normalized) && userDao.countAdmins(conn) <= 1) {
                throw BusinessException.conflict("系统至少需要保留一个可用管理员");
            }
            userDao.updateStatus(conn, userId, normalized);
            auditLogDao.insert(conn, adminId, "USER_STATUS", "USER", userId,
                    "将用户 " + user.getNickname() + " 状态改为 " + normalized, ip);
            return userDao.findById(conn, userId);
        });
    }

    public User updateRole(long adminId, long userId, String role, String ip) {
        String normalized = ValidateUtil.oneOf(role, ValidateUtil.ROLES, "用户角色");
        if (adminId == userId) {
            throw BusinessException.forbidden("不能修改自己的角色");
        }
        return Db.inTransaction(conn -> {
            User user = userDao.findById(conn, userId);
            if (user == null) {
                throw BusinessException.notFound("用户不存在");
            }
            if ("ADMIN".equals(user.getRole()) && "USER".equals(normalized)
                    && "ACTIVE".equals(user.getStatus()) && userDao.countAdmins(conn) <= 1) {
                throw BusinessException.conflict("系统至少需要保留一个可用管理员");
            }
            userDao.updateRole(conn, userId, normalized);
            auditLogDao.insert(conn, adminId, "USER_ROLE", "USER", userId,
                    "将用户 " + user.getNickname() + " 角色改为 " + normalized, ip);
            return userDao.findById(conn, userId);
        });
    }

    public void resetPassword(long adminId, long userId, String newPassword, String ip) {
        String password = ValidateUtil.password(newPassword, "新密码");
        Db.inTransaction(conn -> {
            User user = userDao.findById(conn, userId);
            if (user == null) {
                throw BusinessException.notFound("用户不存在");
            }
            userDao.updatePassword(conn, userId, PasswordUtil.hash(password));
            auditLogDao.insert(conn, adminId, "USER_PASSWORD", "USER", userId,
                    "重置用户 " + user.getNickname() + " 的密码", ip);
            return null;
        });
    }
}
