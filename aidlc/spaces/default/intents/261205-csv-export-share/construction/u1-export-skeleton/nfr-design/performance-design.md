# Performance Design — U1 u1-export-skeleton

`performance-requirements.md` の NFR2.1〜NFR2.4 を、どう作るかに落とす。キャッシュや並列化はしない。1 回の書き出しは「読む → 組み立てる → 書く」を 1 本の流れで行う。

## 処理の置き場所

```
画面（メイン）           ViewModel（viewModelScope）            ioDispatcher（既定 Dispatchers.IO）
押す ─▶ exportCsv() ─▶ isExporting? はい → 何もしない
                       いいえ → 状態を「書き出し中」に
                       launch { withContext(ioDispatcher) { ─▶ getAllSessions().first()
                                                               PracticeLogCsv.build()
                                                               csvFileExporter.export()
                                } ◀─────────────────────────── URI（文字列）
                       状態を Ready / NoRecords / Failed に }
共有シート ◀─ Ready
```
<!-- Text fallback: 画面がメインスレッドで exportCsv() を呼ぶ。ViewModel は書き出し中なら何もしない。そうでなければ状態を書き出し中にし、viewModelScope で launch して withContext(ioDispatcher) の中で読み出し・組み立て・書き込みを行う。戻ってきた URI で状態を Ready にし、画面が共有シートを開く。 -->

| ID | 作り方 |
|---|---|
| NFR2.1 | `getAllSessions().first()` を `withContext(ioDispatcher)` の中で呼ぶ |
| NFR2.2 | `PracticeLogCsv.build()` と `csvFileExporter.export()` も同じ `withContext(ioDispatcher)` の中で呼ぶ。`AndroidCsvFileExporter` は呼び出し側のスレッドに頼らず、内側でも `withContext(Dispatchers.IO)` でファイルを書く（C2）。内側の `Dispatchers.IO` は固定のままにする。テストは Robolectric の `runTest` で完了まで待つだけで、順序を制御する必要がないため |
| NFR2.3 | メインスレッドで行うのは状態の更新と Intent の組み立てだけ。画面はエミュレータで確かめる |
| NFR2.4 | 状態は `MutableStateFlow<ExportState>` で持つ。`exportCsv()` は `launch` の前に、同期で「`isExporting` が false なら true にする」を 1 回の `compareAndSet` で行い、失敗したら戻る。呼ばれるスレッドに頼らず二重開始を防ぐ |

## テストでの確かめ方

- `Dispatchers.setMain(mainDispatcher)` と、別の `StandardTestDispatcher` を `ioDispatcher` として渡す。
- `exportCsv()` を呼んだ直後は `isExporting == true` で、`ioDispatcher` を進めるまで `FakeRepository` の読み出しも `FakeCsvFileExporter.export` も呼ばれないことを確かめる（NFR2.1、NFR2.2）。
- 書き出し中にもう一度 `exportCsv()` を呼び、進めたあと `export` の呼び出しが 1 回であることを確かめる（NFR2.4）。

## Sources

- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/nfr-requirements/performance-requirements.md`
- 振る舞い: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/functional-design/functional-spec.md`
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C2、C3）
