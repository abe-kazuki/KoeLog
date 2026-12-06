# Domain Design — 質問

既存の構成（`aidlc/spaces/default/codekb/KoeLog/architecture.md`）は `[UI] → [ViewModel] → [Repository] → [DAO] → [Room]` で、計算は Android に依存しない純粋関数（`data/model/`）に置く。CSV の組み立ては、この約束どおり純粋関数 `PracticeLogCsv`（`data/model/`）に置くことを前提とし、ここでは質問しない。下の 3 点は部品の境界が変わるため、答えをいただいてから決める。

## Q1. [アーキテクト] 全記録の読み出し方

A. 既存の `PracticeSessionRepository.getAllSessions()`（Flow）から最初の値を 1 回だけ取る。Repository とテスト用の `FakeRepository` は変えない。1 つの `@Transaction` クエリなので、セッションと子が食い違うこともない（おすすめ：変更が最小で、一貫した時点のデータが読める）
B. Repository に一度だけ読む `suspend` 関数を足す（意図は明確になるが、interface・Impl・DAO・`FakeRepository` の 4 か所が変わる）
X. Other (please specify)

[Answer]: A

## Q2. [アーキテクト] ファイル書き出しと共有シートの分担

A. ファイル書き出しは Android に依存する小さな部品 `CsvFileExporter`（キャッシュへの書き込みと `FileProvider` の URI 取得）にし、interface にして `AnalyticsViewModel` へ手動 DI で渡す。ViewModel は「読む → 組み立てる → 書く」を順に呼び、結果（URI・記録なし・失敗）を状態で持つ。共有シートは画面がその URI を受けて開く（おすすめ：ViewModel を偽物の書き出し部品でテストでき、Android の Context は書き出し部品と画面だけが持つ）
B. ViewModel は CSV 文字列を作るだけにし、ファイル書き出しと共有は画面（Composable）で行う（部品は少ないが、書き出しの失敗処理が画面に入り、テストできない）
C. 書き出し専用の `ExportViewModel` を新しく作る（分析の ViewModel と分かれるが、画面と ViewModel を 1:1 にする約束から外れる）
X. Other (please specify)

[Answer]: A

## Q3. [アーキテクト] 書き出し結果の画面への伝え方（画面案のレビューで重く見られた点）

タブを移っても、分析画面の ViewModel は残る（`MainActivity` のタブ移動は `saveState = true`）。そのため書き出しは続くが、結果をどう伝えるかで、知らせが失われるかどうかが変わる。

A. 結果を ViewModel の状態として持ち続け、分析画面が表示されたときに画面が 1 回だけ処理し（共有シートを開く・Snackbar を出す）、処理したことを ViewModel に伝えて消す（おすすめ：別タブにいる間や画面の回転中に終わっても失われず、二重にも出ない。戻ったときに共有シートが開く）
B. 既存の保存の知らせ（`RecordEvent`）と同じ一度きりの知らせ（`SharedFlow`）で送る（作りは揃うが、分析画面が表示されていないと知らせが失われる）
X. Other (please specify)

[Answer]: A
