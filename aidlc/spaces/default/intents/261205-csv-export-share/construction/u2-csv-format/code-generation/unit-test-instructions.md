# Unit Test Instructions — U2 u2-csv-format

## 構成

- JUnit4 だけ（Robolectric は使わない。`PracticeLogCsv` は Android に依存しない純粋関数）。既存の `app/build.gradle.kts` のまま、新しい依存や設定は足さない。
- テストは `app/src/test/java/com/abekazuki/koelog/data/model/PracticeLogCsvTest.kt`。テスト名は日本語のバッククォート名にする。

## この Unit のテストを実行する

ワークスペースのルートから、そのまま実行する:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest --tests 'com.abekazuki.koelog.data.model.PracticeLogCsvTest' --console=plain
```

成否は出力の `BUILD SUCCESSFUL` で判断する。出力をパイプしない。

テストを先に書く段階（計画の Step 3）では、同じコマンドが失敗（`BUILD FAILED`、失敗したテストの名前が出る）することを確かめ、その出力を記録する。実装（Step 4）のあとで同じコマンドが `BUILD SUCCESSFUL` になることを確かめる。

ほかのテストへの影響（`AnalyticsViewModelTest` など）は、検証コマンド `./gradlew testDebugUnitTest assembleDebug --console=plain`（同じ `JAVA_HOME` 付き）で確かめる。

## テストの書き方

- 入力は `PracticeSession`・`DrillRecord`・`Mistake` をテストの中で直接作る。DB は使わない。
- 期待値は CRLF を `\r\n`、BOM を `﻿` と書いて、文字列全体または行ごとに比べる。
- 14 列の見出しは 1 か所の定数にして、各テストで使い回してよい。
- 1 行のセル数を数えるときは、囲まれたセルの中のカンマを数えないよう、囲みの無い入力で数える。

## カバレッジ

チームの決まりで、数値の下限は設けず計測もしない（`team.md` Testing Posture）。受け入れ基準 AC2.1.1〜AC2.4.5（AC2.1.3 を除く）と境界値（空の一覧、子の無いセッション、カンマ・ダブルクォート・改行、未入力の数値、BPM 0、崩れた音の複数・重複・逆順）を 1 件以上ずつ押さえ、既存のテストがすべて通り続けることを条件にする。

## このステージで確かめないもの

- AC2.1.3（Excel でダブルクリックして日本語が読める）: エミュレータか実機から送ったファイルで人が確かめる。PR の「未確認」欄に書く。
