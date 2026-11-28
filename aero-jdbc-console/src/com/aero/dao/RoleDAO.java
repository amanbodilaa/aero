package com.aero.dao;

import com.aero.pojo.RolePOJO;
import java.sql.Connection;
import java.util.List;

public interface RoleDAO {
    List<RolePOJO> list(Connection conn);
    RolePOJO findByName(Connection conn, String name);
    RolePOJO findById(Connection conn, Short id);
}
