# Unit of Work — 練習ログの CSV エクスポートと共有

部品（`aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`）を 3 つの作業単位に分ける（`units-generation-questions.md` Q1 [Q1]）。配置はすべて既存のアプリ（`:app`）に組み込む 1 つだけで、Unit ごとに別々に配ることはない。チームの約束どおり 1 本のブランチ・1 つの PR に、Unit ごとのコミットを積む（`aidlc/spaces/default/memory/team.md` の Way of Working）。

| Unit ID | Directory | Kind | 規模 | 配置 |
|---|---|---|---|---|
| U1 | u1-export-skeleton | ui | M | アプリに組み込み（embedded） |
| U2 | u2-csv-format | library | M | アプリに組み込み（embedded） |
| U3 | u3-export-states | ui | S | アプリに組み込み（embedded） |

## U1: u1-export-skeleton — 薄い版（ボタンから共有シートまで）

- **説明**: 分析画面のボタンを押すと、最低限の CSV（見出しと日付の 1 列程度）がキャッシュに書き出され、共有シートが開くところまでを端から端まで通す。チームの Walking Skeleton の最初の段階。
- **境界**: 部品 `CsvFileExporter`（interface と Android 実装）、`AppComposition`（`KoeLogApplication` での生成、`MainActivity` から `KoeLogApp` → `viewModelFactory` への受け渡し、`AndroidManifest.xml` の `FileProvider` 宣言、`res/xml/` の `exports/` だけのパス定義）、`AnalyticsViewModel` の `exportCsv()` と `ExportState`（書き出し中・結果 `Ready`）、`AnalyticsScreen` の `ExportCsvButton`（通常の見た目）と共有シートを開く処理。
- **作るもの**: 分析画面の「CSV で書き出す」ボタン（`refined-mockups/mockups.md` 画面 1・3）、共有シート（`ACTION_SEND`・`text/csv`・読み取り権限）、`koelog_yyyyMMdd.csv` のファイル名、書き出し中の二重開始を ViewModel で無視する処理。
- **担当しないもの**: CSV の全列と書式（U2）、書き出し中の回転表示・0 件と失敗の Snackbar・0 件の案内の下のボタン（U3）。
- **実装メモ**:
  - CSV の組み立ては U2 で置き換える前提の最小のもので、`data/model/PracticeLogCsv.kt` の入口（関数の名前と引数）だけ先に決めておく。
  - `ExportState` の `Ready` は URI を Android に依存しない文字列で持ち、画面で `Uri.parse` する（Domain Design のレビュー R-01 で受け入れたリスクへの対処。ViewModel を JUnit だけでテストするため）。
  - 全記録は `getAllSessions().first()` で読み、IO 用のディスパッチャで処理する（ADR-003）。
  - ViewModel は偽物の `CsvFileExporter` と既存の `FakeRepository` でテストする。Android 実装は Robolectric で、`exports/` に書けて URI が返ることを確かめる。
  - 共有シートが実機・エミュレータで開くことはエージェントには確かめられないため、PR の「未確認」欄に書く。

## U2: u2-csv-format — CSV の中身

- **説明**: `PracticeLogCsv` を要件どおりの CSV に仕上げ、U1 の最低限の組み立てを置き換える。
- **境界**: 部品 `PracticeLogCsv`（`data/model/`、純粋関数）と、そのユニットテスト。
- **作るもの**: 14 列の見出し、1 件 1 行の明細形式（種目 → 間違い、子なしは「メモのみ」）、並び順（日付の古い順 → 作成日時 → ID 順）、日付 `yyyy-MM-dd`、アクセント型と崩れた音の表示名（「・」区切り）、未入力の数値は空、RFC 4180 のエスケープ、CRLF、BOM。0 件なら BOM と見出しだけを返す。
- **担当しないもの**: 画面・ファイル・共有（U1）。
- **実装メモ**:
  - チームの約束どおりテストを先に書いて失敗を確かめてから実装する（`team.md` の Testing Posture）。受け入れ基準 AC2.1.1〜AC2.4.5 がテストの一覧になる。
  - 画面のボタンからは U1 の流れで呼ばれる（Reached through: 既存の分析画面のボタン、U1 で作ったもの）。

## U3: u3-export-states — 書き出し中・記録なし・失敗の見せ方

- **説明**: 書き出しの途中と、うまくいかなかったときの見え方と知らせを仕上げる。
- **境界**: `AnalyticsViewModel` の結果 `NoRecords` / `Failed` と `onExportResultHandled()`、`AnalyticsScreen` の書き出し中の表示（回転表示と「書き出し中…」）、0 件の案内の下のボタン、共有の `SnackbarHostState` を使った知らせ。`AndroidCsvFileExporter` の古い CSV の掃除（Functional Design の回答で追加）。
- **作るもの**: `refined-mockups/mockups.md` の画面 2・4・5 と、`interaction-spec.md` の Snackbar の文言 2 つ。別タブにいる間に終わった結果を、分析画面に戻ったときに 1 回だけ処理する仕組み（ADR-004）。
- **担当しないもの**: CSV の中身（U2）、共有シートを開く処理そのもの（U1）。
- **実装メモ**:
  - ViewModel のテスト: 0 件なら `NoRecords`、書き出し部品が例外を投げたら `Failed`、どちらのあともう一度始められる、`onExportResultHandled()` のあと結果が消えて再処理されない。
  - 画面の見た目（回転表示、Snackbar、タブを戻ったときに 1 回だけ出ること）は PR の「未確認」欄に書く。

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/units-generation-questions.md`（Q1 [Q1]、Q2 [Q2]、分割計画は Approve Plan）
- 部品と判断: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/decisions.md`（ADR-001〜ADR-005）
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`
- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`
- 画面: `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/mockups.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/interaction-spec.md`
- 進め方: `aidlc/spaces/default/memory/team.md`（Walking Skeleton、Testing Posture、Way of Working）
