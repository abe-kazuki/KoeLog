# KoeLog

俳優志望者向けのトレーニング記録アプリ。日々の練習内容（ウォームアップ・滑舌・音読）と、種目ごとの滑舌評価（BPM・母音/子音の明瞭さ・響き・崩れた音）、アクセント間違いを1つの練習セッションとして記録し、履歴の振り返りと傾向分析ができる。

## 技術スタック

- Kotlin
- Jetpack Compose + Material3
- Room (ローカルDB)
- Navigation Compose
- テスト: JUnit4・Robolectric・Roborazzi（スクショの差分）・GitHub Actions

## アーキテクチャ

MVVM + Repository パターン。DIは手動（Application クラスで生成）。

```
app/src/main/java/com/abekazuki/koelog/
│
├── KoeLogApplication.kt          # Application（DB・Repository・CSV書き出しの生成）
├── MainActivity.kt                # Single Activity + NavHost + BottomNavigation
│
├── core/                           # 2つ以上の feature で使うもの（feature を import しない）
│   ├── model/                      # 共有のドメインモデル
│   │   ├── AccentType.kt          # アクセント型の定義（enum）
│   │   ├── AccentGroup.kt         # 履歴の絞り込み用のアクセント型の4分類（平板/頭高/中高(2〜5型)/尾高）
│   │   ├── RecordKind.kt          # 履歴の絞り込み用の記録の種類（滑舌/発声/アクセント間違い）
│   │   ├── SessionFilter.kt       # 履歴の絞り込み条件（検索語・アクセント型・記録の種類・期間。すべてAND）
│   │   ├── LikeEscape.kt          # LIKE の検索語の \ % _ をエスケープする純粋関数（SQLの ESCAPE '\' と組）
│   │   ├── KanaRow.kt             # 崩れた音を記録するための「行」の定義（enum）
│   │   ├── Mistake.kt             # アクセント間違い（セッションに従属）
│   │   ├── DrillRecord.kt         # 滑舌の種目記録（BPM・5段階評価・崩れた音。セッションに従属）
│   │   ├── VoiceRecord.kt         # 発声の種目記録（持続秒数・息の支え/声量/音程の安定の5段階評価・メモ。セッションに従属）
│   │   ├── BpmHistoryPoint.kt     # 分析画面向けのBPM推移1点分
│   │   ├── RatingHistoryPoint.kt  # 分析画面向けの日ごとの評価平均
│   │   ├── VoiceSecondsHistoryPoint.kt # 分析画面向けの発声の秒数推移1点分
│   │   ├── SessionChanges.kt      # 記録の編集前と編集後の差分（追加・更新・削除する子）の計算
│   │   └── PracticeSession.kt     # 練習セッション（日付・メモ・滑舌の種目記録・発声の記録・間違いをまとめて保持）
│   ├── database/
│   │   ├── KoeLogDatabase.kt      # Room Database
│   │   ├── Migrations.kt          # スキーマ移行（2→3: bpm_records → drill_records、3→4: voice_records を追加）
│   │   ├── Converters.kt          # LocalDate用のTypeConverter
│   │   ├── entity/
│   │   │   ├── PracticeSessionEntity.kt
│   │   │   ├── DrillRecordEntity.kt # sessionId外部キー（CASCADE削除）
│   │   │   ├── VoiceRecordEntity.kt # 表 voice_records。sessionId外部キー（CASCADE削除）
│   │   │   └── MistakeEntity.kt   # sessionId外部キー（CASCADE削除）
│   │   ├── relation/
│   │   │   └── PracticeSessionWithDetails.kt # セッション+種目記録+間違い+発声の記録のRoom Relation
│   │   └── dao/
│   │       ├── PracticeSessionDao.kt # 一覧・条件をまとめた絞り込み（検索語・アクセント型・記録の種類・期間）・ID取得（すべてRelation付き）・列を指定した更新・練習した日付の取得
│   │       ├── DrillRecordDao.kt     # 挿入・列を指定した更新・削除・BPM推移/種目別の自己ベスト/評価推移/崩れた音/過去の種目名のクエリ
│   │       ├── VoiceRecordDao.kt     # 挿入・列を指定した更新・削除・発声の秒数推移のクエリ
│   │       └── MistakeDao.kt         # 挿入・列を指定した更新・削除・アクセント/単語別の集計クエリ
│   ├── data/                       # Repository
│   │   ├── PracticeSessionRepository.kt
│   │   ├── SessionNotFoundException.kt # 更新しようとした記録がすでに無いことを表す
│   │   └── PracticeSessionRepositoryImpl.kt # Entity ↔ Domain の変換とトランザクションを担当
│   └── ui/
│       ├── theme/                  # Material3 テーマ定義
│       │   ├── Color.kt
│       │   └── Theme.kt
│       └── components/             # 2つ以上の画面で使う共通コンポーネント
│           ├── ConfirmDialog.kt    # 削除・破棄の前の確認
│           ├── DrillRecordText.kt  # 種目記録の表示用文字列（評価・崩れた音・要約）
│           └── VoiceRecordText.kt  # 発声の記録の表示用文字列（評価・要約）
│
├── feature/                        # 画面ごとの機能（feature 同士は import しない）
│   ├── record/                     # 記録画面（セッションの作成・編集）
│   │   ├── model/
│   │   │   ├── ExercisePreset.kt  # 定番種目（アメンボ・外郎売など）と基準テキスト
│   │   │   └── VoiceExercisePreset.kt # 発声のプリセット（ロングトーン・腹式呼吸・リップロール・ハミング）
│   │   └── ui/
│   │       ├── RecordScreen.kt    # 新規記録
│   │       ├── SessionEditScreen.kt # 保存済みの記録の編集（破棄の確認）
│   │       ├── SessionForm.kt     # 入力欄（新規と編集で共用）
│   │       ├── AccentTypeSelector.kt # アクセント型ドロップダウン
│   │       ├── RatingSelector.kt  # 1〜5の5段階評価セレクタ
│   │       ├── RecordUiState.kt   # 入力の状態と判定（書きかけ・変更の有無・入力のチェック）の純粋関数
│   │       └── RecordViewModel.kt
│   ├── history/                    # 履歴画面
│   │   ├── model/
│   │   │   └── SessionSummary.kt  # 履歴詳細向けの1セッション分のまとめ（種目数・発声の数・アクセント間違い数）の計算
│   │   └── ui/
│   │       ├── HistoryScreen.kt    # 検索バー・期間フィルタ・種類チップ・アクセント型チップ付きセッション一覧、スワイプ削除（確認あり）
│   │       ├── HistoryViewModel.kt
│   │       ├── PracticeSessionCard.kt # セッション記録カード（履歴一覧用。メモ・種目記録・発声・アクセント間違いの要約）
│   │       ├── DeleteSessionDialog.kt # 記録の削除の確認（詳細と一覧のスワイプで共用）
│   │       ├── HistoryPeriod.kt    # 期間フィルタ（すべて/今週/今月）と基準日からの日付範囲の計算
│   │       ├── SessionDetailScreen.kt # セッション詳細（種目数・発声の数・アクセント間違い数のまとめ、全文表示・発声の記録・編集・削除）
│   │       └── SessionDetailViewModel.kt
│   └── analytics/                  # 分析画面
│       ├── model/
│       │   ├── PracticeStats.kt   # 練習の継続指標（連続日数・最長記録・今週/今月の練習日数）の計算
│       │   ├── PracticeLogCsv.kt  # 練習記録を14列・1件1行の明細CSVの文字列にする純粋関数とファイル名
│       │   └── VoiceSecondsTrend.kt # 発声の秒数の推移を種目別（直近6件と最長）にまとめる純粋関数
│       ├── data/export/
│       │   ├── CsvFileExporter.kt # CSVをファイルに書き、共有用のURIを文字列で返す（interface）
│       │   └── AndroidCsvFileExporter.kt # キャッシュの exports/ に書き、前のCSVを消して、FileProvider の content:// URI を返す
│       └── ui/
│           ├── AnalyticsScreen.kt  # 練習の継続・アクセント型別ミス数・よく間違える単語・BPM推移（種目別の自己ベスト付き）・発声の秒数の推移（種目別の最長付き）・滑舌の評価推移・崩れやすい音、CSVで書き出すボタン（書き出し中・記録なし・失敗の表示）
│           ├── AnalyticsViewModel.kt # 分析の集計に加え、CSVの書き出し（exportState）
│           ├── ExportState.kt      # CSV書き出しの状態と結果（Ready / NoRecords / Failed）
│           ├── ShareIntent.kt      # 書き出したCSVを共有シートで送るIntent
│           └── RatingLineChart.kt  # 評価推移の折れ線グラフ（Canvas描画）
│
└── navigation/                     # BottomNav の定義（destination enum）。どの feature も import してよい
    └── KoeLogNavGraph.kt

app/src/main/res/xml/file_paths.xml # FileProvider で公開するのはキャッシュの exports/ だけ
```

### データの流れ

```
[UI (Compose)] → [ViewModel] → [Repository] → [DAO] → [Room DB]
                  StateFlow ←    Flow ←         Flow ←
```

- **DAO**: `Flow` を返すことでデータ変更時にUIが自動更新
- **Repository**: `Entity ↔ Domain Model` の変換を担当。UI層はRoomを意識しない。セッション保存は`database.withTransaction`で1トランザクションにまとめる。発声の記録（`voice_records`）も滑舌の種目記録と同じく、保存で一緒に挿入し、更新では`SessionChanges`の差分だけを反映する
- **ViewModel**: `StateFlow` で状態を公開。`SharedFlow` でワンショットイベント（Snackbar等）を通知
- **発声の秒数の推移**: `AnalyticsViewModel` → Repository の `getVoiceSecondsHistory()` → `VoiceRecordDao` の秒数推移のクエリ（`seconds`が入っている記録だけ、日付順）。種目別のまとめ（直近6件と最長）は`VoiceSecondsTrend.from()`で行う
- **履歴の絞り込み**: `HistoryViewModel` が検索語・期間・アクセント型・記録の種類を `SessionFilter` にまとめ、Repository の `getFilteredSessions()` → DAO の `getFilteredWithDetails()` の1本のクエリで取得する。検索語のエスケープ（`LikeEscape`）と、記録の種類（`RecordKind`）からDAOの3つのフラグ（`requireDrill`・`requireVoice`・`requireMistake`）への変換はRepositoryで行う
- **CSV書き出し**: `AnalyticsViewModel` → `CsvFileExporter`（`feature/analytics/data/export`）。Exporter はファイルを書いて共有用の URI を返すだけで、DB には触れない。記録は Repository の `getAllSessions()` から読む

### 設計判断

| 判断 | 理由 |
|------|------|
| `PracticeSession`を親、`DrillRecord`/`Mistake`を子（外部キー+CASCADE削除）に | 「練習した日があり、その中で気づいた間違い」という実際の流れに合わせた構造。セッション削除で関連データも自動的に消える |
| 滑舌の評価は「種目ごと」に記録（`DrillRecord`） | 「130bpmは鼻腔に当てる」「『た』から崩れる」のように、気づきが種目単位で生まれるため。BPM・評価はすべて任意（割り箸発声のようにBPMの無い種目も記録できる） |
| 評価は5段階の整数（未評価はnull）、崩れた音は`KanaRow.name`のカンマ区切り | 日ごとの平均を`AVG`で集計でき、未評価は平均から自動的に除外される。崩れた音は件数が少ないのでKotlin側で集計 |
| 種目名の候補は「定番プリセット + 過去に入力した種目名」 | 管理画面を作らずに自作種目も候補に出せる。`ExercisePreset.referenceText`は将来の音声解析（認識結果との比較）用 |
| 発声は`DrillRecord`に相乗りせず、別の型・別の表（`VoiceRecord` / `voice_records`）にする | 記録する項目が違う（BPM・崩れた音・明瞭さではなく、持続秒数・息の支え・声量・音程の安定）。同じ表に入れると使わない列が増え、BPM推移や評価推移の集計に発声が混ざるため。既存の表に触らずに足せるので、移行（3→4）も表の追加だけで済む |
| 発声のプリセットは`defaultExercisePresets`とは別のリスト（`voiceExercisePresets`）に持ち、候補はプリセット4つだけ | 滑舌の候補に発声の種目が混ざらないようにし、既存の滑舌のプリセットを変えずに済むため。過去に入力した発声の種目名は候補に出さない（種目名を取るクエリを足さずに済み、自由入力で自作の種目も記録できる） |
| Entity と Domain Model を分離 | UI層がDB構造に依存しない。`weakSounds`のように保存形式（文字列）とドメイン型（`List<KanaRow>`）を変換できる |
| DIはHiltではなく手動 | v1の規模では過剰。Applicationクラスでシングルトン生成 |
| Feature 単位でパッケージ分割（`feature/<画面>/` に model・ui・data、共有は `core/`、画面遷移は `navigation/`）。feature 同士・`core` → `feature` は import しない | 1つの画面に関わるものが1か所にまとまる。2つ以上の feature で使うものだけ `core/` に置き、依存の向きを一方向にする。Screen + ViewModel は1:1対応で同じ `ui` パッケージに置く |
| 集計・検索クエリはDAOで実行 | 全件取得してKotlinで集計するより効率的 |
| 練習の連続日数はKotlin側（`PracticeStats`）で計算 | 連続判定はSQLだと複雑になる。DAOは練習した日付の一覧だけを返し、計算は純粋関数にしてユニットテストできるようにした |
| 連続記録は「今日未練習でも昨日まで続いていれば継続中」、日数はセッション数ではなく練習した日の数 | 朝の時点で記録が0に見えると続ける意欲が下がるため。1日に複数セッションあっても1日と数える |
| 分析画面の「今週」「今月」の練習日数は今日までを数える。週は月曜始まり | 週の区切りは履歴画面の期間フィルタに揃えた。「練習の継続」は実際にやった日を数える指標なので、DatePickerで先の日付を選んだ記録は含めない（履歴の期間フィルタは記録を見返す用途なので週・月の全体を対象にする）。`feature/analytics`から`feature/history`の`HistoryPeriod`に依存しないよう（feature 同士は import しない）、週の開始日は`PracticeStats`内で計算する |
| セッション保存はRepository層でトランザクション化 | セッション本体・種目記録・間違い・発声の記録の4テーブルへの挿入を原子的に行うため |
| 記録の入力の判定（書きかけ・変更の有無・入力のチェック）と1件の反映は`RecordUiState`の純粋関数で行う | 条件の組み合わせが多く、画面を動かさずにユニットテストで確かめるため。できない操作は状態を変えずに理由（`InputResult.Rejected`）を返す |
| `RecordViewModel`は新規と編集で共用する（`editSessionId`がnullなら新規） | 入力を更新する関数が約20個あり新規と編集で同じで、違うのは最初の読み込みと保存だけのため。「Screen + ViewModelが1:1」の例外。編集する記録は、入力中の内容が上書きされないよう一度だけ読む |
| 編集の読み込みと保存の完了は、イベント（`SharedFlow`）ではなく状態（`loadState` / `isSaved`）で持つ | イベントは溜めないので、画面が受け取れない瞬間（受け取り始める前、Snackbarの表示中、回転中）に失われたり遅れたりするため。エラーの知らせと新規の「記録しました」は、失われても入力や記録は残るのでイベントのままにしている |
| 入力欄の書きかけを消すボタン（「入力を消す」「やめる」）を付ける | アクセント型は一度選ぶと未選択に戻せない。書きかけがあると保存を止めるので、これが無いと、誤って選んだときに要らない間違いを追加するまで保存できなくなる |
| 記録の保存は書きかけの入力があれば止め、保存中は次の保存も入力も受け付けず、失敗したら入力を残す | 「追加」を押し忘れた内容が黙って捨てられる、連打で二重に保存される、失敗でアプリが落ちる、を防ぐため。新規と編集で同じ |
| 記録の削除は、詳細でもスワイプでも確認を出してから行う | 子も含めて元に戻せないため。詳細では編集と削除のアイコンが並び、押し間違えやすい。スワイプは`confirmValueChange`で`false`を返してカードを元の位置に戻し、確認で「削除」を選んだときだけ消す |
| 記録の更新は、今の記録との差分（`SessionChanges`）だけを列を指定した`UPDATE`などで反映する | 全部消して入れ直すと、子のIDと作成日時が変わる。`@Insert(REPLACE)`は行を削除してから挿入するので、外部キーのCASCADEで子が消える。変えていない子には触らず、件数が想定と違えばすべて取り消す。子は`id`順に読み、直しても並びが変わらないようにする。`UPDATE`と`DELETE`は`sessionId`も条件に入れ、ほかのセッションの子に触らない |
| スキーマ変更は正式な`Migration`で行う（`fallbackToDestructiveMigration`は使わない） | 実データが入り始めたため。2→3で`bpm_records`を`drill_records`に移し替え、既存のBPM記録を引き継ぐ。3→4は発声の表`voice_records`を足すだけで、既存の表には触らない |
| 例外としてv1からの更新だけは`fallbackToDestructiveMigrationFrom(1)`でDBを作り直す | v1はセッション導入前のスキーマ（`mistakes`に`sessionId`が無い）で、v1→v2はもともと作り直し前提だった。v1のまま残っていた端末が1→3の移行経路が無くクラッシュしたため |
| BPMの自己ベストは種目ごとの全期間の最高BPMをDAOの`MAX`で集計 | 推移は直近6回しか見えないため、それより前に出した最高記録も目標として見えるようにした。種目名の完全一致でまとめ、BPMを記録していない回は除外する |
| 発声の秒数の推移は、BPM推移と同じ見せ方（種目別に直近6回と全期間の最長）。最長はDAOに集計を足さず、推移と同じデータから`VoiceSecondsTrend.from()`で求める | 推移のFlowが秒数の入った記録をすべて返すので、別のクエリを足すより1か所で計算するほうが単純なため。秒数を入れた発声の記録が無いときも見出しと案内を出し、発声も記録できることに気づけるようにした |
| 評価推移グラフは外部ライブラリを使わずCanvasで描画 | 3本の折れ線だけなので依存を増やすほどではない |
| 履歴の期間フィルタは「すべて/今週/今月」のプリセット。週は月曜始まりで、範囲は週・月の全体 | 見返したい単位が「今週・今月」のため、日付を選ばせるより1タップで切り替えられる方を優先。期間の計算は`HistoryPeriod.range()`（純粋関数）で行い、絞り込みはDAOのクエリ（両端を含む日付の範囲）で行う。範囲を今日までにしないのは、DatePickerで先の日付を選んだ記録も同じ週・月として見えるようにするため |
| 履歴の取得は、条件（検索語・期間など）を`SessionFilter`にまとめ、DAOの1本のクエリ（`getFilteredWithDetails`）で絞り込む。指定の無い条件はSQLの`:x IS NULL OR …`で外す | 条件ごとの組み合わせでメソッドを分けると、条件が1つ増えるたびにDAOとRepositoryのメソッドが倍に増える（検索語×期間で4本、アクセント型を足すと8本）。並び（日付の新しい順、同じ日なら作成日時の新しい順）と`Flow`による自動更新は今までと同じ |
| 検索語はメモ（`warmupMemo`・`readingMemo`）に加えてアクセント間違いの単語（`mistakes.word`）にも部分一致で当て、単語は`EXISTS`で判定する | 間違えた単語からその日の練習を探せるようにするため。`JOIN`だと当たった単語の数だけ同じセッションが並ぶので、`EXISTS`で1回だけにする。空白だけの検索語は絞り込まず、前後の空白は削らずにそのまま検索する |
| 検索語の`%`・`_`は文字として扱う（`LikeEscape.escape()`で`\`を前に付け、SQLは`ESCAPE '\'`） | 「50%」や「_」で検索したときにワイルドカードとして働き、関係ない記録まで当たるのを防ぐため。エスケープ文字の`\`自体も先にエスケープし、`\`を含む語も文字として検索できる。エスケープはRepositoryで行い、DAOはエスケープ済みの語を受け取る |
| 履歴のアクセント型の絞り込みは、正しいアクセント型（`correctAccentCode`）で判定し、平板型・頭高型・中高型（2〜5型をまとめる）・尾高型の4分類から1つだけ選ぶ。検索語・期間とはANDで、間違いのどれか1つが当たればそのセッションを出す（`EXISTS`） | 正しい型で判定するのは、分析画面の「アクセント型別ミス数」と同じ基準にそろえるため。中高型の2〜5型を個別に選ぶことと、複数選択は今回は入れない（同じチップをもう一度押すと解除）。検索語とアクセント型はセッション単位で別々に判定する（検索語はメモにも当たるので、「同じ間違いの行で両方を満たす」とするとメモで当たったときの意味が決まらないため。期間との組み合わせと同じ考え方）。分類は`AccentGroup`（`core/model`）に置き、DBのコードへの変換はRepositoryだけで行うので、UIとViewModelは型コードを扱わない |
| 履歴の記録の種類の絞り込みは、その種類の記録を「含む」セッションを出し、表（`drill_records`・`voice_records`・`mistakes`）ごとに`EXISTS`で判定する。滑舌/発声/アクセント間違いから1つだけ選べ（もう一度押すと解除）、検索語・期間・アクセント型とはANDで組み合わさる。DAOは`RecordKind`ではなく3つのフラグを受け取る | 「含む」にするのは、アクセント型の絞り込み（間違いのどれか1つが当たれば出す）と考え方をそろえるため。「その種類だけ」にすると、アクセント間違いだけの日はほとんど無く、チップの意味が分かりにくい。`EXISTS`なので記録が複数あっても同じセッションは1回だけ出る。DAOがフラグを3つ受け取る形にしておけば、将来複数選択にするときもクエリは変えずに済む。種類からフラグへの変換はRepositoryだけで行う |
| 履歴詳細のまとめ（種目数・発声の数・アクセント間違い数）は開いているセッションだけを数え、種目数は滑舌の種目記録の件数。発声は種目数に含めず「発声」として別に数える | 画面の下に並ぶカードの数と一致させるため。発声を種目数に足すと既存の「種目」の数字の意味が変わり、足さずに表示もしないと発声だけの記録が「0件」に見えるので、別の項目にした。同じ日付の別セッションは合算せず、同じ種目を2回記録したら2と数える（練習量を表したいので種目名の重複は除かない）。セッションは記録を全件持っているので、DAOは変えずに`SessionSummary.from()`（純粋関数）で数える |
| DBに触る処理は、Robolectricで本物のRoom（メモリ上のDB）を使ってユニットテストする | UPDATE文・トランザクションの取り消し・外部キーは、偽のDAOでは確かめられないため。エミュレータが要らず、PR作成前のHookでも毎回動く |
| 主要な画面は、固定データで描いたスクショを基準画像（`app/src/test/screenshots/`）と比べる（Roborazzi） | 見た目の意図しない変化を、エミュレータなしで CI で止めるため。Robolectric 上で描くので速く、日付も固定できる。データは `ScreenshotFakeRepository`（テスト用。Repository にメソッドを足したらここにも足す）。画面の外にはみ出した部分（記録画面の下のほうなど）は写らない。Mac と Linux（CI）で曲線の縁の描き方がわずかに違うので、1ピクセルのずれと、わずかな色の差だけは許して比べる（違うピクセルの割合で許すと、1文字の変更まで見逃すため）。基準の作り直しは `./gradlew recordRoborazziDebug`、比べるのは `./gradlew verifyRoborazziDebug`。見た目を意図して変えたら、基準を作り直して差分を人が見てからコミットする |
| GitHub Actions（`.github/workflows/ci.yml`）で、PR と main への push ごとにビルド・ユニットテスト・スクショの比較を走らせる | これまでビルドとテストは手元の Hook とループの中でしか走らず、PR の上では誰も確かめていなかったため。失敗したらスクショの差分画像とテストの報告を artifact に残す |
| DatePickerの日付はUTC 0時のミリ秒で受け渡す | Material3のDatePickerの仕様。システムタイムゾーンで変換すると日本では初期選択が1日ずれる |
| CSVはアプリのキャッシュの`exports/`に書き、`FileProvider`の`content://` URIで共有シートに渡す。公開するのは`exports/`だけ | ストレージの権限を求めずに済み、送り先には一時的な読み取りだけを許せる。`file_paths.xml`に`exports/`以外を書かないので、DBなど他のファイルはURIにできない。ファイル名は許可リスト（`[A-Za-z0-9_-]+\.csv`）と正規化パスで確かめる。CSVの組み立ては`PracticeLogCsv`（純粋関数）で行い、ライブラリは使わない。書き出すのは保存されているすべての記録で、履歴画面の検索・期間の絞り込みは反映しない（振り返りやレッスンでの共有には全件が分かりやすく、期間を選ぶ仕組みを新しく作らずに済むため）。中身は14列・種目記録と間違いを1件1行にした明細形式で、表計算ソフトでそのまま絞り込める。種目記録も間違いも無いセッションはメモを失わないよう「メモのみ」の1行にする。カンマ・ダブルクォート・改行を含むセルだけをRFC 4180で囲み（CRLF・先頭にBOM）、数式に見える値（`=`で始まるメモなど）は値を変えないよう加工しない。書き出すたびに、書けたあとで`exports/`の前のCSVを消す（最新の1つだけ残す）。キャッシュに記録の写しが溜まり続けないため。消すのは`exports/`直下の別名の`.csv`の普通のファイルだけで、書き込みに失敗したときは何も消さない |
| CSV書き出しの結果は、イベントではなく状態（`exportState.result`）で持ち、画面が処理したら`onExportResultHandled()`で消す | 共有シートを開く前に画面が作り直されても結果を取りこぼさず、処理後に消すので開き直さない。書き出し中の二重開始は`compareAndSet`で防ぎ、読み出し・組み立て・書き込みはメインスレッドの外（`ioDispatcher`）で行う |

## 画面構成

| 画面 | 機能 |
|------|------|
| 記録 | 日付・ウォームアップ/滑舌・音読/気づきのメモ、滑舌の種目記録（種目名はプリセット/過去入力から選択、BPM(任意)、母音・子音の明瞭さと響きの5段階評価、崩れた音の行、種目メモ）、発声（滑舌の種目の下の区切り。種目名はプリセット「ロングトーン」「腹式呼吸」「リップロール」「ハミング」から選ぶか自由入力、秒数(任意、1〜600)、息の支え・声量・音程の安定の5段階評価、発声メモ）、アクセント間違いをまとめて1つのセッションとして保存。追加済みの種目・発声・間違いは押すと中身を直せる（入力欄が見える位置まで自動でスクロールする）。書きかけの入力があれば保存を止めて知らせ、「入力を消す」（1件を直している間は「やめる」）で消せる |
| 履歴 | セッション一覧（気づき・課題・単語のキーワード検索、期間フィルタ（すべて/今週/今月）と件数表示、種類チップ（滑舌/発声/アクセント間違いから1つ。もう一度押すと解除）、アクセント型チップ（平板型/頭高型/中高型/尾高型から1つ。もう一度押すと解除）、スワイプ削除（確認あり））。カードにはメモと、種目記録・発声・アクセント間違いの要約を出す（発声だけの記録も中身が分かる）。検索・期間・アクセント型・種類は組み合わせられる。カードタップで詳細画面へ |
| 履歴詳細 | 上部にそのセッションの種目数・発声の数・アクセント間違い数を表示（発声は滑舌の種目数に含めず別に数える）。続けて全文メモ・種目記録・発声（種目名・秒数・息の支え/声量/音程の安定の評価・メモ）・アクセント間違いを表示。編集と削除（確認あり）ができる |
| 記録の編集 | 履歴詳細の編集アイコンから開く。日付・メモ・種目記録・発声の記録・アクセント間違いを、記録画面と同じ入力欄（日付は年も出す）で直す。変更があるまま戻ろうとすると破棄の確認を出す |
| 分析 | 練習の継続（連続日数・最長記録・今週/今月の練習日数）、アクセント型別ミス数、よく間違える単語ランキング、種目別のBPM推移（直近6回と自己ベスト）、種目別の発声の秒数の推移（直近6回と最長。秒数を入れた発声の記録が無いときは見出しの下に入力の案内を出す）、母音/子音/響きの評価推移（折れ線）、崩れやすい音ランキング。上部の「CSV で書き出す」で全記録をCSVファイルにし、共有シートで送れる。書き出し中はボタンが回転表示と「書き出し中…」になり押せない。記録0件と失敗（共有シートを開けないときを含む）はSnackbarで知らせる。データが無いときも案内の下にボタンを出す |
