# Component Inventory — KoeLog

各見出しがコンポーネント名（`reverse-engineering-timestamp.md` の `components` と一致させている）。パスは `app/src/main/java/com/abekazuki/koelog/` からの相対。

## アプリ基盤

### KoeLogApplication
- **パス**: `KoeLogApplication.kt`
- **責務**: `KoeLogDatabase` と `PracticeSessionRepository`（`PracticeSessionRepositoryImpl`）を `lazy` でシングルトン生成する手動 DI のルート
- **依存**: KoeLogDatabase, PracticeSessionRepositoryImpl

### MainActivity
- **パス**: `MainActivity.kt`
- **責務**: Single Activity。`KoeLogApp` Composable がトップレベルの `Scaffold`（SnackbarHost + BottomBar）と `NavHost`（5 ルート）を持ち、各画面の ViewModel を `viewModelFactory` で生成する。編集画面を閉じたときの Snackbar（「更新しました」「記録が見つかりません」）もここで出す
- **依存**: KoeLogApplication, KoeLogDestination, 全 Screen と ViewModel, KoeLogTheme

### KoeLogDestination
- **パス**: `ui/navigation/KoeLogNavGraph.kt`
- **責務**: BottomBar の 3 タブ（`RECORD` / `HISTORY` / `ANALYTICS`）のルート・ラベル・アイコン
- **依存**: なし

### KoeLogTheme
- **パス**: `ui/theme/Theme.kt`, `ui/theme/Color.kt`
- **責務**: Material3 のカラースキーム。Android 12 以上は Dynamic Color
- **依存**: なし

## 永続化（Room）

### KoeLogDatabase
- **パス**: `data/local/KoeLogDatabase.kt`
- **責務**: `@Database(version = 3, exportSchema = false)`。3 Entity と 3 DAO を束ね、`MIGRATION_2_3` と `fallbackToDestructiveMigrationFrom(1)` を登録したシングルトン（DB 名 `koelog_database`）
- **依存**: Converters, Migrations, 3 Entity, 3 DAO

### Migrations
- **パス**: `data/local/Migrations.kt`
- **責務**: `MIGRATION_2_3`。`bpm_records` を評価列付きの `drill_records` に移し替え、既存 BPM 記録を引き継ぐ
- **依存**: なし

### Converters
- **パス**: `data/local/Converters.kt`
- **責務**: `LocalDate` ↔ epochDay（`Long`）の `@TypeConverter`
- **依存**: なし

### PracticeSessionEntity
- **パス**: `data/local/entity/PracticeSessionEntity.kt`
- **責務**: テーブル `practice_sessions`（`id`, `date`, `warmupMemo`, `readingMemo`, `createdAt` epoch millis）
- **依存**: なし

### DrillRecordEntity
- **パス**: `data/local/entity/DrillRecordEntity.kt`
- **責務**: テーブル `drill_records`。`sessionId` 外部キー（CASCADE 削除、インデックスあり）。`weakSounds` は `KanaRow.name` のカンマ区切り文字列
- **依存**: PracticeSessionEntity

### MistakeEntity
- **パス**: `data/local/entity/MistakeEntity.kt`
- **責務**: テーブル `mistakes`。`sessionId` 外部キー（CASCADE 削除）。アクセントは `correctAccentCode` / `wrongAccentCode`（`AccentType.code`）
- **依存**: PracticeSessionEntity

### PracticeSessionWithDetails
- **パス**: `data/local/relation/PracticeSessionWithDetails.kt`
- **責務**: セッション + 種目記録 + 間違いの Room Relation
- **依存**: 3 Entity

### PracticeSessionDao
- **パス**: `data/local/dao/PracticeSessionDao.kt`
- **責務**: セッションの挿入・列指定更新・削除、Relation 付きの一覧・検索・期間・ID 取得、練習した日付の取得
- **依存**: PracticeSessionEntity, PracticeSessionWithDetails

### DrillRecordDao
- **パス**: `data/local/dao/DrillRecordDao.kt`
- **責務**: 種目記録の挿入・列指定更新・削除（`sessionId` 条件付き）、BPM 推移・自己ベスト・評価推移・崩れた音・種目名の集計。行 DTO `BpmHistoryRow`, `BestBpmRow`, `RatingHistoryRow` を定義
- **依存**: DrillRecordEntity

### MistakeDao
- **パス**: `data/local/dao/MistakeDao.kt`
- **責務**: 間違いの挿入・列指定更新・削除、アクセント型別・単語別の集計。行 DTO `AccentCount`, `WordCount` を定義
- **依存**: MistakeEntity

## Repository

### PracticeSessionRepository
- **パス**: `data/repository/PracticeSessionRepository.kt`
- **責務**: UI 層向けのデータ API（16 メソッド）。契約は [api-documentation.md](api-documentation.md)
- **依存**: DomainModels

### PracticeSessionRepositoryImpl
- **パス**: `data/repository/PracticeSessionRepositoryImpl.kt`
- **責務**: Entity ↔ ドメインの変換（子の `id` 順並べ替え、`createdAt` のタイムゾーン変換、`weakSounds` の分解）、`withTransaction` による追加・差分更新、件数チェックによるロールバック、崩れた音の Kotlin 集計
- **依存**: KoeLogDatabase, PracticeSessionDao, DrillRecordDao, MistakeDao, SessionChanges, SessionNotFoundException, DomainModels

### SessionNotFoundException
- **パス**: `data/repository/SessionNotFoundException.kt`
- **責務**: 更新対象の記録が既に無いことを表す例外
- **依存**: なし

## ドメイン（`data/model/`）

### DomainModels
- **パス**: `data/model/PracticeSession.kt`, `DrillRecord.kt`, `Mistake.kt`, `AccentType.kt`, `KanaRow.kt`, `ExercisePreset.kt`, `BpmHistoryPoint.kt`, `RatingHistoryPoint.kt`
- **責務**: 練習セッションと子（種目記録・間違い）、アクセント型（7 種）・崩れた音の行（15 種）の enum、定番種目 13 件（`defaultExercisePresets`）、分析用の値
- **依存**: なし

### PracticeStats
- **パス**: `data/model/PracticeStats.kt`
- **責務**: 練習した日付の集合から連続日数・最長記録・今週（月曜始まり）/今月の練習日数・累計日数を計算する純粋関数（未来の日付は除外）
- **依存**: なし

### SessionSummary
- **パス**: `data/model/SessionSummary.kt`
- **責務**: 1 セッションの種目記録件数とアクセント間違い件数
- **依存**: DomainModels

### SessionChanges
- **パス**: `data/model/SessionChanges.kt`
- **責務**: 編集前後のセッションから子の追加・更新・削除（`ItemChanges<T>`）を求める純粋関数。不正な入力は `IllegalArgumentException`
- **依存**: DomainModels

## UI — 記録

### RecordViewModel
- **パス**: `ui/record/RecordViewModel.kt`
- **責務**: 新規と編集で共用（`editSessionId`）。入力操作約 20 個、編集対象の一度だけの読み込み、保存（二重保存防止、失敗時は入力を残す）、破棄確認、`RecordEvent`（`Saved` / `Error`）の発行、種目名候補
- **依存**: PracticeSessionRepository, RecordUiState, DomainModels, SessionNotFoundException

### RecordUiState
- **パス**: `ui/record/RecordUiState.kt`
- **責務**: 入力状態と判定（書きかけ・変更の有無・保存可否）、1 件の追加・修正・削除の純粋関数。`MistakeDraft`, `RecordLoadState`, `InputResult` を含む
- **依存**: DomainModels

### RecordScreen
- **パス**: `ui/record/RecordScreen.kt`
- **責務**: 新規記録。イベントを Snackbar に出し `SessionForm` を表示
- **依存**: RecordViewModel, SessionForm

### SessionEditScreen
- **パス**: `ui/record/SessionEditScreen.kt`
- **責務**: 記録の編集。TopAppBar、戻る操作の破棄確認（`BackHandler`）、保存完了・NotFound で呼び出し元に通知
- **依存**: RecordViewModel, SessionForm, UiComponents

### SessionForm
- **パス**: `ui/record/SessionForm.kt`
- **責務**: 日付（DatePicker、UTC 0 時で受け渡し）・メモ・種目記録・アクセント間違いの入力欄と保存ボタン
- **依存**: RecordViewModel, UiComponents, DomainModels

## UI — 履歴

### HistoryViewModel
- **パス**: `ui/history/HistoryViewModel.kt`
- **責務**: 検索語（200ms debounce）と期間を組み合わせて 4 種の一覧取得を切り替える。削除
- **依存**: PracticeSessionRepository, HistoryPeriod

### HistoryScreen
- **パス**: `ui/history/HistoryScreen.kt`
- **責務**: 検索欄、期間チップ（すべて/今週/今月）、件数、セッションカード一覧、スワイプ削除（確認あり）。TopAppBar は無い
- **依存**: HistoryViewModel, HistoryPeriod, DeleteSessionDialog, UiComponents

### HistoryPeriod
- **パス**: `ui/history/HistoryPeriod.kt`
- **責務**: 期間フィルタ enum と基準日からの範囲計算（週は月曜始まり、週・月の全体、`ALL` は null）
- **依存**: なし

### DeleteSessionDialog
- **パス**: `ui/history/DeleteSessionDialog.kt`
- **責務**: 記録削除の確認（一覧のスワイプと詳細で共用）
- **依存**: UiComponents, DomainModels

### SessionDetailViewModel
- **パス**: `ui/history/SessionDetailViewModel.kt`
- **責務**: 1 セッションの購読と削除
- **依存**: PracticeSessionRepository

### SessionDetailScreen
- **パス**: `ui/history/SessionDetailScreen.kt`
- **責務**: セッションのまとめ・全文・種目記録・間違いの表示、編集・削除アイコン
- **依存**: SessionDetailViewModel, SessionSummary, DeleteSessionDialog, UiComponents

## UI — 分析

### AnalyticsViewModel
- **パス**: `ui/analytics/AnalyticsViewModel.kt`
- **責務**: 7 つの分析用 `StateFlow`（アクセント別・単語・BPM 推移・自己ベスト・評価推移・崩れた音・継続指標）
- **依存**: PracticeSessionRepository, PracticeStats

### AnalyticsScreen
- **パス**: `ui/analytics/AnalyticsScreen.kt`
- **責務**: 分析結果の表示（BPM は直近 6 回、評価推移は直近 14 日分）
- **依存**: AnalyticsViewModel, RatingLineChart

### RatingLineChart
- **パス**: `ui/analytics/RatingLineChart.kt`
- **責務**: 3 評価の日ごと平均を Canvas で折れ線描画
- **依存**: DomainModels

## UI — 共通部品

### UiComponents
- **パス**: `ui/components/AccentTypeSelector.kt`, `RatingSelector.kt`, `ConfirmDialog.kt`, `PracticeSessionCard.kt`, `DrillRecordText.kt`
- **責務**: アクセント型ドロップダウン、5 段階評価セレクタ、確認ダイアログ、履歴カード、種目記録の表示用文字列（`ratingsLabel` / `weakSoundsLabel` / `summary`）
- **依存**: DomainModels
