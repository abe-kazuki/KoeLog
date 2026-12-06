# Business Rules — U2 u2-csv-format

下の YAML が正。出典は `requirements.md` の FR / NFR と、約束 C6（`contract-summary.md`）。

```yaml
rules:
  # BR1: 行の作り方
  - id: BR1.1
    statement: 見出し行は 14 列を決まった順・決まった名前で書く
    category: constraint
    applies_to: CSV の 1 行目
    trigger: build を呼んだとき（0 件でも）
    logic: いつも「日付, 種類, 種目名, BPM, 母音の明瞭さ, 子音の明瞭さ, 響き, 崩れた音, 単語, 正しいアクセント, 間違えたアクセント, 明細のメモ, ウォームアップ・滑舌メモ, 音読・気づきメモ」を書く
    violation: 起こりえない（固定の値）
    source: FR3.2
  - id: BR1.2
    statement: 種目記録 1 件を「種目」の 1 行にする
    category: calculation
    applies_to: DrillRecord
    trigger: セッションに種目記録があるとき
    logic: IF 種目記録 THEN 種類=種目、種目名〜崩れた音と明細のメモを埋め、単語〜間違えたアクセントは空
    violation: —
    source: FR3.3
  - id: BR1.3
    statement: 間違い 1 件を「間違い」の 1 行にする
    category: calculation
    applies_to: Mistake
    trigger: セッションに間違いがあるとき
    logic: IF 間違い THEN 種類=間違い、単語〜間違えたアクセントと明細のメモを埋め、種目名〜崩れた音は空
    violation: —
    source: FR3.4
  - id: BR1.4
    statement: 種目記録も間違いも無いセッションは「メモのみ」の 1 行にする
    category: calculation
    applies_to: PracticeSession
    trigger: 子が 0 件のセッション
    logic: IF 種目記録 0 件 AND 間違い 0 件 THEN 種類=メモのみ、日付と 2 つのセッションのメモだけを書き、ほかは空
    violation: —
    source: FR3.6
  - id: BR1.5
    statement: どの行にも親セッションの日付と 2 つのメモを繰り返す
    category: calculation
    applies_to: すべての明細の行
    trigger: 行を作るとき
    logic: 日付・ウォームアップ・滑舌メモ・音読・気づきメモの列に、親セッションの値をそのまま入れる
    violation: —
    source: FR3.5
  - id: BR1.6
    statement: 0 件の一覧では見出し行だけを返す
    category: constraint
    applies_to: build の入力が空のとき
    trigger: セッションが 0 件
    logic: IF 0 件 THEN BOM + 見出し行 + CRLF だけ。記録なしの知らせは画面側（U3）が決める
    violation: —
    source: FR3.1（AC2.2.7）
  - id: BR1.7
    statement: 作成日時と ID は列にしない
    category: policy
    applies_to: すべての行
    trigger: 行を作るとき
    logic: createdAt と id は並び順にだけ使い、セルに書かない
    violation: —
    source: FR4.5

  # BR2: 並び順
  - id: BR2.1
    statement: セッションは日付の古い順、同じ日は作成日時の古い順、それも同じなら ID の小さい順
    category: calculation
    applies_to: 入力のセッション一覧（並び順を問わない）
    trigger: build を呼んだとき
    logic: (date, createdAt, id) の昇順に並べてから行にする
    violation: —
    source: FR3.7、C6 order
  - id: BR2.2
    statement: セッションの中では種目の行を先に、間違いの行を後に、それぞれ ID の小さい順に並べる
    category: calculation
    applies_to: 1 つのセッションの子
    trigger: 行を作るとき
    logic: 種目記録を id 昇順 → 間違いを id 昇順
    violation: —
    source: FR3.7

  # BR3: 値の書き方
  - id: BR3.1
    statement: 日付は yyyy-MM-dd
    category: calculation
    applies_to: 日付の列
    trigger: 行を作るとき
    logic: 例 2026-12-05
    violation: —
    source: FR4.1
  - id: BR3.2
    statement: アクセント型はアプリの表示名で書く
    category: calculation
    applies_to: 正しいアクセント・間違えたアクセント
    trigger: 「間違い」の行
    logic: AccentType の表示名（例「平板型（0型）」「尾高型」）
    violation: —
    source: FR4.2
  - id: BR3.3
    statement: 崩れた音は行の表示名を「・」でつなぐ。無ければ空
    category: calculation
    applies_to: 崩れた音
    trigger: 「種目」の行
    logic: IF 崩れた音が 1 つ以上 THEN 五十音の行の決まった順（ア行 → ワ行）で表示名を「・」でつなぐ ELSE 空。同じ行が重複していても 1 回だけ書く
    violation: —
    source: FR4.3
  - id: BR3.4
    statement: BPM と 3 つの評価は数値で書き、未入力は空にする
    category: calculation
    applies_to: BPM・母音の明瞭さ・子音の明瞭さ・響き
    trigger: 「種目」の行
    logic: IF 値あり THEN 10 進の数字（例 120） ELSE 空。0 は「0」と書き、未入力とは区別する
    violation: —
    source: FR4.4
  - id: BR3.5
    statement: 文字の値は手を加えずにそのまま書く
    category: policy
    applies_to: 種目名・単語・すべてのメモ
    trigger: 行を作るとき
    logic: 前後の空白を削らず、改行も取り除かない。囲みと引用符の重ねは BR4.1 だけが行う
    violation: —
    source: FR5.4

  # BR4: 書式
  - id: BR4.1
    statement: カンマ・ダブルクォート・CR・LF を含むセルだけダブルクォートで囲み、中の " は "" にする
    category: calculation
    applies_to: すべてのセル（見出しを含む）
    trigger: セルを書くとき
    logic: IF 値に , または " または CR または LF を含む THEN "…" で囲み、中の " を "" に ELSE そのまま。読点（、）は対象外
    violation: —
    source: FR5.3、FR5.4
  - id: BR4.2
    statement: 行の区切りは CRLF で、最後の行の後にも CRLF を付ける
    category: constraint
    applies_to: CSV 全体
    trigger: 行を書くとき
    logic: 各行の後に CR LF。セルの中の改行（BR4.1 で囲んだもの）はそのまま残し、CRLF に直さない
    violation: —
    source: FR5.2
  - id: BR4.3
    statement: 先頭に UTF-8 の BOM を付ける
    category: constraint
    applies_to: CSV 全体
    trigger: build を呼んだとき
    logic: 文字列の先頭に U+FEFF。ファイルに UTF-8 で書くと EF BB BF になる（書き込みは U1 の CsvFileExporter）
    violation: —
    source: FR5.1
```

## まとめ

| ID | 内容 | 出典 |
|---|---|---|
| BR1.1 | 見出し 14 列は固定 | FR3.2 |
| BR1.2 | 種目記録 → 「種目」の行 | FR3.3 |
| BR1.3 | 間違い → 「間違い」の行 | FR3.4 |
| BR1.4 | 子が無い → 「メモのみ」の行 | FR3.6 |
| BR1.5 | 親の日付とメモを各行に繰り返す | FR3.5 |
| BR1.6 | 0 件は見出しだけ | FR3.1 |
| BR1.7 | 作成日時と ID は書かない | FR4.5 |
| BR2.1 | セッションは日付 → 作成日時 → ID の順 | FR3.7 |
| BR2.2 | セッション内は種目（ID 順）→ 間違い（ID 順） | FR3.7 |
| BR3.1 | 日付は yyyy-MM-dd | FR4.1 |
| BR3.2 | アクセントは表示名 | FR4.2 |
| BR3.3 | 崩れた音は表示名を「・」でつなぐ | FR4.3 |
| BR3.4 | 数値の未入力は空、0 は 0 | FR4.4 |
| BR3.5 | 文字の値は手を加えない | FR5.4 |
| BR4.1 | RFC 4180 の囲みと引用符の重ね | FR5.3 |
| BR4.2 | 行の区切りは CRLF | FR5.2 |
| BR4.3 | 先頭に BOM | FR5.1 |
