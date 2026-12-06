# API Documentation — KoeLog

外部 API（HTTP・gRPC など）は無い。ネットワーク通信もパーミッション宣言も無い。ここではアプリ内部の API 面（Repository、DAO、ナビゲーション、Android コンポーネント）を記録する。

## 1. Repository API — `PracticeSessionRepository`

`data/repository/PracticeSessionRepository.kt`。UI 層が使う唯一のデータ API。実装は `PracticeSessionRepositoryImpl`。

### 読み取り（`Flow`、DB 変更で再発行）

| メソッド | 戻り値 | 内容 | 使う ViewModel |
|---------|-------|------|---------------|
| `getAllSessions()` | `Flow<List<PracticeSession>>` | 全セッション（子を含む）。`date DESC, createdAt DESC` | History |
| `searchSessions(keyword)` | 同上 | `warmupMemo` か `readingMemo` に `LIKE '%keyword%'` | History |
| `getSessionsBetween(from, to)` | 同上 | `date BETWEEN from AND to`（両端を含む） | History |
| `searchSessionsBetween(keyword, from, to)` | 同上 | 検索と期間の組み合わせ | History |
| `getSessionById(id)` | `Flow<PracticeSession?>` | 1 件（子を含む） | SessionDetail, Record（編集時は `first()` で一度だけ） |
| `countByCorrectAccent()` | `Flow<List<Pair<AccentType, Int>>>` | 正しいアクセント型別の間違い件数（降順） | Analytics |
| `topMistakeWords()` | `Flow<List<Pair<String, Int>>>` | 単語別の間違い件数の上位 20 | Analytics |
| `getBpmHistory()` | `Flow<List<BpmHistoryPoint>>` | BPM の記録（`date ASC`、BPM なしは除外） | Analytics |
| `getBestBpmByExercise()` | `Flow<Map<String, Int>>` | 種目名 → 最高 BPM | Analytics |
| `getRatingHistory()` | `Flow<List<RatingHistoryPoint>>` | 日ごとの 3 評価の平均（`AVG`、null は除外） | Analytics |
| `getWeakSoundCounts()` | `Flow<List<Pair<KanaRow, Int>>>` | 崩れた音の行別件数（Kotlin で集計、降順） | Analytics |
| `getExerciseNames()` | `Flow<List<String>>` | 過去に入力した種目名（重複なし、名前順） | Record |
| `getPracticeDates()` | `Flow<List<LocalDate>>` | 練習した日付（重複なし） | Analytics |

### 書き込み（`suspend`）

| メソッド | 契約 |
|---------|------|
| `addSession(session)` | 1 トランザクションで本体 → 種目記録 → 間違いを挿入。`session.id` は 0 で渡す |
| `updateSession(session)` | 変わったものだけを反映し、ID と作成日時は変えない。失敗時は何も変わらない。記録が無ければ `SessionNotFoundException`（作り直さない）。`after` に元の記録に無い子 ID や重複 ID があれば `IllegalArgumentException`。件数不一致は `IllegalStateException`（`check`）でロールバック |
| `deleteSession(session)` | セッション行を削除。子は外部キーの `CASCADE` で削除 |

## 2. ドメインモデル（Repository の入出力型）

| 型 | フィールド |
|----|-----------|
| `PracticeSession` | `id: Long = 0`, `date: LocalDate`, `warmupMemo: String = ""`, `readingMemo: String = ""`, `drillRecords: List<DrillRecord>`, `mistakes: List<Mistake>`, `createdAt: LocalDateTime` |
| `DrillRecord` | `id: Long = 0`, `exerciseName: String`, `bpm: Int?`, `vowelClarity: Int?`, `consonantClarity: Int?`, `resonance: Int?`（評価は 1〜5、未評価 null）, `weakSounds: List<KanaRow>`, `memo: String` |
| `Mistake` | `id: Long = 0`, `word: String`, `correctAccent: AccentType`, `wrongAccent: AccentType`, `memo: String`, `createdAt: LocalDateTime` |
| `AccentType` | `code: Int`, `displayName: String`（例: `HEIBAN(0, "平板型（0型）")`, `ODAKA(-1, "尾高型")`）。`fromCode(code)` |
| `KanaRow` | `displayName: String`（例: `GA("ガ行（鼻濁音）")`）。`fromName(name)` は未知なら null |

子のリストは `id` 順（追加した順）で返る。

## 3. DAO API（Room）

`data/local/dao/`。Repository からのみ使う。

### `PracticeSessionDao`
- `insert(PracticeSessionEntity): Long`、`updateContent(id, date, warmupMemo, readingMemo): Int`（`createdAt` は触らない）、`delete(PracticeSessionEntity)`
- `@Transaction` 付き Relation 取得: `getAllWithDetails()`, `search(keyword)`, `getBetweenWithDetails(from, to)`, `searchBetween(keyword, from, to)`, `getByIdWithDetails(id)`（Flow）, `findByIdWithDetails(id)`（suspend）
- `getPracticeDates(): Flow<List<LocalDate>>`

### `DrillRecordDao`
- `insertAll(List<DrillRecordEntity>)`、`updateContent(sessionId, id, …): Int`、`deleteByIds(sessionId, ids): Int`（いずれも `sessionId` を条件に含め、他セッションの子に触らない）
- 集計: `getBpmHistory(): Flow<List<BpmHistoryRow>>`, `getBestBpmByExercise(): Flow<List<BestBpmRow>>`, `getRatingHistory(): Flow<List<RatingHistoryRow>>`, `getAllWeakSounds(): Flow<List<String>>`, `getExerciseNames(): Flow<List<String>>`

### `MistakeDao`
- `insertAll`, `updateContent(sessionId, id, word, correctAccentCode, wrongAccentCode, memo): Int`, `deleteByIds(sessionId, ids): Int`
- 集計: `countByCorrectAccent(): Flow<List<AccentCount>>`, `topMistakeWords(): Flow<List<WordCount>>`（LIMIT 20）

## 4. ナビゲーション（画面間の契約）

`MainActivity.kt` の `NavHost`、`ui/navigation/KoeLogNavGraph.kt`。

| ルート | 引数 | 画面 | BottomBar |
|-------|------|------|-----------|
| `record`（開始画面） | なし | `RecordScreen` | 表示 |
| `history` | なし | `HistoryScreen` | 表示 |
| `analytics` | なし | `AnalyticsScreen` | 表示 |
| `session_detail/{sessionId}` | `sessionId: Long` | `SessionDetailScreen` | 非表示 |
| `session_edit/{sessionId}` | `sessionId: Long` | `SessionEditScreen` | 非表示 |

画面のコールバック: `HistoryScreen(onSessionClick)`, `SessionDetailScreen(onBack, onEdit)`, `SessionEditScreen(onBack, onSaved, onNotFound)`。Snackbar は `KoeLogApp` の `SnackbarHostState` を `RecordScreen` / `SessionEditScreen` に渡して共有する。

## 5. Android コンポーネント（`AndroidManifest.xml`）

- `application`: `.KoeLogApplication`、`allowBackup="true"`、テーマ `@style/Theme.KoeLog`
- `activity`: `.MainActivity`（`exported="true"`、MAIN/LAUNCHER）
- `provider`: なし（`FileProvider` 未宣言）。`uses-permission`: なし。`<queries>`: なし
- 他アプリとの連携（`Intent` 送信・受信）は現状一切無い

## 6. 今回の意図への示唆

- エクスポート対象の取得には既存の `getAllSessions()` / `getSessionsBetween()` をそのまま使える（新しい DAO クエリは不要の見込み）。`Flow` なので一度だけ取るなら `first()`。
- 新しいメソッドを `PracticeSessionRepository` に足す場合、`RecordViewModelTest` の `FakeRepository` も実装が必要。
- 共有は `Intent.ACTION_SEND`（`type = "text/csv"`）＋ `FileProvider.getUriForFile` ＋ `FLAG_GRANT_READ_URI_PERMISSION` が標準的。必要な宣言は [code-structure.md](code-structure.md) の「今回の意図に関わる配置の手がかり」を参照。
