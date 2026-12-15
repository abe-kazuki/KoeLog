# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-06T17:37:16Z
- Commit: 82f76dea8b131620a5727398612c65016e2a6e00

リポジトリ全体のフル再スキャン（インテント `history-search-filter`、Issue #9）。以前のストアは古くなっていたため、9 つの成果物をすべてこの回のスキャンから作り直した。ビルド出力（`build/`, `app/build/`）、ツールのキャッシュ（`.gradle/`, `.idea/`, `.kotlin/`）、`local.properties`、AI-DLC 自身のインストールとワークスペースは開いていない。

## Scope of Analysis

```yaml
scope_version: 1
kind: full
intent: history-search-filter
fingerprint: e44d44d68c3edb99a6bfa67ed6ed2123b8a0deb8
analyzed:
  paths:
    - ./
  components:
    - KoeLogApplication
    - MainActivity
    - KoeLogDestination
    - RecordScreen
    - SessionEditScreen
    - SessionForm
    - RecordViewModel
    - RecordUiState
    - HistoryScreen
    - HistoryViewModel
    - HistoryPeriod
    - SessionDetailScreen
    - SessionDetailViewModel
    - DeleteSessionDialog
    - AnalyticsScreen
    - AnalyticsViewModel
    - ExportState
    - ShareIntent
    - RatingLineChart
    - PracticeSessionCard
    - AccentTypeSelector
    - RatingSelector
    - ConfirmDialog
    - DrillRecordText
    - KoeLogTheme
    - PracticeSessionRepository
    - PracticeSessionRepositoryImpl
    - SessionNotFoundException
    - KoeLogDatabase
    - Migrations
    - Converters
    - PracticeSessionDao
    - MistakeDao
    - DrillRecordDao
    - PracticeSessionEntity
    - MistakeEntity
    - DrillRecordEntity
    - PracticeSessionWithDetails
    - PracticeSession
    - Mistake
    - AccentType
    - DrillRecord
    - KanaRow
    - ExercisePreset
    - BpmHistoryPoint
    - RatingHistoryPoint
    - PracticeStats
    - SessionSummary
    - SessionChanges
    - PracticeLogCsv
    - CsvFileExporter
    - AndroidCsvFileExporter
shallow:
  paths:
    - app/src/main/java/com/abekazuki/koelog/ui/record/
    - app/src/main/java/com/abekazuki/koelog/ui/analytics/
    - app/src/main/java/com/abekazuki/koelog/ui/theme/
    - app/src/main/res/
    - app/src/test/
    - docs/session-edit/
```
