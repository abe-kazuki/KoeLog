<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-06T02:46:00Z — U2 は既存の PracticeLogCsv の中身を置き換えるだけなので、新しい部品は作らず、関数の中の役割（並べ替え・行・escape・つなぐ）を書いた。

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-06T02:46:00Z — NFR Requirements の注記に U1 の詳細 ID を並べていたため、追跡の表に U1 の ID が紛れ込んだ。注記を ID を書かない形に直し、表は U2 の ID だけにした。

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-06T02:46:00Z — 数式に見える値をそのまま書く今の決まりを、テストで固定する。方針を変えるときに必ず気づけるようにするため。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
