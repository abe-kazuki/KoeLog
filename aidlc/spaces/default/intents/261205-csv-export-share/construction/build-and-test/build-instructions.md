# Build Instructions — CSV エクスポート（Issue #7）

## 前提

- Android Studio に同梱の JDK を使う（シェルの PATH に Java は無い）。
- 新しい依存は無い。`app/build.gradle.kts`・`gradle.properties` は変えていない。依存は Gradle が初回に取得する。
- 環境変数は `JAVA_HOME` だけ。ローカルのサービスや設定ファイルは要らない。

## ビルドとユニットテスト

リポジトリのルートで実行する:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug --console=plain
```

- 成否は出力の `BUILD SUCCESSFUL` で判断する。`| tail` などにパイプしない（失敗しても終了コードが 0 になる）。
- テストを最初から流し直すときは `cleanTestDebugUnitTest` を前に付ける。
- 結果は `app/build/test-results/testDebugUnitTest/TEST-*.xml`、APK は `app/build/outputs/apk/debug/`。

## 確かめ方

- `BUILD SUCCESSFUL` が出ること、テスト結果の XML で `failures="0" errors="0"` であること。

## つまずきやすい点

- `JAVA_HOME` を付け忘れると、Java が見つからずに失敗する。
- Robolectric の初回実行では、Android の jar を取得するため時間がかかる。

## Sources

- 各 Unit の `code-generation/code-generation-plan.md`（u1-export-skeleton、u2-csv-format、u3-export-states の Testing Contract と最後のステップのビルドコマンド）
- 各 Unit の `code-generation/unit-test-instructions.md`（Unit ごとのテストコマンド）
- 各 Unit の `code-generation/code-summary.md`（変えたファイルとテストの件数）
