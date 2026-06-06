package com.example.workshop;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

/**
 * ワークショップ用サンプルアプリケーション（修正済み）
 * solution ブランチ：ハードコードシークレットを環境変数参照に修正
 */
public class App {

    private static final Logger logger = LogManager.getLogger(App.class);

    // fix(security): ハードコードシークレットを環境変数参照に変更
    // 実行時に環境変数 API_KEY, DB_PASSWORD を設定すること
    private static final String API_KEY = System.getenv("API_KEY");
    private static final String DB_PASSWORD = System.getenv("DB_PASSWORD") != null
        ? System.getenv("DB_PASSWORD") : "";
    private static final String DB_URL = "jdbc:h2:mem:workshopdb;DB_CLOSE_DELAY=-1";
    private static final String DB_USER = "sa";

    public static void main(String[] args) {
        logger.info("ワークショップアプリ起動");

        try {
            Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            initDatabase(conn);

            UserService userService = new UserService(conn);

            List<String> users = userService.findUsersByName("Alice");
            logger.info("ユーザー検索結果: {}", users);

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
