<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-06T02:05:24Z — authority はコード側で packageName から作り、Manifest の ${applicationId} と同じ値にそろえた。debug と release で applicationId が変わっても食い違わないため。

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-06T02:05:24Z — 質問票は作らなかった; 要件が具体的で、選ぶ余地のある設計の選択が無かったため。ui 種別のため scalability・reliability・observability の文書は作らない。

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-06T02:05:24Z — ファイル名の / と .. を Exporter でも拒否する多重の防御を足した。呼び出し元が日付から作るので通常は不要だが、検査のコストは小さい。

- 2026-12-06T02:07:00Z — レビュー（READY、Minor 4）を反映した: 二重開始は compareAndSet で防ぐ、ファイル名は許可リストと正規化パスで確かめる、共有 Intent の組み立てを切り出して Robolectric で確かめる、Exporter 内側の Dispatchers.IO を固定にする理由を書いた。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
