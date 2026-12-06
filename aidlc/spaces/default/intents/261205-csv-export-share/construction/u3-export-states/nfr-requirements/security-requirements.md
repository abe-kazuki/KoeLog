# Security Requirements — U3 u3-export-states

| ID | 要件 | 確かめ方 |
|---|---|---|
| NFR3.7 | 失敗しても保存済みの記録は変わらない。書き出しは DB を読むだけ（U1 のまま） | ViewModel のテスト: 例外で `Failed` になったあと、偽の Repository に書き込みの呼び出しが無いこと（AC3.2.3） |
| NFR5.5 | 古い CSV の掃除で消すのは、`exports/` の直下にある、今書いたものとは別の `.csv` の普通のファイルだけ。フォルダ・シンボリックリンク・`exports/` の外には触らない | Robolectric のテスト: `.csv` 以外のファイルとサブフォルダ（名前が `.csv` で終わるフォルダを含む）が残る、不正なファイル名では何も消えない。シンボリックリンクは `isFile` と正規化パスの確認で除くことをコードレビューで確かめる（Robolectric で作りにくいため） |
| NFR5.6 | 全練習記録の写しをキャッシュに溜めない。書き出しのあと `exports/` に残るのは、ふつうは最新の 1 つだけ | Robolectric のテスト: 前の日付の CSV が消え、新しい 1 つだけ残る |
| NFR5.7 | 書き込みに失敗したときは何も消さない（前の CSV が残る）。消せなかったファイルがあっても書き出しは成功にし、`Log.w` に残す | 書き込み失敗: Robolectric のテストで、今日のファイル名のパスにフォルダを置いて書き込みを失敗させ、前の日付の CSV が残ることを確かめる。消すのに失敗したときとそのログはテストせず、コードレビューで確かめる |
| NFR3.8 | 失敗の原因はログ（`Log.w`）にだけ残し、Snackbar には出さない。ログに CSV の中身（記録の内容）を出さない | コードレビュー: ログを出す 3 か所（ViewModel の `Failed`、画面の共有シートの起動、Exporter の掃除）で、渡すのは例外とファイル名だけ |

## Sources

- 仕様: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md`（UC3、UC4、Q1 の回答 A）
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（NFR3、NFR5）
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C2）
