# モジュール4：フルループ体験

スキャン→AI修正→再スキャン→レビュー→マージの全体ループを通して体験します。

所要時間：**約30分**

---

## やること

モジュール1〜3で学んだことを組み合わせて、セキュアCIパイプラインの全体フローを一通り体験します。

---

## フローの全体像

```
1. コードをプッシュ
        ↓
2. security-scan ジョブ（自動）
        ↓ 脆弱性検出
3. MR がブロックされる
        ↓ 手動トリガー
4. ai-autofix ジョブ
        ↓ Claude Code が修正・MR作成
5. 修正MRの再スキャン（自動）
        ↓ スキャン成功
6. 人間がレビュー・承認
        ↓
7. マージ ✅
```

---

## ステップ1：現状確認（脆弱性あり）

```bash
# main ブランチでスキャンを実行（脆弱性が検出される）
docker run --rm \
  -v "$(pwd):/src" \
  public.ecr.aws/q9a9p8s6/automated-security-helper:v3 \
  --source-dir /src \
  --output-dir /src/ash-output \
  --format sarif
```

脆弱性が検出されてスキャンが失敗することを確認します。

---

## ステップ2：AI自動修正の実行

モジュール3の手順に従って `ai-autofix` ジョブを手動トリガーし、MR が作成されるのを待ちます。

---

## ステップ3：修正MRの再スキャン確認

AI が作成した MR に対して、`security-scan` ジョブが自動で実行されます。

```bash
# MR ブランチをチェックアウトして手動でも確認できる
git fetch gitlab
git checkout autofix/YYYYMMDD-HHMMSS-XXXXX

docker run --rm \
  -v "$(pwd):/src" \
  public.ecr.aws/q9a9p8s6/automated-security-helper:v3 \
  --source-dir /src \
  --output-dir /src/ash-output-verify \
  --format sarif

echo "スキャン完了（脆弱性がゼロになっているはずです）"
```

### 期待される結果

```
semgrep: 0 件
grype: 0 件
detect-secrets: 0 件
```

---

## ステップ4：人間によるレビューと承認

⚠️ **重要：AI は MR を作成するだけで、自動マージは行いません。**

マージは必ず人間が判断してください。以下の観点でレビューします：

### レビューチェックリスト

- [ ] **修正内容は妥当か**：PreparedStatement に変更されているか、SQL構造が変わっていないか
- [ ] **過剰な変更がないか**：修正と関係ないコードが変更されていないか（CLAUDE.md の「最小差分」ルール）
- [ ] **スキャンが成功しているか**：CI の `security-scan` ジョブが green になっているか
- [ ] **新たな問題を生んでいないか**：修正で別の問題が発生していないか
- [ ] **コミットメッセージが適切か**：CLAUDE.md のフォーマットに従っているか

---

## ステップ5：承認とマージ

GitLab UI で MR を承認し、マージします。

```bash
# または API でマージ
curl -s -X PUT -H "PRIVATE-TOKEN: ${GITLAB_TOKEN}" \
  "http://localhost:8080/api/v4/projects/1/merge_requests/<MR_ID>/merge" \
  --data "should_remove_source_branch=true"
```

---

## ガバナンス上の要点

### なぜ AI に自動マージさせないのか

1. **AI は万能ではない**：修正が完全に正確とは限りません。コンテキストを理解した人間のレビューが必要です。
2. **説明責任**：誰が何を承認したかの記録（監査ログ）が必要です。
3. **再スキャン成功は必要条件であって十分条件ではない**：スキャンをすり抜けるパターンもあります。

### 推奨されるガバナンス構成

```
[必須条件]
  ✅ security-scan パイプライン成功
  ✅ 2名以上のコードレビュー承認
  ✅ ブランチ保護ルールの適用

[推奨]
  ✅ AI修正のMRには「ai-autofix」ラベルを付けて追跡
  ✅ 定期的に solution ブランチとの差分を比較して品質確認
```

---

## ワークショップ完了 🎉

お疲れさまでした！このワークショップを通して、以下を体験しました：

1. ASH によるローカルセキュリティスキャン
2. CI/CD パイプラインへのスキャン組み込み
3. マージゲートによる自動ブロック
4. Claude Code（AI）による自動修正とMR作成
5. 人間によるレビュー・承認・マージ

本番環境への適用を検討する際は `facilitator/facilitator-guide.md` の「発展課題」セクションを参照してください。
