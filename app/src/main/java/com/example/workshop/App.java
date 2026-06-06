package com.example.workshop;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

/**
 * ワークショップ用サンプルアプリケーション
 * このクラスには演習用の脆弱性が含まれています。
 */
public class App {

    private static final Logger logger = LogManager.getLogger(App.class);

    // ─────────────────────────────────────────────────────────────────
    // 【演習用】意図的な脆弱コード：ハードコードされた資格情報（シークレット）
    // detect-secrets および Semgrep がこの箇所を検出する
    // solution ブランチでは System.getenv() を使った環境変数参照に変更済み
    // ─────────────────────────────────────────────────────────────────
    private static final String API_KEY = "dummy-not-a-real-secret-api-key-12345";
    private static final String DB_PASSWORD = "dummy-password-for-exercise-only";
    private static final String DB_URL = "jdbc:h2:mem:workshopdb;DB_CLOSE_DELAY=-1";
    private static final String DB_USER = "sa";

    public static void main(String[] args) {
        logger.info("ワークショップアプリ起動");
        logger.info("API_KEY（演習用ダミー）: {}", API_KEY);

        try {
            Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            initDatabase(conn);

            UserService userService = new UserService(conn);

            // 正常なクエリ
            List<String> users = userService.findUsersByName("Alice");
            logger.info("ユーザー検索結果: {}", users);

            // SQLインジェクションが可能な入力例（演習用）
            // 実際にこの入力を試すとSQLが改ざんされる
            List<String> injected = userService.findUsersByName("' OR '1'='1");
            logger.warn("SQLインジェクション可能な入力の結果: {}", injected);

            conn.close();
        } catch (SQLException e) {
            logger.error("データベースエラー: {}", e.getMessage());
        }
    }

    private static void initDatabase(Connection conn) throws SQLException {
        conn.createStatement().execute(
            "CREATE TABLE IF NOT EXISTS users (id INT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(100), email VARCHAR(200))"
        );
        conn.createStatement().execute("INSERT INTO users (name, email) VALUES ('Alice', 'alice@example.com')");
        conn.createStatement().execute("INSERT INTO users (name, email) VALUES ('Bob', 'bob@example.com')");
    }
}
