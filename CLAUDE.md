# KoeLog

俳優志望者向けの練習記録 Android アプリ（Kotlin / Jetpack Compose / Room、MVVM + Repository）。
構成・データの流れ・設計判断は README.md にまとまっている。構造に関わる変更の前に README の「設計判断」の表を読むこと。

## ビルドとテスト

シェルの PATH に Java が無い。Gradle を使うときは必ず Android Studio 同梱の JDK を指定する。

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew testDebugUnitTest assembleDebug --console=plain
```

- 成否は出力の `BUILD SUCCESSFUL` で判断する。`| tail` などにパイプすると、失敗しても終了コードが 0 になる
- ユニットテストは JUnit4、`app/src/test/` に置く。テスト名は日本語のバッククォート名（例：`` `今日未練習でも昨日まで続いていれば連続は途切れない` ``）
- 計算ロジックは Room や Android に依存しない純粋関数に切り出し、ユニットテストを書く（例：`PracticeStats.from()`）
- 画面の見た目はエージェントからは確認できない。UI を変えたら、PR の「未確認」欄にエミュレータで確認してほしい点を書く

## 実装のルール

- 集計は原則として DAO の SQL で行う。ただし連続判定のように SQL では複雑になるものは、DAO は素のデータだけを返し、Kotlin の純粋関数で計算する
- DB スキーマを変えるときは:
  - `@Database` の `version` を上げ、`Migrations.kt` に正式な `Migration` を追加する
  - `fallbackToDestructiveMigration()` は使わない（実データがある）。例外は v1 からの更新だけ（`fallbackToDestructiveMigrationFrom(1)`）
  - 過去のすべてのバージョンから最新まで、移行経路が揃っているか確認する

## 仕様が曖昧なとき

「PR まで作って」と頼まれていても、次に当たる点があれば**コードを書く前に質問して止まる**。質問はまとめて1回で、選択肢と自分のおすすめを添える。

- 表示される数字や絞り込み結果の**意味**が変わる選択（例：「回数」はセッション数か日数か、週は月曜始まりか日曜始まりか、期間は今日までか月末までか）
- DB スキーマや保存済みデータの扱いが変わる
- 依頼に無い機能や画面を足したくなった（例：日付を選んで任意の期間を指定する機能）

次のような点は質問せずに進めてよい。決めた前提は PR の説明と最後の報告に書く。

- 文言・余白・並び順など、見た目の細部
- 後から1か所直せば変えられる初期値

## Git と PR

- 作業ブランチは最新の `origin/main` から切る。PR を作る前に `git log origin/main..HEAD` で、意図したコミットだけが入っているか確認する
- `gh pr create` の前には Hook（`.claude/hooks/pre-pr-check.sh`）が動き、未コミットの変更・コミット一覧・ビルドとテストを確認する。ビルドが通ると、PR に入るコミットと変更ファイルを表示して一度止まる。一覧を確認し、問題なければ同じコマンドをもう一度実行する
  - Hook は PR を作るコマンドを実行するフォルダ（worktree も可）のブランチを確認する。worktree で作業したときは、先にそのフォルダへ移動してから `gh pr create` を実行する（`--head` で別のブランチは指定しない）
- 変更をこのファイルと README の設計判断に照らして見直したいときは、レビュー専用のサブエージェント `koelog-reviewer`（`.claude/agents/koelog-reviewer.md`）を使える。対象はブランチの `origin/main...HEAD` か PR 番号。指摘だけを返し、ファイルは変更しない
- コミットメッセージは `Add:` / `Fix:` / `Update:` に日本語の要約。本文に「何を・なぜ」を書く
- 機能を追加・変更したら、同じコミットで README の構成図・設計判断・画面構成も更新する
- PR は squash マージ（履歴を一直線に保つ）
