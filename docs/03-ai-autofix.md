# モジュール3：AI自動修正

Claude Code をヘッドレスモードで実行し、ASH が検出した脆弱性を自動修正させてMRを作成させます。

所要時間：**約60分**

---

## やること

1. GitLab CI の `ai-autofix` ジョブを手動トリガーで実行する
2. Claude Code が脆弱性を修正してMRを自動作成することを確認する
3. 作成されたMRの内容をレビューする

---

## 前提確認

- `security-scan` ジョブが失敗している（脆弱性が検出されている）
- GitLab CI/CD 変数に `AWS_BEDROCK_ROLE_ARN` と `GITLAB_TOKEN` が設定済み

---

## ステップ1：ai-autofix ジョブの手動トリガー

GitLab UI の **CI/CD → パイプライン** から、最新の失敗パイプラインを開いてください。

`ai-autofix` ジョブの横にある **▶（実行）ボタン** をクリックしてジョブを開始します。

または、API で実行することもできます：

```bash
# パイプラインIDを確認
PIPELINE_ID=$(curl -s -H "PRIVATE-TOKEN: ${GITLAB_TOKEN}" \
  "http://localhost:8080/api/v4/projects/1/pipelines?ref=main&per_page=1" \
  | python3 -c "import json,sys; print(json.load(sys.stdin)[0]['id'])")

# ai-autofix ジョブIDを取得
JOB_ID=$(curl -s -H "PRIVATE-TOKEN: ${GITLAB_TOKEN}" \
  "http://localhost:8080/api/v4/projects/1/pipelines/${PIPELINE_ID}/jobs" \
  | python3 -c "
import json,sys
jobs = json.load(sys.stdin)
for j in jobs:
    if j['name'] == 'ai-autofix':
        print(j['id'])
        break
")

# ジョブを手動トリガー
curl -s -X POST -H "PRIVATE-TOKEN: ${GITLAB_TOKEN}" \
  "http://localhost:8080/api/v4/projects/1/jobs/${JOB_ID}/play"
```

### 期待される結果

`ai-autofix` ジョブが開始され、ジョブログに以下のようなメッセージが表示される：
```
=== Claude Code による自動修正開始 ===
（Claude Code の出力が続く...）
✅ 修正完了。MR を確認してレビューしてください。
```

---

## ステップ2：自動作成されたMRの確認

GitLab UI の **マージリクエスト** を開くと、`autofix/YYYYMMDD-HHMMSS-<pipeline-id>` という名前の MR が作成されています。

MR の内容を確認してください：

- **変更ファイル一覧**：修正されたファイルを確認
- **コミットメッセージ**：`CLAUDE.md` のフォーマットに従っているか確認
- **MR説明**：修正した脆弱性の一覧と修正内容が記載されているか確認

---

## ステップ3：修正内容の確認

```bash
# MR ブランチをローカルで確認
git fetch gitlab
git checkout autofix/YYYYMMDD-HHMMSS-XXXXX  # 実際のブランチ名に変更

# 差分を確認
git diff main -- app/
```

### SQLインジェクション修正の確認

```bash
grep -n "PreparedStatement\|setString" app/src/main/java/com/example/workshop/UserService.java
```

PreparedStatement が使われていれば修正成功です。

### シークレット修正の確認

```bash
grep -n "System.getenv\|API_KEY" app/src/main/java/com/example/workshop/App.java
```

`System.getenv()` に変更されていれば修正成功です。

---

## 解説

### Claude Code のヘッドレスモード

`claude --headless` は対話なしで Claude Code を実行するモードです。CI/CD パイプラインから呼び出す際に使用します。`CLAUDE.md` に記述されたルールを参照して修正内容を決定します。

### OIDC 認証の仕組み

```
GitLab CI ジョブ
    ↓ OIDC トークン発行
AWS STS（AssumeRoleWithWebIdentity）
    ↓ 一時的な認証情報を取得
Amazon Bedrock（東京リージョン）
    ↓ Claude モデルを呼び出し
修正・コミット・MR作成
```

静的な AWS キーをリポジトリや CI 変数に保存せず、OIDC で都度認証することで、キーの漏洩リスクを排除できます。

---

次は **`docs/04-full-loop.md`** へ進んでください。
