# KoeLog

俳優志望者向けのトレーニング記録アプリ。日々の練習内容（ウォームアップ・滑舌・音読・BPM）とアクセント間違いを1つの練習セッションとして記録し、履歴の振り返りと傾向分析ができる。

## 技術スタック

- Kotlin
- Jetpack Compose + Material3
- Room (ローカルDB)
- Navigation Compose

## アーキテクチャ

MVVM + Repository パターン。DIは手動（Application クラスで生成）。

```
app/src/main/java/com/abekazuki/koelog/
│
├── KoeLogApplication.kt          # Application（DB・Repositoryの生成）
├── MainActivity.kt                # Single Activity + NavHost + BottomNavigation
│
├── data/                           # データ層
│   ├── model/
│   │   ├── AccentType.kt          # アクセント型の定義（enum）
│   │   ├── Mistake.kt             # アクセント間違い（セッションに従属）
│   │   ├── BpmRecord.kt           # 早口言葉などのBPM記録（セッションに従属）
│   │   ├── BpmHistoryPoint.kt     # 分析画面向けのBPM推移1点分
│   │   └── PracticeSession.kt     # 練習セッション（日付・メモ・BPM・間違いをまとめて保持）
│   ├── local/
│   │   ├── KoeLogDatabase.kt      # Room Database
│   │   ├── Converters.kt          # LocalDate用のTypeConverter
│   │   ├── entity/
│   │   │   ├── PracticeSessionEntity.kt
│   │   │   ├── BpmRecordEntity.kt # sessionId外部キー（CASCADE削除）
│   │   │   └── MistakeEntity.kt   # sessionId外部キー（CASCADE削除）
│   │   ├── relation/
│   │   │   └── PracticeSessionWithDetails.kt # セッション+BPM+間違いのRoom Relation
│   │   └── dao/
│   │       ├── PracticeSessionDao.kt # 一覧・検索・ID取得（すべてRelation付き）
│   │       ├── BpmRecordDao.kt       # 挿入・BPM推移の集計クエリ
│   │       └── MistakeDao.kt         # 挿入・アクセント/単語別の集計クエリ
│   └── repository/
│       ├── PracticeSessionRepository.kt
│       └── PracticeSessionRepositoryImpl.kt # Entity ↔ Domain の変換とトランザクションを担当
│
└── ui/                             # UI層
    ├── theme/                      # Material3 テーマ定義
    ├── navigation/                 # BottomNav の定義（destination enum）
    ├── components/                 # 画面横断の共通コンポーネント
    │   ├── AccentTypeSelector.kt   # アクセント型ドロップダウン
    │   └── PracticeSessionCard.kt  # セッション記録カード（履歴一覧用）
    ├── record/                     # 記録画面（セッション作成）
    │   ├── RecordScreen.kt
    │   └── RecordViewModel.kt
    ├── history/                    # 履歴画面
    │   ├── HistoryScreen.kt        # 検索バー付きセッション一覧、スワイプ削除
    │   ├── HistoryViewModel.kt
    │   ├── SessionDetailScreen.kt  # セッション詳細（全文表示・削除）
    │   └── SessionDetailViewModel.kt
    └── analytics/                  # 分析画面
        ├── AnalyticsScreen.kt      # アクセント型別ミス数・よく間違える単語・BPM推移
        └── AnalyticsViewModel.kt
```

### データの流れ

```
[UI (Compose)] → [ViewModel] → [Repository] → [DAO] → [Room DB]
                  StateFlow ←    Flow ←         Flow ←
```

- **DAO**: `Flow` を返すことでデータ変更時にUIが自動更新
- **Repository**: `Entity ↔ Domain Model` の変換を担当。UI層はRoomを意識しない。セッション保存は`database.withTransaction`で1トランザクションにまとめる
- **ViewModel**: `StateFlow` で状態を公開。`SharedFlow` でワンショットイベント（Snackbar等）を通知

### 設計判断

| 判断 | 理由 |
|------|------|
| `PracticeSession`を親、`BpmRecord`/`Mistake`を子（外部キー+CASCADE削除）に | 「練習した日があり、その中で気づいた間違い」という実際の流れに合わせた構造。セッション削除で関連データも自動的に消える |
| Entity と Domain Model を分離 | RoomにTypeConverterが不要な箇所を減らし、UI層がDB構造に依存しない |
| DIはHiltではなく手動 | v1の規模では過剰。Applicationクラスでシングルトン生成 |
| 画面単位でパッケージ分割 | Screen + ViewModel が1:1対応で見通しが良い |
| 集計・検索クエリはDAOで実行 | 全件取得してKotlinで集計するより効率的 |
| セッション保存はRepository層でトランザクション化 | セッション本体・BPM記録・間違いの3テーブルへの挿入を原子的に行うため |
| スキーマ変更は`fallbackToDestructiveMigration` | v1時点ではテストデータのみのため、正式なMigrationより実装をシンプルに保つことを優先 |

## 画面構成

| 画面 | 機能 |
|------|------|
| 記録 | 日付・ウォームアップ/滑舌・音読/気づきのメモ・BPM記録・アクセント間違いをまとめて1つのセッションとして保存 |
| 履歴 | セッション一覧（気づき・課題のキーワード検索、スワイプ削除）。カードタップで詳細画面へ |
| 履歴詳細 | 選択したセッションの全文メモ・BPM記録・アクセント間違いを表示。削除も可能 |
| 分析 | アクセント型別ミス数、よく間違える単語ランキング、種目別のBPM推移 |
