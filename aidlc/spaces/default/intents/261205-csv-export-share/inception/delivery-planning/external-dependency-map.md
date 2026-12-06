# External Dependency Map — 練習ログの CSV エクスポートと共有

**Bolt** は、選んだ Unit を設計からコードまで通し、動くものが残るところまで進める 1 周のこと。ここでは、チームの外にあって Bolt を待たせうるもの（外部の API、データ、承認、他チームの引き渡し）を Bolt ごとに整理する。

今回の作業はアプリの中で完結する。外部の API や他チームの引き渡し、承認の待ち時間は無い（`delivery-planning-questions.md` の前提）。新しいライブラリも足さない（`FileProvider` は既存の `core-ktx` に含まれる）。

| 依存するもの | 持ち主 | 待ち時間 | 使う Bolt | 遅れたときの対応 |
|---|---|---|---|---|
| エミュレータか実機での確認（共有シートが開く、受け取ったアプリで CSV が開ける） | 本人 | 本人の都合（PR を作ったあと） | B1（B3 の見た目の確認も同時に） | PR の「未確認」欄に残し、確認が済むまでマージしない |
| 共有先のアプリ（Gmail、ドライブなど）が `text/csv` の添付を受け取れること | 各アプリ | なし（端末に入っているもの） | B1 | 受け取れるアプリが無い場合は、ファイル管理アプリやドライブで確かめる |

## Sources

- 計画: `aidlc/spaces/default/intents/261205-csv-export-share/inception/delivery-planning/bolt-plan.md`
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C5）
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`
- チームの決まり（画面はエージェントが確かめられない）: `aidlc/spaces/default/memory/team.md`
