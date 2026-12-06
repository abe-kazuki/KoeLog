# Code Quality Assessment — KoeLog

## 総評

小規模（本体 Kotlin 48 ファイル）ながら、設計判断の記録・純粋関数への切り出し・本物の Room を使ったテストが徹底されている。弱点は CI・静的解析・カバレッジ計測が無いこと、UI 層と一部 ViewModel にテストが無いこと、削除系のエラー処理の欠如。

## テスト

| テストファイル | 対象 | 方式 | テスト数 |
|--------------|------|------|---------|
| `data/model/PracticeStatsTest.kt` | `PracticeStats.from` | JUnit | 12 |
| `data/model/SessionSummaryTest.kt` | `SessionSummary.from` | JUnit | 3 |
| `data/model/SessionChangesTest.kt` | `SessionChanges.between` | JUnit | 14 |
| `data/model/ExercisePresetTest.kt` | `defaultExercisePresets` | JUnit | 2 |
| `ui/history/HistoryPeriodTest.kt` | `HistoryPeriod.range` | JUnit | 7 |
| `ui/record/RecordUiStateTest.kt` | `RecordUiState` | JUnit | 39 |
| `ui/record/RecordViewModelTest.kt` | `RecordViewModel` | Robolectric + coroutines-test + `FakeRepository` | 25 |
| `data/repository/PracticeSessionRepositoryImplTest.kt` | `PracticeSessionRepositoryImpl` と DAO | Robolectric + インメモリ Room | 17 |

（テスト数は `@Test` の数。合計 119。テストを実行していないため成否は未確認）

- **規約**: テスト名は日本語のバッククォート名。境界値（月曜・月またぎ・うるう年・未来日付）、失敗時のロールバック、他セッションへの非干渉まで網羅している。
- **テストが無いもの**: `HistoryViewModel`, `SessionDetailViewModel`, `AnalyticsViewModel`、全 Composable、`MIGRATION_2_3`（`exportSchema = false` のため `MigrationTestHelper` が使えない）、DAO の集計クエリ（BPM・評価推移・アクセント集計）。
- **instrumented test / UI テスト**: なし（`app/src/androidTest/` は空）。画面の見た目はエージェントから確認できないため、PR の「未確認」欄でエミュレータ確認を依頼する運用（`CLAUDE.md`）。
- **カバレッジ**: 計測設定なし。

## 静的解析・CI

| 項目 | 状態 |
|------|------|
| Linter / Formatter | 設定ファイルなし。`kotlin.code.style=official` のみ |
| Android Lint | デフォルト（`lintOptions` の設定なし） |
| CI | なし（`.github/workflows/` なし） |
| 代替手段 | `.claude/hooks/pre-pr-check.sh` が PR 作成前に `testDebugUnitTest assembleDebug` を実行し、通らなければ止める |

## ドキュメント

- `README.md`: 構成図、データの流れ、設計判断 27 項目（理由付き）、画面構成。「機能を変えたら同じコミットで README を更新する」規約がある。
- `CLAUDE.md`: ビルド手順、テスト方針、集計の置き場所、スキーマ変更の手順、質問して止まる基準、Git/PR 規約。
- `docs/session-edit/`: 1 機能分の要件 → 設計 → タスク → レビューの文書（承認状態付き）。
- コード内の KDoc は「なぜ」を簡潔に書いており、質は高い。

## 品質の簡易評価

| 観点 | 評価 | 根拠 |
|------|------|------|
| 命名の分かりやすさ | good | 役割どおりの命名（`SessionChanges.between`, `hasPendingDrillInput`） |
| 関数の大きさ | fair | ほとんど小さいが、`SessionForm`（403 行の 1 Composable）、`AnalyticsScreen`、`SessionDetailScreen` は長い |
| エラー処理 | fair | 保存は捕捉・通知・入力保持まで丁寧。削除は未捕捉。`AccentType.fromCode` は不正値で例外 |
| テストの有無 | good | ロジックと DB 層は厚い。ViewModel の一部と UI は無い |
| 重複 | fair | 日付フォーマッタが 4 ファイルで個別定義。`stateIn(…WhileSubscribed(5000)…)` の繰り返し |
| 不要コード | fair | `strings.xml` の大半が未使用。空ディレクトリ（`values-ja/`, `mipmap-*dpi/`, `androidTest/`） |

## 技術的負債

| # | 内容 | 場所 | 影響 |
|---|------|------|------|
| TD1 | `exportSchema = false` で Migration を自動テストできない | `KoeLogDatabase.kt:18` | 次のスキーマ変更時のリスク |
| TD2 | 削除の失敗を捕捉・通知しない | `HistoryViewModel.kt:53`, `SessionDetailViewModel.kt:20` | 例外でクラッシュし得る |
| TD3 | `AccentType.fromCode` が未知のコードで `NoSuchElementException` | `AccentType.kt:14` | DB に不正値があると一覧・集計全体が読めない |
| TD4 | `AnalyticsViewModel` が `LocalDate.now()` を直接呼ぶ | `AnalyticsViewModel.kt:47` | テストしにくい |
| TD5 | UI 文字列の直書きで `strings.xml` と二重管理 | `res/values/strings.xml` ほか | 多言語化・文言変更時の漏れ |
| TD6 | CI・lint・カバレッジが無い | リポジトリ全体 | 品質の担保がローカル Hook 頼み |
| TD7 | `@Suppress("UNCHECKED_CAST")` の手書き ViewModel Factory | `MainActivity.kt:172` | 実害は小さい |

TODO / FIXME / HACK コメントは 0 件。

## 意図に関わるリスク（CSV エクスポートと共有）

以下は今回の意図（Issue #7）を実装する前に、要件分析で決めるか、実装で守る必要がある事実。

1. **仕様の選択（要件で質問が必要）**: `CLAUDE.md` の「仕様が曖昧なとき」に当たるもの。
   - 親子構造（1 セッション : N 種目記録 : M 間違い）の平坦化（1 ファイルに展開する／種類ごとに複数ファイル／セッション行に子を連結）
   - 書き出す範囲（全件か、履歴画面の検索・期間フィルタに従うか）と並び順
   - 列の値の表現（アクセント型は `displayName` かコードか、崩れた音は `displayName` か `name` か、`createdAt` を含めるか）
   - 文字コード（Excel で開くための UTF-8 BOM の有無）とファイル名
2. **CSV のエスケープ**: メモ・単語・種目名は自由記述でカンマ・改行・ダブルクォートを含み得る。`weakSounds` も保存形式自体がカンマ区切り。RFC 4180 の引用が必須で、純粋関数としてテストすべき。
3. **共有の実装**: `FileProvider` の宣言（`AndroidManifest.xml`）と `res/xml/` のパス定義、キャッシュディレクトリへの一時ファイル書き出し、`FLAG_GRANT_READ_URI_PERMISSION`。ファイル書き出しは I/O なので失敗時の通知が必要（Construction ガードレール）。
4. **テストへの波及**: Repository interface を変えると `RecordViewModelTest.FakeRepository` の更新が必要。既存クエリ（`getAllSessions` / `getSessionsBetween`）を使えば interface を変えずに済む。
5. **UI**: `HistoryScreen` に TopAppBar が無く、共有ボタンの置き場所は新規に決める。見た目はエージェントで確認できないため PR の「未確認」欄に記載する。
6. **ドキュメント**: 同じコミットで README の構成図・設計判断・画面構成を更新する。
7. **DB スキーマ**: 変更不要の見込み（読み取りだけで足りる）。
