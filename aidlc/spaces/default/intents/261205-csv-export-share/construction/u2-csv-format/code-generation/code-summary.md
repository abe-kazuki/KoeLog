# Code Summary — U2 u2-csv-format

ブランチ `feature/csv-export` に、コミット `0256a29`「Add: CSV を 14 列の明細形式にし、エスケープと並び順を要件どおりにする」を積んだ（U1 の `6d8c9ed`・`d856473` の上）。push と PR はまだ。`aidlc/` はコミットしていない。

## 変えたファイル

| ファイル | 内容 |
|---|---|
| `app/src/main/java/com/abekazuki/koelog/data/model/PracticeLogCsv.kt` | `build()` の中身を 14 列・1 件 1 行の明細 CSV に置き換えた。入口の形と `fileName()` は約束 C1 のまま |
| `app/src/test/java/com/abekazuki/koelog/data/model/PracticeLogCsvTest.kt` | U1 の最小版のテスト 4 件を消し、32 件に書き換えた（`fileName()` の 1 件は残した） |
| `README.md` | 構成図・画面構成から「薄い版」の説明を消し、設計判断の CSV の行に書式の決まりを足した |

## 主な判断

- 並びは `sortedWith(compareBy({ it.date }, { it.createdAt }, { it.id }))`（安定ソート）、子はそれぞれ ID 順。
- 行は固定の 14 列の順で作り、ID と作成日時は並べ替えにだけ使う。
- すべてのセル（見出しを含む）を 1 つの private な `escape()` に通し、カンマ・ダブルクォート・CR・LF を含むものだけ囲む。数式に見える値は加工しない。
- 崩れた音は `KanaRow.entries.filter { it in rows }` で五十音の順・重複なし、「・」でつなぐ。
- 1 つの `StringBuilder` に CRLF でつなぎ、先頭に BOM。日付は `ISO_LOCAL_DATE`、数値は `toString()`。

## テストの結果

- テスト先行（Red）: 最小版の実装のまま Unit 用のコマンドを実行し、`BUILD FAILED`（`32 tests completed, 29 failed`）。通った 3 件は最小版でも成り立つもの（BOM で始まる、入力が変わらない、`fileName()`）。
- 実装後: Unit 用のコマンドが `BUILD SUCCESSFUL`（`PracticeLogCsvTest` 32 件、失敗 0）。
- 検証コマンド `./gradlew testDebugUnitTest assembleDebug --console=plain`: `BUILD SUCCESSFUL`。12 スイート・167 件すべて通過。`AnalyticsViewModelTest` 7 件は手を入れずに通った。

## このステージで実行していない確認

- AC2.1.3（Excel でダブルクリックして日本語が読める）: 人がエミュレータか実機から送ったファイルで確かめる。PR の「未確認」欄に書く。

## 計画との違い

なし。
