# Unit Test Instructions — 履歴の単語検索とアクセント型での絞り込み

## テストの仕組み

- JUnit4。テストは `app/src/test/java/com/abekazuki/koelog/` に置き、テスト名は日本語のバッククォート名にする
- DB に触るテストは Robolectric と本物の Room（`Room.inMemoryDatabaseBuilder`）を使う。既存の `PracticeSessionRepositoryImplTest.kt` の作り方に合わせる
- ViewModel のテストは `kotlinx-coroutines-test`（`runTest`、`StandardTestDispatcher` / `Dispatchers.setMain`）と、`PracticeSessionRepository` を実装した偽物を使う。偽物は `getFilteredSessions` に渡された `SessionFilter` を記録し、テストでそれを確かめる
- 新しい依存は加えない（どれも `app/build.gradle.kts` に入っている）

## 事前確認（Step 1、変更前に実行）

既存のテストが今の状態で通ることを確かめる。リポジトリのルートから実行する:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest --tests 'com.abekazuki.koelog.data.repository.PracticeSessionRepositoryImplTest' --console=plain
```

成否は出力の `BUILD SUCCESSFUL` で判断する。`| tail` などにパイプしない。

## この作業のテストの実行

リポジトリのルートから、この作業が追加・変更するテストだけを実行する:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest --tests 'com.abekazuki.koelog.data.model.AccentGroupTest' --tests 'com.abekazuki.koelog.data.model.LikeEscapeTest' --tests 'com.abekazuki.koelog.data.repository.PracticeSessionRepositoryImplTest' --tests 'com.abekazuki.koelog.ui.history.HistoryViewModelTest' --tests 'com.abekazuki.koelog.ui.record.RecordViewModelTest' --tests 'com.abekazuki.koelog.ui.analytics.AnalyticsViewModelTest' --console=plain
```

`RecordViewModelTest` と `AnalyticsViewModelTest` は、偽の Repository を新しいインターフェースに合わせて直すため含める。

Step 2（テストを先に書く段階）では、純粋関数のテストだけを実行して失敗を確かめる:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest --tests 'com.abekazuki.koelog.data.model.AccentGroupTest' --tests 'com.abekazuki.koelog.data.model.LikeEscapeTest' --console=plain
```

## カバレッジの目標

- 数値の下限は設けず、計測もしない（team.md の Testing Posture）
- 代わりに、要件ごとに少なくとも 1 つのテストを置く（Minimal）。純粋関数は境界値を押さえる

| テストファイル | 件数 | 対象の要件 |
|---|---|---|
| `AccentGroupTest.kt`（新規） | 5 | FR2.1, FR2.2 |
| `LikeEscapeTest.kt`（新規） | 4 | FR4.1, FR4.2 |
| `PracticeSessionRepositoryImplTest.kt`（追加） | 8 | FR1.1〜FR1.3, FR2.3, FR2.5, FR3.1, FR3.2, FR4.1, FR4.2, NFR1 |
| `HistoryViewModelTest.kt`（新規） | 5 | FR1.4, FR2.4, FR3.1, FR3.4 |

FR3.3（0 件の文言）と、チップの見た目は Composable のため、ユニットテストは書かない。PR の「未確認」欄でエミュレータで確かめてもらう。FR3.5（DB の変更で一覧が自動で更新される）は、Room の `Flow` をそのまま使うことで満たし、`PracticeSessionRepositoryImplTest` で記録を追加したあとの `Flow` の値を確かめる。

## モックとスタブ

- モックライブラリは使わない。`PracticeSessionRepository` を実装した手書きの偽物を使う（既存のテストと同じ）
- 時刻は `HistoryViewModel(repository, today = { LocalDate.of(...) })` で固定する

## テストデータ

- Repository のテストでは、`PracticeSession` に `Mistake(word, correctAccent, wrongAccent)` を付けて `addSession` で保存する。日付は固定の `LocalDate` を使う
- アクセント型の境界: 平板型（0）、頭高型（1）、中高型の 2 型と 5 型（まとめの両端）、尾高型（-1）
- 検索語の境界: 空白だけ、部分一致、`%`、`_`、`\`、メモと単語の両方に当たる語、1 セッションで複数の単語に当たる語
