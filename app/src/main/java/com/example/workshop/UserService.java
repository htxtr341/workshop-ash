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
 * ユーザー検索サービス（修正済み）
 * solution ブランチ：SQLインジェクション脆弱性を PreparedStatement で修正
 */
public class UserService {

    private static final Logger logger = LogManager.getLogger(UserService.class);
    private final Connection conn;

    public UserService(Connection conn) {
        this.conn = conn;
    }

    /**
     * 名前でユーザーを検索する
     * fix(security): SQLインジェクション(CWE-89)を PreparedStatement で修正
     */
    public List<String> findUsersByName(String name) throws SQLException {
        List<String> results = new ArrayList<>();

        // PreparedStatement を使用してSQLインジェクションを防ぐ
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
     * fix(security): SQLインジェクション(CWE-89)を PreparedStatement で修正
     */
    public String findUserById(String id) throws SQLException {
        // PreparedStatement で数値パラメータも安全に扱う
        String sql = "SELECT name FROM users WHERE id = ?";
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, Integer.parseInt(id));
        ResultSet rs = pstmt.executeQuery();
        String name = rs.next() ? rs.getString("name") : null;
        rs.close();
        pstmt.close();
        return name;
    }
}
