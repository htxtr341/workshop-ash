# モジュール4: スキャン→AI修正→再スキャン→レビューの全体ループ

## 目標

このモジュールでは、セキュアCIパイプラインの全体ループを一連の流れとして体験します。  
AIが修正を行っても、**マージの最終判断は必ず人間が行う**という原則を実践します。

**所要時間：約45分**

---

## 全体ループの概要

```
┌─────────────────────────────────────────────────────────┐
│                   セキュアCI全体ループ                    │
│                                                         │
│  開発者                                                  │
│    │                                                     │
│    ▼                                                     │
│  コードを書く → git push → MR を作成                     │
│                              │                           │
│                              ▼                           │
│                    ┌──────────────────┐                  │
│                    │ security-scan    │ ← 自動実行        │
│                    │ (ASH スキャン)   │                   │
│                    └────────┬─────────┘                  │
│                             │                            │
│                   ┌─────────┴──────────┐                 │
│              findings > 0         findings = 0           │
│                   │                    │                  │
│                   ▼                    ▼                  │
│             ❌ マージ不可        ✅ マージ可能             │
│                   │                                       │
│                   ▼                                       │
│         ai-autofix ジョブ ← 手動トリガー（開発者判断）    │
│         （Claude Code headless）                          │
│                   │                                       │
│                   ▼                                       │
│         修正ブランチ + MR を自動作成                      │
│         ※ AI は MR を作るだけ。マージは絶対にしない       │
│                   │                                       │
│                   ▼                                       │
│         ┌──────────────────┐                             │
│         │ 人間がコードレビュー │ ← ここが最重要           │
│         │  ・修正内容の確認  │                            │
│         │  ・ロジックの確認  │                            │
│         └────────┬──────────┘                            │
│                  │                                        │
│                  ▼                                        │
│         ┌──────────────────┐                             │
│         │ security-scan    │ ← 修正MRに対して自動実行    │
│         │ (再スキャン)     │                             │
│         └────────┬──────────┘                            │
│                  │                                        │
│         ┌────────┴───────────┐                           │
│    findings > 0         findings = 0                     │
│         │                    │                            │
│         ▼                    ▼                            │
│    ❌ マージ不可        ✅ マージ可能                     │
│                              │                            │
│                              ▼                            │
│                         人間がマージ                      │
│                    （承認 + マージ実行）                   │
└─────────────────────────────────────────────────────────┘
```

### ⚠️ 重要な原則

> **AIは Merge Request を作成するだけです。マージは絶対に自動化しません。**

- AIが作成したMRは、必ず**人間がコードレビュー**を行います。
- 再スキャンが成功した後も、**人間がマージボタンを押す**必要があります。
- これは「AIが修正したコードは信頼できる」という前提を置かないためです。

---

## やること①：脆弱なコードをプッシュしてゲートを確認する

### コマンド

```bash
# main ブランチを最新に更新
git checkout main
git pull gitlab main

# 現在の main ブランチには脆弱なコードが含まれている
# フィーチャーブランチを作成
git checkout -b feature/full-loop-demo

# 小さな変更を加える
cat >> app/src/main/java/com/example/workshop/UserService.java << 'EOF'

    // TODO: 後で実装する
EOF

git add .
git commit -m "feat: フルループデモ用の変更"
git push gitlab feature/full-loop-demo
```

### GitLab CE で MR を作成

```
http://localhost:8080/root/secure-pipeline-workshop/-/merge_requests/new
Source: feature/full-loop-demo
Target: main
Title: フルループデモ: セキュリティスキャンの動作確認
```

### 期待される結果

```
パイプライン:
  security-scan ❌ FAILED（7件の脆弱性を検出）

MR:
  ❌ マージ不可（パイプライン失敗）
```

---

## やること②：CI の ai-autofix ジョブをトリガーする

脆弱性が検出された後、AI 自動修正を起動します。

> **注意:** `ai-autofix` ジョブは `main` ブランチのパイプラインからのみ手動実行できます。  
> フィーチャーブランチの MR が失敗した場合、まず MR をクローズして main に戻り、  
> そこから ai-autofix を起動します。

### コマンド

```bash
# main ブランチに一度マージ（スキャンが通らない場合は強制マージ：研修環境のみ）
# ※本番では絶対に行わない

# または、main ブランチに直接コミットしてパイプラインを起動
git checkout main
git push gitlab main
```

### GitLab CE での手動トリガー

```
1. Pipelines > 最新のパイプラインをクリック
2. ai-autofix ジョブの「▶」ボタンをクリック
3. 確認ダイアログで「OK」
```

### 期待されるログ（抜粋）

```
修正ブランチを作成: autofix/20241201-140000

Claude Code を実行中...
  7件の脆弱性を修正します:
  1. UserService.java:52 - SQLインジェクション → PreparedStatement に変更
  2. UserService.java:89 - SQLインジェクション → PreparedStatement に変更
  3. UserService.java:114 - SQLインジェクション → PreparedStatement に変更
  4. App.java:28 - ハードコードAPIキー → System.getenv() に変更
  5. App.java:31 - ハードコードパスワード → System.getenv() に変更
  6. pom.xml:38 - log4j-core 2.14.1 → 2.17.1 に更新
  7. pom.xml:50 - commons-collections 3.2.1 → 3.2.2 に更新

コミット中...
  [autofix/20241201-140000 a1b2c3d] fix(security): ASH検出の7件の脆弱性を修正

MR を作成中...
  MR #5: fix(security): AI自動修正 - ASH検出の脆弱性7件を修正
  URL: http://localhost:8080/root/secure-pipeline-workshop/-/merge_requests/5

AI自動修正が完了しました。MRを確認してください。
```

---

## やること③：AIが作成したMRをレビューする

これが最も重要なステップです。AIが作成したMRを**人間がレビュー**します。

### GitLab CE での MR レビュー

```
1. Merge Requests > #5 (autofix/...) を開く
2. 「Changes」タブでコードの差分を確認
```

### レビューのチェックポイント

#### SQLインジェクション修正の確認

```java
// 修正前（削除されるべきコード）
- String sql = "SELECT * FROM users WHERE name = '" + name + "'";
- Statement stmt = conn.createStatement();
- ResultSet rs = stmt.executeQuery(sql);

// 修正後（追加されるべきコード）
+ String sql = "SELECT * FROM users WHERE name = ?";
+ PreparedStatement stmt = conn.prepareStatement(sql);
+ stmt.setString(1, name);
+ ResultSet rs = stmt.executeQuery();
```

確認点：
- [ ] `?` プレースホルダーが使われているか
- [ ] `setString()` / `setInt()` などで値がバインドされているか
- [ ] `Statement` が `PreparedStatement` に変更されているか

#### ハードコード資格情報の修正確認

```java
// 修正前
- private static final String API_KEY = "dummy-not-a-real-secret-api-key-12345";

// 修正後
+ private static final String API_KEY = System.getenv("APP_API_KEY");
```

確認点：
- [ ] `System.getenv()` で環境変数から読み込んでいるか
- [ ] null チェックが追加されているか（任意）
- [ ] コメントが更新されているか

#### 依存ライブラリの更新確認

```xml
<!-- 修正前 -->
- <version>2.14.1</version>  <!-- log4j-core -->

<!-- 修正後 -->
+ <version>2.17.1</version>  <!-- log4j-core -->
```

確認点：
- [ ] Log4Shell の修正バージョン（2.17.1以上）に更新されているか
- [ ] commons-collections が 3.2.2 以上に更新されているか
- [ ] 不要な依存が追加されていないか

---

## やること④：修正MRのパイプラインで再スキャンを確認する

AI が作成した MR に対して、自動的にパイプラインが実行されます。

```
MR #5 のパイプライン:
  security-scan ⏳ Running...
        ↓
  security-scan ✅ PASSED（findings: 0件）

MR:
  ✅ マージ可能！
```

### 再スキャンが通ることを確認

```
1. MR #5 > Pipelines タブをクリック
2. 最新のパイプラインが緑（✅）になっていることを確認
3. セキュリティタブで findings が 0 件であることを確認
```

---

## やること⑤：MRを承認してマージする

パイプラインが通り、コードレビューが完了したら、人間がマージします。

```
1. MR #5 ページを開く
2. 「Approve」ボタンをクリック（承認）
3. 「Merge」ボタンをクリック（マージ実行）
```

> **これが全体ループの完了です。**  
> AIは修正とMR作成を自動化しましたが、  
> **マージの最終判断は人間が行いました。**

---

## まとめ：全体ループの振り返り

```
1. 開発者がコードをプッシュ
2. ASH スキャンが自動実行 → 脆弱性7件を検出
3. マージゲートが機能 → MRがブロックされた
4. 開発者が ai-autofix ジョブを手動トリガー
5. Claude Code が7件の脆弱性を自動修正
6. Claude Code が修正ブランチ + MR を自動作成
7. 人間がコードレビューを実施 ← 重要
8. 修正MRのパイプラインで再スキャン → 0件
9. 人間がMRを承認してマージ ← 重要
```

### セキュリティの責任分担

| タスク | 担当 |
|--------|------|
| コードの脆弱性検出 | ASH（自動） |
| 脆弱性の修正 | Claude Code（自動） |
| 修正コードのレビュー | **人間（必須）** |
| マージの承認 | **人間（必須）** |
| セキュリティポリシーの決定 | **人間（必須）** |

---

## ✅ チェックリスト

- [ ] フィーチャーブランチをプッシュしてゲートが機能することを確認した
- [ ] ai-autofix ジョブを手動トリガーした
- [ ] AI が作成した MR のコードレビューを実施した
- [ ] 修正内容が正しいことを確認した（PreparedStatement、環境変数、バージョン更新）
- [ ] 修正MRのパイプライン（再スキャン）が成功した
- [ ] 人間がマージボタンを押してマージを完了した

---

**おつかれさまでした！** 次は [付録: SVNからGitへの移行メモ](appendix-svn-to-git.md) をご覧ください。
