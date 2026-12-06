# Integration Test Instructions — CSV エクスポート

Unit をまたぐ境界は、JVM 上の Robolectric テストで確かめる。新しいテストは足さず、既存のテストが境界を押さえている。

| 境界 | 確かめるテスト |
|---|---|
| U1 ViewModel → U2 `PracticeLogCsv.build()`（約束 C1） | `AnalyticsViewModelTest`「今日の日付のファイル名と、全記録から作ったCSVが書き出しに渡る」 |
| ViewModel → `CsvFileExporter`（C2）→ `FileProvider` | `AndroidCsvFileExporterTest`（本物の `FileProvider` と cache の `exports/`、掃除を含む） |
| ViewModel の状態 → 画面の結果の扱い（C3・C4） | `AnalyticsViewModelTest`（Ready・NoRecords・Failed と処理後に結果が消えること） |
| 共有の Intent（C4） | `ShareIntentTest` |

## 実行

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest --tests 'com.abekazuki.koelog.data.model.PracticeLogCsvTest' --tests 'com.abekazuki.koelog.data.export.AndroidCsvFileExporterTest' --tests 'com.abekazuki.koelog.ui.analytics.AnalyticsViewModelTest' --tests 'com.abekazuki.koelog.ui.analytics.ShareIntentTest' --console=plain
```

成否は `BUILD SUCCESSFUL` で判断する。カバレッジの下限はチームの決まりで設けない。テストデータは各テストの中で作り、後片付けする。

## ここで確かめられないもの

画面と共有シート、受け取り側のアプリ（Excel など）は JVM では動かない。チームの決まりどおり、エミュレータで本人が確かめる（PR の「未確認」欄）。
