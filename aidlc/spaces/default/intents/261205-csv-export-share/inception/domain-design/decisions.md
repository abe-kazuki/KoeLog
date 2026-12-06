# Architecture Decision Records — CSV エクスポート

## ADR-001: CSV の組み立てを純粋関数 `PracticeLogCsv` に分ける

### Status
Accepted

### Context
平坦化・並び順・表示名・RFC 4180 のエスケープ・BOM・CRLF と、境界の多い計算がある（`requirements.md` FR3〜FR5）。チームは「計算は Android に依存しない純粋関数にし、テストを先に書く」と決めている（`team-practices.md`、`CLAUDE.md`）。

### Decision
`data/model/PracticeLogCsv.kt` に、`List<PracticeSession>` から CSV の全文（BOM 付き文字列）を返す純粋関数を置く。

### Consequences
- 良い点: JUnit だけでテストを先に書ける。既存の `PracticeStats.from()` などと同じ置き場所で迷わない。
- 悪い点: 全文を 1 つの文字列にするため、記録が非常に多いとメモリを使う。1 人分の記録（数千行）なら問題にならない想定（要件の前提）。

### Alternatives Rejected
- 行ごとに `Writer` へ流す方式: メモリは抑えられるが、テストに I/O の型が入り、純粋関数でなくなる。今の量では不要。
- CSV ライブラリを使う: 新しい依存を足さない方針（NFR1、team.md の Code Style）に反する。

## ADR-002: ファイル書き出しは `CsvFileExporter`（interface + Android 実装）に分け、ViewModel に注入する

### Status
Accepted

### Context
書き出しには Context・ファイル I/O・`FileProvider` が要る。失敗時の振る舞い（FR6.4）は ViewModel のテストで確かめたい（team.md の Testing Posture: ViewModel は偽物でテスト）。回答 Q2 は A。

### Decision
`CsvFileExporter` interface（CSV 文字列とファイル名を受け取り URI を返す、失敗は例外）と、その Android 実装を作る。`KoeLogApplication` で生成し、`viewModelFactory` 経由で `AnalyticsViewModel` に渡す。共有シートは画面が開く。

### Consequences
- 良い点: ViewModel は Android に依存せず、成功・失敗・0 件を偽物の部品でテストできる。Context は書き出し部品と画面だけが持つ。
- 悪い点: interface と実装、DI の配線が増える。Android 実装は Robolectric でのテストになる。

### Alternatives Rejected
- 画面で書き出しと共有を行う（Q2 B）: 失敗処理が Composable に入り、UI テストを書かない方針のもとでは確かめられない。
- 書き出し専用の ViewModel（Q2 C）: 画面と ViewModel の 1:1 の約束から外れる。

## ADR-003: 全記録の読み出しは既存の `getAllSessions()` の最初の値を使う

### Status
Accepted

### Context
書き出しは全セッションと子を一度読めばよい。読んでいる途中で記録が変わると、セッションと子が食い違うおそれがある（要件段階のレビューで挙がった点）。回答 Q1 は A。

### Decision
`repository.getAllSessions().first()` で 1 回だけ読む。Repository・DAO・`FakeRepository` は変えない。並び順（古い順）は `PracticeLogCsv` が決める。

### Consequences
- 良い点: 変更が最小。`@Transaction` 付きの 1 クエリなので一貫した時点のデータになる。
- 悪い点: Flow を 1 回だけ使う書き方の意図が読み取りにくいので、KDoc に理由を書く。Repository の返す順（新しい順）に依存しないよう、並べ替えは CSV 側で必ず行う。

### Alternatives Rejected
- 一度だけ読む `suspend` 関数を足す（Q1 B）: 4 か所の変更に見合う利点が無い。

## ADR-004: 書き出しの結果は ViewModel の状態として持ち、画面が処理したら消す

### Status
Accepted

### Context
書き出し中にほかのタブへ移ったり画面を回転したりできる。タブ移動は `saveState = true` のため分析の ViewModel は残り、書き出しは続く。結果を一度きりの知らせで送ると、画面が表示されていないときに失われる（画面案のレビューの重い指摘）。チームの約束は「ワンショットの知らせは `SharedFlow`、画面を閉じる判定に関わる完了は状態」。回答 Q3 は A。

### Decision
`ExportState(isExporting, result)` を `StateFlow` で公開する。`result` は `Ready(uri)` / `NoRecords` / `Failed` / なし。画面は表示中に `result` を見つけたら 1 回だけ処理し（共有シート・Snackbar）、`onExportResultHandled()` で ViewModel に伝えて消す。書き出し中の開始要求は ViewModel でも無視する。

### Consequences
- 良い点: 別タブにいる間や回転中に終わっても失われず、二重にも出ない。二重押しを ViewModel で防げる。
- 悪い点: チームの「ワンショットは `SharedFlow`」とは違う形になるので、KDoc と README の設計判断に理由を書く。分析タブに戻ったときに共有シートが開くことになる（見た目の細部としてエミュレータで確かめる）。

### Alternatives Rejected
- `SharedFlow` の一度きりの知らせ（Q3 B）: 画面が表示されていないと失われる。

## ADR-005: `FileProvider` で公開するのはキャッシュ内の `exports/` だけにする

### Status
Accepted

### Context
共有には `content://` URI が要る。公開範囲を広げると、ほかのファイルまで他アプリから読める URI を作れてしまう（NFR5）。

### Decision
`AndroidManifest.xml` に `androidx.core.content.FileProvider` を `exported="false"`・`grantUriPermissions="true"` で宣言し、`res/xml/` のパス定義は `cache-path`（`exports/`）の 1 つだけにする。共有の Intent には `FLAG_GRANT_READ_URI_PERMISSION` を付ける。

### Consequences
- 良い点: 新しい依存もアクセス許可も要らない（NFR1）。公開範囲が CSV の置き場に限られる。
- 悪い点: キャッシュの CSV は明示的には消さない（要件の前提）。

### Alternatives Rejected
- `files-path` や外部ストレージに置く: 端末に残り続け、外部ストレージは権限や OS の版の違いが絡む。
- MediaStore（ダウンロード）に保存: 依頼は「共有シートで送る」で、端末への保存は範囲外。

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/domain-design-questions.md`（Q1 [Q1]、Q2 [Q2]、Q3 [Q3]）
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`
- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`
- 既存構成: `aidlc/spaces/default/codekb/KoeLog/architecture.md`, `aidlc/spaces/default/codekb/KoeLog/component-inventory.md`
- 進め方: `aidlc/spaces/default/intents/261205-csv-export-share/inception/practices-discovery/team-practices.md`
