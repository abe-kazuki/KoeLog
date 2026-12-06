# Code Generation Plan — U2 u2-csv-format（CSV の中身）

## Summary

- Builds: `PracticeLogCsv.build()` の中身を、14 列・1 件 1 行・RFC 4180 のエスケープ・CRLF・BOM の CSV に置き換える（入口の形と `fileName()` は変えない）
- Touches: `app/src/main/java/com/abekazuki/koelog/data/model/PracticeLogCsv.kt`・`app/src/test/java/com/abekazuki/koelog/data/model/PracticeLogCsvTest.kt`・`README.md`
- Tests: `PracticeLogCsvTest` を書き換えて約 30 件（受け入れ基準 AC2.1.1〜AC2.4.5 と境界値。`fileName()` の 1 件は残す）

実装するストーリー: US2.1（AC2.1.1・AC2.1.2。AC2.1.3 は Excel で人が確かめる）、US2.2（AC2.2.1〜AC2.2.7）、US2.3（AC2.3.1〜AC2.3.4）、US2.4（AC2.4.1〜AC2.4.5）。設計: `functional-design/functional-spec.md`・`rules.md`（BR1.1〜BR4.3）・`entities.md`、`nfr-design/security-design.md`・`logical-components.md`、約束 C1・C6。

テストの進め方は Testing Contract（methodology: custom）に従う: この Unit は Android に依存しない純粋関数だけなので、すべてテストを先に書き、失敗を確かめてから実装する。

## Steps

- [x] **Step 1: ブランチを確かめる** — `feature/csv-export` の上にいて、`git log origin/main..HEAD` が U1 の 2 コミット（`6d8c9ed`・`d856473`）だけであることを確かめる。（全体）
- [x] **Step 2: テストの実行環境を確かめる** — 既存の JUnit4 のまま。`unit-test-instructions.md` の Unit 用コマンドで、今の `PracticeLogCsvTest`（5 件）が通ることを確かめる。設定ファイルの変更は無い。
- [x] **Step 3: テストを先に書く（Red）** — `PracticeLogCsvTest.kt` を書き換える。U1 の最小版のテスト（見出し「日付」の 1 列）4 件は消し、`fileName()` のテストは残す。日本語のバッククォート名で、次を 1 件以上ずつ書く:
  - 書式: BOM で始まる（AC2.1.1）/ 行の区切りがすべて CRLF で最後の行の後にも CRLF（AC2.1.2）/ 見出しが 14 列の決まった名前と順（AC2.2.1）/ 0 件は BOM + 見出し + CRLF だけ（AC2.2.7）
  - 行: 種目 2 件と間違い 1 件で 3 行、種類が「種目」「種目」「間違い」、どれも同じ日付とセッションのメモ（AC2.2.2）/ 種目の行の間違いの列と、間違いの行の種目の列が空（AC2.2.3）/ 子が無いと「メモのみ」の 1 行で日付と 2 つのメモだけ（AC2.2.4）/ どの行もセルが 14 で、ID `987654` や作成日時 `2001-02-03T04:05:06` が出てこない（AC2.2.6、NFR3.3）
  - 並び: 日付の古い順で `2026-12-05` の形（AC2.2.5）/ 同じ日は作成日時の古い順 / 日付と作成日時が同じなら ID の小さい順 / キーがすべて同じなら入力の順を保つ / セッション内の種目記録と間違いはそれぞれ ID の小さい順（入力は逆順）
  - 値: アクセントが「平板型（0型）」「頭高型（1型）」（AC2.3.1）/ 崩れた音がカ行・サ行で「カ行・サ行」、無ければ空（AC2.3.2）/ 崩れた音の入力順が逆でも重複があっても「カ行・サ行」/ BPM と 3 つの評価が未入力なら 4 セルとも空（AC2.3.3）/ BPM 120・母音 4 で `120` と `4`（AC2.3.4）/ BPM 0 は `0`
  - エスケープ: `a,b` → `"a,b"`（AC2.4.1）/ `彼は"はい"と言った` → `"彼は""はい""と言った"`（AC2.4.2）/ LF・CRLF・CR だけの改行を含むメモが改行を残したまま囲まれる（AC2.4.3）/ `速く、正確に` は囲まれない（AC2.4.4）/ 種目名と単語のカンマも囲まれる（AC2.4.5）/ `=SUM(A1)` のメモはそのまま（NFR3.5）
  - 守り: 呼ぶ前に写した入力（一覧と子の一覧）と、呼んだあとの入力が順まで等しい（NFR3.2）/ 空文字のメモ・空の種目名でも例外にならない（NFR3.6）/ 3,000 行になる入力で行数が合う（NFR2.5）

  Unit 用のコマンドで実行し、今の最小版では失敗する（`BUILD FAILED`）ことを確かめて、失敗の出力を記録する。
- [x] **Step 4: `PracticeLogCsv` を実装する（Green）** — `logical-components.md` の 4 つの役割で書く: `sortedWith(compareBy({ it.date }, { it.createdAt }, { it.id }))` で並べる → セッションごとに種目記録（ID 順）・間違い（ID 順）・メモのみの行を、固定の 14 列の順で作る → すべてのセルを 1 つの private な `escape()` に通す → 1 つの `StringBuilder` に CRLF でつなぎ、先頭に BOM。日付は `ISO_LOCAL_DATE`、数値は `toString()`、崩れた音は `KanaRow.entries.filter { it in weakSounds }` の表示名を「・」でつなぐ。入口の形、`fileName()`、KDoc の「なぜ」を保つ（U1 の「最小版」の説明は消す）。Step 3 のテストがすべて通ることを確かめる。（BR1.1〜BR4.3、NFR1.5・NFR2.5・NFR3.2〜3.6）
- [x] **Step 5: README を更新する** — 構成図の `PracticeLogCsv.kt` の説明と、画面構成の分析画面から「今は日付の1列だけの薄い版」を消す。設計判断の CSV の行に、14 列・1 件 1 行の明細形式・メモのみの行・RFC 4180 で必要なセルだけ囲む・数式に見える値は加工しない、を足す（`CLAUDE.md`「Git と PR」）。
- [x] **Step 6: ビルドとテスト、コミット** — Unit 用のコマンドと、`JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug --console=plain` を実行し、出力の `BUILD SUCCESSFUL` で判断する（パイプしない）。`AnalyticsViewModelTest` を含む既存のテストがすべて通ることを確かめる。通ったら `Add: CSV を 14 列の明細形式にし、エスケープと並び順を要件どおりにする` でコミットする（本文に何を・なぜ）。`aidlc/` と `.claude/` はコミットしない。

## Assumptions

- Step 3: U1 の最小版のテストは消して置き換える（約束 C1 で、U1 の最小版のテストは U2 で書き換えてよいとしている）。
- Step 3: 3,000 行のテストは時間を測らず、ほかのテストと同じく数秒で通ることだけを見る（NFR2.5）。

## Testing Contract

```json
{
  "version": 1,
  "methodology": "custom",
  "source": "team",
  "ordering": "Android に依存しない純粋関数（CSV の組み立てやカンマ・改行・ダブルクォートのエスケープなどの計算）はテストを先に書いて失敗を確かめてから実装し、それ以外の層（ファイル書き出し・共有・ViewModel・Repository）は実装してから同じコミットでテストを書いて実行する。",
  "scope": "classic",
  "test_strategy": "standard",
  "project_type": "brownfield",
  "applicable_notes": [
    {
      "layer": "org",
      "text": "We treat tests as a first-class deliverable in every Bolt. The specific\nmethodology (TDD, BDD, ATDD, or classic test-after) is affirmed at\npractices-discovery and recorded in `team.md` under this heading with explicit\n`Methodology` and `Ordering` fields; Code Generation resolves those fields\nindependently from coverage, tooling, and scope notes.\n\nWhen no posture has been affirmed, our default per scope is:\n- **Methodology**: test-after\n- **Ordering**: implement each applicable testable layer, then write and run\n  that layer's tests.\n- `mvp`, `enterprise`, `feature`, `infra` add an 80% line-coverage\n  floor and CI execution before merge.\n- `bugfix`, `security-patch` add a targeted regression for the specific\n  bug/vulnerability and require the existing suite to remain green.\n- `express` uses the Minimal strategy: requirement-driven unit tests (one per\n  requirement, with a happy-path floor per component); existing tests remain\n  green.\n- `poc`, `refactor`, `workshop`, `classic` add no extra new-test floor and require the\n  existing suite to remain green.\n\nThe active `Test Strategy` still applies in every scope and determines test\nvolume/types. Scope floors are additive; they never reduce or replace the\nselected strategy.\n\nBuild and Test verifies defined coverage floors and affirmed quality targets;\nthey may not be weakened to make a step pass.\n\nAffirm a stricter posture in `team.md` if the team commits to one."
    },
    {
      "layer": "team",
      "text": "- **Methodology**: custom\n- **Ordering**: Android に依存しない純粋関数（CSV の組み立てやカンマ・改行・ダブルクォートのエスケープなどの計算）はテストを先に書いて失敗を確かめてから実装し、それ以外の層（ファイル書き出し・共有・ViewModel・Repository）は実装してから同じコミットでテストを書いて実行する。\n- **Methodology evidence**: これまでは実装とテストを同じコミットに入れる test-after だった（#25 の T2〜T5、#19、#20）。インタビュー Q3 で「計算の部分だけはテストを先に、ほかは後に」を選んだため、2 つの進め方を組み合わせる `custom` とした。エスケープのような境界の多い計算は、例を先に並べると漏れにくい。\n- テストは JUnit4 で `app/src/test/` に置き、テスト名は日本語のバッククォート名にする（例: `` `今日未練習でも昨日まで続いていれば連続は途切れない` ``）。\n- 計算ロジックは Room や Android に依存しない純粋関数に切り出し、境界値（空・同日に複数件・区切り文字や改行を含む値など）を押さえたユニットテストを書く。\n- DB に触る処理は、Robolectric で本物の Room（メモリ上の DB）を使ってテストする。ViewModel は `kotlinx-coroutines-test` と、Repository を実装した偽物（`FakeRepository`）でテストする。\n- ビルドとテストは `JAVA_HOME` に Android Studio 同梱の JDK を指定して `./gradlew testDebugUnitTest assembleDebug --console=plain` で行い、成否は出力の `BUILD SUCCESSFUL` で判断する。\n- カバレッジ: 数値の下限は設けず、計測もしない（インタビュー Q4）。新しい計算には境界値付きのユニットテストを書き、既存のテストはすべて通り続けることを条件にする。\n- 画面（Composable）のテストと instrumented test は書かない。UI を変えたら、PR の「未確認」欄にエミュレータで確かめてほしい点を書く。\n- CI は無い。PR 作成前の Hook がビルドとユニットテストを毎回実行し、通らなければ PR を作らせない。"
    }
  ],
  "obligations": {
    "strategy": "standard",
    "strategy_volume": [
      "Five to eight tests per component.",
      "Unit tests plus integration tests for key boundaries.",
      "Add E2E, performance, or security tests when requirements demand them."
    ],
    "scope_floor": [
      "Keep the existing test suite green.",
      "This scope adds no extra new-test floor beyond the selected test strategy."
    ],
    "combination_rule": "Apply every selected-strategy obligation and every scope-floor obligation; neither replaces the other, and a targeted scope regression may add the narrowest necessary test type beyond the strategy default."
  },
  "plan_profile": {
    "methodology": "custom",
    "runner_step": "Verify the existing test runner/configuration and record the exact unit-scoped command.",
    "runner_ready_before_first_test": true,
    "testable_layers": [
      "Data model / database behavior",
      "Repository / data access",
      "Business logic",
      "API / endpoint",
      "Frontend behavior"
    ],
    "steps": [
      "Project structure and production configuration skeleton.",
      "Verify the existing test runner/configuration and record the exact unit-scoped command.",
      "Custom ordering - Android に依存しない純粋関数（CSV の組み立てやカンマ・改行・ダブルクォートのエスケープなどの計算）はテストを先に書いて失敗を確かめてから実装し、それ以外の層（ファイル書き出し・共有・ViewModel・Repository）は実装してから同じコミットでテストを書いて実行する。",
      "Implementation and tests - preserve that exact ordering; do not convert it to layer-local TDD.",
      "Environment/build configuration.",
      "Documentation and traceability."
    ]
  },
  "input_sha256": "sha256:e0aad3d9ce65a42e572dd86f5e572e2103f101b28dfd2c5aeb48cee1195db4ce",
  "contract_sha256": "sha256:829d2c664c00a08cbed0e3639c6601e70fb694a0fb6ca05ccab23a86ab4a252b"
}
```
