# Refined Mockups — 質問

この計画ではラフな画面案（Ideation の rough mockups）の段階を通っていないため、画面案は `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md` と `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md` から直接作ります。

今の分析画面（`AnalyticsScreen.kt`）の状況です。
- 上部のバー（TopAppBar）が無く、「練習の継続」から始まる縦スクロールの画面です。
- 記録が 1 件も無いときは、画面全体が「データが溜まると分析結果が表示されます」という案内だけになります。
- Snackbar は `MainActivity` の `Scaffold` が 1 つだけ持ち、画面のあいだで共有しています。

## Q1. [デザイナー] 書き出しボタンの形と位置

A. 分析画面のいちばん上、「練習の継続」の上に、アイコンと文字の付いたボタン「CSV で書き出す」を右寄せで置く。画面と一緒にスクロールする（おすすめ：文字があるので何をするボタンか分かり、今の画面の作りを変えずに済む）
B. 分析画面にだけ上部のバー（TopAppBar「分析」）を付け、右上に共有アイコンを置く（スクロールしても常に見えるが、ほかのタブと見た目が揃わなくなる）
C. 右下に浮かぶボタン（FAB）を置く（目立つが、分析画面の主な操作ではないのに強く見え、下のグラフに重なる）
X. Other (please specify)

[Answer]: A

## Q2. [デザイナー] 記録が 0 件のとき（分析画面が案内だけになる状態）

A. 案内の下にもボタンを出し、押すと「書き出す記録がありません」を Snackbar で出す（おすすめ：要件 FR2.2・US3.1 の振る舞いがそのまま確かめられ、ボタンの有無が状態で変わらない）
B. 0 件のときはボタンを出さない（押しても意味が無いので出さないが、FR2.2 の知らせはほぼ使われなくなる）
X. Other (please specify)

[Answer]: A

## Q3. [デザイナー] 書き出し中の見せ方

A. ボタンを押せない状態にし、ボタンのアイコンを小さな回転表示に差し替える。文字は「書き出し中…」にする（おすすめ：何が起きているか分かり、二重押しも防げる）
B. ボタンを押せない状態にするだけにする（処理は短いことが多いが、記録が多いと止まったように見える）
X. Other (please specify)

[Answer]: A
