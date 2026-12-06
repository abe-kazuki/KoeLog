<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-05T17:15:06Z — 並び順・「種類」列の文言・数式の扱い・ファイル名は質問せず前提として書いた; CLAUDE.md の「見た目の細部・後から 1 か所で直せる初期値」に当たるため。意味が変わる選択（形・範囲・値の表現・文字コード・置き場所）だけを Q1〜Q5 で聞いた。
- 2026-12-05T17:15:06Z — 崩れた音の複数値は「・」で 1 セルに連結; カンマ区切りにすると CSV の引用が必要になり読みにくいため。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
