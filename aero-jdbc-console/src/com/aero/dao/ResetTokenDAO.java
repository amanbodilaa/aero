package com.aero.dao;

import com.aero.pojo.ResetTokenPOJO;
import java.sql.Connection;

public interface ResetTokenDAO {
    void insert(Connection conn, Long userId, String tokenHash, int expireMinutes);
    ResetTokenPOJO findValidByHash(Connection conn, String tokenHash);
    void markUsed(Connection conn, Long tokenId);
}
