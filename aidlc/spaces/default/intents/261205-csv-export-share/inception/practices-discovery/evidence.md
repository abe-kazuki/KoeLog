# 証拠

> 状態: リード統合済み（Step 5）。調べた人: `aidlc-pipeline-deploy-agent`（リード、単独。協力エージェントなし、contribution ファイルなし）。
> 調べた時点: 2026-12-05T16:58:19Z（下書き）、2026-12-05T17:07:55Z（統合）。commit `abf2d34ec233232a9c45e1e6b8f06b7420578202`（`main`）。
> インタビュー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/practices-discovery/practices-discovery-questions.md`（Q1〜Q6、すべて回答済み）。
> AI-DLC 自体の導入物（`.claude/aidlc-common`, `.claude/tools`, `aidlc/` ワークスペースなど）はチームの進め方の証拠として扱っていない。

## 調べたもの

### リバースエンジニアリングの成果物

| ファイル | 使った内容 |
|---------|-----------|
| `aidlc/spaces/default/codekb/KoeLog/code-structure.md` | パッケージ構成、命名規約（`〜Screen` / `〜ViewModel` / `〜Entity` / `〜Row`）、純粋関数の置き場所、状態公開の型、KDoc の書き方 |
| `aidlc/spaces/default/codekb/KoeLog/technology-stack.md` | Kotlin 1.9.22、AGP 8.2.2、Gradle 8.2、テストライブラリ（JUnit 4.13.2、Robolectric 4.11.1、coroutines-test）、ktlint／detekt／カバレッジ／CI が未導入であること |
| `aidlc/spaces/default/codekb/KoeLog/dependencies.md` | 層の依存の向き（`data.model` は何にも依存しない、`ui.*` は `data.local` を直接使わない）、今回の機能に新しい外部依存が要らない見込み |
| `aidlc/spaces/default/codekb/KoeLog/code-quality-assessment.md` | テスト 8 ファイル・`@Test` 119 件、テストが無い層（一部 ViewModel・Composable・Migration）、CI なし・Hook が代わり、技術的負債 TD1〜TD7 |
| `aidlc/spaces/default/codekb/KoeLog/architecture.md` | MVVM + Repository、手動 DI、データの流れ、README の設計判断の要約 |
| `aidlc/spaces/default/codekb/KoeLog/business-overview.md` | アプリの目的、端末内だけにデータがあること、開発規約の要点 |

### プロジェクト自身の規約・設定

| ファイル・情報 | 読み取ったこと |
|---------------|---------------|
| `CLAUDE.md` | ビルド手順（Android Studio 同梱 JDK、`BUILD SUCCESSFUL` で判断）、テストの置き場所と命名、純粋関数への切り出し、集計は DAO の SQL、スキーマ変更の手順と `fallbackToDestructiveMigration()` の禁止、質問して止まる基準、ブランチ・コミット・README 更新・squash マージの規約 |
| `README.md`「設計判断」表（27 項目） | 層の分け方、手動 DI、Robolectric + 本物の Room でのテスト、スキーマ変更は正式な `Migration`、外部ライブラリを増やさない方針（Canvas で自作） |
| `.claude/hooks/pre-pr-check.sh` | `gh pr create` の前に、`main` 上でない・未コミットなし・`origin/main..HEAD` にコミットあり・`testDebugUnitTest assembleDebug` 成功を強制し、PR の中身を見せて一度止める。CI の代わりの唯一の品質ゲート |
| `.claude/agents/koelog-reviewer.md` | レビューの観点（範囲、Room・Migration、層の向き、テスト、README、PR の説明と「未確認」欄、コミットメッセージ）と、重大／要修正／軽微の分け方 |
| `gradle.properties` | `kotlin.code.style=official` |
| `app/build.gradle.kts` | `versionCode = 1` / `versionName = "1.0.0"`、release でも `isMinifyEnabled = false` |
| `docs/session-edit/`（01〜04） | 前回の機能（記録の編集）を、要件 → 設計 → タスク → 総点検の順に、それぞれ承認してから進めた記録 |
| リポジトリ直下 | `.github/` なし（CI なし）、`.editorconfig` なし、lint 設定なし |

### git 履歴

- `git log --oneline -30`: 20 コミット。2026-11-30 以降はすべて `(#番号)` 付きの 1 コミット（PR の squash マージ）。`git log --merges` は 0 件。
- メッセージはすべて `Add:` / `Fix:` / `Update:` + 日本語の要約（例外は初期の `Initial commit` と `Update README.md` の 2 件）。本文に「何を・なぜ」と、README を更新したことが書かれている（#19, #20）。
- ブランチ: `main`、`feature/aidlc-setup`、`feature/session-edit`、`origin/main`。タグは無い。
- #25（記録の編集）は T1〜T9 のタスク単位のコミットを squash したもの。T1 は「まず今の動きを試験で固定する」、以降は実装とテストを同じコミットに入れている。T9 は `koelog-reviewer` の指摘による修正。
- 直近の #26 で AI-DLC を導入（本ステージでは扱わない）。

## 推測したこと（根拠付き）

| 項目 | 推測 | 根拠 | 確かさ |
|------|------|------|-------|
| ブランチの運用 | `main` を幹にした短命ブランチ + PR + squash（GitHub Flow に近いトランクベース） | `CLAUDE.md`、マージコミット 0 件、`feature/*` ブランチ | 高い |
| 統合先ブランチ | `main` | `CLAUDE.md`、Hook が `origin/main` と比べる | 高い |
| テストの進め方 | 実装した層ごとに、同じコミットでテストを書く（test-after）。変更前に既存の動きをテストで固定することもある | #25 のコミット本文、テストと実装が同じコミット | 中（先に書いたかは履歴から区別できない） |
| カバレッジの基準 | 数値の下限なし。既存テストが全部通ることが条件 | 計測設定なし、Hook はテストの成功だけを見る | 高い（現状として） |
| 端から端まで動く薄い版を先に作るか | 前回はしていない（層ごとに下から積んだ） | `docs/session-edit/03-tasks.md`、#25 の T1〜T8 の順 | 中（今回の希望は別） |
| 配布・リリース | 配布の仕組みなし。`main` を開発者が手元でインストールして使う | `.github/` なし、タグなし、`versionCode = 1` のまま | 中（意図は不明） |
| 品質ゲート | PR 作成前の Hook（ビルド + ユニットテスト）と `koelog-reviewer` の点検 | Hook の中身、#25 の T9 | 高い |
| コードスタイル | Kotlin 公式スタイル、静的解析なし、層の向きと命名の規約は README と reviewer が担保 | `gradle.properties`、`technology-stack.md` | 高い |

## 本ステージの範囲外（今回の依頼に無いので扱わない）

- CI（GitHub Actions など）の追加、ktlint／detekt・カバレッジ計測の導入。弱点としては記録しておく（`code-quality-assessment.md` の TD6）。
- このスコープ（classic）では ci-pipeline と Operation の各ステージは実行しない（`aidlc-state.md`）。

## インタビューで決まったこと

証拠からは決められなかった、チームの意図に関わる点。本人はすべてリードのおすすめを選んだ。

| # | 質問 | 回答 | 反映先 |
|---|------|------|-------|
| Q1 | 今回の機能の PR の分け方 | A. 1 つの PR にまとめ、中で段階ごとにコミットを分ける | `team-practices.md` Way of Working |
| Q2 | 最初に端から端まで動く薄い版を作るか | A. 作る（まず最低限の CSV を共有シートで送れるようにしてから、列や書式を足す） | `team-practices.md` Walking Skeleton |
| Q3 | テストを書く順番 | B. CSV の組み立て・エスケープなど計算の部分はテストを先に書き、ほか（共有・画面など）は作ってから書く | `team-practices.md` Testing Posture（`Methodology: custom`） |
| Q4 | テストの量の基準 | A. 今までどおり。新しい計算には境界値付きのユニットテスト、既存テストは全部通る、カバレッジの数値は測らない | `team-practices.md` Testing Posture |
| Q5 | マージ後のリリースの区切り | A. 区切りは作らない。マージ後に Android Studio から手元の端末へインストールする | `team-practices.md` Deployment |
| Q6 | 見つかったルールの扱い | A. 12 件（ALWAYS 9 件、NEVER 3 件）をすべて記録する | `discovered-rules.md` |

統合先 `main`、squash マージ、コミットメッセージの書き方、Kotlin 公式スタイルと層の向きは、証拠で確定していたため質問しなかった。

## 残っている不確かさ

- 既存のテスト（`@Test` 119 件）は、このステージでは実行していない。今すべて通るかは未確認。Construction（code-generation）の開始前に、`./gradlew testDebugUnitTest assembleDebug --console=plain` を基準として実行する必要がある。
- 薄い版で共有シートが開くかは、エージェントからは確かめられない。エミュレータか実機で本人に確かめてもらう（PR の「未確認」欄に書く）。
- これまでテストを先に書いていたか後に書いていたかは、squash 後の履歴からは確かめられない。今後の進め方は Q3 で決まったので、運用には影響しない。
- 12 件のルールは `CLAUDE.md` と AI-DLC の `project.md` の両方に載る。`CLAUDE.md` を変えたときは、`project.md` 側も合わせて直す必要がある（行ごとに出典を書いてある）。
- 前回の進め方（AI-DLC v1 の手動の要件 → 設計 → タスク）が今後も標準なのかは分からない（#26 は「Week 3 の手動の進め方と比べる」ための準備と書いている）。今回の機能は AI-DLC v2 の流れで進める。
