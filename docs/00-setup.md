# モジュール0：セットアップ

このモジュールでは、ワークショップに必要なツールをインストールし、GitLab CE 環境を起動します。

所要時間：**約30分**

---

## 前提確認

以下のコマンドを実行してバージョンを確認してください。

```bash
docker --version          # 20.10 以上
docker compose version    # v2.0 以上
git --version             # 2.30 以上
```

---

## ステップ1：リポジトリのクローン

```bash
# GitHub からクローン
git clone https://github.com/<your-org>/workshop-gitlab.git
cd workshop-gitlab
```

---

## ステップ2：GitLab CE と gitlab-runner の起動

`infra/docker-compose.yml` を使って GitLab CE と Runner を起動します。

```bash
cd infra
docker compose up -d
```

GitLab CE の起動には **5〜10分** かかります。以下のコマンドで起動を確認してください。

```bash
# 起動ログを確認（"GitLab is up" が出るまで待つ）
docker compose logs -f gitlab | grep "GitLab is up"
```

ブラウザで `http://localhost:8080` を開いて GitLab の画面が表示されれば OK です。

### 初期パスワードの取得

```bash
docker exec gitlab grep 'Password:' /etc/gitlab/initial_root_password
```

- ユーザー名：`root`
- パスワード：上記コマンドで取得した値

---

## ステップ3：uv のインストール

`uv` は Python パッケージマネージャーで、Claude Code のインストールに使います。

```bash
curl -LsSf https://astral.sh/uv/install.sh | sh
source ~/.bashrc   # または source ~/.zshrc
uv --version
```

---

## ステップ4：ASH のインストールと動作確認

ASH（Automated Security Helper）はコンテナで実行するので、Docker が使えれば追加インストール不要です。

### 動作確認（ローカルモード）

```bash
# リポジトリルートに戻る
cd ..

# ASH をコンテナモードで実行（初回はイメージのダウンロードに数分かかります）
docker run --rm \
  -v "$(pwd):/src" \
  public.ecr.aws/q9a9p8s6/automated-security-helper:v3 \
  --source-dir /src \
  --output-dir /src/ash-output \
  --format sarif

# スキャン結果を確認
ls ash-output/
```

3種類の脆弱性（SQLインジェクション、ハードコードシークレット、脆弱な依存）が検出されれば成功です。

---

## ステップ5：Claude Code CLI のセットアップ

```bash
# Claude Code のインストール
uv tool install claude-code

# バージョン確認
claude --version
```

### AWS Bedrock（東京）の設定

Claude Code は Amazon Bedrock を推論バックエンドとして使用します。

#### IAM ロールの準備（事前準備）

ワークショップの進行役が以下を事前に作成します：

1. **OIDCプロバイダ**：GitLab インスタンスの URL を登録
2. **IAM ロール**：以下のポリシーをアタッチ
   ```json
   {
     "Version": "2012-10-17",
     "Statement": [{
       "Effect": "Allow",
       "Action": [
         "bedrock:InvokeModel",
         "bedrock:InvokeModelWithResponseStream"
       ],
       "Resource": "arn:aws:bedrock:ap-northeast-1::foundation-model/*"
     }]
   }
   ```

#### GitLab CI/CD 変数の設定

GitLab の **設定 → CI/CD → 変数** で以下を登録してください（いずれも保護変数に設定）：

| 変数名 | 値 | 保護 |
|--------|------|------|
| `AWS_BEDROCK_ROLE_ARN` | `arn:aws:iam::<account-id>:role/<role-name>` | ✅ |
| `GITLAB_TOKEN` | GitLab アクセストークン（api スコープ） | ✅ |

---

## セットアップ完了確認

以下がすべて確認できれば、モジュール1に進めます。

- [ ] `http://localhost:8080` で GitLab CE にログインできる
- [ ] `docker run ... automated-security-helper:v3` でスキャンが実行できる
- [ ] `claude --version` でバージョンが表示される
- [ ] GitLab CI/CD 変数に `AWS_BEDROCK_ROLE_ARN` が設定されている

次は **`docs/01-scan-local.md`** へ進んでください。
