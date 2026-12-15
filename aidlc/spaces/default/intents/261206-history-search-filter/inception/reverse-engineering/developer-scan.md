# Developer Code Scan — KoeLog（フル再スキャン）

- 対象: リポジトリ全体（スナップショットのパス `./`）
- 基準コミット: 82f76dea8b131620a5727398612c65016e2a6e00
- インテント: Issue #9「履歴画面で、単語のテキスト検索とアクセント型での絞り込みができるようにする」

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`
  - `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/file_paths.xml`
  - `app/src/main/java/com/abekazuki/koelog/KoeLogApplication.kt`, `MainActivity.kt`
  - `app/src/main/java/com/abekazuki/koelog/data/local/`（`KoeLogDatabase.kt`, `Migrations.kt`, `Converters.kt`, `dao/` 3 本, `entity/` 3 本, `relation/PracticeSessionWithDetails.kt`）
  - `app/src/main/java/com/abekazuki/koelog/data/model/`（全 13 ファイル）
  - `app/src/main/java/com/abekazuki/koelog/data/repository/`（全 3 ファイル）
  - `app/src/main/java/com/abekazuki/koelog/data/export/`（全 2 ファイル）
  - `app/src/main/java/com/abekazuki/koelog/ui/history/`（`HistoryScreen.kt`, `HistoryViewModel.kt`, `HistoryPeriod.kt`, `SessionDetailViewModel.kt`）
  - `app/src/main/java/com/abekazuki/koelog/ui/components/`（`PracticeSessionCard.kt`, `AccentTypeSelector.kt`）
  - `app/src/main/java/com/abekazuki/koelog/ui/navigation/KoeLogNavGraph.kt`
  - `app/src/main/java/com/abekazuki/koelog/ui/analytics/AnalyticsViewModel.kt`
  - `app/src/main/java/com/abekazuki/koelog/ui/record/RecordUiState.kt`（間違いの入力判定部分）
  - `README.md`, `CLAUDE.md`, `.gitignore`
- **Skimmed only**:
  - `app/src/main/java/com/abekazuki/koelog/ui/record/`（`RecordScreen.kt`, `SessionEditScreen.kt`, `SessionForm.kt`, `RecordViewModel.kt` は宣言・シグネチャの単位）
  - `app/src/main/java/com/abekazuki/koelog/ui/analytics/`（`AnalyticsScreen.kt`, `ExportState.kt`, `ShareIntent.kt`, `RatingLineChart.kt`）
  - `app/src/main/java/com/abekazuki/koelog/ui/history/SessionDetailScreen.kt`, `DeleteSessionDialog.kt`
  - `app/src/main/java/com/abekazuki/koelog/ui/components/`（`RatingSelector.kt`, `ConfirmDialog.kt`, `DrillRecordText.kt`）, `ui/theme/`
  - `app/src/main/res/`（アイコン・`values/`）, `app/proguard-rules.pro`
  - `app/src/test/`（テスト名・セットアップ・偽 Repository の形を確認。本文は一部のみ）
  - `docs/session-edit/`（過去機能の要件・設計・タスク・レビュー記録）
  - `gradlew`, `gradlew.bat`
  - プロジェクト独自のツール: `.claude/hooks/pre-pr-check.sh`, `.claude/agents/koelog-reviewer.md`（存在と役割のみ）
- **Left out**:
  - `build/`（ルートのビルド出力、`.gitignore` 対象）
  - `app/build/`（ビルド出力、`.gitignore` 対象）
  - `.gradle/`（Gradle キャッシュ）
  - `.idea/`（IDE 設定）
  - `.kotlin/`（Kotlin コンパイラのキャッシュ）
  - `local.properties`（端末固有、`.gitignore` 対象）
  - `gradle/wrapper/gradle-wrapper.jar`（バイナリ）
  - `.git/`
  - AI-DLC 自身のインストールとワークスペース（`.claude/` のうち上記 2 ファイル以外、`aidlc/`）

### Packages Found
- `:app`（`com.abekazuki.koelog`）— Android アプリケーション — Kotlin — 単一モジュール。練習記録の入力・履歴・分析・CSV 書き出し
  - `data.local` — Room DB（Entity / DAO / Relation / Migration / TypeConverter）
  - `data.model` — ドメインモデルと純粋関数（`PracticeStats`, `SessionSummary`, `SessionChanges`, `PracticeLogCsv`）
  - `data.repository` — Repository インターフェースと実装（Entity ↔ ドメイン変換、トランザクション）
  - `data.export` — CSV ファイル書き出し（`FileProvider`）
  - `ui.record` / `ui.history` / `ui.analytics` — 画面ごとの Screen + ViewModel
  - `ui.components` / `ui.navigation` / `ui.theme` — 共通部品・ボトムナビ・テーマ

### Build System
- **Type**: Gradle（Kotlin DSL）、Gradle Wrapper 8.2
- **Config Files**: `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`（バージョンカタログ `libs.versions.toml` は無く、バージョンは直書き）
- **Build Dependencies**: ルート → `:app` のみ（マルチモジュールではない）。KSP で Room のコードを生成

### APIs Discovered
- ネットワーク API — なし（HTTP 通信・権限なし）
- Room DAO（アプリ内部の永続化 API）— `app/src/main/java/com/abekazuki/koelog/data/local/dao/` — `PracticeSessionDao` 10 メソッド、`DrillRecordDao` 8 メソッド、`MistakeDao` 5 メソッド
- Repository インターフェース — `data/repository/PracticeSessionRepository.kt` — 16 メソッド
- Android コンポーネント — `AndroidManifest.xml` — `MainActivity`（LAUNCHER）、`FileProvider`（`${applicationId}.fileprovider`、非公開、`exports/` のみ）
- 画面遷移ルート — `MainActivity.kt` — `record` / `history` / `analytics` / `session_detail/{sessionId}` / `session_edit/{sessionId}`

### Frameworks & Libraries
- Android Gradle Plugin — 8.2.2 — ビルド
- Kotlin — 1.9.22（`jvmTarget` 17）— 言語
- KSP — 1.9.22-1.0.17 — Room のコード生成
- Compose BOM — 2024.02.00（Compose Compiler 1.5.10）— UI
- Material3 — BOM 管理 — UI 部品
- Navigation Compose — 2.7.7 — 画面遷移
- Lifecycle ViewModel / Runtime Compose — 2.7.0 — ViewModel・状態収集
- Room（runtime / ktx / compiler）— 2.6.1 — ローカル DB
- AndroidX Core KTX — 1.12.0、Activity Compose — 1.8.2
- テスト: JUnit 4.13.2、Robolectric 4.11.1、AndroidX Test Core 1.5.0、kotlinx-coroutines-test 1.7.1
- SDK: compileSdk / targetSdk 34、minSdk 26

### Test Coverage
- **Test Directories**: `app/src/test/java/com/abekazuki/koelog/`（ユニットテスト 12 ファイル・約 177 件）。`app/src/androidTest/` は無い
- **Test Frameworks**: JUnit4（日本語のバッククォート名）、Robolectric + Room のインメモリ DB（`PracticeSessionRepositoryImplTest`, `AndroidCsvFileExporterTest`, `AnalyticsViewModelTest`, `ShareIntentTest`）、kotlinx-coroutines-test（ViewModel）
- **Coverage Config**: 無し（JaCoCo 等の設定なし。チームの方針でも計測しない）

### Code Quality Indicators
- **Linting**: ktlint / detekt の設定なし。`kotlin.code.style=official` のみ。Android Lint はデフォルト
- **CI/CD**: CI のパイプラインファイルは無い。PR 作成前の Hook `.claude/hooks/pre-pr-check.sh` がビルドとユニットテストを実行する
- **Documentation**: `README.md` が充実（構成図・データの流れ・設計判断の表・画面構成）。KDoc とコメントは「なぜ」を日本語で書く方針が守られている。`docs/session-edit/` に過去機能の要件〜レビュー記録

### Technical Debt Signals
- `KoeLogDatabase.kt:18` `exportSchema = false` — スキーマ JSON が出ず、`MigrationTestHelper` による移行テストが無い
- `PracticeSessionDao.kt:40,60` 検索の `LIKE '%' || :keyword || '%'` は入力中の `%` `_` をエスケープしない（`ESCAPE` 句なし）。また SQLite の `LIKE` は ASCII 以外で大文字小文字を同一視しない（日本語では問題になりにくい）
- `AccentType.kt:13-14` `fromCode()` は未知のコードで `NoSuchElementException` を投げる（DB に不正値があると一覧の読み込みごと落ちる）
- 履歴の取得は検索 × 期間の組み合わせごとに DAO / Repository のメソッドを分けている（4 通り）。条件を増やすと組み合わせが倍々に増える構造
- `mistakes` テーブルの索引は `sessionId` のみ（`word` / `correctAccentCode` / `wrongAccentCode` には無い）
- `MainActivity.kt:175` `@Suppress("UNCHECKED_CAST")`（手動 DI の `viewModelFactory`、意図的）
- `AnalyticsViewModel.kt:67` `practiceStats` は注入された `today` ではなく `LocalDate.now()` を直接使っている（小さな不統一）
- 偽 Repository が `RecordViewModelTest` と `AnalyticsViewModelTest` にそれぞれ private で重複定義（インターフェースを変えると両方の修正が必要）
- `HistoryViewModel` のテストが無い（`HistoryPeriodTest` は期間計算のみ）
- 大きめのファイル: `SessionForm.kt` 403 行、`AnalyticsScreen.kt` 365 行（Composable のため許容範囲）
- TODO / FIXME / HACK は 0 件

## Handoff Summary
- **Intent-relevant finding**:
  - 履歴一覧は `HistoryViewModel.sessions`（`HistoryViewModel.kt:32-43`）が、`_query.debounce(200)` と `_period` を `combine` し、`flatMapLatest` で Repository の 4 メソッド（`getAllSessions` / `searchSessions` / `getSessionsBetween` / `searchSessionsBetween`）を切り替えて取得する。各メソッドは `PracticeSessionDao` の 4 クエリ（`getAllWithDetails` / `search` / `getBetweenWithDetails` / `searchBetween`、`PracticeSessionDao.kt:32-65`）に 1:1 で対応し、`@Transaction` 付きで `PracticeSessionWithDetails`（セッション + 種目記録 + 間違い）を `date DESC, createdAt DESC` で返す
  - 今の検索語は `practice_sessions.warmupMemo` と `readingMemo` だけを `LIKE` で探す（UI ラベルも「気づき・課題を検索」、`HistoryScreen.kt:64`）。単語やアクセントでの絞り込みは DAO にも Repository にも無い
  - 「単語」は独立したテーブルではなく、`mistakes` テーブルの `word: String` 列（`MistakeEntity.kt:24`）。ドメインでは `Mistake.word`
  - 「アクセント型」は DB では `mistakes.correctAccentCode: Int` と `wrongAccentCode: Int`（`MistakeEntity.kt:25-26`）。ドメインでは `enum class AccentType(code: Int, displayName: String)`（`AccentType.kt`）で、コードは 0〜5 と -1（尾高型）。変換は Repository の `AccentType.fromCode()` だけで行う
  - `mistakes` は `sessionId` で `practice_sessions` に従属（外部キー + CASCADE）。単語・アクセントで絞るには、セッションを返すクエリに `EXISTS (SELECT 1 FROM mistakes ...)` などの副問い合わせか JOIN が要る。スキーマ変更（Migration）は絞り込みだけなら不要な見込み
- **Risks / follow-up**:
  - 表示の意味に関わる未決定事項（CLAUDE.md の「仕様が曖昧なとき」に該当）: (1) 単語検索は `mistakes.word` だけか、今のメモ検索と同じ入力欄で両方か別欄か、(2) アクセント型は「正しいアクセント」「間違えたアクセント」のどちらで絞るか（分析画面の集計は `correctAccentCode` 基準）、(3) 単語は部分一致か完全一致か、(4) 結果はセッション単位（該当する間違いを含むセッション）で、カードには該当以外の間違いも出るのか、件数「N件」は何を数えるか
  - 条件が 4 つ（メモ検索・期間・単語・アクセント）になると、今の「組み合わせごとにメソッド」方式では 16 通りになる。nullable 引数 1 本のクエリ（`(:x IS NULL OR ...)`）へまとめるかどうかを設計で決める必要がある
  - `PracticeSessionRepository` を変えると、`RecordViewModelTest` と `AnalyticsViewModelTest` の private な `FakeRepository` 2 つを必ず直す必要がある
  - `HistoryScreen` の空表示の文言（`HistoryScreen.kt:100-104`）は検索語と期間だけで分岐しており、新しい条件を足すと分岐の見直しが要る
  - DB スキーマを変える場合は `version` を 3 → 4 に上げ、`MIGRATION_3_4` を追加する（`fallbackToDestructiveMigration()` は禁止）
