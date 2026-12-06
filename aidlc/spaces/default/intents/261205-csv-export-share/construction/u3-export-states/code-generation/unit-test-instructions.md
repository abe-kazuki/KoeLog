# Unit Test Instructions — U3 u3-export-states

## 構成

- JUnit4、Robolectric 4.11.1（`@RunWith(RobolectricTestRunner::class)`、`@Config(sdk = [34])`）、`kotlinx-coroutines-test` 1.7.1。既存の `app/build.gradle.kts` のまま、新しい依存や設定は足さない。
- テスト名は日本語のバッククォート名にする。画面（Composable）のテストは書かない。

## この Unit のテストを実行する

ワークスペースのルートから、そのまま実行する:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest --tests 'com.abekazuki.koelog.data.export.AndroidCsvFileExporterTest' --tests 'com.abekazuki.koelog.ui.analytics.AnalyticsViewModelTest' --console=plain
```

成否は出力の `BUILD SUCCESSFUL` で判断する。出力をパイプしない。ほかのテストへの影響は、検証コマンド `./gradlew testDebugUnitTest assembleDebug --console=plain`（同じ `JAVA_HOME` 付き）で確かめる。

## テストの一覧（足すもの、計 10 件）

| ファイル | 件数 | 内容 |
|---|---|---|
| `data/export/AndroidCsvFileExporterTest.kt` | 6 | 古い CSV の掃除（前の日付が消える、同名は 1 つ、ほかのファイルとフォルダは残る、不正な名前では消えない、書き込み失敗で前が残る、外を指すリンクの先は残る） |
| `ui/analytics/AnalyticsViewModelTest.kt` | 4 | `NoRecords`・`Failed` のあとやり直せる、処理前でも次が始まる、失敗で Repository に書き込みが無い |

## テストの作り方

- 書き込みの失敗: `cacheDir/exports/koelog_20261205.csv` という名前のフォルダを先に作ってから、同じ名前で `export()` を呼ぶ（`writeText` がフォルダに書けず例外になる）。
- シンボリックリンク: `java.nio.file.Files.createSymbolicLink` で `exports/link.csv` → `cacheDir/outside.csv` を作る。作れない環境では `org.junit.Assume.assumeTrue` で飛ばす。
- 各テストのあとで `exports/` と外に作ったファイルを消す。既存の `@Before`（FileProvider のキャッシュを空にする処理）はそのまま使う。

## カバレッジ

チームの決まりで、数値の下限は設けず計測もしない（`team.md` Testing Posture）。既存のテストがすべて通り続けることを条件にする。

## このステージで確かめないもの（PR の「未確認」欄に書く）

- 書き出し中の回転表示と「書き出し中…」、押せないこと
- 記録 0 件で案内の下にボタンが出て、押すと「書き出す記録がありません」が出ること
- 失敗と、共有シートを開けないときの Snackbar
- 別のタブにいる間に終わった結果が、分析タブに戻ったときに 1 回だけ出ること
