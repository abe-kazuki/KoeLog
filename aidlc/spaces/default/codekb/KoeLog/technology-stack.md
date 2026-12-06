# Technology Stack — KoeLog

## 言語・ランタイム

| 項目 | 値 | 根拠 |
|------|----|------|
| 言語 | Kotlin 1.9.22 | `build.gradle.kts` |
| JVM ターゲット | Java 17（`sourceCompatibility` / `jvmTarget`） | `app/build.gradle.kts` |
| Android SDK | `compileSdk 34`, `minSdk 26`（Android 8.0）, `targetSdk 34` | `app/build.gradle.kts` |
| 日時 API | `java.time`（minSdk 26 のためデシュガー不要） | ソース全体 |
| 並行処理 | Kotlin Coroutines / Flow（Lifecycle・Room 経由で導入） | ViewModel, DAO |

## ビルド

| 項目 | バージョン | 備考 |
|------|-----------|------|
| Gradle | 8.2（Wrapper） | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin | 8.2.2 | `com.android.application` |
| Kotlin Android プラグイン | 1.9.22 | |
| KSP | 1.9.22-1.0.17 | Room のコード生成 |
| Compose Compiler | 1.5.10 | `composeOptions.kotlinCompilerExtensionVersion` |
| R8 / ProGuard | release でも `isMinifyEnabled = false` | `proguard-rules.pro` は空 |

ビルドとテストのコマンド（`CLAUDE.md`）: Android Studio 同梱の JDK を `JAVA_HOME` に指定して `./gradlew testDebugUnitTest assembleDebug --console=plain`。成否は `BUILD SUCCESSFUL` で判断する。

## フレームワーク・ライブラリ（本体）

| ライブラリ | バージョン | 用途 |
|-----------|-----------|------|
| Compose BOM | 2024.02.00 | Compose 群のバージョン統一 |
| `androidx.compose.material3:material3` | BOM 管理 | UI 部品（`DatePicker`, `SwipeToDismissBox`, `FilterChip` など）。Material Icons（core）も推移的に利用 |
| `androidx.compose.ui:ui` / `ui-tooling-preview` / `ui-tooling`（debug） | BOM 管理 | Compose UI |
| `androidx.navigation:navigation-compose` | 2.7.7 | 画面遷移 |
| `androidx.lifecycle:lifecycle-viewmodel-compose` / `lifecycle-runtime-compose` | 2.7.0 | ViewModel、`viewModelScope` |
| `androidx.room:room-runtime` / `room-ktx` / `room-compiler`（ksp） | 2.6.1 | ローカル DB、`withTransaction`、Flow |
| `androidx.core:core-ktx` | 1.12.0 | Android 基盤。`androidx.core.content.FileProvider` を含む |
| `androidx.activity:activity-compose` | 1.8.2 | `setContent`, `BackHandler`, `enableEdgeToEdge` |

## テスト

| ライブラリ | バージョン | 用途 |
|-----------|-----------|------|
| JUnit | 4.13.2 | ユニットテスト（日本語バッククォート名） |
| Robolectric | 4.11.1 | JVM 上で Android と本物の Room（インメモリ）を動かす。`@Config(sdk = [34])` |
| `androidx.test:core` | 1.5.0 | `ApplicationProvider` |
| `kotlinx-coroutines-test` | 1.7.1 | `runTest`, `StandardTestDispatcher`, `Dispatchers.setMain` |
| `androidx.test.ext:junit`（androidTest） | 1.1.5 | 宣言のみ。instrumented test は無い |

## 使っていない技術（判断材料）

- DI フレームワーク（Hilt / Koin）: 不使用（手動 DI。README の設計判断）
- ネットワーク（Retrofit / OkHttp / Ktor）: 不使用。`INTERNET` 権限も無い
- シリアライズ（kotlinx.serialization / Moshi / Gson）・CSV ライブラリ: 不使用。CSV 生成は標準ライブラリだけで書ける規模
- グラフライブラリ: 不使用（Canvas で自作）
- 静的解析（ktlint / detekt）・カバレッジ（JaCoCo / Kover）・CI: 未導入

## 開発ツール（プロジェクト独自）

- `.claude/hooks/pre-pr-check.sh`: `gh pr create` の前に、main 上でないこと・未コミット変更が無いこと・ビルドとユニットテストの成功・PR に入るコミットの確認を強制する（`jq` を使用）
- `.claude/agents/koelog-reviewer.md`: 変更を `CLAUDE.md` と README の設計判断に照らして指摘だけを返すレビュー用サブエージェント
