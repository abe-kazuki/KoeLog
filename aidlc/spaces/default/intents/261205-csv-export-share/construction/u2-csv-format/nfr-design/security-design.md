# Security Design — U2 u2-csv-format

U2 は純粋関数 `PracticeLogCsv.build()` の中身だけを作る。守りは「何を書くか」「セルの境目を崩さないか」「どんな入力でも止まらないか」の 3 点に絞る。ファイルと共有の守りは U1 のまま変えない。

## 設計

| ID | 設計 | 確かめ方（`PracticeLogCsvTest`） |
|---|---|---|
| NFR3.2 | 入力の一覧は読むだけ。並べ替えは `sortedWith`（新しい一覧を返す）で行い、受け取った一覧や要素を変えない。関数が触るのは `data/model` の型と `java.time` だけ | 順の乱れた入力（子の種目記録・間違いも ID の逆順）を作り、呼ぶ前に `toList()` で一覧とそれぞれの子の一覧を写しておき、呼んだあとに順まで含めて写しと等しいこと |
| NFR3.3 | 行を作る処理は、14 列を見出しと同じ順に並べた固定の列リストから値を取り出す。ID と `createdAt` は並べ替えの比較にだけ渡し、列リストには入れない | ID に `987654`、作成日時に `2001-02-03T04:05:06` を入れ、出力にこれらの文字列が無く、どの行もセルが 14 であること |
| NFR3.4 | セルを書く前に、すべての値を 1 つの関数（例: `escape(value)`）に通す。値に `,` `"` CR LF のどれかがあれば `"` で囲み、中の `"` を `""` にする。見出しも同じ関数に通す（今の見出しは囲まれない） | AC2.4.1〜AC2.4.5 の 5 件と、CR だけ・CRLF・LF の改行をそれぞれ含むメモ |
| NFR3.5 | 数式に見える値には何もしない（加工する分岐を作らない） | `=SUM(A1)` のメモがそのまま書かれること（今の決まりを固定するテスト。方針を変えるときに気づける） |
| NFR3.6 | 日付は `DateTimeFormatter.ISO_LOCAL_DATE`、数値は `Int.toString()` で書き、ロケールを使う書式（`String.format` など）を使わない。`null` は空文字にし、`!!` や `first()` のような例外になりうる呼び出しを使わない | 空文字・改行・BPM 0 を含む入力で例外にならず、日付と数値が固定の文字列と一致すること |

```text
// 例（実装の形の目安）
fun escape(v: String): String =
    if (v.any { it == ',' || it == '"' || it == '\r' || it == '\n' })
        "\"" + v.replace("\"", "\"\"") + "\""
    else v
```

## Sources

- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u2-csv-format/nfr-requirements/security-requirements.md`、`aidlc/spaces/default/intents/261205-csv-export-share/construction/u2-csv-format/nfr-requirements/tech-stack-decisions.md`
- 仕様: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u2-csv-format/functional-design/functional-spec.md`
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C1、C6）
