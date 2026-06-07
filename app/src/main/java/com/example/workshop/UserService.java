package com.example.workshop;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * ユーザー検索サービス
 */
public class UserService {

    private static final Logger logger = LogManager.getLogger(UserService.class);
    private final Connection conn;

    public UserService(Connection conn) {
        this.conn = conn;
    }

    /**
     * 名前でユーザーを検索する
     */
    public List<String> findUsersByName(String name) throws SQLException {
        List<String> results = new ArrayList<>();

        String sql = "SELECT name, email FROM users WHERE name = ?";
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, name);
        ResultSet rs = pstmt.executeQuery();
        while (rs.next()) {
            results.add(rs.getString("name") + " <" + rs.getString("email") + ">");
        }
        rs.close();
        pstmt.close();

        return results;
    }

    /**
     * IDでユーザーを検索する
     */
    public String findUserById(String id) throws SQLException {
        String sql = "SELECT name FROM users WHERE id = ?";
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, Integer.parseInt(id));
        ResultSet rs = pstmt.executeQuery();
        String userName = rs.next() ? rs.getString("name") : null;
        rs.close();
        pstmt.close();
        return userName;
    }

    /**
     * メールアドレスでユーザーを検索する
     */
    public List<String> findUsersByEmail(String email) throws SQLException {
        List<String> results = new ArrayList<>();

        String sql = "SELECT name, email FROM users WHERE email LIKE ?";
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, "%" + email + "%");
        ResultSet rs = pstmt.executeQuery();
        while (rs.next()) {
            results.add(rs.getString("name") + " <" + rs.getString("email") + ">");
        }
        rs.close();
        pstmt.close();

        return results;
    }
}
