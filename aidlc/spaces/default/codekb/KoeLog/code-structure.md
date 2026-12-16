# Code Structure

## ディレクトリ構成

ソースのルートは `app/src/main/java/com/abekazuki/koelog/`。ファイルごとの一覧と役割は `component-inventory.md` が正本で、ここでは構成と分類だけを書く。

```
app/
├── build.gradle.kts
├── proguard-rules.pro
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── java/com/abekazuki/koelog/
    │   │   ├── KoeLogApplication.kt, MainActivity.kt
    │   │   ├── data/
    │   │   │   ├── model/        ドメインモデルと純粋関数
    │   │   │   ├── local/        Room（Database, Migrations, Converters, dao/, entity/, relation/）
    │   │   │   ├── repository/   Repository とその実装
    │   │   │   └── export/       CSV ファイル書き出し
    │   │   └── ui/
    │   │       ├── record/       記録・編集
    │   │       ├── history/      履歴・履歴詳細
    │   │       ├── analytics/    分析・CSV 共有
    │   │       ├── components/   画面横断の部品
    │   │       ├── navigation/   ボトムナビの定義
    │   │       └── theme/
    │   └── res/                  アイコン、values/、xml/file_paths.xml
    └── test/java/com/abekazuki/koelog/   JUnit4 ユニットテスト（main と同じパッケージ構成）
docs/session-edit/                過去機能（記録の編集）の要件・設計・タスク・レビュー
```

## ファイル分類

| 分類 | 主なファイル |
|---|---|
| Model/Entity | `data/model/*.kt`（ドメイン）、`data/local/entity/*.kt`、`data/local/relation/PracticeSessionWithDetails.kt`、DAO 内の行 DTO（`AccentCount`, `WordCount`, `BpmHistoryRow`, `BestBpmRow`, `RatingHistoryRow`） |
| Repository/DAO | `data/local/dao/*.kt`、`data/repository/*.kt` |
| Service/UseCase（純粋関数） | `PracticeStats`, `SessionSummary`, `SessionChanges`, `PracticeLogCsv`, `HistoryPeriod`, `RecordUiState` |
| Controller 相当（ViewModel） | `RecordViewModel`, `HistoryViewModel`, `SessionDetailViewModel`, `AnalyticsViewModel` |
| UI（Composable） | `*Screen.kt`, `SessionForm.kt`, `ui/components/*.kt`, `RatingLineChart.kt`, `DeleteSessionDialog.kt` |
| Configuration | `KoeLogApplication.kt`（手動 DI）、`MainActivity.kt`（NavHost・`viewModelFactory`）、`AndroidManifest.xml`、Gradle 設定 |
| Migration | `data/local/Migrations.kt`（`MIGRATION_2_3`） |
| Utility | `data/local/Converters.kt`（`LocalDate` ↔ epochDay）、`ui/components/DrillRecordText.kt`、`ui/analytics/ShareIntent.kt` |
| Test | `app/src/test/**`（12 ファイル） |

## コードのパターンと規約

- 命名: 画面 `〜Screen`、ViewModel `〜ViewModel`、Room の行 `〜Entity`、DAO の行 DTO `〜Row`、Relation `〜WithDetails`。計算は `companion object` の `from()` / `between()` / `range()`
- 状態は `StateFlow`（`stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 初期値)`）、ワンショットは `SharedFlow`、閉じる判定に関わる完了は状態
- ViewModel は時刻・Dispatcher をコンストラクタ引数（`today: () -> LocalDate`、`ioDispatcher`）で差し替えられるようにしてテストする
- DAO の更新・削除は `sessionId` も条件に入れ、件数を返して Repository が `check()` で確かめる
- 子は `@Relation` の取得順が保証されないため、Repository で `id` 順に並べ直す
- KDoc・コメントは「なぜ」を日本語で書く。UI の文言は Compose 内に日本語で直書き（`strings.xml` はほぼ未使用）
- 外部依存を増やさない（グラフは Canvas、CSV は自前）
