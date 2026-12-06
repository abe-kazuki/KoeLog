<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-05T17:23:51Z — 共同作業者（デザイナー・開発者・品質担当）は呼ばず、プロダクト担当が単独で書いた; この計画では共同作業者の設定が off のため。

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-05T17:23:51Z — 要件段階の Minor 指摘 R-02（記録なしの知らせ方）は、ストーリーで Snackbar と前提を置いて埋めた; FR6.4 と揃えるのが自然で、後から 1 か所で変えられるため。R-01（数式の扱い）は承認時に受け入れたリスクとして前提に残した。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
