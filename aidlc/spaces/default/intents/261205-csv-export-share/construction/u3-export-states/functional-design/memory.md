<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-06T03:00:00Z — 画面案・約束 C3/C4・ADR-004 で大半が決まっていたため、質問は古い CSV の扱い 1 つだけにした（回答 A: 書き出すたびに前のファイルを消す）。

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-06T03:00:00Z — Q1 の A により、U1 が持ち主の C2（CsvFileExporter）の振る舞いに「書く前に exports/ の前の .csv を消す」を足す。形は変えない。

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-06T03:00:00Z — Snackbar は待たずに出し始め、すぐ onExportResultHandled() を呼ぶ。待つと、その間に画面が作り直されたとき二重に出るため。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
