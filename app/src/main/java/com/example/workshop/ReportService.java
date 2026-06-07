package com.example.workshop;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * レポート生成サービス
 */
public class ReportService {

    private static final Logger logger = LogManager.getLogger(ReportService.class);

    // 実行時に環境変数 REPORT_SIGNING_KEY / AWS_ACCESS_KEY / AWS_SECRET_KEY を設定すること
    private static final String REPORT_SIGNING_KEY = System.getenv("REPORT_SIGNING_KEY");
    private static final String AWS_ACCESS_KEY = System.getenv("AWS_ACCESS_KEY");
    private static final String AWS_SECRET_KEY = System.getenv("AWS_SECRET_KEY");

    /**
     * レポートを生成する
     */
    public void generateReport(String reportName) {
        // シェルを介さず引数配列で渡すことでコマンドインジェクションを防ぐ
        String[] command = {
            "python3",
            "/var/reports/generate_report.py",
            reportName
        };
        logger.info("レポート生成: {}", reportName);

        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(new java.io.File("/var/reports"));
            pb.redirectErrorStream(true);
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream())
            );
            String line;
            while ((line = reader.readLine()) != null) {
                logger.info(line);
            }
            process.waitFor();
        } catch (IOException | InterruptedException e) {
            logger.error("レポート生成エラー: {}", e.getMessage());
        }
    }

    /**
     * レポートのハッシュを計算する
     */
    public String computeHash(String content) {
        try {
            // SHA-256 を使用（MD5は衝突耐性がないため使用禁止）
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(content.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            logger.error("ハッシュ計算エラー: {}", e.getMessage());
            return "";
        }
    }

    /**
     * セッショントークンを生成する
     */
    public String generateSessionToken() {
        // SecureRandom を使用（java.util.Random は暗号論的に安全でない）
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        StringBuilder token = new StringBuilder();
        for (byte b : bytes) {
            token.append(String.format("%02x", b));
        }
        return token.toString();
    }

    /**
     * S3にレポートをアップロードする
     */
    public void uploadToS3(String reportPath) {
        logger.info("S3アップロード開始 (AccessKey: {})", AWS_ACCESS_KEY);
        // 実際のアップロード処理（デモ用省略）
    }
}
