# Dependencies — KoeLog

## 外部依存

バージョン付きの一覧は [technology-stack.md](technology-stack.md) に記録している（ここでは重複させない）。依存の取得元は `google()` と `mavenCentral()`（`settings.gradle.kts`、`RepositoriesMode.FAIL_ON_PROJECT_REPOS`）。

### 依存の観点からのメモ

| 観点 | 内容 |
|------|------|
| 推移的依存 | Material Icons（core）は `material3` 経由、Coroutines / Flow は Lifecycle・Room 経由で入る。直接宣言は無い |
| バージョンの古さ | Compose BOM 2024.02、Kotlin 1.9.22、AGP 8.2.2、Room 2.6.1、Navigation 2.7.7 などは 2026 年時点では 1〜2 年前の系列。依存の更新は今回の意図の範囲外 |
| 今回の意図に必要な依存 | `FileProvider` は既存の `androidx.core:core-ktx:1.12.0` に含まれ、`Intent.ACTION_SEND` は Android SDK 標準。**新規の外部依存は不要の見込み** |
| セキュリティ上の注意 | ネットワーク権限が無く、外部へデータが出る経路は現状無い。共有機能を足すと、ユーザー操作で他アプリにファイルを渡す経路ができる（`FileProvider` で一時的な読み取り権限だけを付与するのが標準）。`allowBackup="true"` のため DB は端末のバックアップ対象 |

## 内部依存（パッケージ間）

```mermaid
flowchart LR
    root["com.abekazuki.koelog<br/>(KoeLogApplication, MainActivity)"]
    ui_record[ui.record]
    ui_history[ui.history]
    ui_analytics[ui.analytics]
    ui_components[ui.components]
    ui_nav[ui.navigation]
    ui_theme[ui.theme]
    repo[data.repository]
    model[data.model]
    local["data.local<br/>(dao, entity, relation)"]
    root --> ui_record & ui_history & ui_analytics & ui_nav & ui_theme & repo & local
    ui_record --> repo & model & ui_components
    ui_history --> repo & model & ui_components
    ui_analytics --> repo & model
    ui_components --> model
    repo --> local & model
```
<!-- Text fallback: ルートパッケージ（KoeLogApplication, MainActivity）は ui の全パッケージ、data.repository、data.local に依存する。ui.record / ui.history は data.repository・data.model・ui.components に、ui.analytics は data.repository・data.model に、ui.components は data.model に依存する。data.repository は data.local と data.model に依存する。data.model は何にも依存しない。 -->

### 依存の規則（観察された不変条件）

- `data.model` は他のどのパッケージにも依存しない（Android にも Room にも依存しない）。README は「`data/model` から `ui/history` の `HistoryPeriod` に依存しない」と明記している。
- `ui.*` は `data.local`（Entity / DAO）を直接 import しない。必ず `data.repository` を通る。
- `data.local` は `data.model` に依存しない（変換は `data.repository` だけ）。
- 循環参照は無い。

## ファイル単位の主な依存（隣接リスト）

| ファイル | 依存先 |
|---------|-------|
| `KoeLogApplication` | `KoeLogDatabase`, `PracticeSessionRepositoryImpl` |
| `MainActivity` | `KoeLogApplication`, 全 Screen・ViewModel, `KoeLogDestination`, `KoeLogTheme` |
| `PracticeSessionRepositoryImpl` | `KoeLogDatabase`, 3 DAO, 3 Entity, `PracticeSessionWithDetails`, ドメインモデル, `SessionChanges`, `SessionNotFoundException` |
| `KoeLogDatabase` | 3 Entity, 3 DAO, `Converters`, `MIGRATION_2_3` |
| `RecordViewModel` | `PracticeSessionRepository`, `RecordUiState`, `defaultExercisePresets`, `SessionNotFoundException` |
| `HistoryViewModel` | `PracticeSessionRepository`, `HistoryPeriod` |
| `AnalyticsViewModel` | `PracticeSessionRepository`, `PracticeStats` |
| `SessionDetailScreen` | `SessionDetailViewModel`, `SessionSummary`, `DeleteSessionDialog`, `DrillRecordText` |
| `HistoryScreen` | `HistoryViewModel`, `HistoryPeriod`, `DeleteSessionDialog`, `PracticeSessionCard` |

コンポーネントごとの依存の全体は [component-inventory.md](component-inventory.md) を参照。

## テストの依存

| テスト | 対象 | 依存の扱い |
|-------|------|-----------|
| `PracticeSessionRepositoryImplTest` | `PracticeSessionRepositoryImpl` | Robolectric + `Room.inMemoryDatabaseBuilder`（本物の DAO） |
| `RecordViewModelTest` | `RecordViewModel` | `PracticeSessionRepository` を実装する private な `FakeRepository`（未使用メソッドは `emptyFlow()` / `error()`） |
| 純粋関数のテスト（`PracticeStats`, `SessionSummary`, `SessionChanges`, `ExercisePreset`, `HistoryPeriod`, `RecordUiState`） | 各関数 | 依存なし |

**変更時の影響**: `PracticeSessionRepository` interface にメソッドを追加すると、`PracticeSessionRepositoryImpl` と `RecordViewModelTest.FakeRepository` の両方に実装が必要になる。
