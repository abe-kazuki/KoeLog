<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-06T02:01:22Z — Contract Design レビューの R-01（結果の型の置き場所）は ExportResult の入れ子に、R-02（キャンセル）は失敗にせずそのまま伝える形に決めた。どちらも表示される意味を変えない実装の細部のため、質問せずに決めた。

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-06T02:01:22Z — 質問票は作らなかった; U1 の振る舞いは Contract Design の C1〜C5 と画面案で決まっており、人が決める新しい選択が無かったため。
- 2026-12-06T02:01:22Z — unit-of-work.md では onExportResultHandled() が U3 の担当だが、Contract Design の C3 に従って U1 に置いた（Units Generation レビュー R-01 への対処）。

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-06T02:01:22Z — レビュー（READY、Major 1・Minor 5）の指摘を設計に反映した: ioDispatcher を既定値付きで注入、開始時に前の結果を消す、ClipData を付ける、CancellationException を投げ直す、FakeRepository を切り出す、既存の画面は Column + verticalScroll。C3 のコンストラクタに引数が 1 つ増えるが、既定値があるので呼び出し側は変わらない。

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-06T02:01:22Z — 共有シートを開けない（受け取れるアプリが無い）ときの扱いを、U3 で失敗の Snackbar にそろえるか決める。
