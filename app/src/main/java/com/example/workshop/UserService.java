package com.example.workshop;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
     * TODO: SQLインジェクション脆弱性あり (CWE-89)
     */
    public List<String> findUsersByName(String name) throws SQLException {
        List<String> results = new ArrayList<>();

        // 危険：ユーザー入力を直接文字列連結でSQLに埋め込んでいる
        String sql = "SELECT name, email FROM users WHERE name = '" + name + "'";
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);
        while (rs.next()) {
            results.add(rs.getString("name") + " <" + rs.getString("email") + ">");
        }
        rs.close();
        stmt.close();

        return results;
    }

    /**
     * IDでユーザーを検索する
     * TODO: SQLインジェクション脆弱性あり (CWE-89)
     */
    public String findUserById(String id) throws SQLException {
        // 危険：数値型でも文字列連結でSQLを組み立てている
        String sql = "SELECT name FROM users WHERE id = " + id;
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);
        String userName = rs.next() ? rs.getString("name") : null;
        rs.close();
        stmt.close();
        return userName;
    }

    /**
     * メールアドレスでユーザーを検索する
     * TODO: SQLインジェクション脆弱性あり (CWE-89)
     */
    public List<String> findUsersByEmail(String email) throws SQLException {
        List<String> results = new ArrayList<>();

        // 危険：LIKE句でも文字列連結を使用している
        String sql = "SELECT name, email FROM users WHERE email LIKE '%" + email + "%'";
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);
        while (rs.next()) {
            results.add(rs.getString("name") + " <" + rs.getString("email") + ">");
        }
        rs.close();
        stmt.close();

        return results;
    }
}
