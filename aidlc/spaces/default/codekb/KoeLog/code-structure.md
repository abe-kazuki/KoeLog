# Code Structure — KoeLog

## リポジトリ構成

```
KoeLog/
├── settings.gradle.kts          # rootProject "KoeLog"、include(":app")、リポジトリは google / mavenCentral
├── build.gradle.kts             # プラグインのバージョン宣言（apply false）
├── gradle.properties            # JVM 引数、AndroidX、kotlin.code.style=official、nonTransitiveRClass
├── gradle/wrapper/              # Gradle 8.2 Wrapper
├── gradlew, gradlew.bat
├── README.md                    # 構成図・データの流れ・設計判断・画面構成（変更時に同じコミットで更新する規約）
├── CLAUDE.md                    # 開発ルール（ビルド手順、テスト命名、集計の置き場所、スキーマ変更、質問の基準、Git/PR）
├── docs/session-edit/           # 過去機能「記録の編集」の要件・設計・タスク・レビュー文書
├── .claude/agents/koelog-reviewer.md   # プロジェクト独自のレビュー専用サブエージェント
├── .claude/hooks/pre-pr-check.sh       # gh pr create 前にビルド・テスト・差分確認を強制する Hook
└── app/
    ├── build.gradle.kts         # Android 設定と依存
    ├── proguard-rules.pro       # 実質空（release でも minify 無効）
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/abekazuki/koelog/   # 本体（下記）
        │   └── res/             # values/（strings, themes, colors）、drawable/、mipmap-anydpi-v26/
        ├── test/java/com/abekazuki/koelog/  # JUnit4 + Robolectric のユニットテスト
        └── androidTest/         # 空
```

## パッケージ構成（`app/src/main/java/com/abekazuki/koelog/`）

```
├── KoeLogApplication.kt          # Configuration: DB と Repository を lazy 生成（手動 DI）
├── MainActivity.kt               # Configuration/Controller: Single Activity、KoeLogApp（Scaffold + NavHost + BottomBar）、viewModelFactory
├── data/
│   ├── local/
│   │   ├── KoeLogDatabase.kt     # Configuration: @Database v3、シングルトン、Migration 登録
│   │   ├── Migrations.kt         # Migration: MIGRATION_2_3（bpm_records → drill_records）
│   │   ├── Converters.kt         # Utility: LocalDate ↔ epochDay
│   │   ├── entity/               # Model/Entity: PracticeSessionEntity, DrillRecordEntity, MistakeEntity
│   │   ├── relation/             # Model/Entity: PracticeSessionWithDetails（@Embedded + @Relation ×2）
│   │   └── dao/                  # Repository/DAO: PracticeSessionDao, DrillRecordDao（+ 行 DTO 3 種）, MistakeDao（+ 行 DTO 2 種）
│   ├── model/                    # Model（ドメイン）と Service（純粋関数）
│   │   ├── PracticeSession.kt, DrillRecord.kt, Mistake.kt         # ドメインモデル
│   │   ├── AccentType.kt, KanaRow.kt                               # enum（保存形式との変換付き）
│   │   ├── ExercisePreset.kt                                       # 定番種目の定数リスト
│   │   ├── BpmHistoryPoint.kt, RatingHistoryPoint.kt               # 分析用の値
│   │   ├── PracticeStats.kt      # Service: 継続指標の計算（純粋関数）
│   │   ├── SessionSummary.kt     # Service: 1 セッションの件数まとめ（純粋関数）
│   │   └── SessionChanges.kt     # Service: 編集前後の差分（ItemChanges<T>）（純粋関数）
│   └── repository/
│       ├── PracticeSessionRepository.kt      # Repository: interface
│       ├── PracticeSessionRepositoryImpl.kt  # Repository: 変換・トランザクション
│       └── SessionNotFoundException.kt       # ドメイン例外
└── ui/
    ├── navigation/KoeLogNavGraph.kt   # Configuration: KoeLogDestination enum（BottomBar の 3 タブ）
    ├── record/                        # 記録・編集画面
    │   ├── RecordScreen.kt            # Controller(UI): 新規
    │   ├── SessionEditScreen.kt       # Controller(UI): 編集（BackHandler、破棄確認）
    │   ├── SessionForm.kt             # UI: 入力欄（新規・編集で共用、403 行）
    │   ├── RecordUiState.kt           # Service: 入力状態と判定の純粋関数、MistakeDraft、InputResult、RecordLoadState
    │   └── RecordViewModel.kt         # ViewModel: RecordEvent（SharedFlow）
    ├── history/
    │   ├── HistoryScreen.kt, HistoryViewModel.kt
    │   ├── HistoryPeriod.kt           # Service: 期間フィルタの範囲計算（純粋関数）
    │   ├── DeleteSessionDialog.kt     # UI: 削除確認（一覧と詳細で共用）
    │   └── SessionDetailScreen.kt, SessionDetailViewModel.kt
    ├── analytics/
    │   ├── AnalyticsScreen.kt, AnalyticsViewModel.kt
    │   └── RatingLineChart.kt         # UI: Canvas 描画の折れ線
    ├── components/                    # UI 共通部品
    │   ├── AccentTypeSelector.kt, RatingSelector.kt, ConfirmDialog.kt, PracticeSessionCard.kt
    │   └── DrillRecordText.kt         # Utility: DrillRecord の表示用文字列（ratingsLabel / weakSoundsLabel / summary）
    └── theme/                         # Color.kt, Theme.kt（Material3、Android 12+ は Dynamic Color）
```

## ファイル分類の集計

| 分類 | ファイル数 | 主な例 |
|------|-----------|-------|
| Model/Entity | 12 | Entity 3、Relation 1、ドメインモデル 3、enum 2、分析用の値 2、`ExercisePreset` |
| Service（純粋関数） | 5 | `PracticeStats`, `SessionSummary`, `SessionChanges`, `HistoryPeriod`, `RecordUiState` |
| Repository/DAO | 6 | DAO 3、Repository interface/Impl、`SessionNotFoundException` |
| ViewModel | 4 | Record / History / SessionDetail / Analytics |
| UI（Composable） | 12 | 画面 5、共通部品 4、`DeleteSessionDialog`, `RatingLineChart`, `SessionForm` |
| Configuration | 6 | `KoeLogApplication`, `MainActivity`, `KoeLogDatabase`, `KoeLogNavGraph`, `Theme.kt`, `Color.kt` |
| Utility | 2 | `Converters`, `DrillRecordText` |
| Migration | 1 | `Migrations.kt` |
| Test | 8 | [code-quality-assessment.md](code-quality-assessment.md) を参照 |

## コードのパターンと規約

- **命名**: Kotlin 公式スタイル。DAO の行 DTO は `〜Row`（`BpmHistoryRow` など）、Room の行は `〜Entity`、Relation は `〜WithDetails`。画面は `〜Screen`、ViewModel は `〜ViewModel`。
- **純粋関数の置き場所**: 計算は `companion object` の `from()` / `between()`（`PracticeStats.from`, `SessionSummary.from`, `SessionChanges.between`）や enum のメソッド（`HistoryPeriod.range`）、`data class` のメソッド（`RecordUiState`）に置き、Android に依存しない。`data/model` は `ui/` に依存しない（README の設計判断）。
- **変換**: Entity ↔ ドメインの変換は `PracticeSessionRepositoryImpl` の private 拡張関数（`toDomain()` / `toEntity()`）だけに置く。日付は `LocalDate`（DB は epochDay）、作成日時は `LocalDateTime`（DB は epoch millis、`ZoneId.systemDefault()` で変換）。
- **子の並び順**: `@Relation` の取得順は保証されないため、Repository が `id` 順に並べ替える。
- **状態公開**: ViewModel は `MutableStateFlow` を `StateFlow` として公開、Repository の `Flow` は `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 初期値)`。
- **日時の注入**: `HistoryViewModel` は `today: () -> LocalDate` をコンストラクタで受け取りテスト可能にしている（`AnalyticsViewModel` は未対応）。
- **UI 文字列**: Compose 内で日本語を直書き（`strings.xml` はほぼ未使用）。日付表示は `DateTimeFormatter.ofPattern("M/d (E)", Locale.JAPANESE)` 等を各ファイルで private に定義。
- **コメント**: KDoc は「なぜそうしたか」を日本語で短く書く。

## 今回の意図に関わる配置の手がかり

- CSV 生成は既存の純粋関数と同じく `data/model/` などに Android 非依存で置き、`app/src/test/` に JUnit テストを追加するのが規約に合う（`CLAUDE.md`「計算ロジックは…純粋関数に切り出し、ユニットテストを書く」）。
- 共有（`Intent.ACTION_SEND` と `FileProvider`）は Android 依存のため UI 層か別のヘルパーに置く。`AndroidManifest.xml` に `<provider>`、`res/xml/` にパス定義が新たに必要（現状どちらも無い）。
