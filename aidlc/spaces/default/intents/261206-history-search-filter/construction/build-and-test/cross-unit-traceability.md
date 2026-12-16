# Cross-Unit Traceability — 履歴の単語検索とアクセント型での絞り込み

判定: **PASS**（未対応 0、他へ回したもの 0）。ゼロ Unit の作業のため、すべて stage-level の Code Generation が作った。

| ID | 対応 | 担当 | 対象ファイル |
|---|---|---|---|
| FR1.1 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/local/dao/PracticeSessionDao.kt` |
| FR1.2 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/local/dao/PracticeSessionDao.kt` |
| FR1.3 | 済 | code-generation | `app/src/test/java/com/abekazuki/koelog/data/repository/PracticeSessionRepositoryImplTest.kt` |
| FR1.4 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/model/SessionFilter.kt` |
| FR2.1 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/ui/history/HistoryScreen.kt` |
| FR2.2 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/model/AccentGroup.kt` |
| FR2.3 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/local/dao/PracticeSessionDao.kt` |
| FR2.4 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/ui/history/HistoryViewModel.kt` |
| FR2.5 | 済 | code-generation | `app/src/test/java/com/abekazuki/koelog/data/repository/PracticeSessionRepositoryImplTest.kt` |
| FR3.1 | 済 | code-generation | `app/src/test/java/com/abekazuki/koelog/ui/history/HistoryViewModelTest.kt` |
| FR3.2 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/local/dao/PracticeSessionDao.kt` |
| FR3.3 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/ui/history/HistoryScreen.kt` |
| FR3.4 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/ui/history/HistoryViewModel.kt` |
| FR3.5 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/repository/PracticeSessionRepositoryImpl.kt` |
| FR4.1 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/model/LikeEscape.kt` |
| FR4.2 | 済 | code-generation | `app/src/test/java/com/abekazuki/koelog/data/model/LikeEscapeTest.kt` |
| NFR1 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/local/dao/PracticeSessionDao.kt` |
| NFR2 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/local/KoeLogDatabase.kt` |
| NFR3 | 済 | code-generation | `app/src/test/java/com/abekazuki/koelog/ui/history/HistoryViewModelTest.kt` |
| NFR4 | 済 | code-generation | `app/src/main/java/com/abekazuki/koelog/data/repository/PracticeSessionRepositoryImpl.kt` |

## 未対応の要素

なし。

## 補足

FR2.1（チップの表示）と FR3.3（0 件の文言）は Composable で実装し、ユニットテストは無い（team.md の方針）。動きはエミュレータで本人に確かめてもらう。
