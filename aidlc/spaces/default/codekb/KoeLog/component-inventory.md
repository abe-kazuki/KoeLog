# Component Inventory

コンポーネントの一覧の正本。パスは `app/src/main/java/com/abekazuki/koelog/` からの相対。依存は主なものだけ。★は今回のインテント（履歴の単語検索・アクセント型の絞り込み）で変更・参照が見込まれるもの。

## アプリの起点・構成

### KoeLogApplication
- `KoeLogApplication.kt` — 手動 DI。`KoeLogDatabase`・`PracticeSessionRepositoryImpl`・`AndroidCsvFileExporter` を `lazy` で生成する

### MainActivity
- `MainActivity.kt` — Single Activity。`Scaffold` + ボトムナビ + `NavHost`（5 ルート）。`viewModelFactory` で ViewModel にリポジトリを渡す ★（`HistoryViewModel` の生成）

### KoeLogDestination
- `ui/navigation/KoeLogNavGraph.kt` — ボトムナビの 3 つの行き先（記録・履歴・分析）の enum

## UI: 記録

### RecordScreen
- `ui/record/RecordScreen.kt` — 新規記録の画面。`SessionForm` を包む

### SessionEditScreen
- `ui/record/SessionEditScreen.kt` — 保存済みの記録の編集。破棄の確認

### SessionForm
- `ui/record/SessionForm.kt` — 新規・編集で共用する入力欄（403 行）。`AccentTypeSelector`・`RatingSelector` を使う

### RecordViewModel
- `ui/record/RecordViewModel.kt` — 新規・編集で共用（`editSessionId` が null なら新規）。`StateFlow<RecordUiState>` と `SharedFlow<RecordEvent>`

### RecordUiState
- `ui/record/RecordUiState.kt` — 入力状態と判定の純粋関数（書きかけ・変更の有無・入力チェック・1 件の反映）。`MistakeDraft`、`InputResult`、`RecordLoadState`

## UI: 履歴

### HistoryScreen
- `ui/history/HistoryScreen.kt` — ★ 検索欄（ラベル「気づき・課題を検索」）、期間の `FilterChip`、件数「N件」、空表示の文言、`SwipeToDismissBox` での削除確認、`PracticeSessionCard` の一覧

### HistoryViewModel
- `ui/history/HistoryViewModel.kt` — ★ `query`（debounce 200ms）と `period` を `combine` → `flatMapLatest` で Repository の 4 メソッドを切り替え、`sessions: StateFlow<List<PracticeSession>>` を公開。`today` を差し替え可能。テストは無い

### HistoryPeriod
- `ui/history/HistoryPeriod.kt` — ★ 期間フィルタの enum（すべて/今週/今月）と `range(today)` の純粋関数。絞り込み条件の型の前例

### SessionDetailScreen
- `ui/history/SessionDetailScreen.kt` — 履歴詳細。`SessionSummary` のまとめ、全文、編集・削除

### SessionDetailViewModel
- `ui/history/SessionDetailViewModel.kt` — `getSessionById()` を `StateFlow` に。削除

### DeleteSessionDialog
- `ui/history/DeleteSessionDialog.kt` — 削除の確認（詳細と一覧で共用）

## UI: 分析

### AnalyticsScreen
- `ui/analytics/AnalyticsScreen.kt` — 継続・アクセント型別ミス数・単語ランキング・BPM 推移・評価推移・崩れやすい音・CSV ボタン（365 行）

### AnalyticsViewModel
- `ui/analytics/AnalyticsViewModel.kt` — 分析の集計の `StateFlow` 群と `exportCsv()` / `exportState`

### ExportState
- `ui/analytics/ExportState.kt` — 書き出し中フラグと結果（`Ready` / `NoRecords` / `Failed`）

### ShareIntent
- `ui/analytics/ShareIntent.kt` — `buildShareIntent(uri)`

### RatingLineChart
- `ui/analytics/RatingLineChart.kt` — 評価推移の折れ線（Canvas）

## UI: 共通部品・テーマ

### PracticeSessionCard
- `ui/components/PracticeSessionCard.kt` — ★ 履歴一覧のカード。日付・メモ・種目のチップ・間違いのチップ（`word: 正しい型→間違えた型`）

### AccentTypeSelector
- `ui/components/AccentTypeSelector.kt` — ★ `AccentType` を選ぶドロップダウン（選択は必須で未選択に戻せない）。絞り込み UI で再利用するなら「指定なし」の扱いが課題

### RatingSelector
- `ui/components/RatingSelector.kt` — 1〜5 の評価セレクタ

### ConfirmDialog
- `ui/components/ConfirmDialog.kt` — 削除・破棄の確認ダイアログ

### DrillRecordText
- `ui/components/DrillRecordText.kt` — 種目記録の表示用文字列（`summary()` など）

### KoeLogTheme
- `ui/theme/Theme.kt`, `Color.kt` — Material3 テーマ

## データ: Repository

### PracticeSessionRepository
- `data/repository/PracticeSessionRepository.kt` — ★ 16 メソッドのインターフェース（`api-documentation.md` 参照）。変更すると `RecordViewModelTest` と `AnalyticsViewModelTest` の偽物も要修正

### PracticeSessionRepositoryImpl
- `data/repository/PracticeSessionRepositoryImpl.kt` — ★ Entity ↔ ドメイン変換（`AccentType.fromCode()`）、トランザクション、差分更新

### SessionNotFoundException
- `data/repository/SessionNotFoundException.kt` — 更新しようとした記録が無いこと

## データ: Room

### KoeLogDatabase
- `data/local/KoeLogDatabase.kt` — ★ `version = 3`、`exportSchema = false`、3 Entity。`addMigrations(MIGRATION_2_3)` + `fallbackToDestructiveMigrationFrom(1)`

### Migrations
- `data/local/Migrations.kt` — ★ `MIGRATION_2_3`（`bpm_records` → `drill_records`）。スキーマを変えるなら `MIGRATION_3_4` をここに足す

### Converters
- `data/local/Converters.kt` — `LocalDate` ↔ epochDay（`Long`）

### PracticeSessionDao
- `data/local/dao/PracticeSessionDao.kt` — ★ 一覧・メモ検索・期間・その組み合わせ（4 クエリ）、ID 取得、列指定更新、練習日

### MistakeDao
- `data/local/dao/MistakeDao.kt` — ★ 間違いの挿入・列指定更新・削除、アクセント型別・単語別の集計。行 DTO `AccentCount`, `WordCount`

### DrillRecordDao
- `data/local/dao/DrillRecordDao.kt` — 種目記録の挿入・更新・削除、BPM/評価/崩れた音/種目名のクエリ。行 DTO `BpmHistoryRow`, `BestBpmRow`, `RatingHistoryRow`

### PracticeSessionEntity
- `data/local/entity/PracticeSessionEntity.kt` — `practice_sessions`（`id`, `date: LocalDate`, `warmupMemo`, `readingMemo`, `createdAt: Long`）

### MistakeEntity
- `data/local/entity/MistakeEntity.kt` — ★ `mistakes`（`id`, `sessionId` FK CASCADE + 索引, `word: String`, `correctAccentCode: Int`, `wrongAccentCode: Int`, `memo`, `createdAt: Long`）

### DrillRecordEntity
- `data/local/entity/DrillRecordEntity.kt` — `drill_records`（`sessionId` FK CASCADE + 索引、BPM・評価は nullable、`weakSounds` は `KanaRow.name` のカンマ区切り）

### PracticeSessionWithDetails
- `data/local/relation/PracticeSessionWithDetails.kt` — ★ セッション + `drillRecords` + `mistakes` の `@Relation`

## データ: ドメインモデル

### PracticeSession
- `data/model/PracticeSession.kt` — ★ `id`, `date`, `warmupMemo`, `readingMemo`, `drillRecords`, `mistakes`, `createdAt: LocalDateTime`

### Mistake
- `data/model/Mistake.kt` — ★ `id`, `word`, `correctAccent: AccentType`, `wrongAccent: AccentType`, `memo`, `createdAt`

### AccentType
- `data/model/AccentType.kt` — ★ enum（`code: Int`, `displayName`）。`HEIBAN(0)`, `ATAMADAKA(1)`, `NAKADAKA_2(2)`〜`NAKADAKA_5(5)`, `ODAKA(-1)`。`fromCode()` は未知コードで例外

### DrillRecord
- `data/model/DrillRecord.kt` — 種目記録のドメインモデル

### KanaRow
- `data/model/KanaRow.kt` — 五十音の行の enum。`fromName()`

### ExercisePreset
- `data/model/ExercisePreset.kt` — 定番種目と基準テキスト（`defaultExercisePresets`）

### BpmHistoryPoint
- `data/model/BpmHistoryPoint.kt` — BPM 推移の 1 点

### RatingHistoryPoint
- `data/model/RatingHistoryPoint.kt` — 日ごとの評価平均

## データ: 純粋関数

### PracticeStats
- `data/model/PracticeStats.kt` — 連続日数・最長・今週/今月の練習日数（`from(dates, today)`）

### SessionSummary
- `data/model/SessionSummary.kt` — 1 セッションの種目数・間違い数（`from(session)`）

### SessionChanges
- `data/model/SessionChanges.kt` — 編集前後の子の差分（`between(before, after)`、`ItemChanges`）

### PracticeLogCsv
- `data/model/PracticeLogCsv.kt` — 14 列明細 CSV の組み立てとファイル名

## データ: 書き出し

### CsvFileExporter
- `data/export/CsvFileExporter.kt` — CSV を書いて共有 URI を返すインターフェース

### AndroidCsvFileExporter
- `data/export/AndroidCsvFileExporter.kt` — `cacheDir/exports/` に書き、他の CSV を消し、`FileProvider` の URI を返す
