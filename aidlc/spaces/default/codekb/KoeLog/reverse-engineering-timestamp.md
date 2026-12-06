# Reverse Engineering Timestamp

## Run Record

- Date: 2026-12-06
- Commit: abf2d34ec233232a9c45e1e6b8f06b7420578202

リポジトリ全体（`./`）の初回フルスキャン（既存の CodeKB なし）。本体の Kotlin ソース・ビルド設定・マニフェスト・リソース定義はすべて読んだ。テストは Repository と `RecordViewModel` のセットアップと偽 Repository を読み、ほかはテスト名と構成を確認した。`docs/session-edit/`、ランチャーアイコン資源、Gradle Wrapper スクリプト、プロジェクト独自のツール（`.claude/agents/koelog-reviewer.md`, `.claude/hooks/pre-pr-check.sh`）は概観のみ。ビルド出力（`build/`, `app/build/`）、ツールのキャッシュ（`.gradle/`, `.idea/`, `.kotlin/`）、`local.properties`、AI-DLC 自身のインストールは開いていない。ビルド・テスト・アプリの実行はしていない。

## Scope of Analysis

```yaml
scope_version: 1
kind: full
intent: csv-export-share
fingerprint: 8addd088bf2bcbedb31fe2d697c3443401eafe84
analyzed:
  paths:
    - ./
  components:
    - KoeLogApplication
    - MainActivity
    - KoeLogDestination
    - KoeLogTheme
    - KoeLogDatabase
    - Migrations
    - Converters
    - PracticeSessionEntity
    - DrillRecordEntity
    - MistakeEntity
    - PracticeSessionWithDetails
    - PracticeSessionDao
    - DrillRecordDao
    - MistakeDao
    - PracticeSessionRepository
    - PracticeSessionRepositoryImpl
    - SessionNotFoundException
    - DomainModels
    - PracticeStats
    - SessionSummary
    - SessionChanges
    - RecordViewModel
    - RecordUiState
    - RecordScreen
    - SessionEditScreen
    - SessionForm
    - HistoryViewModel
    - HistoryScreen
    - HistoryPeriod
    - DeleteSessionDialog
    - SessionDetailViewModel
    - SessionDetailScreen
    - AnalyticsViewModel
    - AnalyticsScreen
    - RatingLineChart
    - UiComponents
shallow:
  paths:
    - docs/session-edit/
    - app/src/main/res/drawable/
    - app/src/main/res/mipmap-anydpi-v26/
    - gradlew
    - gradlew.bat
```
