<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-06T01:44:52Z — 質問票は作らなかった; 仕組み（同じアプリ内の Kotlin 呼び出し）・持ち主・失敗時の振る舞いは Domain Design と Units Generation で決まっており、新たに人が決める選択が無かったため。
- 2026-12-06T01:44:52Z — Units Generation のレビューで受け入れたリスク R-01・R-02・R-03・R-05 を、約束の形（onExportResultHandled を U1 に置く、Snackbar の配線を U1 に置く、U1 の暫定の振る舞い、PracticeLogCsv の入口の型）としてここで固定した。

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
