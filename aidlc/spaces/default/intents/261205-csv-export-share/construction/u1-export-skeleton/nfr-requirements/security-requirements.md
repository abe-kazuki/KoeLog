# Security Requirements — U1 u1-export-skeleton

U1 は、アプリ内の練習記録をファイルにして、利用者が選んだ他のアプリに渡す入口を作る。ログインやサーバーとの通信は無い。守るべきものは端末内の練習記録と、アプリ専用のファイルの範囲。

## 脅威と要件

| ID | 要件 | 防ぐこと | 元の要件 |
|---|---|---|---|
| NFR5.1 | `FileProvider` は `exported=false`、`grantUriPermissions=true` で宣言し、他のアプリが自由に URI を開けないようにする | 共有していないファイルを他のアプリが読む | NFR5 |
| NFR5.2 | `file_paths.xml` で公開するのは `cache-path` の `exports/` だけにする（`files/`、DB のフォルダ、キャッシュの他の場所は出さない） | 練習記録の DB や他のキャッシュの漏れ | NFR5 |
| NFR5.3 | 共有の Intent には読み取りの一時許可（`FLAG_GRANT_READ_URI_PERMISSION`）だけを付け、書き込みの許可は付けない。URI は `ClipData` にも載せる | 受け取ったアプリによる書き換え、許可が渡らないことによる失敗 | NFR5 |
| NFR5.4 | ファイル名はアプリが日付から作る `koelog_yyyyMMdd.csv` だけで、利用者や記録の文字列をパスに使わない | パスの細工（`../` など）による公開範囲の外への書き込み | NFR5 |
| NFR1.1 | ストレージなどの新しいアクセス許可を要求しない。ファイルはアプリ専用のキャッシュに置く | 不要な権限 | NFR1 |
| NFR3.1 | 書き出しは記録を読むだけで、DB への書き込み・スキーマの変更をしない | 記録の破損 | NFR3 |

## 受け入れたリスク

- 送り先のアプリに渡した CSV のその後の扱いは、利用者が選んだアプリに任せる（アプリの外の話）。
- 値の先頭が `=` などのとき、表計算ソフトが式として解釈しうる。要件の段階でリスクとして受け入れた（U2 の範囲）。
- キャッシュの `exports/` に最後に書き出したファイルが残る。同じ名前なら上書きされ、端末のキャッシュ削除で消える。
- 送り先のアプリが読む前に OS がキャッシュを消すと、送り先で読めないことがある。書き出し直後に共有するので起きにくく、起きたら書き出し直せばよい。
- 同じ日に 2 回書き出すと同じファイル名で上書きされる。前の共有が読み終わる前に上書きされると、新しい中身が渡る。どちらも全記録の CSV なので、中身の差は小さい。
- `FileProvider` の宣言と `file_paths.xml` はまだ無く、U1 のコード生成で作る。authority と公開パスが 2 か所でそろっていることは、`AndroidCsvFileExporter` の Robolectric テスト（`FileProvider.getUriForFile` が例外を出さずに `content://com.abekazuki.koelog.fileprovider/exports/...` を返す）で確かめる。

## Sources

- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（NFR1、NFR3、NFR5）
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C5）
- 振る舞い: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/functional-design/functional-spec.md`
