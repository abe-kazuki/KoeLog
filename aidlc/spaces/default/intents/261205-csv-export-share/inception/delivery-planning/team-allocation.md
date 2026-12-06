# Team Allocation — 練習ログの CSV エクスポートと共有

**Bolt** は、選んだ Unit を設計からコードまで通し、動くものが残るところまで進める 1 周のこと。**mob** は、1 つの Bolt を一緒に作る顔ぶれのこと。今回はチームを組む段階（Team Formation）を通らない進め方（classic）なので、すべての Bolt を AI の開発担当（`aidlc-developer-agent`）が作り、本人が承認と実機確認を受け持つ。チームは 1 つだけなので、複数チームの調整表（Program Board）は作らない。

| Bolt | Unit | 作る人 | 本人が受け持つこと |
|---|---|---|---|
| B1 | U1 `u1-export-skeleton` | `aidlc-developer-agent` | コードの計画の承認、薄い版の確認の承認、エミュレータで共有シートが開くことの確認 |
| B2 | U2 `u2-csv-format` | `aidlc-developer-agent` | コードの計画の承認、Unit の完了の承認 |
| B3 | U3 `u3-export-states` | `aidlc-developer-agent` | コードの計画の承認、Unit の完了の承認、エミュレータで 0 件・書き出し中の見た目の確認 |

- 3 つの Bolt は 1 つずつ順に進める（`delivery-planning-questions.md` [Q5]）。同じ作業ブランチに積むので、作業フォルダを分けない。
- PR 前の点検は、レビュー専用のサブエージェント `koelog-reviewer` で行う（`aidlc/spaces/default/memory/team.md`）。

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/delivery-planning/delivery-planning-questions.md`（[Q1]、[Q3]、[Q5]）
- Bolt: `aidlc/spaces/default/intents/261205-csv-export-share/inception/delivery-planning/bolt-plan.md`
- Unit: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work.md`
- チームの決まり: `aidlc/spaces/default/intents/261205-csv-export-share/inception/practices-discovery/team-practices.md`
- 進め方が classic なので Team Formation は通っていない [scope]
