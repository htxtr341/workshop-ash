package com.example.workshop;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

/**
 * ワークショップ用サンプルアプリケーション
 */
public class App {

    private static final Logger logger = LogManager.getLogger(App.class);

    // 実行時に環境変数 API_KEY, DB_PASSWORD を設定すること
    private static final String API_KEY = System.getenv("API_KEY");
    private static final String DB_PASSWORD = System.getenv("DB_PASSWORD") != null
        ? System.getenv("DB_PASSWORD") : "";
    private static final String DB_URL = "jdbc:h2:mem:workshopdb;DB_CLOSE_DELAY=-1";
    private static final String DB_USER = "sa";

    public static void main(String[] args) throws Exception {
        logger.info("ワークショップアプリ起動");

        Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        initDatabase(conn);

        UserService userService = new UserService(conn);
        FileService fileService = new FileService();
        ReportService reportService = new ReportService();

        // ユーザー検索（SQLインジェクション脆弱性あり）
        String searchName = args.length > 0 ? args[0] : "Alice";
        List<String> users = userService.findUsersByName(searchName);
        logger.info("ユーザー検索結果: {}", users);

        // ファイル読み込み（パストラバーサル脆弱性あり）
        String fileName = args.length > 1 ? args[1] : "report.txt";
        String content = fileService.readUserFile(fileName);
        logger.info("ファイル内容: {}", content);

        // レポート生成（コマンドインジェクション脆弱性あり）
        String reportName = args.length > 2 ? args[2] : "monthly";
        reportService.generateReport(reportName);

        conn.close();
    }

    private static void initDatabase(Connection conn) throws SQLException {
        conn.createStatement().execute(
            "CREATE TABLE IF NOT EXISTS users (id INT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(100), email VARCHAR(200))"
        );
        conn.createStatement().execute("INSERT INTO users (name, email) VALUES ('Alice', 'alice@example.com')");
        conn.createStatement().execute("INSERT INTO users (name, email) VALUES ('Bob', 'bob@example.com')");
    }
}
