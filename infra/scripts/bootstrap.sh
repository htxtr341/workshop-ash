#!/bin/bash
# ワークショップ環境のセットアップスクリプト
# Runner 登録・ASH 動作確認などを自動化する

set -e

GITLAB_URL="http://localhost:8080"
RUNNER_TOKEN="${GITLAB_RUNNER_TOKEN:-}"  # GitLab の Settings > CI/CD > Runners から取得

echo "=== GitLab CE の起動を待っています... ==="
until curl -s -o /dev/null -w "%{http_code}" "${GITLAB_URL}/users/sign_in" | grep -q "200"; do
  echo "  まだ起動中... 30秒後に再試行します"
  sleep 30
done
echo "✅ GitLab CE が起動しました"

echo ""
echo "=== gitlab-runner の登録 ==="
if [ -z "${RUNNER_TOKEN}" ]; then
  echo "❌ GITLAB_RUNNER_TOKEN が設定されていません。"
  echo "   GitLab UI の Settings > CI/CD > Runners からトークンを取得して、"
  echo "   環境変数 GITLAB_RUNNER_TOKEN に設定してください。"
  exit 1
fi

docker exec gitlab-runner gitlab-runner register \
  --non-interactive \
  --url "${GITLAB_URL}" \
  --registration-token "${RUNNER_TOKEN}" \
  --executor "docker" \
  --docker-image "docker:24" \
  --docker-privileged \
  --description "workshop-runner" \
  --tag-list "workshop,docker" \
  --run-untagged="true" \
  --locked="false"

echo "✅ Runner 登録完了"

echo ""
echo "=== ASH の動作確認 ==="
# リポジトリルートに移動
cd "$(dirname "$0")/../.."

docker run --rm \
  -v "$(pwd):/src" \
  public.ecr.aws/q9a9p8s6/automated-security-helper:v3 \
  --source-dir /src \
  --output-dir /src/ash-output-test \
  --format sarif && \
  echo "✅ ASH の動作確認 OK（初回はイメージのダウンロードで数分かかります）" || \
  echo "❌ ASH の動作確認に失敗しました。Docker が起動しているか確認してください。"

echo ""
echo "=== セットアップ完了 ==="
echo "次のステップ: docs/00-setup.md の続きを確認してください"
