# Bolt Plan — 練習ログの CSV エクスポートと共有

**Bolt** は、選んだ Unit を設計からコードまで通し、ビルドとテストが通る動くものが残るところまで進める 1 周のこと。今回は 1 つの Unit を 1 つの Bolt にし（[Q1]）、U1 → U2 → U3 の順に 1 つずつ進める（[Q2]、[Q5]）。3 つの Bolt はすべて同じ作業ブランチ `feature/csv-export`（最新の `origin/main` から切る）に、段階ごとのコミットとして積み、最後に 1 つの PR にまとめて squash マージする（`aidlc/spaces/default/memory/team.md` の Way of Working）。

| 順 | Bolt | Unit | 薄い版 | 依存 |
|---|---|---|---|---|
| 1 | B1 | U1 `u1-export-skeleton` | はい（walking skeleton） | なし |
| 2 | B2 | U2 `u2-csv-format` | いいえ | B1 |
| 3 | B3 | U3 `u3-export-states` | いいえ | B1 |

順番は Unit の依存（`unit-of-work-dependency.md`: U2 → U1、U3 → U1）の範囲内で、B2 と B3 の順は依存の制約が無いところを Q2 の答えで決めた。

## B1: 薄い版（U1）

- **Walking skeleton**: はい。最初に、端から端まで動く一番薄い版（walking skeleton）を作り、部品がつながることを先に確かめる。ボタン → 最低限の CSV（見出しと日付の 1 列）→ `cacheDir/exports/` への書き出し → `FileProvider` の `content://` URI → 共有シート、を通す。
- **確かめる部品のつながり**: `AnalyticsScreen` → `AnalyticsViewModel` → `PracticeSessionRepository`（`getAllSessions().first()`）→ `PracticeLogCsv` → `CsvFileExporter`（`AndroidCsvFileExporter`）→ `FileProvider` → 共有シート（`Intent.ACTION_SEND`）。DI は `KoeLogApplication` → `MainActivity` → `KoeLogApp`。
- **作るもの**: `contract-summary.md` の C1（最小の中身）、C2、C3（型すべて、`exportCsv()`、`onExportResultHandled()`、`Ready` の処理）、C4（引数と配線）、C5。
- **Definition of Done（完了の条件）**:
  - `./gradlew testDebugUnitTest assembleDebug --console=plain` が `BUILD SUCCESSFUL`。
  - `AnalyticsViewModel` のテスト（`FakeRepository` と `FakeCsvFileExporter`）: 成功で `Ready`、二重開始の無視、`onExportResultHandled()` で結果が消える。
  - `AndroidCsvFileExporter` の Robolectric テスト: `exports/` にファイルができ、同名は上書きされる。
  - `NoRecords` と `Failed` を受け取っても、画面は何も表示せず結果を消す（U3 までの暫定）。例外でアプリが落ちない。
  - コミット: `Add:` で始まる日本語のメッセージ。README の構成図・設計判断・画面構成を同じコミットで更新。
- **確かめたいこと（confidence hypothesis）**: `FileProvider` と共有シートが実際につながり、受け取ったアプリで CSV が開ける（[Q4] で一番心配な点として選ばれた）。
- **デモ**: エミュレータで分析画面の「CSV で書き出す」を押すと共有シートが開き、Gmail やドライブを選ぶと `koelog_yyyyMMdd.csv` が添付される。エージェントは画面を確かめられないため、PR の「未確認」欄に書いて本人に確かめてもらう。

## B2: CSV の中身（U2）

- **Walking skeleton**: いいえ。
- **作るもの**: C1 の `PracticeLogCsv.build()` の中身を全 14 列・並び順・表示名・エスケープ・BOM・CRLF に置き換える（C6）。`fileName()` と呼び出し側の形は変えない。
- **進め方**: Android に依存しない純粋関数なので、テストを先に書いて失敗を確かめてから実装する（`team.md` の Testing Posture）。
- **Definition of Done（完了の条件）**:
  - AC2.1〜AC2.4 に対応するテストが通る。境界値として空の一覧、同じ日の複数件、カンマ・改行・ダブルクォートを含む値、未入力の数値、崩れた音の複数選択を含める。
  - `BUILD SUCCESSFUL`。既存のテストもすべて通る。
  - README の設計判断（CSV の書式）を更新する。
- **確かめたいこと**: 受け取った人が表計算ソフトで開くと、14 列がそろって 1 行 1 明細で読める。
- **デモ**: テストの期待値の CSV 文字列。必要ならエミュレータで書き出したファイルを PC で開く。

## B3: 状態と知らせ（U3）

- **Walking skeleton**: いいえ。
- **作るもの**: 画面での `NoRecords` と `Failed` の処理（Snackbar「書き出す記録がありません」「書き出しに失敗しました。もう一度お試しください」）、書き出し中の見た目（回転表示と「書き出し中…」、ボタンの無効化）、0 件の案内の下のボタン（C3、C4 の Snackbar）。
- **Definition of Done（完了の条件）**:
  - ViewModel のテスト: 0 件で `NoRecords`、例外で `Failed`、書き出し中の `isExporting`、どの結果のあとでももう一度始められる（AC1.2.3）。
  - `BUILD SUCCESSFUL`。既存のテストもすべて通る。
  - README の画面構成を更新する。
- **確かめたいこと**: 失敗しても 0 件でも、利用者が何が起きたかを分かり、もう一度試せる。
- **デモ**: エミュレータで記録 0 件のときと、書き出し中の見た目を確かめる（PR の「未確認」欄）。

## 作り方の設定

- 1 つの Unit ごとに、必要な設計とコード生成を終えてから次の Unit に進む（unit-major、直列）。U2 と U3 は同時に進めない（[Q5]）。
- 各 Unit の確認には、同じ検証コマンド（ビルドとユニットテスト）を使う。

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/delivery-planning/delivery-planning-questions.md`（[Q1] A、[Q2] A、[Q3] B を [Q5] A で直列に戻した、[Q4] A）
- Unit と依存: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work-dependency.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work-story-map.md`
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C1〜C6）
- 要件・ストーリー・画面: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/mockups.md`
- 部品: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`
- チームの決まり: `aidlc/spaces/default/intents/261205-csv-export-share/inception/practices-discovery/team-practices.md`, `aidlc/spaces/default/memory/team.md`
- ブランチ名 `feature/csv-export` は、後から 1 か所で変えられる初期値 [assumption]
