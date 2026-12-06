# Contract Summary — 練習ログの CSV エクスポートと共有

Unit は `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work.md` の 3 つ（U1 薄い版、U2 CSV の中身、U3 状態と知らせ）。依存は U2 → U1、U3 → U1（`unit-of-work-dependency.md`）。すべて同じアプリ（`:app`）の中なので、Unit 間の約束は HTTP ではなく **Kotlin の型と関数の形**（共有スキーマ）で決める。外に出る約束は、共有シートで渡すファイル（Android の Intent）と CSV の書式の 2 つ。

形の大半は上流（`aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`、`decisions.md`）で決まっているため、ここでは新しい質問はせず、入口の名前と型を固定する。Units Generation のレビューで受け入れたリスクのうち、約束の形で解けるもの（`Ready` を消す手段を U1 に置く、Snackbar の配線、`PracticeLogCsv` の入口の型）も、ここで決めておく。

## Contracts

| # | Provider Unit | Consumer | Mechanism | Owner |
|---|---|---|---|---|
| C1 | U1（入口）/ U2（中身） | U1 `AnalyticsViewModel` | Kotlin 関数（共有スキーマ） | U1 が形を決め、U2 は形を変えない |
| C2 | U1 | U1 `AnalyticsViewModel`、U3 のテスト用の偽物 | Kotlin interface（共有スキーマ） | U1 |
| C3 | U1 | U1 / U3 `AnalyticsScreen` | `StateFlow` の状態と操作（共有スキーマ） | U1（U3 は分岐の追加だけ） |
| C4 | U1 | U3 `AnalyticsScreen` | Composable の引数（共有スキーマ） | U1 |
| C5 | U1 | External: 共有先のアプリ（メール、ドライブなど） | Android Intent（`ACTION_SEND`）+ `FileProvider` | U1 |
| C6 | U2 | External: 表計算ソフト（Excel、Google スプレッドシート） | ファイル書式（CSV、RFC 4180） | U2 |

## C1: CSV の組み立て（`PracticeLogCsv`）

```yaml
# shared-schema: Kotlin（app/src/main/java/com/abekazuki/koelog/data/model/PracticeLogCsv.kt）
object: PracticeLogCsv
functions:
  - name: build
    signature: "fun build(sessions: List<PracticeSession>): String"
    input: 並び順を問わないセッションの一覧（子の DrillRecord / Mistake を含む）
    output: CSV の全文。先頭に BOM（U+FEFF）、行区切りは CRLF、最終行の後にも CRLF
    empty: 空の一覧なら BOM + 見出し行 + CRLF だけを返す
    errors: 例外を投げない（純粋関数）
    owner: U1 が最小の中身（見出しと日付の 1 列）で作り、U2 が中身だけを置き換える
  - name: fileName
    signature: "fun fileName(date: LocalDate): String"
    output: "koelog_yyyyMMdd.csv（例: 2026-12-05 → koelog_20261205.csv）"
    owner: U1（U2 は変えない）
```

- U2 のテストは `PracticeLogCsv.build(...)` の戻り値の文字列を比べる形で先に書く。U1 の最小版のテストは U2 で書き換えてよい。

## C2: ファイル書き出し（`CsvFileExporter`）

```yaml
# shared-schema: Kotlin（app/src/main/java/com/abekazuki/koelog/data/export/CsvFileExporter.kt）
interface: CsvFileExporter
functions:
  - name: export
    signature: "suspend fun export(csv: String, fileName: String): String"
    input: CSV の全文（C1 の戻り値）と、C1 の fileName() で作ったファイル名
    output: 共有用の content:// URI を文字列で返す（android.net.Uri を ViewModel に持ち込まないため）
    side_effect: cacheDir/exports/<fileName> に UTF-8 で書く（同名は上書き）。書けたあとで exports/ 直下のほかの .csv ファイルを消す（U3 で追加。u3-export-states の functional-design Q1 の回答 A）
    errors: 書き込みや URI 取得に失敗したら例外を投げる（握りつぶさない）
    threading: 実装の中で Dispatchers.IO に切り替える。呼び出し側はスレッドを気にしない
implementations:
  - AndroidCsvFileExporter(context: Context)  # U1。Robolectric でテスト
  - FakeCsvFileExporter                         # テスト用。成功の URI を返すか、指定した例外を投げる
```

## C3: 書き出しの状態と操作（`AnalyticsViewModel`）

```yaml
# shared-schema: Kotlin（app/src/main/java/com/abekazuki/koelog/ui/analytics/）
state:
  name: exportState
  type: "StateFlow<ExportState>"
  initial: "ExportState()"
types:
  - "data class ExportState(val isExporting: Boolean = false, val result: ExportResult? = null)"
  - "sealed interface ExportResult"
  - "data class Ready(val uri: String) : ExportResult"
  - "data object NoRecords : ExportResult"
  - "data object Failed : ExportResult"
operations:
  - name: exportCsv
    signature: "fun exportCsv()"
    behaviour: isExporting が true なら何もしない。全件を読み、0 件なら NoRecords、成功なら Ready、例外なら Failed にして isExporting を false に戻す
  - name: onExportResultHandled
    signature: "fun onExportResultHandled()"
    behaviour: result を null にする。画面が結果を処理したあとに 1 回だけ呼ぶ
constructor: "AnalyticsViewModel(repository: PracticeSessionRepository, csvFileExporter: CsvFileExporter, today: () -> LocalDate = { LocalDate.now() })"
ownership:
  U1: 型すべて（3 種類の結果を最初から宣言する）、exportCsv、onExportResultHandled、Ready の処理（共有シートを開いて消す）
  U3: NoRecords / Failed の画面での処理（Snackbar）と、書き出し中の見た目
interim_in_U1: U3 が入るまでは、画面は NoRecords / Failed を受け取ったら何も表示せず onExportResultHandled() だけを呼ぶ（例外でアプリは落ちない）
```

## C4: 分析画面の引数（`AnalyticsScreen`）

```yaml
# shared-schema: Kotlin Composable
composable: AnalyticsScreen
signature: "fun AnalyticsScreen(viewModel: AnalyticsViewModel, snackbarHostState: SnackbarHostState, modifier: Modifier = Modifier)"
wiring: >
  MainActivity が KoeLogApplication から csvFileExporter を受け取り、KoeLogApp(repository, csvFileExporter) に渡す。
  KoeLogApp は分析タブで viewModelFactory { AnalyticsViewModel(repository, csvFileExporter) } を使い、
  既存の共有 SnackbarHostState を AnalyticsScreen に渡す。
owner: U1 が引数と配線を入れる（U1 では snackbarHostState を使わない）。U3 が Snackbar の表示に使う
```

## C5: 共有シートで渡すファイル（外部: 共有先のアプリ）

```yaml
# Android Intent contract
intent:
  action: android.intent.action.SEND
  type: text/csv
  extras:
    EXTRA_STREAM: "content://com.abekazuki.koelog.fileprovider/exports/koelog_yyyyMMdd.csv"
  flags: [FLAG_GRANT_READ_URI_PERMISSION]
  chooser_title: CSV を共有
file_provider:
  class: androidx.core.content.FileProvider
  authority: "${applicationId}.fileprovider"   # = com.abekazuki.koelog.fileprovider
  exported: false
  grantUriPermissions: true
  paths: "res/xml/file_paths.xml に <cache-path name=\"exports\" path=\"exports/\" /> だけ"
receiver_guarantees:
  - 受け取ったアプリは一時的な読み取りだけができ、書き込みはできない
  - exports/ 以外のファイルの URI は作れない
```

## C6: CSV の書式（外部: 表計算ソフト）

```yaml
# file format contract（RFC 4180 + BOM）
encoding: UTF-8 with BOM (EF BB BF)
line_separator: CRLF
header: [日付, 種類, 種目名, BPM, 母音の明瞭さ, 子音の明瞭さ, 響き, 崩れた音, 単語, 正しいアクセント, 間違えたアクセント, 明細のメモ, ウォームアップ・滑舌メモ, 音読・気づきメモ]
row_kinds: [種目, 間違い, メモのみ]
order: 日付の古い順 → 同じ日は作成日時の古い順 → セッション内は種目（ID 順）→ 間違い（ID 順）
values:
  日付: yyyy-MM-dd
  アクセント: AccentType.displayName
  崩れた音: KanaRow.displayName を「・」で連結、無ければ空
  数値: 未入力は空（0 と区別）
  出さない: createdAt、ID
quoting: カンマ・ダブルクォート・CR・LF を含む値だけ "..." で囲み、中の " は "" にする（全列に同じ規則）
```

## Contract ownership rules

- 各スキーマの持ち主は上の表の Owner。持ち主以外の Unit は形（名前・引数・戻り値の型）を変えない。U2 は C1 の中身だけ、U3 は C3 の画面側の分岐と C4 の Snackbar の使い方だけを足す。
- C3 の結果の種類は U1 で 3 つとも宣言しておき、U3 は種類を増やさない。増やすときは U1 の持ち主として C3 を改めて合意する。
- C6 の列の順と名前は、受け取る人の表が崩れるため、変えるときは要件（`requirements.md` FR3.2）に戻って決め直す。列を後ろに足すのは既存の読み方を壊さないが、それでも要件の変更として扱う。
- C5 の authority と公開パスは、`AndroidManifest.xml` と `res/xml/file_paths.xml` の 2 か所でそろえる。

## Open questions

| Contract | Question | Blocks |
|---|---|---|
| — | なし。上流で決まった形をそのまま型にした | — |

## Sources

- Unit と依存: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work-dependency.md`
- 部品と判断: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/decisions.md`（ADR-002〜ADR-005）
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（FR3〜FR6、NFR1、NFR2、NFR5）
- 既存コード: `app/src/main/java/com/abekazuki/koelog/data/model/PracticeSession.kt`, `app/src/main/java/com/abekazuki/koelog/MainActivity.kt`, `app/build.gradle.kts`（applicationId）
- 型の名前・ファイルの置き場所（`data/export/`）・共有シートのタイトルは実装の細部で、後から 1 か所で変えられる [assumption]
