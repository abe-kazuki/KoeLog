# Cross-Unit Traceability — CSV エクスポート

判定: **PASS**（`aidlc engine sensor-traceability --stage build-and-test`: uncovered 0、ほかの Unit に渡したまま作られていないもの 0）

## 要件 → 受け入れ条件

| 要件 | 通る受け入れ条件 / 詳細 |
|---|---|
| FR1.1、FR2.1、FR6.1〜6.3 | AC1.1.1〜AC1.1.6 |
| FR1.2 | AC1.2.1〜AC1.2.3 |
| FR2.2 | AC3.1.1〜AC3.1.2 |
| FR3.1〜3.7、FR4.1、FR4.5 | AC2.2.1〜AC2.2.7 |
| FR4.2〜4.4 | AC2.3.1〜AC2.3.4 |
| FR5.1〜5.2 | AC2.1.1〜AC2.1.3 |
| FR5.3〜5.4 | AC2.4.1〜AC2.4.5 |
| FR6.4 | AC3.2.1〜AC3.2.3 |
| NFR1 | u1: NFR1.1 |
| NFR2 | u1: NFR2.1〜2.4、u3: NFR2.6〜2.8 |
| NFR3 | u1: NFR3.1、u2: NFR3.2〜3.6、u3: NFR3.7〜3.8 |
| NFR4 | AC2.2.x・AC2.3.x・AC2.4.x のテスト |
| NFR5 | u1: NFR5.1〜5.4、u3: NFR5.5〜5.7 |

## 受け入れ条件 → Unit とファイル

| ID | Unit | ファイル |
|---|---|---|
| AC1.1.1 | u1 | `ui/analytics/AnalyticsScreen.kt` |
| AC1.1.2、AC1.1.5 | u1 | `ui/analytics/AnalyticsViewModel.kt` |
| AC1.1.3 | u1 | `ui/analytics/ShareIntent.kt` |
| AC1.1.4 | u1 | `data/model/PracticeLogCsv.kt` |
| AC1.1.6 | u1 | `res/xml/file_paths.xml` |
| AC1.2.1 | u1・u3 | `AnalyticsViewModelTest.kt`、`AnalyticsScreen.kt` |
| AC1.2.2 | u1・u3 | `AnalyticsViewModelTest.kt` |
| AC1.2.3、AC3.1.1、AC3.2.2、AC3.2.3 | u3 | `AnalyticsViewModelTest.kt` |
| AC2.1.1〜2.1.2、AC2.2.1〜2.2.7、AC2.3.1〜2.3.4、AC2.4.1〜2.4.5 | u2 | `PracticeLogCsvTest.kt` |
| AC2.1.3 | u2 | `PracticeLogCsv.kt`（BOM） |
| AC3.1.2、AC3.2.1 | u3 | `AnalyticsScreen.kt` |

（パスは `app/src/main/java/com/abekazuki/koelog/` または `app/src/test/java/com/abekazuki/koelog/` からの相対）

## 作られていないもの

なし。画面でしか確かめられない条件（AC1.1.1、AC1.2.1、AC2.1.3、AC3.1.2、AC3.2.1）は作られているが、確かめは `build-and-test-summary.md` の `Unverified` の行のとおりエミュレータで行う。
