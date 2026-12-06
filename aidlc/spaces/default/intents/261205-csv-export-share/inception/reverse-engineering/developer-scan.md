# Developer Code Scan — KoeLog

対象コミット: `abf2d34ec233232a9c45e1e6b8f06b7420578202`（スナップショット paths: `./`、フルスキャン）
意図: Issue #7 練習ログの CSV エクスポートと Android 共有シートでの送信

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply**:
  - `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`
  - `app/build.gradle.kts`, `app/proguard-rules.pro`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/java/com/abekazuki/koelog/`（全 Kotlin ファイル: `KoeLogApplication.kt`, `MainActivity.kt`, `data/local/`, `data/local/dao/`, `data/local/entity/`, `data/local/relation/`, `data/model/`, `data/repository/`, `ui/analytics/`, `ui/components/`, `ui/history/`, `ui/navigation/`, `ui/record/`, `ui/theme/`）
  - `app/src/main/res/values/`（`strings.xml`, `themes.xml`）
  - `app/src/test/java/com/abekazuki/koelog/data/repository/PracticeSessionRepositoryImplTest.kt`（セットアップ部）と `app/src/test/java/com/abekazuki/koelog/ui/record/RecordViewModelTest.kt`（セットアップ部と `FakeRepository`）
  - `README.md`, `CLAUDE.md`, `.gitignore`（プロジェクト自身の部分）
- **Skimmed only**:
  - `app/src/test/java/`（上記以外のテストはテスト名・ランナー・構成のみ確認）
  - `docs/session-edit/`（過去機能「記録の編集」の要件・設計・タスク・レビュー文書。冒頭のみ）
  - `app/src/main/res/drawable/`, `app/src/main/res/mipmap-anydpi-v26/`（ランチャーアイコン資源）
  - `app/src/main/res/values-ja/`, `app/src/main/res/mipmap-*dpi/`, `app/src/androidTest/`（空ディレクトリ）
  - `gradlew`, `gradlew.bat`（Gradle Wrapper の標準スクリプト）
  - `.claude/agents/koelog-reviewer.md`, `.claude/hooks/pre-pr-check.sh`（プロジェクト独自のツール。AI-DLC 由来ではない）
- **Left out**:
  - `build/`
  - `app/build/`
  - `.gradle/`
  - `.idea/`
  - `.kotlin/`
  - `local.properties`（`.gitignore` 対象）
  - `gradle/wrapper/gradle-wrapper.jar`（バイナリ）
  - AI-DLC 自身のインストール（`.claude/` の AI-DLC 部分、`aidlc/`、`.gitignore` の AI-DLC ブロック）

### Packages Found
- `:app` — Android アプリケーションモジュール（単一モジュール） — Kotlin — 俳優志望者向け練習記録アプリ本体
- `com.abekazuki.koelog` — ルートパッケージ — Kotlin — `KoeLogApplication`（手動 DI）、`MainActivity`（Single Activity + NavHost）
- `com.abekazuki.koelog.data.local`（`dao/`, `entity/`, `relation/`） — 永続化層 — Kotlin — Room DB（v3）、DAO、Entity、Relation、Migration
- `com.abekazuki.koelog.data.model` — ドメインモデル — Kotlin — `PracticeSession` ほか、純粋関数（`PracticeStats`, `SessionSummary`, `SessionChanges`）
- `com.abekazuki.koelog.data.repository` — Repository — Kotlin — `PracticeSessionRepository`（interface）と `Impl`
- `com.abekazuki.koelog.ui.*` — UI 層 — Kotlin（Compose） — `record`, `history`, `analytics`, `components`, `navigation`, `theme`

### Build System
- **Type**: Gradle 8.2（Kotlin DSL）、Android Gradle Plugin 8.2.2、KSP（Room コンパイラ）
- **Config Files**: `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`, `app/proguard-rules.pro`（空）
- **Build Dependencies**: ルート → `:app` のみ。`:app` は `compileSdk 34` / `minSdk 26` / `targetSdk 34`、JVM 17、Compose 有効、`unitTests.isIncludeAndroidResources = true`（Robolectric 用）

### APIs Discovered
- 外部 API（HTTP 等） — なし — 0（ネットワーク通信・権限なし）
- 内部 Repository API — `data/repository/PracticeSessionRepository.kt` — 16 メソッド（Flow 読み取り 13（ID 取得 1 を含む）、suspend 書き込み 3）
- Room DAO — `data/local/dao/` — `PracticeSessionDao` 10、`DrillRecordDao` 8、`MistakeDao` 5
- ナビゲーションルート — `MainActivity.kt`, `ui/navigation/KoeLogNavGraph.kt` — 5（`record`, `history`, `analytics`, `session_detail/{sessionId}`, `session_edit/{sessionId}`）
- Android コンポーネント — `AndroidManifest.xml` — `Application` 1、`Activity` 1（LAUNCHER）。`provider`・`<queries>`・パーミッションの宣言なし

### Frameworks & Libraries
- Kotlin — 1.9.22 — 言語（`org.jetbrains.kotlin.android`）
- KSP — 1.9.22-1.0.17 — Room のアノテーション処理
- Jetpack Compose BOM — 2024.02.00 — UI（`material3`, `ui`, `ui-tooling-preview`, debug `ui-tooling`）。Compose Compiler 1.5.10
- Navigation Compose — 2.7.7 — 画面遷移
- Lifecycle（`viewmodel-compose`, `runtime-compose`） — 2.7.0 — ViewModel と状態収集
- Room（`runtime`, `ktx`, `compiler`） — 2.6.1 — ローカル DB
- AndroidX Core KTX — 1.12.0 — 基盤（`androidx.core.content.FileProvider` を含む）
- Activity Compose — 1.8.2 — `setContent`, `BackHandler`, `enableEdgeToEdge`
- JUnit — 4.13.2 — ユニットテスト
- Robolectric — 4.11.1 — JVM 上で Android/Room を動かすテスト
- AndroidX Test Core — 1.5.0 — `ApplicationProvider`
- kotlinx-coroutines-test — 1.7.1 — `runTest`, `StandardTestDispatcher`
- AndroidX Test Ext JUnit — 1.1.5 — instrumented test 用（テスト本体はなし）

### Test Coverage
- **Test Directories**: `app/src/test/java/com/abekazuki/koelog/`（8 ファイル。`data/model/` 4、`data/repository/` 1、`ui/history/` 1、`ui/record/` 2）。`app/src/androidTest/` は空
- **Test Frameworks**: JUnit4（日本語バッククォート名）、Robolectric（`@Config(sdk = [34], application = Application::class)`、インメモリ Room）、kotlinx-coroutines-test
- **Coverage Config**: absent（JaCoCo/Kover の設定なし）

### Code Quality Indicators
- **Linting**: 設定なし（ktlint / detekt / Android Lint のカスタム設定なし）。`gradle.properties` の `kotlin.code.style=official` のみ
- **CI/CD**: パイプラインファイルなし（`.github/workflows/` なし）。代わりにローカルの PR 前 Hook `.claude/hooks/pre-pr-check.sh` が `./gradlew testDebugUnitTest assembleDebug` を実行
- **Documentation**: `README.md` が構成図・データの流れ・設計判断（27 行の表）・画面構成を保持し充実。KDoc は「なぜ」を日本語で記した短いコメントが要所にある。`CLAUDE.md` に開発ルール

### Technical Debt Signals
- `KoeLogDatabase.kt:18` `exportSchema = false` — スキーマ JSON が出力されず、Migration のテスト（`MigrationTestHelper`）が無い
- `res/values/strings.xml` — 文字列リソースは大半が未使用で、Compose 側は日本語文字列をハードコード
- `AccentType.kt:14` `fromCode` は未知のコードで `NoSuchElementException`（DB に不正値があると読み取り全体が失敗）
- `HistoryViewModel.kt:53`, `SessionDetailViewModel.kt:20` — 削除の失敗を捕捉・通知していない（`RecordViewModel.save()` と非対称）
- `AnalyticsViewModel.kt:47` — `LocalDate.now()` を直接呼ぶ（`HistoryViewModel` は `today` を注入可能）。`AnalyticsViewModel`・`HistoryViewModel`・`SessionDetailViewModel` のテストなし
- `MainActivity.kt:172` `@Suppress("UNCHECKED_CAST")` — 手書きの `viewModelFactory`（許容範囲）
- `ui/record/SessionForm.kt`（403 行）— 1 つの Composable が長い
- TODO/FIXME/HACK は 0 件
- `app/src/androidTest/`, `res/values-ja/`, `res/mipmap-*dpi/` が空ディレクトリ

## Handoff Summary
- **Intent-relevant finding**: CSV の元データは `PracticeSessionRepository.getAllSessions()`（`PracticeSessionRepository.kt:12`）で、セッション本体に `drillRecords` と `mistakes` を持つ親子構造の `PracticeSession` が `date DESC, createdAt DESC` 順で取得できる（`PracticeSessionDao.kt:33`）。期間絞り込み用の `getSessionsBetween` も既にある（`:15`）。一方、共有に必要な `FileProvider` は `AndroidManifest.xml` に未宣言で `res/xml/` も無いが、`androidx.core:core-ktx:1.12.0`（`app/build.gradle.kts:81`）が `FileProvider` を含むため依存追加は不要。DB スキーマ変更は不要の見込み。
- **Risks / follow-up**:
  - 1 セッション : N 種目記録 : M 間違い の構造を CSV にどう平坦化するか（1 ファイルに展開するか、種類ごとに分けるか）、対象範囲（全件か履歴画面の検索・期間フィルタに従うか）、文字コード（Excel 向け UTF-8 BOM の有無）は、CLAUDE.md の「数字や絞り込み結果の意味が変わる選択」に当たるため要件段階で質問が必要。
  - `weakSounds`（`KanaRow.name` のカンマ区切り、`DrillRecordEntity.kt:29`）や自由記述メモはカンマ・改行・ダブルクォートを含み得るため、RFC 4180 のエスケープが必須。
  - `PracticeSessionRepository` にメソッドを足すと、`RecordViewModelTest.kt:471` の `FakeRepository` も実装を追加しないとテストがコンパイルできない。
  - CSV 生成は CLAUDE.md の方針どおり Android 非依存の純粋関数に切り出し JUnit でテストする。UI 変更（共有ボタン）は見た目を確認できないため PR の「未確認」欄に記載が必要。機能追加時は同じコミットで README の構成図・設計判断・画面構成を更新する。
  - `HistoryScreen` には TopAppBar が無く、トップレベルの `Scaffold`（`MainActivity.kt:76`）は bottomBar だけを持つ。共有操作の置き場所は新たに決める必要がある。
