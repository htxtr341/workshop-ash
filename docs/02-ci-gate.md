# モジュール2：CIゲート設定

GitLab CI/CD パイプラインに ASH を組み込み、脆弱性があるコードのマージをブロックします。

所要時間：**約45分**

---

## やること

1. このリポジトリを GitLab CE にプッシュする
2. CI パイプラインが自動で ASH スキャンを実行することを確認する
3. 脆弱性のあるコードのMRがマージできないことを確認する（ゲート）

---

## ステップ1：GitLab CE にリポジトリをプッシュ

```bash
# GitLab CE にプロジェクトを作成（GitLab UI または API で）
# プロジェクト URL 例: http://localhost:8080/root/workshop-app

# リモートを追加（your-username を実際のユーザー名に変更）
git remote add gitlab http://localhost:8080/root/workshop-app.git

# プッシュ
git push gitlab main
```

### 期待される結果

GitLab UI の「CI/CD → パイプライン」に `security-scan` ジョブが表示され、実行される。

---

## ステップ2：パイプラインの実行確認

```bash
# パイプラインの状態を確認（GitLab API 経由）
# GITLAB_TOKEN は事前に設定した CI/CD 変数から取得
curl -s -H "PRIVATE-TOKEN: ${GITLAB_TOKEN}" \
  "http://localhost:8080/api/v4/projects/1/pipelines?ref=main&per_page=1" \
  | python3 -c "import json,sys; p=json.load(sys.stdin)[0]; print(f'パイプライン: {p[\"id\"]} - {p[\"status\"]}')"
```

`app/` に脆弱性が残っているため、パイプラインは **failed** になります。これが正常な動作です。

---

## ステップ3：マージゲートの設定

### ブランチ保護の設定

GitLab CE の UI で以下を設定してください：

1. **設定 → リポジトリ → 保護されたブランチ**
2. `main` ブランチを選択
3. **「マージには成功したパイプラインが必要」** を有効にする

これにより、`security-scan` ジョブが失敗すると MR がマージできなくなります。

---

## ステップ4：MRを作成してゲートを確認する

```bash
# 演習用ブランチを作成
git checkout -b feature/add-comment
echo "// テスト" >> app/src/main/java/com/example/workshop/App.java
git add -A && git commit -m "コメントを追加（テスト）"
git push gitlab feature/add-comment
```

GitLab UI で `feature/add-comment` → `main` への MR を作成してください。

### 期待される結果

- MR の画面で `security-scan` ジョブが **失敗** と表示される
- **「マージ」ボタンがグレーアウト**されてマージできない
- CI/CD レポートで脆弱性の一覧が確認できる

---

## 解説

### なぜパイプラインでゲートをかけるのか

コードレビューだけでは見落としが発生します。CI でスキャンを自動実行し、脆弱性があれば**物理的にマージできない**仕組みにすることで、セキュリティ上の問題がメインブランチに混入するリスクを大幅に下げられます。

### .ash/ash.yaml の役割

`.ash/ash.yaml` で設定した `severity_threshold: MEDIUM` により、中程度以上の脆弱性が1件でも検出されるとジョブが失敗します。プロジェクトのリスク許容度に応じて変更してください。

---

次は **`docs/03-ai-autofix.md`** へ進んでください。
