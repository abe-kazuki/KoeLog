# User Stories — 実施判断

## 判断

Execute（実施する）

## 理由

- 分析画面にボタンを足し、Android の共有シートを開く、利用者の目に見える機能である（`aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md` の FR1・FR6）。
- ファイルを作る本人と、受け取って開く人（講師・レッスン仲間）の 2 つの立場がある。Issue #7 の目的「振り返りやレッスンでの共有」は、受け取る側で読めて初めて達成される。
- 記録が無いとき・書き出しに失敗したとき・メモにカンマや改行があるときなど、境界の振る舞いを利用者の言葉で受け入れ基準にしておくと、Construction のテスト（純粋関数はテストを先に書く。`aidlc/spaces/default/intents/261205-csv-export-share/inception/practices-discovery/team-practices.md`）にそのまま使える。

## 検討した要素

| 要素 | 状況 |
|---|---|
| 種類 | 既存アプリへの機能追加（brownfield）。DB は読むだけ |
| 利用者に見える範囲 | 分析画面のボタン、Snackbar、共有シート、受け取り側で開く CSV |
| 複雑さ | 親子データの平坦化、RFC 4180 のエスケープ、`FileProvider` |
| 既存の部品 | `AnalyticsScreen` / `AnalyticsViewModel`、`PracticeSessionRepository`、`MainActivity` の Snackbar（`aidlc/spaces/default/codekb/KoeLog/component-inventory.md`） |

## ストーリーが特に役立つ点

- 受け取る人が表計算ソフトで開いたときに読めること（文字化けしない、1 つのセルが崩れない）を、受け入れ基準として明確にする。
- 薄い版（ボタン → ファイル → 共有シート）を最初に通す進め方（`team-practices.md` の Walking Skeleton）に合わせ、最初に作るストーリーを独立して確かめられる大きさにする。
