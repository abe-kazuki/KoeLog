# Team-Level Rules

> This team's affirmed practices and corrections. Loaded after `org.md` as
> strict-additive guidance.
> Populated by the practices-discovery affirmation gate. Edit at the gate,
> not directly.

## Way of Working

私たちは `main` を唯一の幹にして、変更ごとに短命な作業ブランチを切り、PR で `main` に squash マージする（GitHub Flow に近いトランクベース）。

- **Integration branch**: main
- 作業ブランチは必ず最新の `origin/main` から切る。PR を作る前に `git log origin/main..HEAD` で、意図したコミットだけが入っているかを確かめる。
- 1 つの機能は 1 本のブランチ・1 つの PR で出し、PR の中では段階（タスク）ごとにコミットを分ける。マージは squash で、`main` には機能ごとに `(#番号)` 付きの 1 コミットが残り、履歴は一直線になる。
- ブランチ名は `feature/<内容>`（例: `feature/session-edit`）。
- コミットメッセージは `Add:` / `Fix:` / `Update:` に日本語の要約を付け、本文に「何を・なぜ」を書く。
- 機能を追加・変更したら、同じコミットで README の構成図・設計判断・画面構成を更新する。
- `gh pr create` の前には `.claude/hooks/pre-pr-check.sh` が動き、`main` 上でないこと・未コミットの変更が無いこと・ビルドとユニットテストの成功を確かめてから、PR に入るコミットと変更ファイルを見せて一度止める。一覧を確認してから同じコマンドをもう一度実行する。
- PR 前の自己点検には、レビュー専用のサブエージェント `koelog-reviewer` を使う（指摘だけを返し、ファイルは変えない）。
- 仕様が曖昧なとき（表示される数字の意味、DB スキーマや保存済みデータの扱い、依頼に無い機能の追加）は、コードを書く前に選択肢とおすすめを添えてまとめて 1 回質問し、止まる。見た目の細部や後から 1 か所で直せる初期値は、前提を PR に書いて進める。

## Walking Skeleton

- 最初に、端から端まで動く薄い版（walking skeleton）を作る。部品がつながることを先に確かめてから、中身を作り込む。
- 今回の機能では、ボタンを押すと最低限の CSV（例: 1 列だけ）ができ、ファイルに書き出され、共有シートが開くところまでを最初の段階で通す。その後に列・書式・エスケープ・ファイル名などを足していく。
- 理由: この機能で一番不確かなのは、`FileProvider` と共有シートが実機でつながるかどうかで、早めに確かめれば手戻りが減る。前回（#25）は層ごとに下から積んだが、今回のように複数の部品がつながって初めて確かめられる機能では、薄い版を先に作る。
- 薄い版の確認は、ビルドとユニットテストの成功（`BUILD SUCCESSFUL`）に加えて、エミュレータか実機で共有シートが開くことで行う。エージェントは画面を確かめられないため、この点は PR の「未確認」欄に書いて本人に確かめてもらう。

## Testing Posture

- **Methodology**: custom
- **Ordering**: Android に依存しない純粋関数（CSV の組み立てやカンマ・改行・ダブルクォートのエスケープなどの計算）はテストを先に書いて失敗を確かめてから実装し、それ以外の層（ファイル書き出し・共有・ViewModel・Repository）は実装してから同じコミットでテストを書いて実行する。
- **Methodology evidence**: これまでは実装とテストを同じコミットに入れる test-after だった（#25 の T2〜T5、#19、#20）。インタビュー Q3 で「計算の部分だけはテストを先に、ほかは後に」を選んだため、2 つの進め方を組み合わせる `custom` とした。エスケープのような境界の多い計算は、例を先に並べると漏れにくい。
- テストは JUnit4 で `app/src/test/` に置き、テスト名は日本語のバッククォート名にする（例: `` `今日未練習でも昨日まで続いていれば連続は途切れない` ``）。
- 計算ロジックは Room や Android に依存しない純粋関数に切り出し、境界値（空・同日に複数件・区切り文字や改行を含む値など）を押さえたユニットテストを書く。
- DB に触る処理は、Robolectric で本物の Room（メモリ上の DB）を使ってテストする。ViewModel は `kotlinx-coroutines-test` と、Repository を実装した偽物（`FakeRepository`）でテストする。
- ビルドとテストは `JAVA_HOME` に Android Studio 同梱の JDK を指定して `./gradlew testDebugUnitTest assembleDebug --console=plain` で行い、成否は出力の `BUILD SUCCESSFUL` で判断する。
- カバレッジ: 数値の下限は設けず、計測もしない（インタビュー Q4）。新しい計算には境界値付きのユニットテストを書き、既存のテストはすべて通り続けることを条件にする。
- 画面（Composable）のテストと instrumented test は書かない。UI を変えたら、PR の「未確認」欄にエミュレータで確かめてほしい点を書く。
- CI は無い。PR 作成前の Hook がビルドとユニットテストを毎回実行し、通らなければ PR を作らせない。

## Guard Policy

<!-- Affirmed by the team. Mode: strict, relaxed, or off. Strict here holds for every intent, whatever one person asks in chat; relaxed or off here applies to every intent whose policy came from its scope, unless project.md or the person sets another; changing this line changes it. A section under the retired Change Control heading, written by an earlier release, is still read. -->

## Deployment

- 配布の仕組みは持たない。`main` へ squash マージしたものを、開発者が Android Studio から自分の端末・エミュレータにインストールして使う（インタビュー Q5）。
- バージョン番号（`versionCode` / `versionName`）は上げず、タグも付けない。必要になれば `app/build.gradle.kts` の 1 か所で上げる。
- 品質ゲートは、PR 作成前の Hook（ビルド + ユニットテスト）と `koelog-reviewer` による点検。CI（GitHub Actions など）は今は持たない。
- 戻し方: 問題があれば `main` の squash コミットを revert して入れ直す。端末には実データ（練習記録）があるため、DB スキーマを変える変更は正式な `Migration` で行い、DB の作り直しで戻さない。

## Code Style

- Kotlin 公式スタイル（`gradle.properties` の `kotlin.code.style=official`）。ktlint・detekt などの静的解析やフォーマッタの設定は持たない。Android Lint はデフォルトのまま。
- 命名: 画面は `〜Screen`、ViewModel は `〜ViewModel`、Room の行は `〜Entity`、DAO の行 DTO は `〜Row`、Relation は `〜WithDetails`。計算は `companion object` の `from()` / `between()` などに置く。
- 層の向きは `[UI (Compose)] → [ViewModel] → [Repository] → [DAO] → [Room]`。UI 層は Entity や DAO を直接使わない。Entity ↔ ドメインモデルの変換は Repository（`PracticeSessionRepositoryImpl`）だけで行う。`data/model` は `ui/` に依存しない。
- パッケージは画面単位（Screen と ViewModel が 1:1、例外は新規・編集で共用する `RecordViewModel`）。DI は Hilt を使わず手動（`KoeLogApplication` → `MainActivity` の `viewModelFactory`）。
- 集計は原則 DAO の SQL で行う。SQL で複雑になるもの（連続判定など）は、DAO は素のデータを返し Kotlin の純粋関数で計算する。
- 状態は `StateFlow`（`stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 初期値)`）で公開し、ワンショットの知らせは `SharedFlow`、画面を閉じる判定に関わる完了は状態で持つ。
- KDoc・コメントは「なぜそうしたか」を日本語で短く書く。UI の文言は Compose 内に日本語で書く（`strings.xml` はほぼ使っていない）。
- 外部依存は増やしすぎない（グラフは Canvas で自作、CSV ライブラリも使わない）。
## Forbidden

<!-- Team-specific forbidden patterns -->

## Mandated

<!-- Team-specific mandates -->

## Corrections

<!-- Self-learning loop appends here. -->
