# Performance Requirements — U1 u1-export-skeleton

要件 NFR2（応答性）を U1 の範囲で具体化する。個人の練習記録で、件数は多くても数千件程度と見込む [assumption]。そのため、数値の処理時間の目標は置かず、「メインスレッドを止めない」ことを測れる条件として決める。

| ID | 要件 | 確かめ方 |
|---|---|---|
| NFR2.1 | 全記録の読み出し（`getAllSessions().first()`）も `withContext(ioDispatcher)` の中で行い、メインスレッドで DB を読まない | Room の Flow はメインスレッドから呼んでも例外にならないため、実行時には検知できない。代わりに ViewModel のテストで、`ioDispatcher` に別の `StandardTestDispatcher` を渡し、そのディスパッチャを進めるまで `FakeRepository` の読み出しも `export` も呼ばれないことを確かめる |
| NFR2.2 | CSV の組み立てとファイル書き込みは `ioDispatcher`（既定 `Dispatchers.IO`）で行う | ViewModel のテストで `ioDispatcher` にテスト用ディスパッチャを渡し、処理がそこで動くことを確かめる |
| NFR2.3 | 書き出し中も分析画面のスクロールやタブ切り替えができる | エミュレータで確かめる（PR の「未確認」欄） |
| NFR2.4 | 書き出し中の 2 回目の押下では処理を始めない（重い処理を重ねない） | ViewModel のテストで `export` が 1 回だけ呼ばれることを確かめる |

## メモリ

CSV は全件を 1 つの文字列にしてから書く。1 行を 200 バイト程度とすると、1 万行でも 2 MB 程度で、端末のメモリに対して小さい [assumption]。件数が数万件を大きく超える使い方は想定せず、そうなったら行ごとに書き出す形に変える（`CsvFileExporter` の内側だけの変更で済む）。

## Sources

- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（NFR2）
- 振る舞い: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/functional-design/functional-spec.md`（流れ 1 の手順 3・4）
- 技術: `aidlc/spaces/default/codekb/KoeLog/technology-stack.md`
- 件数の見込み（数千件程度）は、個人の練習記録であることからの推定 [assumption]
