# Risk and Sequencing Rationale — 練習ログの CSV エクスポートと共有

**Bolt** は、選んだ Unit を設計からコードまで通し、動くものが残るところまで進める 1 周のこと。ここでは B1（U1）→ B2（U2）→ B3（U3）の順にした理由を書く。

## 使った考え方

**薄い版を先に作る（walking skeleton first、Cockburn）** を主にし、残りの 2 つは **価値の大きいものを先に（value-first、Cohn）** で並べた。価値と緊急度を作業の大きさで割って点数を付ける方法（WSJF、Reinertsen / SAFe）は使わなかった。Unit が 3 つで依存がほぼ順番を決めており、点数を付けても順は変わらないため（[Q1]）。

## 順番の理由

| 順 | Bolt | 理由 |
|---|---|---|
| 1 | B1（U1 薄い版） | 一番不確かなのは `FileProvider` と共有シートが実機でつながるかどうかで、本人もこれを一番の心配に選んだ（[Q4]）。U2・U3 はどちらも U1 に依存する。チームの決まりでも、複数の部品がつながって初めて確かめられる機能は薄い版を先に作る（`aidlc/spaces/default/memory/team.md` の Walking Skeleton） |
| 2 | B2（U2 CSV の中身） | 受け取る人（講師）にとっての価値の中心が CSV の中身。テストを先に書く純粋関数なので早く固まる（[Q2]） |
| 3 | B3（U3 状態と知らせ） | 画面の見た目が中心で、エミュレータでの確認を最後にまとめられる。U1 の暫定の挙動（0 件・失敗のときは何も表示しない）は B2 のあいだ続くが、同じ PR の途中経過で、利用者の手元には届かない（[Q2]） |

## 依存の順との関係

- 順番は Unit の依存（U2 → U1、U3 → U1）の範囲内で、依存に反する入れ替えは無い。
- B2 と B3 のあいだに依存は無い。同時に進める案（[Q3] B）も検討した。しかし同時に進めると、それぞれ別の作業フォルダから既定の `main` に取り込まれ、「1 機能 = 1 作業ブランチ・1 PR」の決まりとぶつかる。どちらも `AnalyticsViewModel.kt` に触れて衝突を解く手間も出る。このため直列に戻した（[Q5] A）。

## リスクと対策

| リスク | 影響 | 対策 | Bolt |
|---|---|---|---|
| 共有シートが開かない、受け取ったアプリがファイルを読めない（URI の権限、authority の不一致） | 機能の目的が果たせない | B1 で最初に通す。authority を `AndroidManifest.xml` と `file_paths.xml` でそろえる（C5）。PR の「未確認」欄でエミュレータの確認を依頼する | B1 |
| B1 の段階で、0 件や失敗の扱いが無い | 途中経過で見出しだけの CSV が共有される | 画面は結果を消すだけにして、アプリは落とさない（C3 の `interim_in_U1`）。同じ PR の中で B3 が直す | B1〜B3 |
| CSV の書式の漏れ（エスケープ、未入力、表示名） | 受け取った表が崩れる | テストを先に書き、境界値を並べる | B2 |
| `AnalyticsViewModel.kt` の変更が B1〜B3 にまたがる | 変更が重なって読みにくくなる | 直列で進め、Bolt ごとにコミットを分ける | B1〜B3 |
| 値の先頭が `=` などで、表計算ソフトが式として解釈する | 自分の記録を自分で開く用途なので小さい | 要件の段階でリスクとして受け入れ済み。値は変えない | B2 |

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/delivery-planning/delivery-planning-questions.md`（[Q1]〜[Q5]）
- 依存: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work-dependency.md`
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`
- ストーリーと画面: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/mockups.md`
- 部品: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`
