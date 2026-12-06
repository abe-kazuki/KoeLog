# 操作の仕様 — CSV 書き出し

画面案は `mockups.md`、ストーリーは `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`、要件は `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`。

## 操作の流れ

```
Flow: CSV を書き出して送る
Persona: P1 練習する本人
Trigger: 分析画面の「CSV で書き出す」を押す
Steps:
  1. 分析画面（通常） -> ボタンを押す -> ボタンが「書き出し中…」で押せない状態になる
  2. 裏で全記録を読み、CSV を組み立て、キャッシュに koelog_yyyyMMdd.csv を書き出す
  3. 書き出し完了 -> 共有シートが開く。ボタンは通常の状態に戻る
  4. 共有シート -> 送り先を選ぶ -> 送り先アプリにファイルが渡る
Success outcome: 送り先アプリに CSV が添付されている
Error paths:
  - 記録が 0 件 -> 共有シートは開かず Snackbar「書き出す記録がありません」 -> ボタンは通常の状態
  - 読み出し・書き込みで例外 -> 共有シートは開かず Snackbar「書き出しに失敗しました。もう一度お試しください」 -> もう一度押せる
  - 共有シートを閉じた（キャンセル） -> 何もしない（エラー扱いにしない）
```

## 状態遷移

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Exporting: ボタンを押す
    Exporting --> Idle: 記録 0 件 / Snackbar「書き出す記録がありません」
    Exporting --> Idle: 失敗 / Snackbar「書き出しに失敗しました…」
    Exporting --> Idle: 成功 / 共有シートを開く
```
<!-- Text fallback: 通常（Idle）でボタンを押すと書き出し中（Exporting）になる。書き出し中からは、記録 0 件・失敗・成功のどれでも通常に戻り、それぞれ Snackbar を出すか共有シートを開く。書き出し中はボタンを押しても何も起きない。 -->

- 書き出し中の状態は画面（ViewModel）の状態として持つ。共有シートを開く・Snackbar を出すは一度だけの知らせとして画面に渡す（チームの約束: 状態は `StateFlow`、ワンショットの知らせは `SharedFlow`。`aidlc/spaces/default/memory/team.md` の Code Style）。
- 画面を回転して作り直しても、書き出し中の状態は保たれ、二重に始まらない。

## 部品の仕様

### ExportCsvButton

| Field | Value |
|---|---|
| Component | ExportCsvButton |
| Description | 全記録を CSV にして共有シートを開く操作 |
| Category | input（操作ボタン） |

#### States

| State | Description | Trigger |
|---|---|---|
| default | 共有アイコン + 「CSV で書き出す」。押せる | 画面表示 |
| focus | Material 標準のフォーカス表示 | 外付けキーボードやスイッチ操作 |
| pressed | Material 標準の押下の波紋 | タップ |
| loading | 回転表示（`CircularProgressIndicator`、アイコンと同じ 18dp）+ 「書き出し中…」。押せない | 書き出し中 |
| disabled | loading 中のみ。それ以外で押せなくなることはない | — |
| error | ボタン自体は default に戻る。知らせは Snackbar | 失敗 |
| empty | 記録 0 件でもボタンは default のまま表示する | 0 件 |

#### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| isExporting | boolean | yes | false | 書き出し中か。true で loading 表示にして押せなくする |
| onClick | () -> Unit | yes | — | 書き出しを始める |
| modifier | Modifier | no | Modifier | 置き場所の調整（右寄せなど） |

#### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| スマートフォン縦（主な対象） | コンテンツ先頭に右寄せ。文字は 1 行 |
| スマートフォン横・タブレット | 同じく右寄せ。幅は内容に合わせ、横に伸ばさない |
| 文字サイズ最大 | 文字が折り返しても押せる大きさを保つ（高さは最小 48dp） |

#### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | Compose の `OutlinedButton`（ボタンとして読み上げられる） |
| Keyboard interaction | フォーカスして Enter / スペースで押せる |
| Label / aria-label | 見える文字「CSV で書き出す」がそのまま名前になる。アイコンは飾りとして `contentDescription = null` |
| Contrast ratio | Material3 のテーマ色（Dynamic Color を含む）に従う。WCAG AA を満たす組み合わせ |
| Screen reader | 書き出し中は「書き出し中…、無効」と読まれる。結果の Snackbar は読み上げられる |
| Focus management | 書き出し後もフォーカスはボタンに残る。共有シートを閉じるとボタンに戻る |

#### Usage Example

```
ExportCsvButton(
  isExporting = state.isExporting,
  onClick = viewModel::exportCsv,
  modifier = Modifier.align(Alignment.End)
)
```

### Snackbar（既存の共有 Snackbar を使う）

| Field | Value |
|---|---|
| Component | Snackbar（`MainActivity` の `SnackbarHostState`） |
| Description | 0 件・失敗の知らせ |
| Category | feedback |

| State | 文言 | 操作 |
|---|---|---|
| 記録なし | 書き出す記録がありません | なし（自動で消える） |
| 失敗 | 書き出しに失敗しました。もう一度お試しください | なし（ボタンをもう一度押せばよい） |

- 新しい Snackbar の土台は作らず、既存のものを使う（`aidlc/spaces/default/codekb/KoeLog/architecture.md` の「通知」）。前の Snackbar が出ていれば置き換える。

### 共有シート

- Android 標準の共有シート（`ACTION_SEND`、`text/csv`、`EXTRA_STREAM` に `content://` URI、`FLAG_GRANT_READ_URI_PERMISSION`）。見た目と並びは端末が決める。
- 共有シートのタイトルは「CSV を共有」。

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/refined-mockups-questions.md`（Q1〜Q3 [Q1] [Q2] [Q3]）
- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`（US1.1, US1.2, US3.1, US3.2）
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（FR1.2, FR2.2, FR6.2〜FR6.4, NFR2）
- 状態と知らせの持ち方、UI テストを書かない方針: `aidlc/spaces/default/intents/261205-csv-export-share/inception/practices-discovery/team-practices.md`
- 共有シートのキャンセルを何もしない扱いにすること、Snackbar の文言、共有シートのタイトル [assumption]
