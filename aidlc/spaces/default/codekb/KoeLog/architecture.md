# Architecture

## Architecture Analysis

### System Overview

単一モジュール（`:app`）・Single Activity の Android アプリ。Jetpack Compose の画面から ViewModel、Repository、Room の DAO を通ってローカルの SQLite に読み書きする。ネットワーク通信は無く、外部とのやり取りは CSV の共有シート（`FileProvider`）だけ。

### Architectural Style

モノリシックなモバイルアプリで、MVVM + Repository の層構造。根拠:

- 層の向きは `[UI (Compose)] → [ViewModel] → [Repository] → [DAO] → [Room]`（README「データの流れ」）
- UI 層は Entity や DAO を使わず、Entity ↔ ドメインの変換は `PracticeSessionRepositoryImpl` だけが行う
- DI は Hilt を使わず手動（`KoeLogApplication` が DB・Repository・`CsvFileExporter` を `lazy` で生成し、`MainActivity` の `viewModelFactory` で ViewModel に渡す）
- パッケージは画面単位（Screen と ViewModel が 1:1。例外は新規・編集で共用する `RecordViewModel`）

### Component Relationships

```mermaid
flowchart TD
    App["KoeLogApplication"] --> Repo["PracticeSessionRepositoryImpl"]
    App --> Exporter["AndroidCsvFileExporter"]
    Main["MainActivity / NavHost"] --> RecordVM["RecordViewModel"]
    Main --> HistoryVM["HistoryViewModel"]
    Main --> DetailVM["SessionDetailViewModel"]
    Main --> AnalyticsVM["AnalyticsViewModel"]
    RecordVM --> RepoIF["PracticeSessionRepository"]
    HistoryVM --> RepoIF
    DetailVM --> RepoIF
    AnalyticsVM --> RepoIF
    AnalyticsVM --> ExporterIF["CsvFileExporter"]
    RepoIF -. implements .-> Repo
    ExporterIF -. implements .-> Exporter
    Repo --> SessionDao["PracticeSessionDao"]
    Repo --> DrillDao["DrillRecordDao"]
    Repo --> MistakeDao["MistakeDao"]
    SessionDao --> DB[("KoeLogDatabase v3")]
    DrillDao --> DB
    MistakeDao --> DB
```

<!-- テキストの代替: KoeLogApplication が Repository 実装と CSV Exporter を作る。MainActivity の NavHost が 4 つの ViewModel（記録・履歴・詳細・分析）を作り、どれも PracticeSessionRepository インターフェースに依存する。分析の ViewModel だけは CsvFileExporter にも依存する。Repository 実装は 3 つの DAO を通して Room の KoeLogDatabase（version 3）に読み書きする。 -->

DB のテーブル関係:

```mermaid
flowchart LR
    S["practice_sessions<br/>id, date, warmupMemo, readingMemo, createdAt"]
    D["drill_records<br/>id, sessionId, exerciseName, bpm, vowelClarity, consonantClarity, resonance, weakSounds, memo"]
    M["mistakes<br/>id, sessionId, word, correctAccentCode, wrongAccentCode, memo, createdAt"]
    S -- "1 : N (FK sessionId, CASCADE)" --> D
    S -- "1 : N (FK sessionId, CASCADE)" --> M
```

<!-- テキストの代替: practice_sessions が親。drill_records と mistakes はそれぞれ sessionId の外部キーで親に従属し、親を消すと CASCADE で消える。索引は両方の子の sessionId だけ。 -->

### Data Flow

- **読み取り**: DAO が `Flow` を返し、Repository が `map` でドメインモデルに変換し、ViewModel が `stateIn(viewModelScope, WhileSubscribed(5000), 初期値)` で `StateFlow` にし、Compose が `collectAsState()` で描く。DB が変わると一覧も自動で更新される
- **書き込み**: ViewModel が `viewModelScope.launch` で Repository の suspend 関数を呼ぶ。保存・更新は `database.withTransaction` で 1 トランザクション。更新は `SessionChanges.between()` で差分を出し、列を指定した `UPDATE` と `DELETE ... WHERE sessionId = ? AND id IN (...)` で反映する
- **集計**: 原則 DAO の SQL（`COUNT` / `MAX` / `AVG`）。連続日数のように SQL では複雑なものは DAO が素のデータを返し、`PracticeStats.from()` などの純粋関数で計算する
- **CSV 書き出し**: `AnalyticsViewModel` が `getAllSessions().first()` を `ioDispatcher` で読み、`PracticeLogCsv.build()` で文字列にし、`CsvFileExporter.export()` で `cacheDir/exports/` に書いて `content://` URI を受け取る

### Key Design Decisions

README の「設計判断」の表が正本。今回のインテントに効くものだけ挙げる:

- 履歴の期間フィルタは「すべて/今週/今月」のプリセットで、週は月曜始まり、範囲は週・月の全体。計算は `HistoryPeriod.range()`、絞り込みは DAO の `BETWEEN`
- 検索・集計クエリは DAO で実行する（全件取得して Kotlin で絞らない）
- `AccentType` はドメインでは enum、DB では整数コード（`correctAccentCode` / `wrongAccentCode`）。変換は Repository だけ
- スキーマ変更は正式な `Migration` で行う（`fallbackToDestructiveMigration()` は禁止、v1 からだけ `fallbackToDestructiveMigrationFrom(1)`）
- 編集の読み込み・保存の完了は状態で持ち、エラーや「記録しました」はイベント（`SharedFlow`）

### Improvement Opportunities

- 履歴の取得は条件の組み合わせごとに DAO/Repository のメソッドが分かれている（4 本）。条件が増えるなら、nullable な引数を持つ 1 本のクエリ（`(:keyword IS NULL OR ...)`）か、条件をまとめた値オブジェクトへの集約を検討する
- `exportSchema = false` のため移行テストが書けない。スキーマ変更を伴う機能の前に `exportSchema = true` と `MigrationTestHelper` を検討する余地がある
- 検索の `LIKE` は `%` `_` をエスケープしていない

## Interaction Diagrams

### 履歴一覧の表示と絞り込み（今回のインテントの中心）

```mermaid
sequenceDiagram
    participant U as ユーザー
    participant HS as HistoryScreen
    participant VM as HistoryViewModel
    participant R as PracticeSessionRepositoryImpl
    participant D as PracticeSessionDao
    participant DB as Room
    U->>HS: 検索語を入力 / 期間チップを選ぶ
    HS->>VM: updateQuery(keyword) / updatePeriod(period)
    Note over VM: query は debounce(200ms)、period はすぐ反映。combine して flatMapLatest
    alt 検索語なし・期間すべて
        VM->>R: getAllSessions()
        R->>D: getAllWithDetails()
    else 検索語あり・期間すべて
        VM->>R: searchSessions(keyword)
        R->>D: search(keyword)
    else 検索語なし・期間あり
        VM->>R: getSessionsBetween(from, to)
        R->>D: getBetweenWithDetails(from, to)
    else 検索語あり・期間あり
        VM->>R: searchSessionsBetween(keyword, from, to)
        R->>D: searchBetween(keyword, from, to)
    end
    D->>DB: SELECT practice_sessions + Relation(drill_records, mistakes)
    DB-->>D: Flow of PracticeSessionWithDetails
    D-->>R: Flow
    R-->>VM: Flow of PracticeSession（toDomain、AccentType.fromCode）
    VM-->>HS: StateFlow sessions
    HS-->>U: 件数と PracticeSessionCard の一覧
```

<!-- テキストの代替: ユーザーが検索語や期間を変えると、HistoryViewModel が検索語を 200ms 待ってから期間と組み合わせ、検索語の有無と期間の有無の 4 通りに応じて Repository のメソッドを選ぶ。Repository は対応する DAO のクエリを呼び、Room がセッションと子（種目記録・間違い）をまとめて Flow で返す。Repository がドメインモデルに変換し、ViewModel の StateFlow を通して画面に件数とカードが並ぶ。 -->

### セッションの保存（記録・編集）

```mermaid
sequenceDiagram
    participant RS as RecordScreen / SessionEditScreen
    participant VM as RecordViewModel
    participant R as PracticeSessionRepositoryImpl
    participant DB as Room
    RS->>VM: save()
    VM->>VM: RecordUiState.saveError() / toSession()
    alt 新規
        VM->>R: addSession(session)
        R->>DB: withTransaction: insert session, insertAll drills, insertAll mistakes
    else 編集
        VM->>R: updateSession(session)
        R->>DB: withTransaction: findById, SessionChanges.between, updateContent, 子の DELETE/UPDATE/INSERT
    end
    R-->>VM: 完了 または 例外（SessionNotFoundException など）
    VM-->>RS: isSaved 状態 / エラーイベント
```

<!-- テキストの代替: 保存ボタンで RecordViewModel が入力を判定してドメインモデルを作る。新規なら addSession が 1 トランザクションで本体と子を挿入し、編集なら updateSession が今の記録との差分だけを反映する。完了は状態で、失敗はイベントで画面に伝える。 -->

### CSV 書き出し

```mermaid
sequenceDiagram
    participant AS as AnalyticsScreen
    participant VM as AnalyticsViewModel
    participant R as PracticeSessionRepository
    participant E as AndroidCsvFileExporter
    AS->>VM: exportCsv()
    VM->>R: getAllSessions().first()（ioDispatcher）
    VM->>VM: PracticeLogCsv.build(sessions)
    VM->>E: export(csv, fileName)
    E-->>VM: content:// URI
    VM-->>AS: exportState.result = Ready(uri)
    AS->>AS: buildShareIntent(uri) で共有シート
```

<!-- テキストの代替: 分析画面のボタンで、ViewModel が全記録を読み、純粋関数で CSV にし、Exporter がキャッシュの exports/ に書いて URI を返す。結果は状態として画面に渡り、画面が共有シートを開く。 -->
