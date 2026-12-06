# Functional Spec — U1 u1-export-skeleton（薄い版: ボタンから共有シートまで）

この Unit は `ui` 種別なので、`entities.md` と `rules.md` は作らない。振る舞いはこのファイルで完結させる。実装するストーリーは `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md` の US1.1 と US1.2（AC1.2.1・AC1.2.2）。US1.2 の AC1.2.3 は U3 が受け持つ（`unit-of-work-story-map.md`）。

形は `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md` の C1〜C5 に従う。U1 は C1 を最小の中身（見出し「日付」と日付の 1 列）で作り、U2 が中身を置き換える。

## 流れ 1: 書き出して共有する（成功）

1. 利用者が分析画面の「CSV で書き出す」を押す。
2. 画面が `exportCsv()` を呼ぶ。
3. ViewModel は `isExporting` が true なら何もしない（AC1.2.1）。false なら `ExportState(isExporting = true, result = null)` にする。前の結果が処理されずに残っていても、ここで消すので共有シートが二重に開かない。
4. ViewModel は全記録を読む（`getAllSessions().first()`）。履歴画面の絞り込みとは関係なく、すべての記録を使う（AC1.1.2）。読み出し・CSV の組み立て・書き込みはすべて、コンストラクタで受け取る `ioDispatcher`（既定値 `Dispatchers.IO`）に `withContext` で切り替えて行う（AC1.2.2、NFR2.1）。テストでは `ioDispatcher` に `StandardTestDispatcher` を渡し、順序を決めて確かめる。
5. ViewModel は `PracticeLogCsv.build(sessions)` で CSV の文字列を作り、`PracticeLogCsv.fileName(today())` でファイル名を作る（AC1.1.4）。
6. ViewModel は `CsvFileExporter.export(csv, fileName)` を呼ぶ。実装は `cacheDir/exports/<fileName>` に UTF-8 で上書きし、`FileProvider` の `content://` URI を文字列で返す（AC1.1.3）。
7. ViewModel は `ExportState(isExporting = false, result = Ready(uri))` にする。
8. 画面は `Ready` を見て共有シートを開く（`ACTION_SEND`、`text/csv`、`EXTRA_STREAM` に URI、`FLAG_GRANT_READ_URI_PERMISSION`、タイトル「CSV を共有」）。元の Intent に URI の `ClipData` も付ける。`createChooser` で包んでも、どの OS でも読み取り権限が送り先に渡るようにするため。開いた直後に `onExportResultHandled()` を呼び、結果を消す。これで画面が作り直されても共有シートは開き直さない（AC1.2.1）。
9. 利用者が送り先を選ぶか、共有シートを閉じる。どちらでもアプリ側は何もしない。

記録は読むだけで、保存・更新・削除はしない（AC1.1.5）。ファイルはアプリ専用のキャッシュに置くため、ストレージのアクセス許可は求めない（AC1.1.6）。

## 流れ 2: うまくいかなかったとき（U3 が入るまでの暫定）

| 起きたこと | ViewModel の結果 | U1 での画面の動き | U3 で足すもの |
|---|---|---|---|
| 記録が 0 件 | `NoRecords`（`export` を呼ばない） | 何も表示せず `onExportResultHandled()` を呼ぶ | Snackbar「書き出す記録がありません」 |
| 読み出し・書き込み・URI の取得で例外 | `Failed` | 何も表示せず `onExportResultHandled()` を呼ぶ | Snackbar「書き出しに失敗しました。もう一度お試しください」 |
| コルーチンのキャンセル（画面を離れて ViewModel が破棄された） | 結果を残さない（キャンセルは失敗として扱わず、そのまま伝える） | — | — |

どの場合も `isExporting` は false に戻り、アプリは落ちない。実装では `CancellationException` を先に捕まえて投げ直し、それ以外の `Exception` だけを `Failed` にする。

コンストラクタは C3 に `ioDispatcher` を足した形にする: `AnalyticsViewModel(repository, csvFileExporter, today = { LocalDate.now() }, ioDispatcher = Dispatchers.IO)`。既定値があるので、呼び出し側（`KoeLogApp`）は変えなくてよい。

## 状態の移り変わり

```mermaid
stateDiagram-v2
    [*] --> 待機
    待機 --> 書き出し中: exportCsv()
    書き出し中 --> 書き出し中: exportCsv()（無視）
    書き出し中 --> 結果あり: Ready / NoRecords / Failed
    結果あり --> 待機: onExportResultHandled()
    結果あり --> 書き出し中: exportCsv()（新しい書き出し）
```
<!-- Text fallback: 待機 → exportCsv() で書き出し中。書き出し中に exportCsv() を呼んでも無視。書き出しが終わると結果あり（Ready / NoRecords / Failed）。onExportResultHandled() で待機に戻る。結果あり の状態から exportCsv() を呼ぶと新しい書き出しが始まる。 -->

| 状態 | `isExporting` | `result` |
|---|---|---|
| 待機 | false | null |
| 書き出し中 | true | 前の結果（ふつうは null） |
| 結果あり | false | `Ready` / `NoRecords` / `Failed` |

- `onExportResultHandled()` は `result` だけを null にし、`isExporting` には触れない。
- 結果の型 `Ready`・`NoRecords`・`Failed` は、`ExportResult` の中に入れ子で置く（`ExportResult.Ready` のように参照する）。U1 と U3 で同じ名前を使うため（Contract Design レビュー R-01 への対処）。

## 部品のつながり（配線）

- `KoeLogApplication` が `AndroidCsvFileExporter(this)` を 1 つ作って持つ。
- `MainActivity` がそれを `KoeLogApp(repository, csvFileExporter)` に渡す。
- `KoeLogApp` は分析タブの `viewModelFactory` で `AnalyticsViewModel(repository, csvFileExporter)` を作り、既存の共有 `SnackbarHostState` を `AnalyticsScreen` に渡す（U1 では使わない）。
- `AndroidManifest.xml` に `FileProvider` を宣言する（authority `${applicationId}.fileprovider`、`exported=false`、`grantUriPermissions=true`）。`res/xml/file_paths.xml` で公開するのは `cache-path` の `exports/` だけにする。

## テストで確かめること

| 対象 | テストの種類 | 確かめること |
|---|---|---|
| `AnalyticsViewModel` | JUnit + `kotlinx-coroutines-test`、`FakeRepository`（今は `RecordViewModelTest.kt` の中の private クラスなので、U1 でテスト用の共通ファイルに切り出す）、`FakeCsvFileExporter` | 成功で `Ready(uri)` になる。`export` にファイル名 `koelog_20261205.csv` が渡る（`today` を固定）。書き出し中の 2 回目は無視され、`export` は 1 回だけ呼ばれる。0 件で `NoRecords` になり `export` は呼ばれない。例外で `Failed` になる。`onExportResultHandled()` で結果が消える |
| `AndroidCsvFileExporter` | Robolectric | `cacheDir/exports/` にファイルができ、中身が渡した文字列と同じ。同じ名前で 2 回書くと上書きされる。`content://` の URI が返る |
| `PracticeLogCsv`（最小版） | JUnit | 見出しと日付の列が出る。ファイル名が `koelog_yyyyMMdd.csv` になる。U2 でテストごと置き換える |
| 共有シートが開く、送り先が読める | エミュレータ（本人） | PR の「未確認」欄に書く |

## Sources

- Unit: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work.md`（U1）、`aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work-story-map.md`
- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`（US1.1、US1.2）
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（FR1、FR2、FR6、NFR1〜NFR3、NFR5）
- 部品: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C1〜C5）
- キャンセルの扱いと結果の型の置き場所は、Contract Design レビューの R-01・R-02 を受けて決めた [assumption]
