# API Documentation

KoeLog にはネットワーク API（HTTP / GraphQL / gRPC）は無い。ここではアプリ内部の境界になる API（Repository・DAO・Android コンポーネント・画面遷移）をまとめる。

## Repository: `PracticeSessionRepository`

`data/repository/PracticeSessionRepository.kt`。実装は `PracticeSessionRepositoryImpl` だけで、ViewModel はこのインターフェースに依存する（テストでは偽物に差し替え）。

| メソッド | 戻り値 | 用途 |
|---|---|---|
| `getAllSessions()` | `Flow<List<PracticeSession>>` | 履歴（絞り込みなし）・CSV 書き出し |
| `searchSessions(keyword)` | 同上 | 履歴のメモ検索 |
| `getSessionsBetween(from, to)` | 同上 | 履歴の期間フィルタ（両端を含む） |
| `searchSessionsBetween(keyword, from, to)` | 同上 | 履歴のメモ検索 + 期間 |
| `getSessionById(id)` | `Flow<PracticeSession?>` | 履歴詳細 |
| `addSession(session)` | suspend | 新規保存（1 トランザクション） |
| `updateSession(session)` | suspend | 差分だけ更新。記録が無ければ `SessionNotFoundException` |
| `deleteSession(session)` | suspend | 削除（子は CASCADE） |
| `countByCorrectAccent()` | `Flow<List<Pair<AccentType, Int>>>` | 分析: 正しいアクセント型別のミス数 |
| `topMistakeWords()` | `Flow<List<Pair<String, Int>>>` | 分析: よく間違える単語 上位 20 |
| `getBpmHistory()` / `getBestBpmByExercise()` / `getRatingHistory()` / `getWeakSoundCounts()` | 各種 `Flow` | 分析 |
| `getExerciseNames()` | `Flow<List<String>>` | 記録: 種目名の候補 |
| `getPracticeDates()` | `Flow<List<LocalDate>>` | 分析: 練習の継続 |

## DAO（Room）

### `PracticeSessionDao`

| メソッド | SQL の要点 |
|---|---|
| `insert` / `delete` | `@Insert` / `@Delete` |
| `updateContent(id, date, warmupMemo, readingMemo): Int` | 列を指定した `UPDATE`。作成日時は変えない |
| `getAllWithDetails()` | `SELECT * FROM practice_sessions ORDER BY date DESC, createdAt DESC`（`@Transaction` + Relation） |
| `search(keyword)` | `WHERE warmupMemo LIKE '%'‖kw‖'%' OR readingMemo LIKE ...` |
| `getBetweenWithDetails(from, to)` | `WHERE date BETWEEN :from AND :to` |
| `searchBetween(keyword, from, to)` | 上の 2 つの AND |
| `getByIdWithDetails(id)` / `findByIdWithDetails(id)` | Flow 版 / suspend 版 |
| `getPracticeDates()` | `SELECT DISTINCT date` |

一覧系はすべて `PracticeSessionWithDetails`（セッション + `drillRecords` + `mistakes`）を返す。**単語・アクセント型で絞るクエリは無い。**

### `MistakeDao`

| メソッド | SQL の要点 |
|---|---|
| `insertAll(entities)` | `@Insert` |
| `updateContent(sessionId, id, word, correctAccentCode, wrongAccentCode, memo): Int` | `WHERE id = :id AND sessionId = :sessionId` |
| `deleteByIds(sessionId, ids): Int` | `WHERE sessionId = :sessionId AND id IN (:ids)` |
| `countByCorrectAccent()` | `GROUP BY correctAccentCode` → `AccentCount(accentCode: Int, count: Int)` |
| `topMistakeWords()` | `GROUP BY word ORDER BY count DESC LIMIT 20` → `WordCount(word, count)`（完全一致でまとめる） |

### `DrillRecordDao`

`insertAll`、`updateContent`、`deleteByIds`（いずれも `sessionId` 条件付き）、`getBpmHistory`（`practice_sessions` と JOIN、BPM ありのみ）、`getBestBpmByExercise`（`MAX(bpm)`）、`getRatingHistory`（日ごとの `AVG`）、`getAllWeakSounds`、`getExerciseNames`。

## データの契約（今回のインテントに関わるもの）

- `mistakes.word: TEXT NOT NULL` — 入力時に前後の空白を除く（`RecordUiState.applyMistakeInput()`）。空は保存できない
- `mistakes.correctAccentCode` / `wrongAccentCode: INTEGER NOT NULL` — `AccentType.code`（0〜5、尾高型は -1）。同じ値は保存できない（入力判定で拒否）
- `AccentType.fromCode(code)` は未知のコードで例外を投げる

## Android コンポーネント

- `MainActivity` — `exported=true`、LAUNCHER
- `androidx.core.content.FileProvider` — authority `${applicationId}.fileprovider`、`exported=false`、`grantUriPermissions=true`。公開パスは `res/xml/file_paths.xml` の `cache-path` `exports/` だけ
- 共有 Intent（`buildShareIntent(uri)`）— `ACTION_SEND`、`text/csv`、`EXTRA_STREAM` と `ClipData`、読み取りだけを許可

## 画面遷移ルート（`MainActivity.kt` の NavHost）

| ルート | 画面 |
|---|---|
| `record`（開始画面） | 記録 |
| `history` | 履歴 |
| `analytics` | 分析 |
| `session_detail/{sessionId}`（Long） | 履歴詳細 |
| `session_edit/{sessionId}`（Long） | 記録の編集 |
