# Security Design — U3 u3-export-states

## 古い CSV の掃除（`AndroidCsvFileExporter`）

`export()` の順番（今の 1〜3 は変えず、4 を足す）:

1. ファイル名の許可リスト（`[A-Za-z0-9_-]+\.csv`）。不正なら何も消さずに例外。
2. `exports/` を作り、正規化パスの確認。外を指すなら何も消さずに例外。
3. `file.writeText(csv)`。失敗すれば例外がそのまま上がり、4 に進まない（前の CSV は残る）。
4. `deleteOtherCsvFiles(dir, keep = file)`:
   - `dir.listFiles()` が `null` なら何もしない。
   - 対象は、`isFile` が真で、名前が `.csv` で終わり、名前が `keep.name` と違い、`canonicalFile.parentFile == dir.canonicalFile` のものだけ（フォルダ、`exports/` の外を指すリンクを除く）。
   - 1 つずつ `delete()` し、`false` や例外（`SecurityException` など）は `Log.w(TAG, "古いCSVを消せませんでした: ${f.name}")` に残して次へ進む。`export()` は成功として URI を返す。

| ID | 設計 | 確かめ方 |
|---|---|---|
| NFR5.5 | 上の 4 の対象の条件。消すのは `exports/` 直下の別名の `.csv` の普通のファイルだけ | Robolectric: `memo.txt` と `old.csv/`（フォルダ）が残る。`../x.csv` などの不正な名前では、前からある CSV が消えない。`exports/` の外の CSV を指す `link.csv` を `Files.createSymbolicLink` で作り、掃除のあとも外の CSV が残ること（リンクが作れない環境ではテストを飛ばし、コードレビューで確かめる） |
| NFR5.6 | 書けたあとに別名の `.csv` をすべて消す | Robolectric: `koelog_20261204.csv` があるところに `koelog_20261205.csv` を書くと、残るのは後者だけ。同じ名前で 2 回書くと 1 つだけ |
| NFR5.7 | 書き込みに失敗すると 4 に進まない。消す失敗は書き出しを止めない | Robolectric: 今日の名前（`koelog_20261205.csv`）のフォルダを先に作って書き込みを失敗させ、例外になり、`koelog_20261204.csv` が残る。消す失敗のログはコードレビュー |
| NFR3.7 | DB は読むだけ（U1 のまま）。失敗しても Repository の書き込みの関数を呼ばない | ViewModel のテスト: 偽の Repository の書き込み系の呼び出しが 0 回 |
| NFR3.8 | ログを出すのは 3 か所: ViewModel の `catch` で `Log.w(TAG, "CSVの書き出しに失敗しました", e)`、画面の共有シートの起動の `catch`、Exporter の掃除。渡すのは例外とファイル名だけで、CSV の中身や記録の値は渡さない | コードレビュー |

## 受け入れるリスク

- 前に共有した CSV を送り先がまだ読んでいる最中に、別の日付で書き出し直すと、その送信が失敗しうる（functional-spec.md UC4 の前提と同じ）。
- Snackbar を出し始めた直後に分析画面を離れると、Snackbar は消え、もう一度は出ない（functional-spec.md の前提と同じ）。`MainActivity` 側のスコープで出す形は、約束 C4 の引数を変えることになるので取らない。

## Sources

- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/nfr-requirements/security-requirements.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md`（UC3、UC4）
- `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C2）
