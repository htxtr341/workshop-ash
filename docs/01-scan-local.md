# モジュール1：ローカルスキャン

ASH（Automated Security Helper）をローカルで実行して、`app/` に含まれる脆弱性を検出します。

所要時間：**約45分**

---

## やること

`app/` ディレクトリには以下の3種類の脆弱性が意図的に含まれています。ASH を使ってこれらを検出します。

| # | 種類 | 場所 | 検出ツール |
|---|------|------|-----------|
| 1 | SQLインジェクション（CWE-89） | `UserService.java` | Semgrep |
| 2 | ハードコードシークレット | `App.java` | detect-secrets |
| 3 | 脆弱な依存ライブラリ（Log4Shell 等） | `pom.xml` | Grype |

---

## ステップ1：ASH のローカル実行

```bash
# リポジトリルートで実行
docker run --rm \
  -v "$(pwd):/src" \
  public.ecr.aws/q9a9p8s6/automated-security-helper:v3 \
  --source-dir /src \
  --output-dir /src/ash-output \
  --format sarif

echo "スキャン完了"
ls -la ash-output/
```

### 期待される結果

```
スキャン完了
total XX
-rw-r--r-- 1 ... aggregated_results.sarif
-rw-r--r-- 1 ... semgrep_results.sarif
-rw-r--r-- 1 ... grype_results.json
-rw-r--r-- 1 ... detect-secrets_results.json
```

---

## ステップ2：SARIFレポートの確認

### 指摘件数の確認

```bash
python3 -c "
import json
with open('ash-output/aggregated_results.sarif') as f:
    d = json.load(f)
for run in d.get('runs', []):
    tool = run.get('tool', {}).get('driver', {}).get('name', 'unknown')
    results = run.get('results', [])
    print(f'{tool}: {len(results)} 件')
"
```

### 期待される結果

```
semgrep: 2 件   （SQLインジェクション）
grype: 2 件     （Log4Shell、commons-collections）
detect-secrets: 1 件 （ハードコードシークレット）
```

### 詳細の確認

```bash
python3 -c "
import json
with open('ash-output/aggregated_results.sarif') as f:
    d = json.load(f)
for run in d.get('runs', []):
    tool = run['tool']['driver']['name']
    for result in run.get('results', []):
        rule = result.get('ruleId', 'N/A')
        msg = result.get('message', {}).get('text', '')[:100]
        for loc in result.get('locations', []):
            uri = loc['physicalLocation']['artifactLocation']['uri']
            line = loc['physicalLocation']['region']['startLine']
            print(f'[{tool}] {rule}')
            print(f'  場所: {uri}:{line}')
            print(f'  内容: {msg}')
            print()
"
```

---

## ステップ3：各脆弱性の確認

### 1. SQLインジェクション（Semgrep）

```bash
# 該当コードを確認
grep -n "WHERE name = '" app/src/main/java/com/example/workshop/UserService.java
```

**問題のあるコード**：
```java
String sql = "SELECT * FROM users WHERE name = '" + name + "'";
```

文字列連結でSQLを組み立てているため、`name` に `' OR '1'='1` のような文字列を渡すとSQLが改ざんされます。

**修正方法**（詳細は `solution` ブランチを参照）：
```java
// PreparedStatement を使う
String sql = "SELECT name, email FROM users WHERE name = ?";
PreparedStatement pstmt = conn.prepareStatement(sql);
pstmt.setString(1, name);
```

### 2. ハードコードシークレット（detect-secrets）

```bash
grep -n "API_KEY\|DB_PASSWORD" app/src/main/java/com/example/workshop/App.java
```

**問題のあるコード**：
```java
private static final String API_KEY = "dummy-not-a-real-secret-api-key-12345";
```

**修正方法**：
```java
// 環境変数から読み込む
private static final String API_KEY = System.getenv("API_KEY");
```

### 3. 脆弱な依存ライブラリ（Grype）

```bash
grep -A2 "log4j-core\|commons-collections" app/pom.xml
```

`pom.xml` で古いバージョンが使われています：
- `log4j-core 2.14.1` → CVE-2021-44228（Log4Shell）
- `commons-collections 3.2.1` → CVE-2015-6420

---

## 解説

### ASH とは

ASH（Automated Security Helper）は AWS が提供するセキュリティスキャンツールです。複数のスキャナ（Semgrep、Grype、detect-secrets 等）をコンテナにバンドルし、一つのコマンドでまとめてスキャンできます。

### SARIF 形式とは

SARIF（Static Analysis Results Interchange Format）は静的解析結果の標準フォーマットです。GitLab CI の SAST レポートや VS Code の拡張機能など、多くのツールで対応しています。

---

次は **`docs/02-ci-gate.md`** へ進んでください。
