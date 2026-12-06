# Units Generation — 質問

部品は `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md` の 6 つ（新規 2、変更 3、変更なし 1）。アプリは 1 モジュール（`:app`）で、配布は開発者が Android Studio から入れるだけなので、配置の単位はアプリ全体の 1 つ（モノリス）に決まる。チームは「最初に端から端まで動く薄い版を作る」と決めている（`aidlc/spaces/default/memory/team.md` の Walking Skeleton）。

## Q1. [アーキテクト] 作業単位（Unit）の分け方

A. 3 つに分ける。U1 薄い版（ボタン → 最低限の CSV → ファイル → 共有シート、`FileProvider` と DI を含む）、U2 CSV の中身（`PracticeLogCsv` の全列・並び順・表示名・エスケープ・BOM・CRLF。テストを先に書く）、U3 状態と知らせ（書き出し中の表示、0 件・失敗の Snackbar、結果を状態で持つ仕組みの仕上げ）（おすすめ：U1 で一番不確かな共有シートを先に確かめられ、PR の中で段階ごとにコミットを分けやすい）
B. 2 つに分ける。U1 薄い版に状態と知らせまで含める、U2 CSV の中身（U1 が大きくなり、薄い版の確認が遅れる）
C. 1 つにまとめる（薄い版を先に作る進め方と合わない）
X. Other (please specify)

[Answer]: A

## Q2. [アーキテクト] U2（CSV の中身）を U1 に依存させるか

A. 依存させる。U2 は U1 の最低限の CSV 組み立てを `PracticeLogCsv` に置き換える形で作る（おすすめ：1 人で順に作るので並行の利点が小さく、置き換え先がはっきりする）
B. 依存させない。U2 は純粋関数だけを独立に作り、つなぎ込みは U3 で行う（U1 と並行に作れるが、つなぎ込みの責任が U3 に移り分かりにくい）
X. Other (please specify)

[Answer]: A
