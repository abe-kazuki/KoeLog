# Build Instructions — 履歴の単語検索とアクセント型での絞り込み

## 依存のインストール

- 追加の依存はない（`app/build.gradle.kts` は変更なし）。Gradle Wrapper が依存を取得する
- 必要なもの: Android Studio（同梱の JDK を使う）、Android SDK（`local.properties` の `sdk.dir`）

## 環境の準備

- シェルの PATH に Java が無いため、Gradle を使うときは必ず Android Studio 同梱の JDK を `JAVA_HOME` に指定する
- 作業ブランチ: `feature/history-search-filter`
- ローカルのサービスや環境変数は不要（ネットワーク通信なし、端末内の Room のみ）

## ビルドとテスト

リポジトリのルートから実行する:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug --console=plain
```

キャッシュを使わずにテストをやり直すとき:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest --rerun --console=plain
```

## ビルドの確認

- 成否は出力の `BUILD SUCCESSFUL` で判断する。`| tail` などにパイプすると、失敗しても終了コードが 0 になるため、パイプしない
- テストの結果は `app/build/test-results/testDebugUnitTest/*.xml`、HTML は `app/build/reports/tests/testDebugUnitTest/index.html`
- APK は `app/build/outputs/apk/debug/app-debug.apk`。端末・エミュレータへは Android Studio から入れる

## よくある問題

- `JAVA_HOME is not set` / `Unable to locate a Java Runtime`: 上の `JAVA_HOME` を付け忘れている
- テストが `UP-TO-DATE` で実行されない: 入力が変わっていないため。やり直すときは `--rerun` を付ける
- Room のクエリのコンパイルエラー（KSP）: `PracticeSessionDao.kt` の SQL の列名・引数名を確かめる
