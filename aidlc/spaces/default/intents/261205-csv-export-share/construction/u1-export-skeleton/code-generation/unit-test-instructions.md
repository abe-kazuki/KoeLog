# Unit Test Instructions — U1 u1-export-skeleton

## 構成

- JUnit4、`kotlinx-coroutines-test` 1.7.1、Robolectric 4.11.1（`@RunWith(RobolectricTestRunner::class)`、`@Config(sdk = [34])`）。既存の `app/build.gradle.kts` のまま（`isIncludeAndroidResources = true` があるので、Robolectric は Manifest の `<provider>` と `res/xml/file_paths.xml` を読む）。新しい依存や設定は足さない。
- テスト名は日本語のバッククォート名にする。

## この Unit のテストを実行する

ワークスペースのルートから、そのまま実行する:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest --tests 'com.abekazuki.koelog.data.model.PracticeLogCsvTest' --tests 'com.abekazuki.koelog.data.export.AndroidCsvFileExporterTest' --tests 'com.abekazuki.koelog.ui.analytics.AnalyticsViewModelTest' --tests 'com.abekazuki.koelog.ui.analytics.ShareIntentTest' --console=plain
```

成否は出力の `BUILD SUCCESSFUL` で判断する。出力をパイプしない。

Step 3（テストを先に書く段階）では、`PracticeLogCsvTest` だけを指定して実行し、コンパイルエラーまたは失敗で `BUILD FAILED` になることを確かめる:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest --tests 'com.abekazuki.koelog.data.model.PracticeLogCsvTest' --console=plain
```

## テストの一覧（計 21 件）

| ファイル | 件数 | 種類 |
|---|---|---|
| `data/model/PracticeLogCsvTest.kt` | 5 | JUnit（純粋関数、テスト先行） |
| `data/export/AndroidCsvFileExporterTest.kt` | 6 | Robolectric（ファイルと FileProvider の結合） |
| `ui/analytics/AnalyticsViewModelTest.kt` | 7 | JUnit + Robolectric ランナー（既存の `RecordViewModelTest` と同じ書き方）、`kotlinx-coroutines-test` |
| `ui/analytics/ShareIntentTest.kt` | 3 | Robolectric |

FileProvider と Manifest の結合（authority と公開パスがそろっているか）は、`AndroidCsvFileExporterTest` が結合テストとして確かめる。

## カバレッジ

チームの決まりで、数値の下限は設けず計測もしない（`team.md` Testing Posture）。既存のテストがすべて通り続けることを条件にする。

## 偽物の使い方

- `AnalyticsViewModelTest` の中に、`PracticeSessionRepository` を実装した偽物を置く。`getAllSessions()` は与えた一覧を返し、ほかのメソッドは `emptyFlow()` を返す。読み出しの回数を数える。
- `FakeCsvFileExporter`: `export` の引数（csv、fileName）を記録し、指定の URI 文字列を返すか、指定の例外（`IOException`）を投げる。
- `Dispatchers.setMain(StandardTestDispatcher())` とは別の `StandardTestDispatcher` を `ioDispatcher` に渡し、`advanceUntilIdle` / `runCurrent` で順序を制御する。`today` は `{ LocalDate.of(2026, 12, 5) }` に固定する。

## テストデータ

- `PracticeSession(date = LocalDate.of(…))` をテストの中で直接作る。DB は使わない（U1 は読み出しを偽物で置き換える）。
- Robolectric の `ApplicationProvider.getApplicationContext<Context>()` の `cacheDir` を使う。テストのあとに `exports/` を消す。
