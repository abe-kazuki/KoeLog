# Build and Test Summary — CSV エクスポート

## 全体

- ビルド: 成功（`BUILD SUCCESSFUL`）。前提は Android Studio 同梱の JDK だけ。
- テストの種類: ユニットテストと、Unit をまたぐ境界の Robolectric テスト（`integration-test-instructions.md`）。Test Strategy は Standard なので、性能・セキュリティの手順書は作らない。
- カバレッジ: チームの決まりで下限なし・計測なし。各 Unit の新しい計算と境界にはテストがある（U1・U3: Robolectric、U2: 純粋関数 32 件）。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| T-SUITE | team.md Testing Posture、各 Unit の Testing Contract | 既存のテストがすべて通る | 177 件すべて通過 | `test-results.md`（全体の実行と Unit ごとの 3 コマンド） | build-and-test | Met |
| T-CI | Testing Contract | CI で実行 | — | 計画は CI Pipeline を実行しない（ci-pipeline は SKIP） | — | N/A |
| U1-NFR1.1 | u1 nfr-requirements | 新しいライブラリを足さない | 依存の変更なし | `git diff origin/main -- app/build.gradle.kts` が空 | build-and-test | Met |
| U1-NFR2.1〜2.2、2.4 | u1 nfr-requirements | 読み出しと書き込みはメインの外、二重押しは 1 回 | テストで確かめ済み | AnalyticsViewModelTest | build-and-test | Met |
| U1-NFR2.3 | u1 performance-requirements | 書き出し中もスクロールとタブ移動ができる | 確かめられない | JVM のみ（エミュレータ無し） | なし | Unverified |
| U1-NFR3.1、NFR5.1〜5.4 | u1 nfr-requirements | DB は読むだけ、`exports/` だけを FileProvider で公開、一時的な読み取り許可 | テストで確かめ済み | AndroidCsvFileExporterTest、ShareIntentTest | build-and-test | Met |
| U1-AC1.1.1 | stories、walking skeleton | 共有シートが開いてほかのアプリに送れる | 確かめられない | JVM のみ | なし | Unverified |
| U2-NFR3.2〜3.6、NFR4.3〜4.5 | u2 nfr-requirements | エスケープ・BOM・CRLF・14 列・並び順、テスト先行 | 32 件通過 | PracticeLogCsvTest | build-and-test | Met |
| U2-AC2.1.3 | stories | Excel で開いても化けない | BOM はテスト済み、Excel での表示は確かめられない | JVM のみ | なし | Unverified |
| U3-NFR2.6、NFR3.7、NFR5.5〜5.7 | u3 nfr-requirements | 掃除は IO で、書けたあとだけ、`exports/` 直下の別名 CSV だけ。失敗で DB に書かない | テストで確かめ済み | AndroidCsvFileExporterTest（12 件）、AnalyticsViewModelTest（11 件） | build-and-test | Met |
| U3-NFR3.8 | u3 security-requirements | ログは例外とファイル名だけ | コードレビューで確認 | U3 code-generation のレビュー（READY） | build-and-test | Met |
| U3-NFR2.7 | u3 performance-requirements | 書き出し中もスクロールとタブ移動ができる | 確かめられない | JVM のみ | なし | Unverified |
| U3-NFR2.8 | u3 performance-requirements | 結果は 1 回だけ処理 | ViewModel 側は通過、画面側は確かめられない | AnalyticsViewModelTest / JVM のみ | なし | Unverified |
| U3-UI | AC1.2.1、AC3.1.2、AC3.2.1 | 書き出し中の見た目、0 件・失敗の Snackbar、案内の下のボタン | 確かめられない | JVM のみ | なし | Unverified |

## 準備の状態

- ビルドできる: はい
- テストできる: はい（ユニットと境界のテストはすべて通過）
- 配布できる: チームは配布の仕組みを持たない。マージ後に本人がエミュレータか実機で確かめる。

## 残っていること

- `Unverified` の 6 行は、画面と共有シート、受け取り側アプリでしか確かめられない。チームの決まりどおり、PR の「未確認」欄に書き、本人にエミュレータで確かめてもらう。
- 受け入れたリスク: 共有した直後に書き出し直すと前の CSV が消えることがある、Snackbar 表示中にタブを移ると消える、数式で始まる値をそのまま書く（要件で受け入れ済み）。
