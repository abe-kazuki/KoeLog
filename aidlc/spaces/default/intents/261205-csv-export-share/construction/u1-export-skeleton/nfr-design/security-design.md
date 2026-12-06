# Security Design — U1 u1-export-skeleton

`security-requirements.md` の要件を、宣言とコードの形に落とす。

## FileProvider の宣言（NFR5.1、NFR5.2）

`AndroidManifest.xml` の `<application>` の中に置く:

```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```

`res/xml/file_paths.xml`（新規）:

```xml
<paths>
    <cache-path name="exports" path="exports/" />
</paths>
```

- authority の文字列は、コード側では `"${context.packageName}.fileprovider"` で作る。Manifest の `${applicationId}` と同じ値になり、2 か所の食い違いを防ぐ。
- `files-path` や `root-path` は書かない。DB（`databases/`）や他のキャッシュは URI にできない。

## ファイルの書き方（NFR5.4、NFR1.1）

- 置き場所は `File(context.cacheDir, "exports")`。無ければ作る。
- ファイル名は ViewModel から受け取る `koelog_yyyyMMdd.csv` だけ。`AndroidCsvFileExporter` は許可リストで確かめる: 名前が `[A-Za-z0-9_-]+\.csv` に一致しなければ `IllegalArgumentException` を投げる。さらに、作ったファイルの正規化パスの親が `exports/` の正規化パスと同じであることを確かめる（多重の防御。呼び出し元が日付から作るので通常は起きない）。
- ストレージの権限は Manifest に足さない。

## 共有の Intent（NFR5.3）

- Intent の組み立ては `buildShareIntent(uri: Uri): Intent` に切り出す（`ui/analytics/`）。`Intent(ACTION_SEND)` に `type = "text/csv"`、`EXTRA_STREAM = uri`、`clipData = ClipData.newRawUri("", uri)`、`addFlags(FLAG_GRANT_READ_URI_PERMISSION)` を付け、`Intent.createChooser(…, "CSV を共有")` で包む。
- `FLAG_GRANT_WRITE_URI_PERMISSION` は付けない。

## 記録を変えない（NFR3.1）

- 書き出しは `PracticeSessionRepository.getAllSessions()` だけを呼ぶ。保存・更新・削除のメソッドは呼ばない。DB スキーマも変えない。

## 確かめ方

| ID | 確かめ方 |
|---|---|
| NFR5.1、NFR5.2 | Robolectric テストで `AndroidCsvFileExporter.export()` が `content://com.abekazuki.koelog.fileprovider/exports/koelog_20261205.csv` を返す（authority と公開パスが Manifest と一致しないと `getUriForFile` が例外になる） |
| NFR5.4 | Robolectric テストで、`../x.csv`、`a/b.csv`、`a\b.csv`、空の名前、`.csv` 以外を渡すとどれも例外になる |
| NFR5.3 | Robolectric テストで `buildShareIntent` を確かめる（中の Intent の action・type・`EXTRA_STREAM`・`clipData`・読み取りフラグがあり、書き込みフラグが無い）。送り先が実際に読めることはエミュレータで確かめる（PR の「未確認」欄） |
| NFR1.1、NFR3.1 | コードの点検（Manifest の差分に権限が無い、Repository の読み出し以外を呼ばない） |

## Sources

- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/nfr-requirements/security-requirements.md`
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C5）
- 振る舞い: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/functional-design/functional-spec.md`
