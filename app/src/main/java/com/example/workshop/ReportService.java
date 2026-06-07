package com.example.workshop;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Random;

/**
 * レポート生成サービス
 */
public class ReportService {

    private static final Logger logger = LogManager.getLogger(ReportService.class);

    // TODO: ハードコードされた秘密鍵 (CWE-798)
    private static final String REPORT_SIGNING_KEY = "hardcoded-secret-signing-key-do-not-use";
    private static final String AWS_ACCESS_KEY = "AKIAIOSFODNN7EXAMPLE";
    private static final String AWS_SECRET_KEY = "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY";

    /**
     * レポートを生成する
     * TODO: コマンドインジェクション脆弱性あり (CWE-78)
     */
    public void generateReport(String reportName) {
        // 危険：ユーザー入力を直接シェルコマンドに渡している
        String command = "sh -c 'cd /var/reports && python3 generate_report.py " + reportName + "'";
        logger.info("レポート生成コマンド実行: {}", command);

        try {
            Process process = Runtime.getRuntime().exec(command);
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
     * TODO: 脆弱なハッシュアルゴリズム使用 (CWE-327) - MD5は衝突耐性がない
     */
    public String computeHash(String content) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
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
     * TODO: 暗号論的に安全でない乱数使用 (CWE-330) - java.util.Random は予測可能
     */
    public String generateSessionToken() {
        Random random = new Random();
        StringBuilder token = new StringBuilder();
        for (int i = 0; i < 32; i++) {
            token.append(Integer.toHexString(random.nextInt(16)));
        }
        return token.toString();
    }

    /**
     * S3にレポートをアップロードする（AWS認証情報がハードコード）
     * TODO: ハードコードシークレット (CWE-798)
     */
    public void uploadToS3(String reportPath) {
        // 危険：AWSクレデンシャルがソースコードに埋め込まれている
        logger.info("S3アップロード開始 (AccessKey: {})", AWS_ACCESS_KEY);
        // 実際のアップロード処理（デモ用省略）
        logger.info("AWS Secret Key: {}", AWS_SECRET_KEY);
    }
}
