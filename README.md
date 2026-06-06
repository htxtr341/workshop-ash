# セキュアCIパイプライン ワークショップ

## ワークショップの目的

このワークショップでは、**GitLab CE 上でセキュアなCIパイプラインを構築・体験**します。  
実際に脆弱性を含んだコードをスキャンし、マージゲートで食い止め、さらに Claude Code（AI）に自動修正させるまでの一連のフローを学びます。

## 学習到達目標

1. **セキュリティスキャン**：AWS ASH（Automated Security Helper v3）をローカルおよびCI上で実行し、SARIFレポートを理解できる
2. **マージゲート**：GitLab CI/CD のパイプラインで脆弱性があるコードのマージをブロックできる
3. **AI自動修正**：Claude Code をヘッドレスモードで実行し、脆弱性を自動修正してMRを作成させることができる
4. **フルループ**：スキャン→AI修正→再スキャン→人間レビューの安全なループを回せる

## 所要時間

**半日（約4時間）**

| モジュール | 内容 | 時間 |
|-----------|------|------|
| モジュール0 | セットアップ | 30分 |
| モジュール1 | ローカルスキャン | 45分 |
| モジュール2 | CIゲート設定 | 45分 |
| モジュール3 | AI自動修正 | 60分 |
| モジュール4 | フルループ体験 | 30分 |
| バッファ | Q&A・トラブルシュート | 30分 |

## 前提ツール

ワークショップ開始前に以下のツールをインストールしてください。

| ツール | 確認コマンド | 推奨バージョン |
|--------|-------------|--------------|
| Docker | `docker --version` | 20.10以上 |
| Docker Compose | `docker compose version` | v2.0以上 |
| git | `git --version` | 2.30以上 |
| uv | `uv --version` | 0.4以上 |
| Claude Code CLI | `claude --version` | 最新版 |

### インストール方法

```bash
# uv のインストール
curl -LsSf https://astral.sh/uv/install.sh | sh

# Claude Code CLI のインストール
uv tool install claude-code
```

## アジェンダ

### モジュール0：セットアップ（`docs/00-setup.md`）
- Docker Compose で GitLab CE と gitlab-runner を起動
- ASH のインストールと動作確認
- Claude Code CLI の設定（AWS Bedrock 東京リージョン）

### モジュール1：ローカルスキャン（`docs/01-scan-local.md`）
- ASH をローカルで実行して脆弱性を検出
- SARIFレポートの見方を理解する

### モジュール2：CIゲート（`docs/02-ci-gate.md`）
- `.gitlab-ci.yml` を使ってCIパイプラインを設定
- 脆弱性があるMRがマージされないことを確認

### モジュール3：AI自動修正（`docs/03-ai-autofix.md`）
- Claude Code をヘッドレスモードで起動
- SARIFファイルを渡して脆弱性を修正させMRを作成させる

### モジュール4：フルループ（`docs/04-full-loop.md`）
- スキャン→AI修正→再スキャン→レビューの全体ループを体験
- AIが作ったMRを人間がレビューして最終承認する

## 運用方式：GitHub保管 ＋ GitLab CE実行

このワークショップのソースコードは **GitHub** にホストされていますが、  
実際のCI/CDパイプラインは **ローカルの GitLab CE**（Docker Compose で起動）で実行します。

```
GitHub（コード保管）
    ↓ git clone / git push
ローカル GitLab CE（CI実行）
    ↓ パイプライン
ASH セキュリティスキャン
    ↓ 脆弱性検出
Claude Code 自動修正 → MR作成
```

### セットアップ手順の概要

1. このリポジトリを GitLab CE にインポートまたは push する
2. `infra/docker-compose.yml` で GitLab CE を起動する
3. CI/CD 変数を GitLab に設定する（`docs/00-setup.md` 参照）

## solutionブランチについて

**`solution` ブランチ**には、このワークショップの演習で修正すべき脆弱性をすべて修正済みのコードが含まれています。

- 詰まったときの参考として使用してください
- AI自動修正の期待結果と比較するベースラインとして活用できます
- 差分確認：`git diff main solution -- app/`

## ディレクトリ構成

```
secure-pipeline-workshop/
├── README.md               # このファイル
├── CLAUDE.md               # Claude Code向けの修正ルール
├── .gitlab-ci.yml          # GitLab CI/CDパイプライン定義
├── .gitignore
├── .ash/
│   └── ash.yaml            # ASHスキャン設定
├── app/                    # 演習用Javaアプリケーション（脆弱性あり）
├── docs/                   # モジュールごとの手順書
├── infra/                  # Docker Compose・セットアップスクリプト
└── facilitator/            # ファシリテーター向けガイド
```

## ライセンス・注意事項

- **`app/` 配下のコードは意図的に脆弱性を含んでいます。** 本番環境では使用しないでください。
- ワークショップ終了後は `docker compose down -v` でGitLab CEを停止することを推奨します。
- AWS Bedrock の使用には料金が発生する場合があります。東京リージョン（ap-northeast-1）での利用を想定しています。
