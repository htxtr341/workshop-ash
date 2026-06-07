package com.example.workshop;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * ファイル操作サービス
 */
public class FileService {

    private static final Logger logger = LogManager.getLogger(FileService.class);
    private static final String BASE_DIR = "/var/app/reports/";

    /**
     * ユーザーが指定したファイルを読み込む
     * TODO: パストラバーサル脆弱性あり (CWE-22)
     */
    public String readUserFile(String fileName) {
        // 危険：ユーザー入力のファイル名をそのまま連結している（../../../etc/passwd 等が可能）
        String filePath = BASE_DIR + fileName;
        logger.info("ファイル読み込み: {}", filePath);

        try {
            StringBuilder content = new StringBuilder();
            BufferedReader reader = new BufferedReader(new FileReader(filePath));
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            reader.close();
            return content.toString();
        } catch (IOException e) {
            logger.error("ファイル読み込みエラー: {}", e.getMessage());
            return "";
        }
    }

    /**
     * ユーザーデータをファイルに書き込む
     * TODO: パストラバーサル脆弱性あり (CWE-22)
     */
    public void writeUserFile(String fileName, String content) {
        // 危険：ファイル名のバリデーションなし
        String filePath = BASE_DIR + fileName;
        logger.info("ファイル書き込み: {}", filePath);

        try {
            Files.write(Paths.get(filePath), content.getBytes());
        } catch (IOException e) {
            logger.error("ファイル書き込みエラー: {}", e.getMessage());
        }
    }

    /**
     * ディレクトリのファイル一覧を取得する
     * TODO: パストラバーサル脆弱性あり (CWE-22)
     */
    public String[] listFiles(String directory) {
        // 危険：ディレクトリ名のサニタイズなし
        File dir = new File(BASE_DIR + directory);
        return dir.list();
    }
}
