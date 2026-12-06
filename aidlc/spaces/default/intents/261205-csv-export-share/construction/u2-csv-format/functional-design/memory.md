<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-06T02:39:32Z — 要件 FR3〜FR5 と約束 C6 で列・並び順・書式が決まっているため、人に聞く質問は無しにした。見出しの「メモのみ」行では明細のメモも空にする。

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-06T02:39:32Z — 崩れた音は入力順ではなく KanaRow の並び順で書き、重複は 1 回にした。同じ記録がいつも同じセルになるため（後から 1 か所で変えられる）。
- 2026-12-06T02:39:32Z — 数式に見える値（= などで始まるメモ）は加工しない。本人の記録を本人が送るもので、加工すると値が変わり FR5.4 に反するため。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
