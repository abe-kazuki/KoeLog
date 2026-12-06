<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-06T02:08:47Z — Testing Contract は custom: PracticeLogCsv（純粋関数）だけテスト先行、Exporter・ViewModel・共有 Intent は実装後に同じコミットでテスト。

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-06T02:08:47Z — Functional Design では FakeRepository を切り出すとしたが、計画では AnalyticsViewModelTest に専用の偽物を置くことにした。既存の偽物は保存の検証に特化しており、切り出すと既存テストに手を入れるため。計画の Assumptions に書いた。

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-06T02:22:00Z — 開発担当は、コンパイルを通すため配線を Step 8 の前に入れた。また Robolectric で FileProvider の static なキャッシュがテスト間で残るため、テストの @Before でリフレクションで空にした。後者は FileProvider の内部に依存するので、androidx.core を上げたときに壊れうる。

- 2026-12-06T02:30:00Z — レビュー（READY、Minor 3 件）のうち、共有シートの結果処理を finally に移す指摘だけをコミット d856473 で直した。例外の記録は U3 の「失敗の知らせ」で、exports/ の掃除は U2/U3 で扱う。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-06T02:30:00Z — cacheDir/exports/ に残る CSV（全練習記録）をいつ消すか。U2 か U3 の設計で決める（レビューの指摘 2）。
- 2026-12-06T02:30:00Z — ViewModel で Failed にした例外を記録するか。U3 で失敗の Snackbar を足すときに決める（レビューの指摘 1）。
