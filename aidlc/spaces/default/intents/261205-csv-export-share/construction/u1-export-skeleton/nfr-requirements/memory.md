<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-06T02:03:17Z — 応答性は処理時間の数値ではなく「メインスレッドを止めない」というテストできる条件で決めた。個人の記録で件数が少なく、数値の目標は測る仕組みも無いため。

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-06T02:03:17Z — 質問票は作らなかった; NFR1〜NFR5 は要件の段階で具体的に決まっており、ui 種別のため scalability・reliability・observability の文書も対象外。

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-06T02:05:00Z — レビュー（READY、Major 1・Minor 4）を反映した。NFR2.1 の確かめ方を、実行時の例外ではなくテスト用ディスパッチャでの確認に変えた。読み出しも ioDispatcher の中に入れる（Room の Flow はメインスレッドで呼んでも例外にならないため）。メモリの見込み、キャッシュの消去や上書きのリスク、NFR4.2（U1 と U2 の分担）も追記した。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
