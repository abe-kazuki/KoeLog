# Code Generation Plan — 履歴の単語検索とアクセント型での絞り込み（Issue #9）

## Summary

- Builds: 履歴の検索ボックスでメモに加えて単語にも当たるようにし、アクセント型チップ（4 分類・1 つ選択）で絞り込めるようにする。`%` `_` は文字として扱う。履歴の取得は条件をまとめた 1 本のクエリにする
- Touches: `data/model/AccentGroup.kt`・`LikeEscape.kt`・`SessionFilter.kt`（新規）、`PracticeSessionDao.kt`、`PracticeSessionRepository(Impl).kt`、`ui/history/HistoryViewModel.kt`・`HistoryScreen.kt`、テスト 5 ファイル、`README.md`
- Tests: ユニットテスト約 22 件（純粋関数 9・Room/Robolectric のクエリ 8・ViewModel 5）。既存のテストはすべて通り続ける

## 前提と方針

- 入力: `inception/requirements-analysis/requirements.md`（FR1〜FR4、NFR1〜NFR4）と `codekb/KoeLog/`。express スコープのため、Units・機能設計の成果物は無い（ゼロ Unit で 1 回だけ作る）
- DB スキーマは変えない（NFR2）。テーブル・列・索引は増やさず、`@Database(version = 3)` のまま。そのため `Migrations.kt` には触れない
- テストの順序は Testing Contract（custom）に従う: Android に依存しない純粋関数はテストを先に書いて失敗を確かめてから実装し、それ以外の層（DAO・Repository・ViewModel）は実装してから同じコミットでテストを書いて実行する
- Composable のテストと instrumented test は書かない。画面の確認点は PR の「未確認」欄に書く
- `README.md` は元からある本人のファイルだが、CLAUDE.md と project.md の「機能を追加・変更したら、同じコミットで README の構成図・設計判断・画面構成を更新する」に従って、Step 4・Step 5 のコミットで更新する
- ブランチ: 最新の `origin/main` から `feature/history-search-filter` を切る。コミットは段階ごとに `Add:` / `Update:` + 日本語の要約 + 本文に「何を・なぜ」
- `aidlc/` 配下の記録ファイルは、このブランチの機能コミットには入れない（#27 / #28 と同じく、記録は別に扱う）

## Steps

### Step 1: 作業ブランチと実行環境の確認
- [x] `git fetch origin` のあと、`origin/main` から `feature/history-search-filter` を切る（`aidlc/` の未コミットの変更は作業ツリーにそのまま残す）
- [x] テストの実行コマンド（`unit-test-instructions.md` の「事前確認」）が今のテストで `BUILD SUCCESSFUL` になることを確かめる（変更前の基準）

### Step 2: 純粋関数のテストを先に書き、失敗を確かめる（FR2.1, FR2.2, FR4.1, FR4.2）
- [x] `app/src/test/java/com/abekazuki/koelog/data/model/AccentGroupTest.kt` を作る
  - `` `平板型は0型だけを含む` ``、`` `頭高型は1型だけを含む` ``、`` `中高型は2型から5型をまとめて含む` ``、`` `尾高型はコードがマイナス1の尾高型だけを含む` ``、`` `どのアクセント型もちょうど1つの分類に属する` ``
- [x] `app/src/test/java/com/abekazuki/koelog/data/model/LikeEscapeTest.kt` を作る
  - `` `記号を含まない検索語はそのまま返す` ``、`` `パーセントはエスケープする` ``、`` `アンダースコアはエスケープする` ``、`` `エスケープ文字のバックスラッシュ自体もエスケープする` ``
- [x] 実装がまだ無い状態でテストを実行し、コンパイルエラーで失敗することを確かめる（失敗の出力を記録する）

### Step 3: 純粋関数を実装してテストを通す（FR2.1, FR2.2, FR4.1, FR4.2）
- [x] `app/src/main/java/com/abekazuki/koelog/data/model/AccentGroup.kt`: `enum class AccentGroup(val label: String, val types: Set<AccentType>)` — `HEIBAN("平板型")`・`ATAMADAKA("頭高型")`・`NAKADAKA("中高型")`（`NAKADAKA_2`〜`NAKADAKA_5`）・`ODAKA("尾高型")`。DB のコードは持たせない（コードへの変換は Repository だけが行う、NFR4）
- [x] `app/src/main/java/com/abekazuki/koelog/data/model/LikeEscape.kt`: `object LikeEscape { const val ESCAPE_CHAR = '\\'; fun escape(keyword: String): String }` — `\` を先に、続けて `%`・`_` の前に `\` を付ける。KDoc に「SQL の `ESCAPE '\'` と組で使う」理由を書く
- [x] Step 2 のテストが通ることを確かめる
- [x] コミット: `Add: アクセント型の分類と、LIKE 検索語のエスケープを純粋関数で追加`

### Step 4: 条件をまとめた 1 本のクエリに置き換え、単語も検索対象にする（FR1.1〜FR1.4, FR3.1〜FR3.5, FR4.1, NFR1, NFR2, NFR4）
- [x] `app/src/main/java/com/abekazuki/koelog/data/model/SessionFilter.kt`: `data class SessionFilter(val keyword: String = "", val accentGroup: AccentGroup? = null, val from: LocalDate? = null, val to: LocalDate? = null)`。空白だけの検索語は「検索語なし」として扱う（FR1.4）
- [x] `PracticeSessionDao.kt`: `search`・`getBetweenWithDetails`・`searchBetween` の 3 本を、1 本の `getFilteredWithDetails(keyword: String?, filterByAccent: Boolean, accentCodes: List<Int>, from: LocalDate?, to: LocalDate?)` に置き換える（`@Transaction` + Relation のまま）
  - 検索語: `:keyword IS NULL OR warmupMemo LIKE '%' || :keyword || '%' ESCAPE '\' OR readingMemo LIKE ... ESCAPE '\' OR EXISTS (SELECT 1 FROM mistakes WHERE mistakes.sessionId = practice_sessions.id AND mistakes.word LIKE ... ESCAPE '\')`。`EXISTS` を使い、間違いが複数あっても同じセッションを 2 回返さない（FR1.3）
  - アクセント型: `:filterByAccent = 0 OR EXISTS (SELECT 1 FROM mistakes WHERE mistakes.sessionId = practice_sessions.id AND mistakes.correctAccentCode IN (:accentCodes))`（FR2.3, FR2.5）。この Step ではまだ ViewModel から使わない
  - 期間: `(:from IS NULL OR date >= :from) AND (:to IS NULL OR date <= :to)`
  - 並び: `ORDER BY date DESC, createdAt DESC`（FR3.2）
  - `getAllWithDetails()` は CSV 書き出しが使うので残す
- [x] `PracticeSessionRepository` / `PracticeSessionRepositoryImpl`: `searchSessions`・`getSessionsBetween`・`searchSessionsBetween` を `getFilteredSessions(filter: SessionFilter)` 1 本に置き換える。Impl で、検索語を `trim` せずに空白だけかを判定し、`LikeEscape.escape()` を通す。`AccentGroup` の `types` を `AccentType.code` の一覧に変える処理も Impl だけで行う
- [x] `HistoryViewModel`: 4 分岐の `when` をやめ、`SessionFilter` を作って `getFilteredSessions` を呼ぶ。検索語の 200ms の debounce と、期間のすぐの反映は今と同じ（FR3.4）
- [x] テスト（実装のあと、同じコミットで）:
  - `PracticeSessionRepositoryImplTest.kt`（Robolectric + メモリ上の Room）に追加: `` `検索語がアクセント間違いの単語に部分一致するとセッションが見つかる` ``、`` `検索語はメモにも今までどおり当たる` ``、`` `同じセッションの複数の単語が当たっても1回だけ返す` ``、`` `検索語と期間はANDで絞り込む` ``、`` `パーセントとアンダースコアは文字として検索する` ``、`` `バックスラッシュを含む検索語も文字として検索する` ``
  - 既存の `getSessionsBetween` を使うテスト（216 行目付近）を `getFilteredSessions` に書き換える
  - `RecordViewModelTest.kt`・`AnalyticsViewModelTest.kt` の偽の Repository を、新しいインターフェースに合わせて直す
- [x] `README.md`: 「データの流れ」・「設計判断」に、履歴の取得を `SessionFilter` で 1 本のクエリにした理由（条件が増えても組み合わせごとのメソッドが倍々に増えない）と、`LIKE` のエスケープを追加。「画面構成」の履歴の行を「気づき・課題・単語のキーワード検索」に直す。構成図に新しいファイルを足す
- [x] コミット: `Update: 履歴の検索を1本のクエリにまとめ、アクセント間違いの単語も検索できるようにする`

### Step 5: アクセント型チップを足す（FR2.1〜FR2.5, FR3.1, FR3.3, FR3.4, NFR4）
- [x] `HistoryViewModel`: `accentGroup: StateFlow<AccentGroup?>` と `toggleAccentGroup(group: AccentGroup)`（同じものを押すと解除、別のものを押すと切り替え、FR2.4）。チップはすぐ反映する（debounce しない）
- [x] `HistoryScreen`: 期間チップの行の下に、`AccentGroup.entries` の `FilterChip` を 4 つ並べる。検索ボックスのラベルを「気づき・課題・単語を検索」にする。0 件の表示は、検索語があるかアクセント型を選んでいるときに「見つかりませんでした」（FR3.3）。UI は型コードを使わず `AccentGroup` だけを扱う
- [x] テスト（実装のあと、同じコミットで）:
  - `PracticeSessionRepositoryImplTest.kt` に追加: `` `正しいアクセント型が選んだ分類に入るセッションだけを返す` ``（間違えた型では当たらないことも含む）、`` `アクセント型と期間はANDで絞り込む` ``
  - `app/src/test/java/com/abekazuki/koelog/ui/history/HistoryViewModelTest.kt` を新しく作る（`kotlinx-coroutines-test` と、`PracticeSessionRepository` を実装した偽物）: `` `何も絞り込まないときは条件なしで取得する` ``、`` `検索語と期間とアクセント型をまとめて1つの条件にする` ``、`` `同じアクセント型をもう一度押すと解除する` ``、`` `別のアクセント型を押すと選択が切り替わる` ``、`` `空白だけの検索語は検索語なしとして扱う` ``
- [x] `README.md`: 「設計判断」にアクセント型の絞り込みの決定（正しい型で判定・4 分類・1 つだけ選択・検索語や期間とは AND・セッション単位で判定）と理由を追加し、「画面構成」の履歴の行にアクセント型チップを足す
- [x] コミット: `Add: 履歴画面にアクセント型での絞り込みチップを追加`

### Step 6: 全体の確認
- [x] `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug --console=plain` を実行し、出力に `BUILD SUCCESSFUL` が出ることを確かめる（パイプしない）
- [x] `git log origin/main..HEAD` で、Step 3〜5 の 3 コミットだけが入っていることを確かめる
- [x] PR の「未確認」欄に書く点をまとめる: チップ 2 行の見た目と収まり、チップの選択・解除の操作、検索ボックスの新しいラベル、0 件のときの文言

## 要件と手順の対応

| 要件 | 手順 |
|---|---|
| FR1.1〜FR1.4 | Step 4 |
| FR2.1, FR2.2 | Step 2, 3, 5 |
| FR2.3〜FR2.5 | Step 4（クエリ）, Step 5 |
| FR3.1〜FR3.5 | Step 4, 5 |
| FR4.1, FR4.2 | Step 2, 3, 4 |
| NFR1 | Step 4（SQL で絞る） |
| NFR2 | 全体（スキーマ変更なし） |
| NFR3 | Step 2〜5 のテスト、Step 6 |
| NFR4 | Step 3, 4, 5 |

## Testing Contract

```json
{
  "version": 1,
  "methodology": "custom",
  "source": "team",
  "ordering": "Android に依存しない純粋関数（CSV の組み立てやカンマ・改行・ダブルクォートのエスケープなどの計算）はテストを先に書いて失敗を確かめてから実装し、それ以外の層（ファイル書き出し・共有・ViewModel・Repository）は実装してから同じコミットでテストを書いて実行する。",
  "scope": "express",
  "test_strategy": "minimal",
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
    "strategy": "minimal",
    "strategy_volume": [
      "One verifiable test per requirement at the narrowest effective level.",
      "At least one happy-path unit test per component.",
      "Unit tests are the default; a bugfix/security scope floor may require an integration or E2E regression when that is the narrowest level that reproduces the defect."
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
  "input_sha256": "sha256:11eda07152078bdef8b1eb44dfa621f0bd2f8b2a627324cfe41378160cb61d4a",
  "contract_sha256": "sha256:abad13065ba8873f7f0d1f9e07631b775f0c7269bda89d1f7ce767482c9a7f4b"
}
```
