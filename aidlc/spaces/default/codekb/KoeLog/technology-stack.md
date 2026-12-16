# Technology Stack

| 分類 | 技術 | バージョン | 出典 |
|---|---|---|---|
| 言語 | Kotlin | 1.9.22（JVM ターゲット 17） | `build.gradle.kts`, `app/build.gradle.kts` |
| ビルド | Gradle（Kotlin DSL、Wrapper） | 8.2 | `gradle/wrapper/gradle-wrapper.properties` |
| ビルド | Android Gradle Plugin | 8.2.2 | `build.gradle.kts` |
| コード生成 | KSP | 1.9.22-1.0.17 | `build.gradle.kts` |
| プラットフォーム | Android SDK | compile/target 34、min 26 | `app/build.gradle.kts` |
| UI | Jetpack Compose（BOM）+ Material3 | BOM 2024.02.00、Compose Compiler 1.5.10 | `app/build.gradle.kts` |
| 画面遷移 | Navigation Compose | 2.7.7 | 同上 |
| 状態 | Lifecycle ViewModel Compose / Runtime Compose | 2.7.0 | 同上 |
| 非同期 | Kotlin Coroutines / Flow | Lifecycle・Room 経由（直接の宣言なし） | 同上 |
| 永続化 | Room（SQLite） | 2.6.1 | 同上 |
| ファイル共有 | AndroidX Core `FileProvider` | core-ktx 1.12.0 | 同上 |
| テスト | JUnit4 / Robolectric / AndroidX Test Core / kotlinx-coroutines-test | 4.13.2 / 4.11.1 / 1.5.0 / 1.7.1 | 同上 |

## 実行・開発環境

- シェルの PATH に Java が無いため、Gradle は Android Studio 同梱の JDK を `JAVA_HOME` に指定して実行する（`CLAUDE.md`）
  - `./gradlew testDebugUnitTest assembleDebug --console=plain`、成否は出力の `BUILD SUCCESSFUL` で判断する
- コードスタイルは Kotlin 公式（`kotlin.code.style=official`）。フォーマッタ・静的解析の設定は無い
- DI フレームワーク（Hilt 等）、ネットワークライブラリ、グラフ・CSV ライブラリは使わない（方針）

依存関係の詳細と向きは `dependencies.md` を参照。
