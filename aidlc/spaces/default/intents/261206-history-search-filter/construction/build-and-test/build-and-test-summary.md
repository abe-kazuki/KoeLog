# Build and Test Summary — 履歴の単語検索とアクセント型での絞り込み

## 全体の状態

- ビルド: 成功（`testDebugUnitTest assembleDebug` が `BUILD SUCCESSFUL`）
- 前提: Android Studio 同梱の JDK を `JAVA_HOME` に指定（`build-instructions.md`）

## テストの種類

- ユニットテストのみ（Test Strategy: Minimal）。純粋関数は JUnit4、DB に触るものは Robolectric + メモリ上の Room、ViewModel は `kotlinx-coroutines-test` + 偽の Repository
- 結合・性能・セキュリティのテスト手順書は作らない（Minimal のため。性能・セキュリティの NFR も無い）

## カバレッジの見込み

- 数値の目標は無い（team.md: 計測しない）。要件 20 個（FR 16・NFR 4）すべてに実装かテストが対応（`cross-unit-traceability.md`）

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-STRATEGY-1 | Testing Contract（minimal） | 要件ごとに少なくとも 1 つ、コンポーネントごとに正常系 1 つ | 未対応の要件 0 | `cross-unit-traceability.md` | build-and-test | Met |
| TC-SCOPE-1 | Testing Contract scope_floor（express） | 既存のテストがすべて通る | 199/199 成功 | `test-results.md` | build-and-test | Met |
| TC-CI-1 | Testing Contract / org.md | — | — | — | build-and-test | N/A（the plan runs no CI Pipeline） |
| REQ-NFR2 | `requirements.md` NFR2 | スキーマ変更なし（version 3） | 差分なし、`version = 3` | `test-results.md` | build-and-test | Met |

## 準備の状況

- build-ready: はい
- test-ready: はい（199 件すべて成功）
- deployment-ready: 配布の仕組みは無い（team.md）。PR を squash マージしたあと、開発者が Android Studio から端末に入れる

## 残っている点

- 画面（アクセント型チップの見た目・操作、検索ボックスのラベル、0 件の文言）は Composable のため、ユニットテストの対象外。PR の「未確認」欄に書いて、エミュレータで本人に確かめてもらう
- PR はまだ作っていない（push もしていない）。`aidlc/` 配下の記録ファイルは作業ツリーに未コミットで残っている
