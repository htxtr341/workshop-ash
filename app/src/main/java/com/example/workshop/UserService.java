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
 * このクラスには演習用の脆弱性が含まれています。
 */
public class UserService {

    private static final Logger logger = LogManager.getLogger(UserService.class);
    private final Connection conn;

    public UserService(Connection conn) {
        this.conn = conn;
    }

    /**
     * 名前でユーザーを検索する
     *
     * ─────────────────────────────────────────────────────────────────
     * 【演習用】意図的な脆弱コード：SQLインジェクション（CWE-89）
     * 文字列連結で SQL を組み立てているため、悪意のある入力により
     * SQL が改ざんされ、全ユーザー情報の漏洩や DB 破壊が起きる可能性がある。
     * Semgrep（SAST）がこの箇所を検出する。
     * solution ブランチでは PreparedStatement を使って修正済み。
     * ─────────────────────────────────────────────────────────────────
     */
    public List<String> findUsersByName(String name) throws SQLException {
        List<String> results = new ArrayList<>();

        // 【演習用】SQLインジェクション脆弱箇所 ↓ PreparedStatement に変えること
        String sql = "SELECT name, email FROM users WHERE name = '" + name + "'";
        logger.debug("実行SQL: {}", sql);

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
     *
     * ─────────────────────────────────────────────────────────────────
     * 【演習用】意図的な脆弱コード：SQLインジェクション（CWE-89）
     * 数値型に見えても文字列として連結するのは危険。
     * solution ブランチでは PreparedStatement を使って修正済み。
     * ─────────────────────────────────────────────────────────────────
     */
    public String findUserById(String id) throws SQLException {
        // 【演習用】SQLインジェクション脆弱箇所 ↓
        String sql = "SELECT name FROM users WHERE id = " + id;
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);
        String name = rs.next() ? rs.getString("name") : null;
        rs.close();
        stmt.close();
        return name;
    }
}
