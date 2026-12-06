<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-05T17:28:17Z — ラフ案（wireframes / user-flow）が無いため、classic の想定どおりストーリーと要件から直接画面案を起こした。分析画面の空表示は「分析に使えるデータの有無」で決まり、記録の件数とは一致しないため、ボタンの振る舞いは書き出し時点の件数で決めると解釈した。
- 2026-12-05T17:28:17Z — 共有シートのキャンセルは何もしない扱いにした（ストーリーのレビューで R-04 として挙がった点を、画面の振る舞いとして前提に書いた）。

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
