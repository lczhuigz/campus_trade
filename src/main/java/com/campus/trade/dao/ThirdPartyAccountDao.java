package com.campus.trade.dao;

import com.campus.trade.model.ThirdPartyAccount;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 第三方账号绑定 JDBC 访问。
 */
public class ThirdPartyAccountDao extends BaseDao {

    public List<ThirdPartyAccount> findByUser(Connection conn, long userId) {
        return queryList(conn, "SELECT id, user_id, provider, open_id, union_id, nickname, avatar, created_at "
                        + "FROM third_party_accounts WHERE user_id = ? ORDER BY id ASC",
                ThirdPartyAccountDao::map, userId);
    }

    public ThirdPartyAccount findByProviderAndOpenId(Connection conn, String provider, String openId) {
        return queryOne(conn, "SELECT id, user_id, provider, open_id, union_id, nickname, avatar, created_at "
                        + "FROM third_party_accounts WHERE provider = ? AND open_id = ?",
                ThirdPartyAccountDao::map, provider, openId);
    }

    public void insert(Connection conn, ThirdPartyAccount account) {
        long id = insert(conn,
                "INSERT INTO third_party_accounts(user_id, provider, open_id, union_id, nickname, avatar, created_at) "
                        + "VALUES(?,?,?,?,?,?,?)",
                account.getUserId(), account.getProvider(), account.getOpenId(), account.getUnionId(),
                account.getNickname(), account.getAvatar(), LocalDateTime.now());
        account.setId(id);
    }

    public void delete(Connection conn, long userId, String provider) {
        update(conn, "DELETE FROM third_party_accounts WHERE user_id = ? AND provider = ?", userId, provider);
    }

    private static ThirdPartyAccount map(ResultSet rs) throws SQLException {
        ThirdPartyAccount account = new ThirdPartyAccount();
        account.setId(rs.getLong("id"));
        account.setUserId(rs.getLong("user_id"));
        account.setProvider(rs.getString("provider"));
        account.setOpenId(rs.getString("open_id"));
        account.setUnionId(rs.getString("union_id"));
        account.setNickname(rs.getString("nickname"));
        account.setAvatar(rs.getString("avatar"));
        account.setCreatedAt(dateTime(rs, "created_at"));
        return account;
    }
}
