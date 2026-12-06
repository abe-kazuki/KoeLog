# Functional Spec — U3 u3-export-states

この Unit が実装するストーリー（`inception/user-stories/stories.md`）: US1.2（AC1.2.3。AC1.2.1・AC1.2.2 は U1 が作った）、US3.1（AC3.1.1・AC3.1.2）、US3.2（AC3.2.1〜AC3.2.3）。

U1 で作った書き出しの流れ（`AnalyticsViewModel.exportCsv()` → `ExportState` → 画面が結果を処理して `onExportResultHandled()`）の上に、書き出し中の見た目、記録 0 件と失敗の知らせ、0 件の案内の下のボタン、古い CSV の掃除を足す。型（`ExportState`・`ExportResult` の 3 種類）と関数の形は約束 C3 のまま変えない。

## 状態の移り変わり（分析画面の書き出し）

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Exporting: ボタンを押す（exportCsv）
    Exporting --> Exporting: もう一度押す（無視）
    Exporting --> ResultReady: 成功（Ready）
    Exporting --> ResultNoRecords: 記録 0 件（NoRecords）
    Exporting --> ResultFailed: 例外（Failed）
    ResultReady --> Idle: 画面が共有シートを開き onExportResultHandled
    ResultNoRecords --> Idle: 画面が Snackbar「書き出す記録がありません」を出し onExportResultHandled
    ResultFailed --> Idle: 画面が Snackbar「書き出しに失敗しました。もう一度お試しください」を出し onExportResultHandled
```
<!-- Text fallback: 通常（Idle）でボタンを押すと書き出し中（Exporting）になり、書き出し中の押下は無視される。書き出しが終わると、成功・記録 0 件・失敗のどれかの結果が状態に入る（このとき isExporting は false に戻るので、ボタンはもう押せる）。画面が表示中に結果を見つけたら、共有シートを開くか Snackbar を出してから onExportResultHandled を呼び、結果を消して通常に戻る。 -->

- `isExporting` は結果が入った時点で `false` に戻る。結果を処理する前でもボタンは押せ、押せば前の結果を消して新しい書き出しが始まる（U1 の `compareAndSet` の決まり。AC1.2.3、AC3.2.2）。
- 結果は状態で持つので、別のタブにいる間や回転中に終わっても失われず、分析タブに戻ったときに 1 回だけ処理される（ADR-004）。

## 流れ

### UC1: 書き出し中の見た目（US1.2）
1. ボタンを押すと `isExporting` が `true` になる。
2. ボタンは押せない状態になり、共有のアイコンが回転表示に替わり、文言が「書き出し中…」になる（画面 2）。
3. 書き出し中もスクロールやタブの移動はできる（読み出し・組み立て・書き込みは U1 で IO 用のディスパッチャに出してある）。
4. 結果が入ると `isExporting` が `false` に戻り、ボタンは通常の見た目に戻る。

### UC2: 記録が 0 件（US3.1）
1. `exportCsv()` が全記録を読み、0 件なら `NoRecords` にする。ファイルは作らず、書き出しの部品も呼ばない（U1 のとおり。AC3.1.1）。
2. 画面は `NoRecords` を見つけたら、共有の `SnackbarHostState` で「書き出す記録がありません」を出し、`onExportResultHandled()` を呼ぶ（AC3.1.2）。
3. 分析画面が「データが溜まると分析結果が表示されます」の案内を出しているときも、案内の下に同じボタンを出す（画面 4）。ボタンの結果は案内の有無ではなく、書き出し時点の記録の件数で決まる。

### UC3: 書き出しに失敗（US3.2）
1. 読み出し・組み立て・書き込みのどこかで例外が出ると、ViewModel は `Failed` にする（キャンセルは除く。U1 のとおり）。このとき例外を `Log.w` で記録する（U1 のコードレビューの指摘。原因が残らないと実機での失敗を調べられないため）。
2. 画面は `Failed` を見つけたら、Snackbar「書き出しに失敗しました。もう一度お試しください」を出し、`onExportResultHandled()` を呼ぶ（AC3.2.1）。
3. ボタンは通常の状態に戻っていて、もう一度押せる（AC3.2.2）。
4. DB は読むだけなので、失敗しても記録は変わらない（AC3.2.3。NFR3）。
5. 共有シートを開けないとき（`ActivityNotFoundException` だけでなく、`SecurityException` など `startActivity` が投げるどの例外でも）、同じ失敗の Snackbar を出し、例外をログに残す。U1 の暫定（ログだけ）を置き換える。

### UC4: 古い CSV の掃除（Q1 の回答 A）
`AndroidCsvFileExporter.export()` の順番を次のとおりにする（レビューの指摘で、消すのを最後にした）:

1. ファイル名の許可リストと正規化パスの確認（今のまま）。ここで不正なら、何も消さずに例外にする。
2. 新しいファイルを書く（同名は上書き）。書き込みに失敗したら例外にし、ほかのファイルは消さない（前の CSV が残る）。
3. 書けたあとで、`exports/` の直下にあり、今書いたファイルとは別の名前で、`.csv` で終わる**普通のファイル**（`isFile`）だけを消す。フォルダ・シンボリックリンク（正規化パスの親が `exports/` でないもの）には触らない。`listFiles()` が `null` なら何もしない。
4. 消すのに失敗した（`delete()` が `false`、または例外）ファイルがあっても、書き出しは成功として URI を返す。消せなかったことは `Log.w` に残す。
5. 結果として `exports/` に残るのは、ふつうは最新の 1 つだけになる。

- 受け入れるリスク: 前に共有したファイルを送り先がまだ読んでいる最中に、別の日付で書き出し直すと、その送信が失敗しうる。続けて書き出すのは同じ日のことが多く（同名の上書きで、消す対象にならない）、送り先は普通すぐに読み終えるため、受け入れる。
- テスト（Robolectric、`AndroidCsvFileExporterTest` に足す）: 前の日付の CSV が消えて新しい 1 つだけ残る / 同じ日の書き出しは上書きで 1 つ / `.csv` 以外のファイルとサブフォルダは残る / 不正なファイル名では何も消えない / 書き込みに失敗したら前の CSV が残る（書き込めない状況を作れない場合は省き、計画に書く）。

## Snackbar の扱い

- 既存の共有 `SnackbarHostState`（`MainActivity`）を使い、新しい土台は作らない。出ている Snackbar があれば置き換える（既存の記録画面と同じ。`interaction-spec.md`）。
- Snackbar を出す処理（`showSnackbar`）は表示が終わるまで待つ関数なので、`onExportResultHandled()` は Snackbar を出し始めた時点で呼ぶ（待ってから消すと、その間に画面が作り直されたとき二重に出るため）。

- 受け入れる点: Snackbar を出している最中（約 4 秒）にほかのタブへ移ると、Snackbar は消え、もう一度は出ない。結果は出し始めた時点で消しているため。出し始めた時点で利用者は画面にいて文言が出ているので、二重に出るよりよいとする。
- 受け入れる点（既存の振る舞い）: 分析の集計の初期値は空なので、データがある人にも起動直後に一瞬「データが溜まると…」の案内とその下のボタンが出ることがある。案内そのものは今もそうなっていて、U3 では変えない。

## 約束への影響

- C3・C4: 形は変えない。U3 は画面側の分岐（`NoRecords`・`Failed` の Snackbar、書き出し中の見た目）と `snackbarHostState` の使い方を足すだけ（約束どおり）。
- C2（`CsvFileExporter`、持ち主 U1）: 振る舞いに「書く前に `exports/` の前の `.csv` を消す」を足す。関数の形（名前・引数・戻り値・例外）は変えない。人の回答（Q1 の A）で決めた追加で、`contract-summary.md` の C2 の `side_effect`、`unit-of-work.md` の U3 の境界、`interface` の KDoc、README の設計判断に書く。

## 前提（質問せずに決めたこと）

- Snackbar の文言は画面案（`interaction-spec.md`）のまま。後から 1 か所で変えられる。
- 失敗の原因（容量不足など）ごとに文言を分けない。原因はログにだけ残す。

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-design-questions.md`（Q1: A）
- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`（US1.2、US3.1、US3.2）
- Unit と対応: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work.md`、`unit-of-work-story-map.md`
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（FR2、FR6、NFR2、NFR3）
- 部品と判断: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`、`decisions.md`（ADR-004）
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C2、C3、C4）
- 画面: `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/mockups.md`（画面 2・4・5）、`interaction-spec.md`
- 既存コード: `app/src/main/java/com/abekazuki/koelog/ui/analytics/AnalyticsScreen.kt`、`AnalyticsViewModel.kt`、`app/src/main/java/com/abekazuki/koelog/data/export/AndroidCsvFileExporter.kt`、`app/src/main/java/com/abekazuki/koelog/MainActivity.kt`
