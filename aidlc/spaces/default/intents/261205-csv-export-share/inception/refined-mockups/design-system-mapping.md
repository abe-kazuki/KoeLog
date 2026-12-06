# デザインシステムとの対応 — CSV 書き出し

KoeLog は Material3（`ui/theme/Theme.kt`、Android 12 以上は Dynamic Color）を使い、独自の部品ライブラリは持たない。新しい部品は既存の Material3 部品の組み合わせで作り、色・文字・余白はテーマと既存画面に合わせる。

| 画面の要素 | 使う部品 | 既存での使用例・理由 |
|---|---|---|
| 書き出しボタン | `OutlinedButton` + `Icon(Icons.Default.Share)` + `Text` | 主な操作ではないため塗りつぶしではなく枠線のボタン。分析画面の見出しより目立たせない |
| 書き出し中の表示 | `CircularProgressIndicator`（18dp、線の太さ 2dp） | アイコンと同じ大きさで差し替え、ボタンの幅が変わらないようにする |
| 記録なし・失敗の知らせ | 既存の `SnackbarHost`（`MainActivity`） | 記録・編集の保存結果と同じ知らせ方に揃える |
| 0 件の案内 | 既存の `Text`（`bodyLarge`、`onSurfaceVariant`） | 文言は変えず、その下にボタンを足すだけ |
| 共有シート | Android 標準 `Intent.createChooser` | アプリ側の部品は使わない |

## 余白と配置

- ボタンは分析画面の `Column`（`padding(16.dp)`）の先頭に `Modifier.align(Alignment.End)` で置き、下に `12.dp` の余白を取ってから「練習の継続」を続ける。
- 0 件の案内のときは、案内の文字の下に `16.dp` 空けて中央に置く。

## 文言

| 場所 | 文言 |
|---|---|
| ボタン（通常） | CSV で書き出す |
| ボタン（書き出し中） | 書き出し中… |
| Snackbar（0 件） | 書き出す記録がありません |
| Snackbar（失敗） | 書き出しに失敗しました。もう一度お試しください |
| 共有シートのタイトル | CSV を共有 |

- 文言は Compose 内に日本語で書く（チームの約束。`strings.xml` はほぼ使わない。`aidlc/spaces/default/memory/team.md` の Code Style）。

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/refined-mockups-questions.md`（Q1 [Q1]、Q3 [Q3]）
- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（NFR1: 新しいライブラリを足さない）
- 進め方: `aidlc/spaces/default/intents/261205-csv-export-share/inception/practices-discovery/team-practices.md`
- 余白の値と文言は見た目の細部で、後から変えられる [assumption]
