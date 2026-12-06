# Architecture — KoeLog

## Architecture Analysis

### System Overview

単一モジュール（`:app`）の Android アプリ。Single Activity（`MainActivity`）の中で Navigation Compose が 5 つの画面を切り替え、各画面は ViewModel を通じて 1 つの Repository（`PracticeSessionRepository`）からデータを得る。永続化は Room（SQLite、DB 名 `koelog_database`、スキーマ v3）のみで、ネットワーク・外部サービス・権限は使っていない。

### Architectural Style

モノリシックなクライアントアプリ。MVVM + Repository パターン、手動 DI（根拠: `KoeLogApplication.kt` で DB と Repository を `lazy` 生成、`MainActivity.kt` の `viewModelFactory` で ViewModel に渡す）。パッケージは `data/`（local・model・repository）と `ui/`（画面単位）に分かれる。

### Component Relationships

```mermaid
flowchart TD
    App[KoeLogApplication] --> DB[KoeLogDatabase]
    App --> RepoImpl[PracticeSessionRepositoryImpl]
    RepoImpl --> SDao[PracticeSessionDao]
    RepoImpl --> DDao[DrillRecordDao]
    RepoImpl --> MDao[MistakeDao]
    RepoImpl --> Changes[SessionChanges]
    SDao --> DB
    DDao --> DB
    MDao --> DB
    Main[MainActivity / KoeLogApp NavHost] --> RecordVM[RecordViewModel]
    Main --> HistoryVM[HistoryViewModel]
    Main --> DetailVM[SessionDetailViewModel]
    Main --> AnalyticsVM[AnalyticsViewModel]
    RecordVM --> Repo[PracticeSessionRepository]
    HistoryVM --> Repo
    DetailVM --> Repo
    AnalyticsVM --> Repo
    RepoImpl -. implements .-> Repo
    RecordVM --> UiState[RecordUiState]
    HistoryVM --> Period[HistoryPeriod]
    AnalyticsVM --> Stats[PracticeStats]
```
<!-- Text fallback: KoeLogApplication が KoeLogDatabase と PracticeSessionRepositoryImpl を生成する。Impl は 3 つの DAO（PracticeSessionDao / DrillRecordDao / MistakeDao）と純粋関数 SessionChanges を使い、DAO は KoeLogDatabase に属する。MainActivity の NavHost が 4 つの ViewModel（Record / History / SessionDetail / Analytics）を作り、どれも PracticeSessionRepository（Impl が実装）に依存する。RecordViewModel は RecordUiState、HistoryViewModel は HistoryPeriod、AnalyticsViewModel は PracticeStats の純粋関数を使う。 -->

画面と ViewModel の対応: `RecordScreen` と `SessionEditScreen` は `RecordViewModel` を共用（`editSessionId` が null なら新規）し、入力欄は `SessionForm` を共用する。`HistoryScreen`↔`HistoryViewModel`、`SessionDetailScreen`↔`SessionDetailViewModel`、`AnalyticsScreen`↔`AnalyticsViewModel` は 1:1。各コンポーネントの責務は [component-inventory.md](component-inventory.md) を参照。

### Data Flow

```
[Compose UI] → [ViewModel] → [Repository] → [DAO] → [Room DB]
             StateFlow ←      Flow ←        Flow ←
```

- 読み取り: DAO が `Flow` を返し、Repository が Entity → ドメインモデルに変換（`map`）、ViewModel が `stateIn(WhileSubscribed(5000))` で `StateFlow` にし、画面が `collectAsState()` で描画する。DB が変わると自動で再描画される。
- 書き込み: ViewModel が `viewModelScope.launch` で Repository の `suspend` 関数を呼ぶ。追加・更新は `database.withTransaction` で 3 テーブルを原子的に書く。削除はセッション行を消し、外部キーの `CASCADE` で子も消える。
- 通知: ワンショットの知らせ（保存完了・エラー）は `SharedFlow`（`RecordEvent`）、画面を閉じる判定に関わる完了は状態（`loadState` / `isSaved`）で持つ。Snackbar は `MainActivity` の `Scaffold` が持つ 1 つの `SnackbarHostState` を共有する。

データモデル（テーブル）:

```mermaid
flowchart LR
    PS["practice_sessions<br/>id, date(epochDay), warmupMemo, readingMemo, createdAt(epochMillis)"]
    DR["drill_records<br/>id, sessionId FK, exerciseName, bpm?, vowelClarity?, consonantClarity?, resonance?, weakSounds, memo"]
    MI["mistakes<br/>id, sessionId FK, word, correctAccentCode, wrongAccentCode, memo, createdAt(epochMillis)"]
    PS -- "1 : N (ON DELETE CASCADE)" --> DR
    PS -- "1 : N (ON DELETE CASCADE)" --> MI
```
<!-- Text fallback: practice_sessions（id, date を epochDay の整数, warmupMemo, readingMemo, createdAt を epoch millis）が親。drill_records（id, sessionId 外部キー, exerciseName, bpm, vowelClarity, consonantClarity, resonance は null 可, weakSounds は KanaRow.name のカンマ区切り, memo）と mistakes（id, sessionId 外部キー, word, correctAccentCode, wrongAccentCode, memo, createdAt）がそれぞれ 1 対多の子で、親の削除で CASCADE 削除される。 -->

### Key Design Decisions

README の「設計判断」表（27 項目）が一次資料。アーキテクチャに効くものを抜粋する。

| 判断 | 影響 |
|------|------|
| Entity とドメインモデルを分離（Repository が変換） | UI は Room を知らない。`weakSounds`（文字列 ↔ `List<KanaRow>`）、`createdAt`（epoch millis ↔ `LocalDateTime`、システムタイムゾーン）、アクセント（`Int` ↔ `AccentType`）の変換は `PracticeSessionRepositoryImpl` にだけある |
| 手動 DI（Hilt なし） | 依存は `KoeLogApplication` → `MainActivity` → `viewModelFactory` の順にコンストラクタで渡す。新しい ViewModel や依存もこの経路で渡す |
| 集計は DAO の SQL、SQL で複雑なものは Kotlin の純粋関数 | `PracticeStats.from()`, `SessionSummary.from()`, `SessionChanges.between()`, `HistoryPeriod.range()`, `RecordUiState` の判定がこの方針で JUnit テストされている |
| 更新は差分（`SessionChanges`）だけを列指定の `UPDATE` で反映し、件数が違えばトランザクションを取り消す | 子の ID と作成日時を保つ。`@Insert(REPLACE)` は CASCADE で子を消すため使わない |
| スキーマ変更は正式な `Migration`。例外は v1 からの `fallbackToDestructiveMigrationFrom(1)` のみ | 実データがある前提。v2→v3 は `MIGRATION_2_3` |
| DB に触る処理は Robolectric + インメモリ Room でテスト | UPDATE・トランザクション・外部キーを本物で確かめる |

代替案の検討（Inception ガードレールに沿った記録）: DI について README は「Hilt を使う案」を退け、v1 の規模では過剰として手動 DI を採用している。グラフ描画は「外部ライブラリを使う案」を退け Canvas で自作している。

### Improvement Opportunities

- 外部への持ち出し手段（エクスポート・共有・バックアップ）が無い。今回の意図（CSV と共有シート）がこの穴を埋める。共有には `FileProvider`（`androidx.core`、既に依存済み）を `AndroidManifest.xml` に宣言し、`res/xml/` にパス定義を置く必要がある。
- `exportSchema = false` のため Migration を自動テストできない。
- 削除系 ViewModel にエラー処理が無い。詳細は [code-quality-assessment.md](code-quality-assessment.md)。

## Interaction Diagrams

### 1. 新規記録の保存

```mermaid
sequenceDiagram
    participant U as User
    participant F as SessionForm / RecordScreen
    participant VM as RecordViewModel
    participant S as RecordUiState
    participant R as PracticeSessionRepositoryImpl
    participant DB as Room (withTransaction)
    U->>F: 「記録する」を押す
    F->>VM: save()
    VM->>S: saveError()
    S-->>VM: null（保存可能）
    VM->>VM: isSaving = true
    VM->>R: addSession(state.toSession())
    R->>DB: insert(session) → sessionId
    R->>DB: drillDao.insertAll / mistakeDao.insertAll
    DB-->>R: commit
    R-->>VM: 完了
    VM->>VM: uiState = RecordUiState()
    VM-->>F: RecordEvent.Saved
    F-->>U: Snackbar「記録しました」
```
<!-- Text fallback: ユーザーが「記録する」を押すと SessionForm が RecordViewModel.save() を呼ぶ。VM は RecordUiState.saveError() で保存可否を判定し、可能なら isSaving を立てて Repository.addSession() を呼ぶ。Impl はトランザクション内でセッションを挿入して ID を得てから種目記録と間違いを挿入する。成功すると VM は入力を空に戻し RecordEvent.Saved を発行、画面が Snackbar「記録しました」を出す。失敗時は入力を残し RecordEvent.Error を出す。 -->

### 2. 履歴の検索・期間絞り込み（読み取りの流れ）

```mermaid
sequenceDiagram
    participant U as User
    participant H as HistoryScreen
    participant VM as HistoryViewModel
    participant P as HistoryPeriod
    participant R as PracticeSessionRepository
    participant D as PracticeSessionDao
    U->>H: キーワード入力 / 期間チップ選択
    H->>VM: updateQuery() / updatePeriod()
    VM->>P: range(today())
    P-->>VM: ClosedRange<LocalDate> or null
    VM->>R: getAllSessions / searchSessions / getSessionsBetween / searchSessionsBetween
    R->>D: 対応する @Transaction クエリ（date DESC, createdAt DESC）
    D-->>R: Flow<List<PracticeSessionWithDetails>>
    R-->>VM: Flow<List<PracticeSession>>（子は id 順）
    VM-->>H: StateFlow sessions
    H-->>U: カード一覧と件数
```
<!-- Text fallback: 検索語（200ms debounce）と期間を combine し、HistoryPeriod.range(today) で日付範囲を求め、範囲とキーワードの有無に応じて Repository の 4 つの一覧取得のどれかを flatMapLatest で選ぶ。DAO は子を含むセッションを日付降順・作成日時降順で Flow として返し、Repository がドメインモデル（子は id 順）に変換、ViewModel の StateFlow を画面が一覧と件数として描画する。 -->

### 3. 記録の編集の保存（差分更新）

```mermaid
sequenceDiagram
    participant VM as RecordViewModel(editSessionId)
    participant R as PracticeSessionRepositoryImpl
    participant C as SessionChanges
    participant DB as Room (withTransaction)
    VM->>R: updateSession(state.toSession(original))
    R->>DB: findByIdWithDetails(id)
    alt 記録が無い
        R-->>VM: SessionNotFoundException
    else 記録がある
        R->>C: between(before, after)
        C-->>R: 追加・更新・削除する子
        R->>DB: updateContent(本体) / deleteByIds / updateContent(子) / insertAll
        Note over R,DB: 件数が想定と違えば check 失敗でロールバック
        R-->>VM: 完了
    end
    VM->>VM: isSaved = true（画面が閉じて Snackbar「更新しました」）
```
<!-- Text fallback: 編集の保存では Repository がトランザクション内で現在の記録を読み、無ければ SessionNotFoundException を投げる。あれば SessionChanges.between() で子の追加・更新・削除を求め、本体の列指定 UPDATE、子の削除・更新・挿入を行う。件数が想定と違えば check に失敗してすべて取り消す。成功すると VM が isSaved を立て、MainActivity 側が画面を閉じて「更新しました」を表示する。 -->

### 4. セッションの削除

```mermaid
sequenceDiagram
    participant U as User
    participant S as HistoryScreen / SessionDetailScreen
    participant Dlg as DeleteSessionDialog
    participant VM as HistoryViewModel / SessionDetailViewModel
    participant R as PracticeSessionRepositoryImpl
    U->>S: スワイプ or 削除アイコン
    S->>Dlg: 確認を表示
    U->>Dlg: 「削除」
    Dlg->>VM: delete(session)
    VM->>R: deleteSession(session)
    R->>R: sessionDao.delete(entity)（子は CASCADE で削除）
```
<!-- Text fallback: 履歴一覧のスワイプまたは詳細の削除アイコンで DeleteSessionDialog を出し、「削除」を選んだときだけ ViewModel.delete() が Repository.deleteSession() を呼ぶ。セッション行を消すと外部キーの CASCADE で種目記録と間違いも消える。失敗時の通知は無い。 -->
