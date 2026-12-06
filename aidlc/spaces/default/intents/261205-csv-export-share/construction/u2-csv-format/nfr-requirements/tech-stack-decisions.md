# Tech Stack Decisions — U2 u2-csv-format

既存の構成（`aidlc/spaces/default/codekb/KoeLog/technology-stack.md`: Kotlin、JUnit4）のまま。新しく選ぶものは無い。

| ID | 決めたこと | 理由 |
|---|---|---|
| NFR1.5 | CSV は自前の数十行の関数で組み立てる。CSV ライブラリ（opencsv、kotlin-csv など）は足さない | NFR1（新しいライブラリを足さない）。必要な規則は囲み・引用符の重ね・CRLF・BOM だけで、ライブラリに頼るほどではない（`team.md` Code Style「外部依存は増やしすぎない」） |
| NFR2.5 | 関数は文字列を作るだけで、待ちや入出力をしない。並べ替え 1 回と行の書き出し 1 回で済ませる。件数に上限は設けない（数年分で数千行の見込み）。確かめ方: 3,000 行になる入力のテストが、ほかのテストと同じく数秒以内に通ること（時間の厳密な計測はしない） | 呼び出し側（U1 の `AnalyticsViewModel`）が `ioDispatcher` の中で呼ぶので、メインスレッドで動かない（NFR2）。U2 の側でスレッドを切り替えない |
| NFR4.3 | テストは JUnit4 だけで動かす（Robolectric を使わない）。`app/src/test/java/com/abekazuki/koelog/data/model/PracticeLogCsvTest.kt` に、日本語のバッククォート名で書く | Android に依存しない純粋関数なので（NFR4、`CLAUDE.md`） |
| NFR4.4 | テストを先に書き、失敗を確かめてから実装する。AC2.1.1・AC2.1.2・AC2.2.1〜AC2.2.7・AC2.3.1〜AC2.3.4・AC2.4.1〜AC2.4.5 をそれぞれ 1 つ以上のテストにし、NFR4 の境界（空の一覧、子の無いセッション、カンマ・ダブルクォート・改行、未入力の数値、崩れた音が複数）と、BPM が 0 の行・崩れた音の重複・同じ日で作成日時の違うセッションの並び・並びのキーがすべて同じときの入力順の保持を足す | NFR4、`team.md` Testing Posture（custom: 計算はテスト先行）。AC2.1.3（Excel で開く）は人が確かめるので PR の「未確認」欄に書く |
| NFR4.5 | U1 の最小版のテスト（見出し「日付」の 1 列）は、この仕様のテストに書き換える。`fileName()` のテストは残す。ほかの既存のテストはすべて通り続ける | 約束 C1 で、U1 の最小版のテストは U2 で書き換えてよいとしている |

## 対象外

- NFR5（`FileProvider` の公開範囲）: U2 はファイルを扱わないので対象外（U1 が受け持つ）。
