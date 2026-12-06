<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-06T02:50:00Z — U2 は純粋関数だけなので、Testing Contract（custom）のうち「テスト先行」の側だけが当たる。全テストを先に書いて失敗を確かめてから実装する。

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-06T02:50:00Z — テストは約 30 件で、Standard の目安（部品あたり 5〜8 件）より多い。受け入れ基準が 18 個あり、境界値をそれぞれ押さえるため。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-06T02:58:00Z — レビュー（READY、Minor 3）: 数式に見える値をそのまま書くリスクは、PR の説明と「未確認」欄に「受け入れたリスク」として書く。コードは直さない。
