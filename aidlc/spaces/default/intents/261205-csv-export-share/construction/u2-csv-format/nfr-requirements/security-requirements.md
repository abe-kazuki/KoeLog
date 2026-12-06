# Security Requirements — U2 u2-csv-format

U2 は `PracticeLogCsv.build()` の中身（純粋関数）だけを担当する。ファイル・権限・共有の守りは U1（`FileProvider` の公開範囲、読み取りだけの許可）が受け持つ。ここでは、CSV に何を書くか・何を書かないかと、値の扱いを決める。

| ID | 要件 | 確かめ方 |
|---|---|---|
| NFR3.2 | DB を読まず、書かない。入力は呼び出し側が渡したセッションの一覧だけで、入力の値も変えない（並べ替えは新しい一覧で行う） | 関数は `PracticeSession` の一覧を受け取って文字列を返すだけで、Repository や Android の型に触れない。テストで、呼んだあとも入力の一覧の順が変わっていないことを確かめる |
| NFR3.3 | 内部の値（ID、`createdAt`）を CSV に書かない。並び順を決めるためだけに使う | AC2.2.6 のテスト: ID に `987654`、作成日時に `2001-02-03T04:05:06` のような目立つ値を入れ、どの行もセルが 14 で、それらの文字列が出力に出てこないことを確かめる |
| NFR3.4 | 列がずれて別の列の値に見えることがないよう、カンマ・ダブルクォート・CR・LF を含むセルは必ず RFC 4180 で囲む。すべての列に同じ規則を使う | AC2.4.1〜AC2.4.5 のテスト（BR4.1） |
| NFR3.5 | 数式に見える値（`=`・`+`・`-`・`@` で始まるセル）は加工しない | 前提として受け入れるリスク（人の確認が要る）。値を入力するのは本人だけだが、メモには他所から貼り付けた文字列が入りうるし、開くのは受け取った講師などのこともある。それでも加工すると値が変わり FR5.4（そのまま残す）に反するため、今回は加工しない。再検討の条件: 本人以外が入力した値を書き出すようになったとき、または受け取った人から数式の実行について指摘があったとき（functional-spec.md の前提） |
| NFR3.6 | 例外を投げず、端末の言語や地域の設定に左右されない書き方にする（日付は固定の書式、数値は 10 進の数字） | テスト: 空文字・改行・BPM 0 などを含む入力で例外にならない。日付と数値の文字列を固定値で比べる |

詳細 ID は U1 と重ならないよう、U1 が使った番号の続きから付けている（U1 の詳細 ID は `construction/u1-export-skeleton/nfr-requirements/` を参照）。

## Sources

- 規則: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u2-csv-format/functional-design/rules.md`（BR1.7、BR3.5、BR4.1）
- 仕様: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u2-csv-format/functional-design/functional-spec.md`
- 要件と約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（NFR1〜NFR5、FR5）、`aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C1、C6）

## 脅威の見直し

- **受け取った人の表が崩れる**（メモの中のカンマや改行）: NFR3.4 で防ぐ。
- **数式の実行**（CSV インジェクション）: NFR3.5 で受け入れる。本人の記録だけが入り、他人が入力した値は入らない。
- **記録の外への持ち出し**: 何をいつ誰に送るかは、本人が共有シートで選ぶ。U2 はファイルを作らない。キャッシュに残るファイルの扱いは U3 で決める（U1 レビューの指摘）。
