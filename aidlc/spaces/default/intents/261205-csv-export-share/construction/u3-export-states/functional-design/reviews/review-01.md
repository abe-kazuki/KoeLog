## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-06T06:41:30Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md > UC4 古い CSV の掃除 | 掃除の手順が実装者に委ねられすぎている。(1) `AndroidCsvFileExporter.export()` の現行コードでは、ファイル名の許可リスト検査と正規化パスの検査が `file` を作った後にある。掃除をそれより前に置くと、不正な名前で呼ばれても先に既存ファイルが消える。(2) 「前のファイルを消す」と書かれているため、今日と同名のファイルも消してから書くことになる。書き込みが失敗すると、直前まであった CSV が消えたまま何も残らない。(3) 「`.csv` で終わるファイル」は、`.csv` で終わる名前のフォルダやシンボリックリンクを含むか、`listFiles()` が null のとき（フォルダが無い、読めない）どうするかを決めていない。(4) 「書き出しは止めない」とあるが、`delete()` の false 返しと `SecurityException` のどちらまで許すか書かれていない。ユニットテストで何を確かめるかも書かれていない。 | 順序を明記する。検査 → フォルダ作成 → 掃除 → 書き込みとする。掃除の対象は、`exports/` 直下の通常ファイル（`isFile`）で名前が `.csv` で終わるもので、これから書く同名のファイルは消さず上書きに任せる、と決める。`listFiles()` が null のときと `delete()` の失敗・例外はログだけで続ける、と書く。テストの観点（`.csv` 以外とサブフォルダは残る、削除に失敗しても新しいファイルができる、今回のファイルは残る）を `AndroidCsvFileExporterTest` の項目として挙げる。 | New |
| R-02 | Major | aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md > 約束への影響（C2） | 掃除は U1 が持つ C2 と `AndroidCsvFileExporter` の振る舞いの変更だが、記録先が `interface` の KDoc と README だけになっている。`contract-summary.md` の C2 は `side_effect` を「cacheDir/exports/<fileName> に UTF-8 で書く（同名は上書き）」としたままで、`unit-of-work.md` の U3 の境界にも `AndroidCsvFileExporter` と掃除が載っていない。実装者が約束と Unit の境界から外れた変更だと見なすおそれがある。このまま進めると、後続の Unit や再レビューが古い約束を前提に判断する。 | `contract-summary.md` の C2 の `side_effect` に「書く前に `exports/` 直下の古い `.csv` を消す」を足し、`unit-of-work.md` の U3 の境界と作るものに、Q1 の A による追加として載せる。それまで、このスペックから Q1 の回答と C2 の更新予定を指す一文を足す。テスト用の `FakeCsvFileExporter` は影響しない、と確認の一文も添える。 | New |
| R-03 | Minor | aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md > UC4 手順 4 | 「前に共有したファイルは、次に書き出したときに消える」とあるが、受け取り側のアプリ（メールやドライブ）が共有直後に非同期で読む場合、次の書き出しが早いと読み込み中のファイルが消える。Q1 の選択肢 C にあった「あとから読みに来ると失敗する」危険は、A にも小さく残る。同じ日に続けて書き出す場合は同名の上書きで、すでに起きうる。 | 残る危険（直前の共有がまだ読まれている最中に再書き出しすると、その送信が失敗しうる）と、許容する理由（練習記録の写しが残る期間を短くする。共有シートの結果はアプリからは取れない）を前提の節に一行で書く。 | New |
| R-04 | Minor | aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/frontend-components.md > ExportResultEffect の Snackbar | Snackbar を `rememberCoroutineScope()` で出すと、`AnalyticsScreen` が組み込みから外れた時点（タブの切り替えなど）でそのコルーチンが取り消され、出ている Snackbar も消える。結果は先に `onExportResultHandled()` で消してあるので、数秒以内に別のタブへ移るとメッセージを見ずに失われ、再表示もされない。二重表示を避ける目的は果たしているが、メッセージを失わないという狙いとは完全には合わない。 | 許容するなら「Snackbar の表示中にタブを移ると消える」と前提に書く。避けたいなら、表示のコルーチンを `MainActivity` 側のスコープ（既存の `scope.launch { showSnackbar }`）で動かす方法を検討し、どちらかを決めて書く。 | New |
| R-05 | Minor | aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/frontend-components.md > ExportResultEffect（Ready の行）、functional-spec.md > UC3 手順 5 | `ActivityNotFoundException` だけを失敗の Snackbar にするとあるが、現行コードの `finally` は他の例外（`SecurityException` など）も結果を消すだけで知らせない。その場合は共有シートが開かず、何も表示されない。 | `startActivity` が投げる例外は `ActivityNotFoundException` に限るのか、それ以外も同じ失敗の Snackbar にするのかを決めて書く。後者なら `Exception` を捕まえ、`Log.w` に残す（キャンセルは除く）。 | New |
| R-06 | Minor | aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md > UC2 手順 3 | 「データなし」の表示は、集計の `StateFlow` が初期値（空）のうちも成り立つ。起動直後や別のタブからの復帰直後に、データがある利用者にも一瞬だけ案内とその下のボタンが出てから、通常の表示に切り替わる。ボタンの位置が変わり、その間に押すと書き出しは始まるが、見た目が揺れる。 | 一瞬出ることを許容する（書き出しの結果は書き出し時点の件数で決まるので動作は壊れない）と前提に書くか、初期値のうちは案内を出さない条件を検討して決める。 | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| なし（設計段階で、実行できる変更が無い） | 未実行 | 実装前なので、ビルドとテストは対象外。`traceability.json` は感知器が通過済みで、AC1.2.3・AC3.1.1・AC3.1.2・AC3.2.1〜AC3.2.3 が U3 に割り当てられ、AC1.2.1・AC1.2.2 は U1 で `N/A`。ストーリーの受け入れ基準はすべて対応が取れている。 |

### Summary

U3 の状態遷移は、既存の `AnalyticsViewModel`（`compareAndSet`、結果が入ると `isExporting` が `false` に戻る、`onExportResultHandled()` で結果を消す）と矛盾せず、AC の割り当てと C3・C4 の形の維持も確認できた。残る主な懸念は、古い CSV の掃除の手順（検査・掃除・書き込みの順序、同名ファイル、通常ファイルだけを対象にすること）が曖昧なことと、C2 と U3 の境界への反映が KDoc と README だけに留まっていることで、Major は 2 件のため READY とする。人は、承認の前にこの 2 点の書き足しを判断してほしい。
