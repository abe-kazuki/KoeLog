# Dependencies

## 外部依存

ライブラリ名とバージョンは `technology-stack.md` が正本。ここでは使い方の要点だけ書く。

- 依存の取得元は `google()` と `mavenCentral()`（`settings.gradle.kts`、`FAIL_ON_PROJECT_REPOS`）
- バージョンは `app/build.gradle.kts` に直書き（バージョンカタログ無し）。Compose は BOM で揃える
- `implementation`: Compose（material3 / ui / ui-tooling-preview）、navigation-compose、lifecycle（viewmodel-compose / runtime-compose）、room（runtime / ktx）、core-ktx、activity-compose
- `ksp`: room-compiler
- `debugImplementation`: ui-tooling
- `testImplementation`: junit、robolectric、androidx.test:core、kotlinx-coroutines-test
- `androidTestImplementation`: androidx.test.ext:junit（`androidTest` のソースは無い）
- 実行時の外部サービス・ネットワーク・権限: なし

## 内部の依存（パッケージ間）

```mermaid
flowchart TD
    app["koelog（Application / MainActivity）"] --> ui_record["ui.record"]
    app --> ui_history["ui.history"]
    app --> ui_analytics["ui.analytics"]
    app --> ui_navigation["ui.navigation"]
    app --> data_repository["data.repository"]
    app --> data_export["data.export"]
    app --> data_local["data.local"]
    ui_record --> ui_components["ui.components"]
    ui_history --> ui_components
    ui_record --> data_repository
    ui_history --> data_repository
    ui_analytics --> data_repository
    ui_analytics --> data_export
    ui_record --> data_model["data.model"]
    ui_history --> data_model
    ui_analytics --> data_model
    ui_components --> data_model
    data_repository --> data_local
    data_repository --> data_model
```

<!-- テキストの代替: Application と MainActivity が各画面のパッケージ・Repository・Exporter・Room を組み立てる。画面のパッケージ（record / history / analytics）は Repository とドメインモデルに依存し、record と history は共通部品も使う。analytics は CSV Exporter にも依存する。Repository は Room（data.local）とドメインモデルに依存する。data.model はどこにも依存しない（ui に依存しない）。 -->

規則（`team.md` の Code Style）:

- `data.model` は `ui` に依存しない（例: 週の開始日は `HistoryPeriod` を使わず `PracticeStats` 内で計算している）
- UI 層は `data.local`（Entity / DAO）を直接使わない。`MainActivity` / `KoeLogApplication` だけが組み立てのために参照する
- 循環参照は見つからなかった

## 今回のインテントで変わりうる依存

- `ui.history` → `data.model.AccentType`（絞り込み条件として）。今は `ui.history` は `AccentType` を使っていない（カード経由の表示のみ）
- `ui.history` → `ui.components.AccentTypeSelector` の再利用の可能性
- `data.repository` → `data.local.dao.PracticeSessionDao` に新しいクエリ（`mistakes` への副問い合わせ）
