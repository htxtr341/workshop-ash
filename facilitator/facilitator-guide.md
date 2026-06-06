# ファシリテーター向けガイド

このガイドはワークショップ進行役向けの情報です。参加者には共有しないでください（`solution` ブランチの回答が含まれます）。

---

## 各モジュールの所要時間と目安

| モジュール | タイトル | 目安時間 | 内容 |
|-----------|---------|---------|------|
| 0 | セットアップ | 30分 | 環境構築・確認 |
| 1 | ローカルスキャン | 45分 | ASH 実行・SARIF確認 |
| 2 | CIゲート | 45分 | GitLab CI設定・MRブロック確認 |
| 3 | AI自動修正 | 60分 | Claude Code headless実行 |
| 4 | フルループ | 30分 | 全体の流れを通して体験 |
| - | バッファ | 30分 | Q&A・トラブルシュート |
| **合計** | | **4時間** | |

---

## 事前準備チェックリスト（開催前日）

- [ ] GitLab CE が `http://localhost:8080` で起動できることを確認
- [ ] AWS IAM ロール（Bedrock 用）とOIDCプロバイダを作成済み
- [ ] `AWS_BEDROCK_ROLE_ARN` と `GITLAB_TOKEN` を参加者の GitLab 環境に事前設定
- [ ] ASH の Docker イメージを参加者の環境にプルしておく（初回ダウンロードに時間がかかる）
  ```bash
  docker pull public.ecr.aws/q9a9p8s6/automated-security-helper:v3
  ```
- [ ] `solution` ブランチの内容を手元で確認済み

---

## よくあるつまずきポイントと対処法

### Runner 登録

**症状**：パイプラインが `pending` のままジョブが実行されない

**原因**：gitlab-runner が登録されていない、または `Paused` 状態

**対処**：
```bash
# Runner の状態を確認
docker exec gitlab-runner gitlab-runner list

# 再登録
export GITLAB_RUNNER_TOKEN="<GitLab UI から取得>"
bash infra/scripts/bootstrap.sh
```

---

### Bedrock 権限エラー

**症状**：`ai-autofix` ジョブのログに `AccessDeniedException` が出る

**原因①**：IAM ロールの信頼ポリシーに GitLab インスタンスの URL が正しく設定されていない

**対処**：IAM コンソールでロールの信頼ポリシーを確認
```json
{
  "Effect": "Allow",
  "Principal": {
    "Federated": "arn:aws:iam::<account>:oidc-provider/<gitlab-domain>"
  },
  "Action": "sts:AssumeRoleWithWebIdentity",
  "Condition": {
    "StringEquals": {
      "<gitlab-domain>:aud": "https://gitlab.com"
    }
  }
}
```

**原因②**：`AWS_BEDROCK_ROLE_ARN` が保護変数に設定されているが、ブランチが保護ブランチではない

**対処**：GitLab の Settings > Repository > Protected branches で `main` が保護されているか確認

---

### ASH 初回ダウンロード

**症状**：CI の `security-scan` ジョブが最初に 10分以上かかる

**原因**：ASH の Docker イメージ（約2GB）の初回ダウンロード

**対処**：事前に Runner のホストで `docker pull` を実行しておく
```bash
docker pull public.ecr.aws/q9a9p8s6/automated-security-helper:v3
```

---

### Claude Code がMRを作成しない

**症状**：`ai-autofix` ジョブが成功するが MR が作成されない

**原因**：`GITLAB_TOKEN` の権限不足（`api` スコープが必要）

**対処**：
```bash
# トークンの権限を確認
curl -s -H "PRIVATE-TOKEN: ${GITLAB_TOKEN}" http://localhost:8080/api/v4/user
```

---

## 解答：solution ブランチの差分の要点

### 1. SQLインジェクション修正（UserService.java）

**変更前**：
```java
String sql = "SELECT name, email FROM users WHERE name = '" + name + "'";
Statement stmt = conn.createStatement();
ResultSet rs = stmt.executeQuery(sql);
```

**変更後**：
```java
String sql = "SELECT name, email FROM users WHERE name = ?";
PreparedStatement pstmt = conn.prepareStatement(sql);
pstmt.setString(1, name);
ResultSet rs = pstmt.executeQuery();
```

### 2. ハードコードシークレット修正（App.java）

**変更前**：
```java
private static final String API_KEY = "dummy-not-a-real-secret-api-key-12345";
private static final String DB_PASSWORD = "dummy-password-for-exercise-only";
```

**変更後**：
```java
private static final String API_KEY = System.getenv("API_KEY");
private static final String DB_PASSWORD = System.getenv("DB_PASSWORD");
```

### 3. 脆弱な依存ライブラリ修正（pom.xml）

**変更前**：
```xml
<dependency>
  <groupId>org.apache.logging.log4j</groupId>
  <artifactId>log4j-core</artifactId>
  <version>2.14.1</version>  <!-- Log4Shell -->
</dependency>
<dependency>
  <groupId>commons-collections</groupId>
  <artifactId>commons-collections</artifactId>
  <version>3.2.1</version>  <!-- CVE-2015-6420 -->
</dependency>
```

**変更後**：
```xml
<dependency>
  <groupId>org.apache.logging.log4j</groupId>
  <artifactId>log4j-core</artifactId>
  <version>2.17.2</version>
</dependency>
<dependency>
  <groupId>commons-collections</groupId>
  <artifactId>commons-collections</artifactId>
  <version>3.2.2</version>
</dependency>
```

---

## 発展課題（時間が余った場合）

1. **カスタムSemgreplルールの追加**：自社固有のコーディングルールを Semgrep ルールとして追加し、ASH で実行する
2. **通知設定**：脆弱性検出時に Slack / メールで通知する GitLab CI 設定を追加する
3. **DAST の追加**：動的スキャン（OWASP ZAP 等）を CI に追加してみる
4. **AWS 本番環境 Runner**：Docker Runner から AWS EC2/ECS エフェメラル Runner に移行する
