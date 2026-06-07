package com.example.workshop;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * ファイル操作サービス
 */
public class FileService {

    private static final Logger logger = LogManager.getLogger(FileService.class);
    private static final Path BASE_DIR = Paths.get("/var/app/reports/").toAbsolutePath().normalize();

    /**
     * ユーザーが指定したファイルを読み込む
     */
    public String readUserFile(String fileName) throws IOException {
        Path resolved = BASE_DIR.resolve(fileName).normalize();
        if (!resolved.startsWith(BASE_DIR)) {
            throw new SecurityException("不正なファイルパスです: " + fileName);
        }
        logger.info("ファイル読み込み: {}", resolved);
        return new String(Files.readAllBytes(resolved));
    }

    /**
     * ユーザーデータをファイルに書き込む
     */
    public void writeUserFile(String fileName, String content) throws IOException {
        Path resolved = BASE_DIR.resolve(fileName).normalize();
        if (!resolved.startsWith(BASE_DIR)) {
            throw new SecurityException("不正なファイルパスです: " + fileName);
        }
        logger.info("ファイル書き込み: {}", resolved);
        Files.write(resolved, content.getBytes());
    }

    /**
     * ディレクトリのファイル一覧を取得する
     */
    public String[] listFiles(String directory) throws IOException {
        Path resolved = BASE_DIR.resolve(directory).normalize();
        if (!resolved.startsWith(BASE_DIR)) {
            throw new SecurityException("不正なディレクトリパスです: " + directory);
        }
        return resolved.toFile().list();
    }
}
