# 見つかったルール

> 状態: リード統合済み（Step 5）。インタビュー Q6 で、プロジェクト自身の文書（`CLAUDE.md`, `README.md` の「設計判断」, `.claude/hooks/pre-pr-check.sh`）に書かれた 12 件をすべて記録することに決まった。承認ゲートの後、`aidlc/spaces/default/memory/project.md` に記録される。
> 各行の末尾の括弧は出典。証拠の詳細は [evidence.md](evidence.md)。

## Mandated

- ALWAYS 作業ブランチは最新の `origin/main` から切り、PR を作る前に `git log origin/main..HEAD` で意図したコミットだけが入っていることを確かめる（`CLAUDE.md`「Git と PR」）
- ALWAYS DB スキーマを変えるときは `@Database` の `version` を上げ、`Migrations.kt` に正式な `Migration` を追加して登録し、過去のすべてのバージョンから最新まで移行経路が揃っていることを確かめる（`CLAUDE.md`「実装のルール」、`README.md` 設計判断）
- ALWAYS 機能を追加・変更したら、同じコミットで README の構成図・設計判断・画面構成を更新する（`CLAUDE.md`「Git と PR」）
- ALWAYS 計算ロジックは Room や Android に依存しない純粋関数に切り出し、`app/src/test/` に JUnit4 のユニットテストを日本語のバッククォート名で書く（`CLAUDE.md`「ビルドとテスト」）
- ALWAYS Gradle は `JAVA_HOME` に Android Studio 同梱の JDK を指定して実行し、成否は出力の `BUILD SUCCESSFUL` で判断する（`CLAUDE.md`「ビルドとテスト」）
- ALWAYS 表示される数字や絞り込み結果の意味が変わる選択、DB スキーマや保存済みデータの扱いが変わる選択、依頼に無い機能や画面の追加に当たるときは、コードを書く前に選択肢とおすすめを添えてまとめて 1 回質問し、止まる（`CLAUDE.md`「仕様が曖昧なとき」）
- ALWAYS UI を変えたら、PR の「未確認」欄にエミュレータで確かめてほしい点を書く（`CLAUDE.md`「ビルドとテスト」）
- ALWAYS コミットメッセージは `Add:` / `Fix:` / `Update:` に日本語の要約を付け、本文に「何を・なぜ」を書く（`CLAUDE.md`「Git と PR」）
- ALWAYS PR は squash マージする（`CLAUDE.md`「Git と PR」）

## Forbidden

- NEVER `fallbackToDestructiveMigration()` を使わない。例外は v1 からの更新の `fallbackToDestructiveMigrationFrom(1)` だけ（`CLAUDE.md`「実装のルール」、`README.md` 設計判断）
- NEVER Gradle の出力を `| tail` などにパイプした終了コードでビルドの成否を判断しない（`CLAUDE.md`「ビルドとテスト」）
- NEVER `main` ブランチ上で PR を作らない（`.claude/hooks/pre-pr-check.sh`）
