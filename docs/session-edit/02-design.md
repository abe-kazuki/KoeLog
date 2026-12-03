# 記録の編集：設計

- 状態：**承認済み**（2026-12-04、版4。A1〜A3、D1、D2 は案のとおり）
- もとにした要件：`01-requirements.md` 版3（承認済み）
- 次の段階：タスク分解（`03-tasks.md`）

## 承認で決めたこと

| # | 決めること | 案 | ほかの案 |
| --- | --- | --- | --- |
| A1 | DB の試験の方法 | **Robolectric を試験用の依存に加え**、本物の Room（メモリ上の DB）で試す | androidTest をエミュレータで手動実行する／DB は試験しない |
| A2 | ViewModel の分け方 | `RecordViewModel` 1つで新規と編集を扱い、画面は2つにする | 編集用の ViewModel を別に作る |
| A3 | 新規記録にも入れる直し | 保存の連打の防止と、保存に失敗したときのエラー表示を**新規にも**入れる | 編集だけに入れる |

理由は各節に書く。

## 全体

```
履歴詳細 ──編集──▶ 編集画面（session_edit/{id}）──保存──▶ Repository.updateSession
                       │                                    │ 差分を計算（純粋関数）
                       └ 入力欄は新規記録と共用              └ 1トランザクションで反映
```

DB のスキーマは変えない（version 3 のまま、Migration なし）。新しい画面は編集画面の1つ。クラスの関係と処理の流れは、下のクラス図とシーケンス図に示す。

## クラス図

`<<new>>` は新しく作るもの、`<<changed>>` は変えるもの。印の無いものは変えない。主な関数だけを書いている。

```mermaid
classDiagram
    direction TB

    class RecordScreen {
        <<changed>>
        新規記録
    }
    class SessionEditScreen {
        <<new>>
        編集、BackHandler
    }
    class SessionForm {
        <<new>>
        入力欄（共用）
    }
    class SessionDetailScreen {
        <<changed>>
        編集アイコン、削除の確認
    }
    class HistoryScreen {
        <<changed>>
        スワイプ削除の確認
    }
    class ConfirmDialog {
        <<new>>
    }

    class RecordViewModel {
        <<changed>>
        -editSessionId: Long?
        -original: PracticeSession?
        +uiState: StateFlow
        +events: SharedFlow
        +startEditDrill(index)
        +applyDrillInput()
        +startEditMistake(index)
        +applyMistakeInput()
        +save()
    }
    class RecordUiState {
        <<changed>>
        +loadState
        +isSaving: Boolean
        +isSaved: Boolean
        +drillEntries: List
        +mistakeEntries: List
        +editingDrillIndex: Int?
        +editingMistakeIndex: Int?
        +hasPendingInput() Boolean
        +hasChangesFrom(original) Boolean
    }
    class MistakeDraft {
        <<changed>>
        +id: Long
        +createdAt: LocalDateTime
    }
    class SessionDetailViewModel
    class HistoryViewModel

    class PracticeSessionRepository {
        <<changed>>
        +updateSession(session)
    }
    class PracticeSessionRepositoryImpl {
        <<changed>>
        +updateSession(session)
    }
    class SessionChanges {
        <<new>>
        +toInsert
        +toUpdate
        +toDelete
        +between(before, after)$ SessionChanges
    }
    class SessionNotFoundException {
        <<new>>
    }
    class PracticeSession

    class PracticeSessionDao {
        <<changed>>
        +findByIdWithDetails(id)
        +updateContent(id, date, warmupMemo, readingMemo) Int
    }
    class DrillRecordDao {
        <<changed>>
        +updateContent(sessionId, id, ...) Int
        +deleteByIds(sessionId, ids) Int
    }
    class MistakeDao {
        <<changed>>
        +updateContent(sessionId, id, ...) Int
        +deleteByIds(sessionId, ids) Int
    }

    RecordScreen --> SessionForm
    SessionEditScreen --> SessionForm
    SessionEditScreen --> ConfirmDialog
    SessionDetailScreen --> ConfirmDialog
    HistoryScreen --> ConfirmDialog
    RecordScreen --> RecordViewModel
    SessionEditScreen --> RecordViewModel
    SessionDetailScreen --> SessionDetailViewModel
    HistoryScreen --> HistoryViewModel
    RecordViewModel *-- RecordUiState
    RecordUiState *-- MistakeDraft
    RecordViewModel --> PracticeSessionRepository
    SessionDetailViewModel --> PracticeSessionRepository
    HistoryViewModel --> PracticeSessionRepository
    PracticeSessionRepository <|.. PracticeSessionRepositoryImpl
    PracticeSessionRepositoryImpl ..> SessionChanges
    PracticeSessionRepositoryImpl ..> SessionNotFoundException
    PracticeSessionRepositoryImpl --> PracticeSessionDao
    PracticeSessionRepositoryImpl --> DrillRecordDao
    PracticeSessionRepositoryImpl --> MistakeDao
    SessionChanges ..> PracticeSession
```

依存の向きは今までと同じ（UI → ViewModel → Repository → DAO）。`SessionChanges` は `data/model` に置き、UI にも Room にも依存しない。

## シーケンス図

### 編集画面を開く（R1、R17）

```mermaid
sequenceDiagram
    actor User as ユーザー
    participant Detail as SessionDetailScreen
    participant App as KoeLogApp
    participant Edit as SessionEditScreen
    participant VM as RecordViewModel
    participant Repo as Repository

    User->>Detail: 編集アイコンを押す
    Detail->>App: onEdit(sessionId)
    App->>Edit: session_edit/{id} に移動
    Edit->>VM: 生成（loadState = Loading）
    VM->>Repo: getSessionById(id) を1回だけ読む
    alt 記録がある
        Repo-->>VM: PracticeSession
        VM->>VM: original に保持し、入力欄に展開
        VM-->>Edit: loadState = Ready
        Edit-->>User: 内容が入った編集画面
    else 記録がない
        Repo-->>VM: null
        VM-->>Edit: loadState = NotFound
        Edit->>App: onNotFound()
        App-->>User: 「記録が見つかりません」を出して前の画面に戻る
    end
```

### 1件の中身を直す（R4〜R7、R13）

```mermaid
sequenceDiagram
    actor User as ユーザー
    participant Form as SessionForm
    participant VM as RecordViewModel
    participant State as RecordUiState（純粋関数）

    User->>Form: 追加済みの1件を押す
    Form->>VM: startEditDrill(index)
    VM->>State: hasPendingInput()
    alt 書きかけがある
        VM-->>User: 「追加していない入力があります」
    else 書きかけがない
        VM->>State: 1件を入力欄に読み込む
        State-->>Form: ボタンが「この種目を更新」に変わる
        User->>Form: 直して「この種目を更新」を押す
        Form->>VM: applyDrillInput()
        alt 入力が正しくない
            VM-->>User: エラー（新規と同じ）
        else 入力が正しい
            VM->>State: 元の位置に反映（id はそのまま）
            State-->>Form: 入力欄が空に戻る
        end
    end
```

この時点では DB は変わらない。反映されるのは保存したときだけ。

### 保存する（R8〜R13、R17）

```mermaid
sequenceDiagram
    actor User as ユーザー
    participant Edit as SessionEditScreen
    participant VM as RecordViewModel
    participant Repo as RepositoryImpl
    participant DB as Room（1トランザクション）
    participant App as KoeLogApp

    User->>Edit: 「更新する」を押す
    Edit->>VM: save()
    alt 保存中である
        VM->>VM: 何もしない（R11）
    else 書きかけがある、または全部空
        VM-->>User: エラー（R12、R13）
    else 保存できる
        VM->>VM: isSaving = true
        VM->>Repo: updateSession(session)
        Repo->>DB: 今の記録を読む
        alt 記録がない
            Repo-->>VM: SessionNotFoundException
        else 記録がある
            Repo->>Repo: SessionChanges.between(今の記録, 編集後)
            Repo->>DB: 本体を UPDATE（createdAt は触らない）
            Repo->>DB: 子を削除 → 更新 → 追加
            alt 件数が違う、または失敗
                DB-->>Repo: すべて取り消し
                Repo-->>VM: 例外
            else 成功
                DB-->>Repo: 確定
                Repo-->>VM: 完了
            end
        end
        VM->>VM: isSaving = false
        alt 成功した
            VM-->>Edit: isSaved = true
            Edit->>App: onSaved()
            App-->>User: 詳細に戻り「更新しました」
        else 失敗した
            VM-->>User: エラーを知らせる（入力は残す）
        end
    end
```

### 保存せずに戻る（R14、R15）

```mermaid
sequenceDiagram
    actor User as ユーザー
    participant Edit as SessionEditScreen
    participant State as RecordUiState（純粋関数）
    participant App as KoeLogApp

    User->>Edit: 戻る（画面のボタン、端末の操作）
    Edit->>State: hasChangesFrom(original)
    alt 保存中である
        Edit->>Edit: 何もしない
    else 変更がない
        Edit->>App: 戻る
    else 変更がある
        Edit-->>User: 「変更を破棄しますか？」
        alt 破棄する
            User->>Edit: 破棄
            Edit->>App: 戻る（DB は変わらない）
        else 続ける
            User->>Edit: キャンセル
            Edit-->>User: 編集を続ける
        end
    end
```

### 削除する（R18、R19）

```mermaid
sequenceDiagram
    actor User as ユーザー
    participant Screen as 詳細 / 履歴一覧
    participant VM as 各 ViewModel
    participant Repo as Repository

    alt 詳細画面
        User->>Screen: 削除アイコンを押す
    else 履歴一覧
        User->>Screen: スワイプする
        Screen->>Screen: confirmValueChange が false を返し、カードを元に戻す
    end
    Screen-->>User: 「この記録を削除しますか？」
    alt 削除する
        User->>Screen: 削除
        Screen->>VM: delete(session)
        VM->>Repo: deleteSession(session)
        Note over Repo: 種目記録と間違いも CASCADE で消える
        Screen-->>User: 一覧に表示（詳細からは一覧に戻る）
    else やめる
        User->>Screen: キャンセル
        Screen-->>User: 何も変わらない
    end
```

## データ層

### 差分で更新する

編集前の記録と編集後の記録を比べ、変わったものだけを DB に反映する。

| 対象 | 追加 | 更新 | 削除 |
| --- | --- | --- | --- |
| 種目記録・間違い | `id` が 0 のもの | `id` が同じで内容が違うもの | 編集後に無い `id` |
| 記録本体 | なし | 日付とメモだけを UPDATE | なし |

- 計算は純粋関数 `SessionChanges.between(before, after)`（`data/model`）に切り出す。どの `id` にも当てはまらない子（別の記録の子など）があれば、例外にする
- 更新は列を指定した `UPDATE` で行い、`createdAt` には触れない（R10）。`updateSession` は、`createdAt` を含む Entity 全体を書き戻さない
- 変えていない子には UPDATE を出さない。読めない値（未知の `KanaRow` 名など）が入っている子も、触らなければそのまま残る

**選ばなかった案**

- **全部消して入れ直す**：ID と作成日時が変わり、R10 に反する
- **`@Insert(REPLACE)` で記録本体を上書きする**：SQLite の REPLACE は削除してから挿入するので、外部キーの CASCADE で**種目記録と間違いが消える**。使わない

### Repository と DAO

```kotlin
// PracticeSessionRepository
/** [session] の内容で保存済みの記録を更新する。記録が無ければ SessionNotFoundException */
suspend fun updateSession(session: PracticeSession)
```

1. `withTransaction` の中で、今の記録を読む。無ければ `SessionNotFoundException`（R17）
2. `SessionChanges.between(今の記録, 編集後)` で差分を求める
3. 本体を UPDATE、子を削除 → 更新 → 追加の順に反映する
4. UPDATE の件数が想定と違えば例外にする。例外ならすべて取り消される（R9）

追加する DAO の関数（どれも更新した件数を返す）：

- `PracticeSessionDao`：`updateContent(id, date, warmupMemo, readingMemo)`、トランザクション内で1回読む `findByIdWithDetails(id)`
- `DrillRecordDao`：`updateContent(...)`、`deleteByIds(sessionId, ids)`
- `MistakeDao`：`updateContent(...)`、`deleteByIds(sessionId, ids)`

子の UPDATE と DELETE は `sessionId` も条件に入れ、ほかの記録の子を書き換えないようにする。

### 並び順

`@Relation` の取得順は SQL では保証されていない。`toDomain()` で子を `id` の昇順に並べ、直しても順番が変わらないようにする（R6）。追加した子は末尾に付く。

## 画面の状態（純粋関数）

`RecordUiState` を編集にも使えるようにし、判定を Android に依存しない関数にする。

- `MistakeDraft` に `id` と `createdAt` を足す。種目記録は `DrillRecord` の `id` をそのまま使う
- 追加済みの1件を直すとき、どの件かを `editingDrillIndex` / `editingMistakeIndex` で持つ

| 関数 | 内容 | 要件 |
| --- | --- | --- |
| `hasPendingInput()` | 入力欄に書きかけがあるか。直している最中は、元の1件と違うか | R13、R15 |
| `hasChangesFrom(original)` | 前後の空白と崩れた音の並びをそろえて比べる。書きかけがあれば変更あり | R14、R15 |
| `startEditDrill(index)` など | 1件を入力欄に読み込む | R4、R5 |
| `applyDrillInput()` など | 検査して、末尾に追加または元の位置に反映する | R4〜R7 |

- 1件を直している間、ボタンは「この種目を追加」から「この種目を更新」に変わり、「やめる」を出す
- 書きかけがあるときは「入力を消す」を出す（種目・間違いの両方、新規でも、D2）。アクセント型は一度選ぶと未選択に戻せず、これが無いと R13 のせいで要らない間違いを追加するまで保存できないため。1件を直している間は「やめる」がこれを兼ねる
- 書きかけがあるときに別の1件を開こうとしたら、書きかけを捨てずに「追加していない入力があります」と知らせる
- 直している1件を削除したら、直すのをやめて入力欄を空にする。前の件を削除したら番号をずらす

## ViewModel（A2）

`RecordViewModel(repository, editSessionId: Long? = null)` とし、`null` なら新規、あれば編集。

- 編集のときは、開いたときに**一度だけ**記録を読む。Flow を購読し続けると、DB の変化で入力中の内容が上書きされるため
- 保存中は `isSaving` を立て、次の保存を受け付けない（R11、A3）
- 保存の例外を捕まえて `RecordEvent.Error` を出し、入力は残す（R9、A3）。今は捕まえておらず、失敗するとアプリが落ちる。`CancellationException` は投げ直す
- 編集の「保存できた」は、イベントではなく `RecordUiState.isSaved` で持つ（D1）。`events` は溜めない `SharedFlow` で、画面はエラーの Snackbar が消えるまで次を受け取らないため、閉じるのが遅れる。回転で受け手がいない瞬間に重なると失われる。閉じるときは `popBackStack(SESSION_EDIT_ROUTE, inclusive = true)` とし、2回呼ばれても詳細まで閉じないようにする。新規の `RecordEvent.Saved` は今のまま
- 読み込みの状態も、イベントではなく `RecordUiState.loadState`（`Loading` / `Ready` / `NotFound`）で持つ。`SharedFlow` のイベントは、画面が受け取り始める前に出すと失われるため
- 記録が見つからないとき（R17）
  - **開いたとき**：知らせて前の画面に戻る
  - **保存したとき**：エラーを知らせて編集画面に残り、入力を残す（作り直さない）
- 保存に成功したら、新規は入力を空にする（今と同じ）。編集は空にせずに画面を閉じる（空にすると、閉じるまでの間に変更ありと判定されるため）

**A2 の理由**：入力を更新する関数が約20個あり、新規と編集で同じ。違うのは最初の読み込みと保存だけ。別にすると、検査や R13 の直しを2か所に入れることになる。README の「Screen と ViewModel が1対1」からは外れるので、設計判断に書き足す。

## 画面

- `RecordScreen` の入力欄を `SessionForm`（`ui/record`）に切り出し、新規と編集で使う。ボタンの文言は「記録する」「更新する」
- `SessionEditScreen`（`ui/record`）：戻るボタン付きの上部バーと `SessionForm`。`BackHandler` で端末の戻る操作も受け、変更があれば破棄の確認を出す（R14、R15）。保存中は戻れないようにする
- `SessionDetailScreen`：上部バーに編集アイコンを足す。削除は確認を出してから行う（R18）
- `HistoryScreen`：スワイプでは消さず、`confirmValueChange` で確認を出して `false` を返し、カードを元の位置に戻す（R19）。確認する記録は ID で持ち、表示する内容は最新の一覧から引く
- `ConfirmDialog`（`ui/components`）：破棄・削除の確認で共用する
- ナビゲーション：`session_edit/{sessionId}`（`launchSingleTop`）。下部のナビゲーションは、今の判定のままで出ない（R2）

**保存後の知らせ**：編集画面の中で Snackbar を出すと、画面を閉じたときに一緒に消える。「更新しました」は `KoeLogApp` 側で出す。

## DB の試験（A1）

既存の記録を壊さないことが、この機能で一番大事な点。差分の計算は純粋関数で試せるが、UPDATE 文・トランザクションの取り消し・外部キーは、本物の DB でないと確かめられない。

- Robolectric なら `testDebugUnitTest` に含まれ、PR 作成前の Hook（将来は CI）で毎回動く
- 代わりに、試験用の依存（`robolectric`、`androidx.test:core`）が増え、試験の時間が延びる
- compileSdk 34 と今の Gradle で動くかは**まだ確かめていない**。最初のタスクで確かめ、動かなければ androidTest に切り替える

## 要件との対応

| 要件 | 実現する場所 | 確かめ方 |
| --- | --- | --- |
| R1、R2 | 詳細画面、ナビゲーション | エミュレータ |
| R3〜R7 | 画面の状態の純粋関数、`SessionForm` | ユニットテスト、エミュレータ |
| R8 | `updateSession`、既存の Flow | DB の試験（再取得）、エミュレータ |
| R9、R10、R17 | `updateSession`、DAO | DB の試験 |
| R11 | `isSaving` | ViewModel の試験、DB の試験 |
| R12、R13 | 画面の状態の純粋関数 | ユニットテスト |
| R14、R15 | `hasChangesFrom`、`SessionEditScreen` | ユニットテスト、エミュレータ |
| R16 | 既存の処理 | 既存の試験、エミュレータ |
| R18、R19 | 詳細・一覧、`ConfirmDialog` | エミュレータ |

R11 の ViewModel の試験には `kotlinx-coroutines-test` が要る（試験用の依存）。A1 に含める。

## 影響と残る危険

- **新規記録の画面も変わる**：R13（書きかけで止める）、P2（追加済みの件を直せる）、A3、入力欄の切り出し。見た目の崩れはエミュレータで確かめる
- **分析**：集計のクエリは変えない。日付や BPM を直すと、連続日数や自己ベストは新しい値で計算し直される（Q3 のとおり）
- **スワイプ**：Material3 の版（Compose BOM 2024.02.00）で、`false` を返したカードが元に戻るかは、エミュレータで確かめる

## README の更新（実装と同じコミット）

- 構成図：`SessionForm`、`SessionEditScreen`、`SessionChanges`、`ConfirmDialog` など
- 設計判断：差分で更新する理由、REPLACE を使わない理由、ViewModel を共用する理由、削除の確認
- 画面構成：編集画面を追加し、記録・履歴・履歴詳細を更新する

## 変更の記録

| 版 | 変わったこと | きっかけ |
| --- | --- | --- |
| 1 | 最初の案 | 要件 版3 |
| 2 | クラス図とシーケンス図を追加。図にして見つかった3点を直した：読み込みの結果をイベントから状態に変更、記録が無いときの動きを開いたときと保存したときで分けた、編集の保存後は入力を空にしない | 承認前のレビューでの指摘。**承認** |
| 3 | D1（編集の保存完了を状態で持つ）と D2（書きかけを消す操作）を反映。**承認** | タスク分解でコードと照らして見つかった |
| 4 | 実装に合わせた：破棄の確認と戻る判定は ViewModel（`requestClose`）で持つ。保存中は入力を受け付けない。編集の日付に年を出す。新規の知らせは前のものを消してすぐ出す（`RecordEvent.Saved` はイベントのまま）。押した1件の入力欄までスクロールする。**後の3点は承認を得た** | 総点検（`04-review.md`） |
