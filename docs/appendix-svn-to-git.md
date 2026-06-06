# 付録：SVN から Git への移行メモ

SVN（Subversion）を使っているプロジェクトを Git へ移行する際の参考メモです。

---

## 基本的な移行手順

```bash
# git svn を使って SVN リポジトリを Git に変換
git svn clone https://svn.example.com/repos/myproject \
  --stdlayout \
  --authors-file=authors.txt \
  myproject-git

cd myproject-git

# リモートブランチをローカルブランチに変換
git for-each-ref refs/remotes/origin --format='%(refname:short)' | \
  grep -v 'trunk\|tags' | \
  while read branch; do
    local_branch="${branch#origin/}"
    git branch "$local_branch" "$branch"
  done

# GitLab にプッシュ
git remote add origin http://localhost:8080/root/myproject.git
git push origin --all
git push origin --tags
```

---

## authors.txt の形式

SVN のコミット者名と Git のユーザー情報をマッピングします。

```
svn-username = 本名 <email@example.com>
john = John Doe <john.doe@example.com>
```

---

## 注意事項

- 大きなバイナリファイルが SVN にある場合は `git lfs` の利用を検討してください
- `.svn` ディレクトリは `.gitignore` に追加してください
- SVN の `externals` は Git の `submodule` または `subtree` で代替できます
