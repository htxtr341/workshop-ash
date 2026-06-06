# Claude Code 修正ルール

このファイルは、Claude Code がこのリポジトリで脆弱性修正を行う際に従うべきルールを定義します。

## 基本方針

### 1. 最小差分で修正する
- 脆弱性の修正に**直接関係しない変更を加えない**
- コードの整形・リファクタリング・機能追加は修正スコープ外
- 変更は脆弱性を修正するために必要な最小限にとどめること
- 複数の脆弱性がある場合は、1つずつ独立したコミットで修正する

### 2. 修正理由をコミットメッセージとMR説明に明記する
コミットメッセージのフォーマット：
```
fix(security): <修正内容の一行要約>

- CVE/CWE番号（該当する場合）
- 脆弱性の概要
- 修正内容の説明
- SARIFファイルの該当ルールID
```

MRの説明には以下を含めること：
- 修正した脆弱性の一覧
- 修正前後のコードの差分説明
- 関連するSARIFのfinding ID

### 3. 既存のコードスタイルに合わせる
- インデント（スペース/タブ）は既存ファイルの設定を維持する
- 命名規則（camelCase/snake_case等）は既存コードに合わせる
- コメントの言語（日本語/英語）は周囲のコードに合わせる
- Javaの場合はGoogle Java Style Guideに準拠する

### 4. 依存の更新は互換性を壊さない範囲で行う
- メジャーバージョンの更新は原則行わない（APIの破壊的変更の可能性があるため）
- セキュリティパッチが含まれる最新の**マイナーバージョン**を使用する
- `pom.xml` のバージョン変更後は依存ツリーを確認する（`mvn dependency:tree`）
- 推移的依存の脆弱性はBOMまたは `<dependencyManagement>` で対処する

### 5. 秘密情報はコードに書かず環境変数/シークレットストアへ移す
ハードコードされた秘密情報を見つけた場合：

**Javaの場合：**
```java
// 修正前（NG）
private static final String API_KEY = "actual-secret-value";

// 修正後（OK）
private static final String API_KEY = System.getenv("API_KEY");
```

- GitLab CI変数または AWS Secrets Manager を参照するよう変更する
- `.env.example` ファイルに必要な環境変数の一覧を記載する（値は記載しない）
- 既にコミット済みの秘密情報については、コメントで `git filter-repo` の使用を推奨する

### 6. SQLインジェクション修正はPreparedStatementを使用する
文字列連結でSQLを組み立てているコードは**必ず `PreparedStatement` に置き換える**：

```java
// 修正前（NG）：SQLインジェクション脆弱性あり
String sql = "SELECT * FROM users WHERE name = '" + name + "'";
Statement stmt = conn.createStatement();
ResultSet rs = stmt.executeQuery(sql);

// 修正後（OK）：PreparedStatementを使用
String sql = "SELECT * FROM users WHERE name = ?";
PreparedStatement pstmt = conn.prepareStatement(sql);
pstmt.setString(1, name);
ResultSet rs = pstmt.executeQuery();
```

- JPA/Hibernateを使用している場合はParameterized QueryまたはCriteria APIを使用する
- ORMを使用している場合はネイティブクエリの文字列連結も禁止

### 7. SARIFファイルを参照して修正対象を特定する
修正開始前に以下のコマンドでSARIFファイルを確認する：

```bash
# 検出された脆弱性の一覧を表示
python3 -c "
import json
with open('ash-output/aggregated_results.sarif') as f:
    d = json.load(f)
for run in d.get('runs', []):
    tool = run.get('tool', {}).get('driver', {}).get('name', 'unknown')
    for result in run.get('results', []):
        rule = result.get('ruleId', 'N/A')
        msg = result.get('message', {}).get('text', '')[:80]
        locations = result.get('locations', [])
        for loc in locations:
            uri = loc.get('physicalLocation', {}).get('artifactLocation', {}).get('uri', '')
            line = loc.get('physicalLocation', {}).get('region', {}).get('startLine', '?')
            print(f'[{tool}] {rule} @ {uri}:{line} - {msg}')
"
```

- 各findingのruleIdとlocationを確認してから修正を開始する
- 1つのfindingの修正が別のfindingに影響しないか確認する

### 8. 修正後にASHスキャンが通ることを確認する
修正完了後、以下のコマンドでローカルスキャンを実行して確認する：

```bash
docker run --rm \
  -v "$(pwd):/src" \
  public.ecr.aws/q9a9p8s6/automated-security-helper:v3 \
  --source-dir /src \
  --output-dir /src/ash-output \
  --format sarif
```

- スキャン結果のfinding数が0になっていることを確認する
- 新たな脆弱性を混入させていないことを確認する
- 確認後にコミットしてMRを作成する

## 対象外の操作

Claude Code は以下の操作を**行ってはならない**：

- テストコードの削除・無効化
- セキュリティ機能（認証・認可・暗号化）の無効化
- `.gitignore` に秘密情報のファイルを追加して隠蔽すること
- `ash.yaml` のスキャン設定を緩めること（`severity_threshold` の引き上げ等）
- 脆弱な依存ライブラリを単に `exclude_paths` に追加して回避すること

## 参考資料

- [ASH ドキュメント](https://github.com/awslabs/automated-security-helper)
- [OWASP Top 10](https://owasp.org/www-project-top-ten/)
- [CWE Top 25](https://cwe.mitre.org/top25/)
- [GitLab CI/CD SAST](https://docs.gitlab.com/ee/user/application_security/sast/)
