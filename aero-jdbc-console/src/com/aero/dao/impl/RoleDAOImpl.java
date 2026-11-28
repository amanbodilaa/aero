package com.aero.dao.impl;

import com.aero.dao.RoleDAO;
import com.aero.pojo.RolePOJO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RoleDAOImpl implements RoleDAO {

    @Override
    public List<RolePOJO> list(Connection conn) {
        String sql = "SELECT id, name, description FROM roles ORDER BY id";
        List<RolePOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RolePOJO r = new RolePOJO();
                r.setId(rs.getShort("id"));
                r.setName(rs.getString("name"));
                r.setDescription(rs.getString("description"));
                list.add(r);
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list roles");
        }
    }

    @Override
    public RolePOJO findByName(Connection conn, String name) {
        String sql = "SELECT id, name, description FROM roles WHERE name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    RolePOJO r = new RolePOJO();
                    r.setId(rs.getShort("id"));
                    r.setName(rs.getString("name"));
                    r.setDescription(rs.getString("description"));
                    return r;
                }
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find role by name");
        }
    }

    @Override
    public RolePOJO findById(Connection conn, Short id) {
        String sql = "SELECT id, name, description FROM roles WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setShort(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    RolePOJO r = new RolePOJO();
                    r.setId(rs.getShort("id"));
                    r.setName(rs.getString("name"));
                    r.setDescription(rs.getString("description"));
                    return r;
                }
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find role by id");
        }
    }
}
