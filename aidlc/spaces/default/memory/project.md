# Project-Level Rules

> Project-specific specialisation and corrections. Loaded after `org.md` and
> `team.md` as strict-additive guidance.
> Populated by practices-discovery and the self-learning loop.
>
> Use sparingly: most teams don't need a project layer. Reach for it
> only when this specific project needs stable, durable guidance beyond the
> team practice (for example, package-specific release checks or an additional
> regression suite for a legacy component).

## Way of Working

<!-- Project-specific specialisation. Example: -->
<!-- This monorepo requires package-scoped branch names and a package owner -->
<!-- review in addition to the team's normal merge policy. -->
<!-- A project that merges into another branch than team.md names says so on its own line, read before team.md's: -->
<!-- - **Integration branch**: develop -->

## Walking Skeleton

<!-- Project-specific specialisation. Example: -->
<!-- The walking skeleton must exercise the legacy service adapter as well -->
<!-- as the new service boundary. -->

## Testing Posture

<!-- Project-specific specialisation. -->

## Guard Policy

<!-- Project-specific. Mode: strict, relaxed, or off. Strict here holds for every intent, whatever one person asks in chat; relaxed or off here applies to every intent whose policy came from its scope, unless the person sets another; changing this line changes it. A section under the retired Change Control heading, written by an earlier release, is still read. -->

## Deployment

<!-- Project-specific specialisation. -->

## Code Style

<!-- Project-specific specialisation. -->

## Tech Stack

<!-- Technology choices locked for this project. -->

## Decided

<!-- Decisions made in earlier stages that should not be re-asked. -->
<!-- Format: DECIDED: [decision] (Stage [slug], [date]) -->

## Scope Overrides

<!-- Custom scope rules for this project. -->

## Forbidden

<!-- Populated by practices-discovery affirmation gate. -->
<!-- Format: - NEVER [behavior] (affirmed [date]) -->
<!-- Example: - NEVER throw exceptions across service layer boundaries (affirmed 2026-05-17) -->

- NEVER `fallbackToDestructiveMigration()` を使わない。例外は v1 からの更新の `fallbackToDestructiveMigrationFrom(1)` だけ（`CLAUDE.md`「実装のルール」、`README.md` 設計判断） (affirmed 2026-12-05)

- NEVER Gradle の出力を `| tail` などにパイプした終了コードでビルドの成否を判断しない（`CLAUDE.md`「ビルドとテスト」） (affirmed 2026-12-05)

- NEVER `main` ブランチ上で PR を作らない（`.claude/hooks/pre-pr-check.sh`） (affirmed 2026-12-05)

## Mandated

<!-- Populated by practices-discovery affirmation gate. -->
<!-- Format: - ALWAYS [behavior] (affirmed [date]) -->
<!-- Example: - ALWAYS use Result<T,E> for fallible operations in service layer (affirmed 2026-05-17) -->

- ALWAYS 作業ブランチは最新の `origin/main` から切り、PR を作る前に `git log origin/main..HEAD` で意図したコミットだけが入っていることを確かめる（`CLAUDE.md`「Git と PR」） (affirmed 2026-12-05)

- ALWAYS DB スキーマを変えるときは `@Database` の `version` を上げ、`Migrations.kt` に正式な `Migration` を追加して登録し、過去のすべてのバージョンから最新まで移行経路が揃っていることを確かめる（`CLAUDE.md`「実装のルール」、`README.md` 設計判断） (affirmed 2026-12-05)

- ALWAYS 機能を追加・変更したら、同じコミットで README の構成図・設計判断・画面構成を更新する（`CLAUDE.md`「Git と PR」） (affirmed 2026-12-05)

- ALWAYS 計算ロジックは Room や Android に依存しない純粋関数に切り出し、`app/src/test/` に JUnit4 のユニットテストを日本語のバッククォート名で書く（`CLAUDE.md`「ビルドとテスト」） (affirmed 2026-12-05)

- ALWAYS Gradle は `JAVA_HOME` に Android Studio 同梱の JDK を指定して実行し、成否は出力の `BUILD SUCCESSFUL` で判断する（`CLAUDE.md`「ビルドとテスト」） (affirmed 2026-12-05)

- ALWAYS 表示される数字や絞り込み結果の意味が変わる選択、DB スキーマや保存済みデータの扱いが変わる選択、依頼に無い機能や画面の追加に当たるときは、コードを書く前に選択肢とおすすめを添えてまとめて 1 回質問し、止まる（`CLAUDE.md`「仕様が曖昧なとき」） (affirmed 2026-12-05)

- ALWAYS UI を変えたら、PR の「未確認」欄にエミュレータで確かめてほしい点を書く（`CLAUDE.md`「ビルドとテスト」） (affirmed 2026-12-05)

- ALWAYS コミットメッセージは `Add:` / `Fix:` / `Update:` に日本語の要約を付け、本文に「何を・なぜ」を書く（`CLAUDE.md`「Git と PR」） (affirmed 2026-12-05)

- ALWAYS PR は squash マージする（`CLAUDE.md`「Git と PR」） (affirmed 2026-12-05)

## Corrections

<!-- Project-specific corrections from human feedback. -->
<!-- Format: NEVER/ALWAYS [behavior] (learned [date]) -->
