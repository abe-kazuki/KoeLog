# Components — 練習ログの CSV エクスポートと共有

既存アプリ（`aidlc/spaces/default/codekb/KoeLog/architecture.md`、`aidlc/spaces/default/codekb/KoeLog/component-inventory.md`）に、新しい部品を 2 つ足し、既存の部品を 3 つ変える。DB のスキーマと Repository は変えない（Q1 [Q1]、要件 NFR3）。

```yaml
components:
  - name: PracticeLogCsv
    summary: 練習セッションの一覧から CSV の全文を組み立てる純粋関数（新規、data/model）
    behaviour: >
      入力はセッションの一覧（順序は問わない）。日付の古い順、同じ日は作成日時の古い順に並べ、1 セッションの中では種目記録を先、
      間違いを後に、それぞれ ID 順に 1 件 1 行にする。子が無いセッションは「メモのみ」の 1 行。各行にセッションの日付・2 つのメモを繰り返す。
      列は 14 列固定で、1 行目は見出し。アクセント型・崩れた音は日本語の表示名（崩れた音は「・」区切り）、未入力の数値は空、
      createdAt と ID は出さない。値にカンマ・ダブルクォート・CR・LF があればダブルクォートで囲み中の " を "" にする。
      行区切りは CRLF、先頭に BOM（U+FEFF）を付ける。セッションが 0 件なら BOM + 見出し行だけを返す。
      Android・Room に依存しない。
    responsibilities:
      - 親子データの平坦化と並び順
      - 値の表示形式（日付、表示名、空欄）
      - RFC 4180 のエスケープ、CRLF、BOM
    depends_on: []
    dependents:
      - component: AnalyticsViewModel
        interaction: 読み出したセッションを CSV 文字列にする
    external_dependencies: []
    entities: []

  - name: CsvFileExporter
    summary: CSV 文字列をキャッシュ内のファイルに書き、共有用の content:// URI を返す部品（新規、interface と Android 実装）
    behaviour: >
      キャッシュ内の専用フォルダ（exports/）に koelog_yyyyMMdd.csv を UTF-8 で書く（同じ名前は上書き）。日付は呼び出し側が渡す。
      FileProvider で exports/ だけを公開し、そのファイルの URI を返す。書き込みや URI 取得の失敗は例外として呼び出し側へ投げる
      （握りつぶさない）。メインスレッドでは動かさない（呼び出し側が IO 用のディスパッチャで呼ぶ）。
    responsibilities:
      - キャッシュへのファイル書き込み
      - FileProvider の URI 取得
    depends_on: []
    dependents:
      - component: AnalyticsViewModel
        interaction: 組み立てた CSV をファイルにして URI を受け取る
      - component: AppComposition
        interaction: Android 実装を Context 付きで生成する
    external_dependencies:
      - name: androidx.core FileProvider
        kind: other
        purpose: キャッシュ内ファイルを他アプリへ一時的な読み取り権限付きで渡す
      - name: アプリのキャッシュ領域（cacheDir/exports）
        kind: object-store
        purpose: 書き出した CSV の置き場
    entities:
      - name: ExportedFile
        identifier: fileName
        attributes: [fileName, uri]

  - name: AnalyticsViewModel
    summary: 書き出しの開始・二重開始の防止・結果の保持を受け持つ（既存を変更）
    behaviour: >
      exportCsv() で書き出しを始める。書き出し中に呼ばれたら何もしない（ボタンの無効化に頼らず ViewModel でも弾く）。
      Repository の getAllSessions() から最初の値を 1 回取り、0 件なら結果を NoRecords にする。1 件以上なら PracticeLogCsv で組み立て、
      CsvFileExporter で書いて結果を Ready(uri) にする。例外は Failed にする（アプリは落とさない）。重い処理は IO 用のディスパッチャで行う。
      結果は状態として持ち続け、画面が処理したことを知らせる（onExportResultHandled）まで消さない。今日の日付は注入した関数から取る。
    responsibilities:
      - 書き出しの流れの順序づけ
      - 書き出し中の状態と結果の状態
      - 二重開始の防止
    depends_on:
      - component: PracticeSessionRepository
        interaction: 全セッションを一度だけ読む
        style: sync
      - component: PracticeLogCsv
        interaction: CSV 文字列を組み立てる
        style: sync
      - component: CsvFileExporter
        interaction: ファイルを書き URI を得る
        style: sync
    dependents:
      - component: AnalyticsScreen
        interaction: ボタン操作を渡し、書き出し中の状態と結果を受け取る
      - component: AppComposition
        interaction: Repository と CsvFileExporter を渡して生成する
    external_dependencies: []
    entities:
      - name: ExportState
        identifier: AnalyticsViewModel の単一の状態（1 画面に 1 つ）
        attributes: [isExporting, result]
        references:
          - entity: ExportedFile
            owned_by: CsvFileExporter
            relationship: 結果が Ready のとき、書き出したファイルの URI を 1 つ持つ

  - name: AnalyticsScreen
    summary: 書き出しボタンの表示と、結果に応じた共有シート・Snackbar の表示（既存を変更）
    behaviour: >
      分析画面の先頭（0 件の案内のときは案内の下）に ExportCsvButton を出す。書き出し中は押せず「書き出し中…」。
      結果が Ready なら共有シート（ACTION_SEND、text/csv、読み取り権限付与）を開き、NoRecords・Failed なら共有の Snackbar に文言を出す。
      処理したら ViewModel に伝える。画面が表示されていない間に出た結果は、次に表示されたときに 1 回だけ処理する。
    responsibilities:
      - ボタンと書き出し中の見た目
      - 共有シートを開く
      - Snackbar で知らせる
    depends_on:
      - component: AnalyticsViewModel
        interaction: 状態の購読と操作の伝達
        style: sync
    dependents:
      - component: AppComposition
        interaction: NavHost で表示し、共有の SnackbarHostState を渡す
    external_dependencies:
      - name: Android 共有シート（Intent.createChooser）
        kind: other
        purpose: ユーザーが選んだアプリに CSV を渡す
    entities: []

  - name: AppComposition
    summary: 手動 DI の組み立て（KoeLogApplication と MainActivity、既存を変更）
    behaviour: >
      KoeLogApplication が CsvFileExporter の Android 実装を lazy で生成し、MainActivity の viewModelFactory で
      AnalyticsViewModel に Repository と一緒に渡す。AnalyticsScreen に共有の SnackbarHostState を渡す。
      AndroidManifest に FileProvider を宣言し、res/xml に exports/ だけを公開するパス定義を置く。
    responsibilities:
      - 依存の生成と受け渡し
      - FileProvider の宣言
    depends_on:
      - component: CsvFileExporter
        interaction: Android 実装を生成する
        style: sync
      - component: AnalyticsViewModel
        interaction: viewModelFactory で生成する
        style: sync
      - component: AnalyticsScreen
        interaction: 分析タブとして表示する
        style: sync
    dependents: []
    external_dependencies: []
    entities: []

  - name: PracticeSessionRepository
    summary: 練習記録の読み書き（既存、変更なし）
    behaviour: >
      getAllSessions() は 1 つの @Transaction クエリで、子（種目記録・間違い）を含むセッションを日付の新しい順で返し、
      子は ID 順に並べる。今回は読むだけで、書き込みには触れない。
    responsibilities:
      - 練習記録の永続化とドメインモデルへの変換
    depends_on: []
    dependents:
      - component: AnalyticsViewModel
        interaction: 全セッションを読む
    external_dependencies:
      - name: Room（SQLite、koelog_database v3）
        kind: database
        purpose: 練習記録の保存
    entities:
      - name: PracticeSession
        identifier: id
        attributes: [id, date, warmupMemo, readingMemo, createdAt, drillRecords, mistakes]
      - name: DrillRecord
        identifier: id
        attributes: [id, exerciseName, bpm, vowelClarity, consonantClarity, resonance, weakSounds, memo]
      - name: Mistake
        identifier: id
        attributes: [id, word, correctAccent, wrongAccent, memo, createdAt]
```

## Component Diagram

```mermaid
graph TD
    AppComposition -->|生成| CsvFileExporter
    AppComposition -->|生成| AnalyticsViewModel
    AppComposition -->|表示| AnalyticsScreen
    AnalyticsScreen -->|操作・状態| AnalyticsViewModel
    AnalyticsViewModel -->|全件を読む| PracticeSessionRepository
    AnalyticsViewModel -->|組み立て| PracticeLogCsv
    AnalyticsViewModel -->|ファイル化| CsvFileExporter
```
<!-- Text fallback: AppComposition（KoeLogApplication と MainActivity）が CsvFileExporter と AnalyticsViewModel を生成し、AnalyticsScreen を表示する。AnalyticsScreen は AnalyticsViewModel に操作を渡し状態を受け取る。AnalyticsViewModel は PracticeSessionRepository から全件を読み、PracticeLogCsv で CSV を組み立て、CsvFileExporter でファイルにする。循環は無い。 -->

## Component Summary

| Component | Purpose | Depends On | Dependents | Entities Owned |
|---|---|---|---|---|
| PracticeLogCsv（新規） | CSV 全文の組み立て（純粋関数） | — | AnalyticsViewModel | — |
| CsvFileExporter（新規） | キャッシュへの書き込みと URI 取得 | — | AnalyticsViewModel, AppComposition | ExportedFile |
| AnalyticsViewModel（変更） | 書き出しの流れ・状態・二重防止 | PracticeSessionRepository, PracticeLogCsv, CsvFileExporter | AnalyticsScreen, AppComposition | ExportState |
| AnalyticsScreen（変更） | ボタン・共有シート・Snackbar | AnalyticsViewModel | AppComposition | — |
| AppComposition（変更） | 手動 DI と FileProvider の宣言 | CsvFileExporter, AnalyticsViewModel, AnalyticsScreen | — | — |
| PracticeSessionRepository（変更なし） | 練習記録の読み出し | — | AnalyticsViewModel | PracticeSession, DrillRecord, Mistake |

## Entity Ownership

| Entity | Owning Component | Identifier | Attributes | References |
|---|---|---|---|---|
| PracticeSession | PracticeSessionRepository | id | id, date, warmupMemo, readingMemo, createdAt, drillRecords, mistakes | — |
| DrillRecord | PracticeSessionRepository | id | id, exerciseName, bpm, vowelClarity, consonantClarity, resonance, weakSounds, memo | — |
| Mistake | PracticeSessionRepository | id | id, word, correctAccent, wrongAccent, memo, createdAt | — |
| ExportedFile | CsvFileExporter | fileName | fileName, uri | — |
| ExportState | AnalyticsViewModel | 画面に 1 つ | isExporting, result | ExportedFile（Ready のとき） |

## External Dependencies

| Component | Dependency | Kind | Purpose |
|---|---|---|---|
| CsvFileExporter | androidx.core FileProvider（既存の依存） | other | 一時的な読み取り権限付きでファイルを渡す |
| CsvFileExporter | cacheDir/exports | object-store | CSV の置き場 |
| AnalyticsScreen | Android 共有シート | other | 送り先アプリを選ぶ |
| PracticeSessionRepository | Room | database | 練習記録 |

## Rationale

| Component | 分けた理由 |
|---|---|
| PracticeLogCsv | 境界の多い計算で、Android なしでテストを先に書くため（`team-practices.md` の Testing Posture）。既存の `PracticeStats` などと同じ置き場所 |
| CsvFileExporter | Context とファイル I/O を ViewModel から切り離し、ViewModel を偽物の部品でテストするため（Q2 [Q2]） |
| AnalyticsViewModel の拡張 | ボタンは分析画面にあり、画面と ViewModel を 1:1 に保つ約束に合う（Q2 [Q2]）。結果を状態で持つ（Q3 [Q3]） |
| AnalyticsScreen の拡張 | 共有シートは Activity の Context が要るため画面で開く |
| AppComposition の拡張 | 手動 DI の経路（`KoeLogApplication` → `MainActivity` の `viewModelFactory`）に沿う |
| PracticeSessionRepository | 変えない。既存の `getAllSessions()` が一貫した時点のデータを返す（Q1 [Q1]） |

### Alternatives Rejected

- Repository に一度だけ読む関数を足す案（Q1 B）: interface・Impl・DAO・`FakeRepository` が変わる割に得るものが少ない。
- 書き出しと共有を画面で行う案（Q2 B）: 失敗処理がテストできない。
- 書き出し専用の ViewModel を作る案（Q2 C）: 画面と ViewModel を 1:1 にする約束から外れる。
- 結果を一度きりの知らせ（`SharedFlow`）で送る案（Q3 B）: 別タブにいる間に終わると知らせが失われる。

詳細は `decisions.md`。

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/domain-design-questions.md`（Q1 [Q1]、Q2 [Q2]、Q3 [Q3]）
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（FR1〜FR6、NFR1〜NFR5）
- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`（US1.1〜US3.2）
- 既存構成: `aidlc/spaces/default/codekb/KoeLog/architecture.md`, `aidlc/spaces/default/codekb/KoeLog/component-inventory.md`
- 進め方: `aidlc/spaces/default/intents/261205-csv-export-share/inception/practices-discovery/team-practices.md`
- 画面の振る舞い: `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/interaction-spec.md`
- タブ移動で ViewModel が残ること: `app/src/main/java/com/abekazuki/koelog/MainActivity.kt`（`saveState = true` / `restoreState = true`）
