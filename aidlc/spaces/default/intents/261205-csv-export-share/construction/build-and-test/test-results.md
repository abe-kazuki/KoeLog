# Test Results — CSV エクスポート（2026-12-06）

ブランチ `feature/csv-export`（`origin/main` からのコミット 4 つ、最新 `98fc3e7`）。

## ビルド

- `JAVA_HOME=… ./gradlew cleanTestDebugUnitTest testDebugUnitTest assembleDebug --console=plain`: 終了コード 0。続けてパイプなしで流した同じコマンド（`cleanTestDebugUnitTest` なし）の出力に `BUILD SUCCESSFUL in 489ms`。

## ユニットテスト（全体）

12 クラス・177 件。失敗 0、エラー 0、skip 0。

| クラス | 件数 |
|---|---|
| AndroidCsvFileExporterTest | 12 |
| ExercisePresetTest | 2 |
| PracticeLogCsvTest | 32 |
| PracticeStatsTest | 12 |
| SessionChangesTest | 14 |
| SessionSummaryTest | 3 |
| PracticeSessionRepositoryImplTest | 17 |
| AnalyticsViewModelTest | 11 |
| ShareIntentTest | 3 |
| HistoryPeriodTest | 7 |
| RecordUiStateTest | 39 |
| RecordViewModelTest | 25 |

## Unit ごとのコマンド（それぞれ 1 回、`cleanTestDebugUnitTest` 付き）

| Unit | 対象 | 終了コード |
|---|---|---|
| u1-export-skeleton | PracticeLogCsvTest・AndroidCsvFileExporterTest・AnalyticsViewModelTest・ShareIntentTest | 0 |
| u2-csv-format | PracticeLogCsvTest | 0 |
| u3-export-states | AndroidCsvFileExporterTest・AnalyticsViewModelTest | 0 |

## カバレッジ

チームの決まりで下限を設けず、計測もしない（`team.md` Testing Posture）。

## 確かめられなかった目標

画面・共有シート・受け取り側アプリでしか確かめられない目標は、ここでは動かせない（JVM のみ、エミュレータも実機も無い）。後の段階でこれを持つものも無いため、`Unverified` とした。詳しくは `build-and-test-summary.md` の表。コードやテストの失敗は無い。

| 目標 | 確かめ方 |
|---|---|
| 共有シートが開き、ほかのアプリに送れる（AC1.1.1、walking skeleton の確認） | エミュレータ |
| Excel で開いても日本語が化けない（AC2.1.3） | 受け取り側アプリ |
| 書き出し中もスクロールとタブの移動ができる（NFR2.3、NFR2.7） | エミュレータ |
| 結果が画面で 1 回だけ出る、別タブで終わった結果も 1 回（NFR2.8 の画面側） | エミュレータ |
| 書き出し中の見た目、0 件・失敗の Snackbar、案内の下のボタン（AC1.2.1、AC3.1.2、AC3.2.1） | エミュレータ |

## 判断

2026-12-06: 本人が「Accept failure」を選んだ。上の `Unverified` はそのまま記録し、PR の「未確認」欄に書いてエミュレータで確かめてもらう。コードの修正は無い（やり直し 0/3）。
