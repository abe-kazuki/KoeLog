# KoeLog

俳優志望者向けのトレーニング記録アプリ。間違えたアクセントを記録し、傾向を分析できる。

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
│   │   └── Mistake.kt             # ドメインモデル
│   ├── local/
│   │   ├── KoeLogDatabase.kt      # Room Database
│   │   ├── entity/
│   │   │   └── MistakeEntity.kt   # Room Entity
│   │   └── dao/
│   │       └── MistakeDao.kt      # DAO（CRUD + 集計クエリ）
│   └── repository/
│       ├── MistakeRepository.kt   # Repository インターフェース
│       └── MistakeRepositoryImpl.kt # Entity ↔ Domain の変換を担当
│
└── ui/                             # UI層
    ├── theme/                      # Material3 テーマ定義
    ├── navigation/                 # BottomNav の定義（destination enum）
    ├── components/                 # 画面横断の共通コンポーネント
    │   ├── AccentTypeSelector.kt   # アクセント型ドロップダウン
    │   └── MistakeCard.kt         # 記録カード
    ├── record/                     # 記録画面
    │   ├── RecordScreen.kt
    │   └── RecordViewModel.kt
    ├── history/                    # 履歴画面
    │   ├── HistoryScreen.kt
    │   └── HistoryViewModel.kt
    └── analytics/                  # 分析画面
        ├── AnalyticsScreen.kt
        └── AnalyticsViewModel.kt
```

### データの流れ

```
[UI (Compose)] → [ViewModel] → [Repository] → [DAO] → [Room DB]
                  StateFlow ←    Flow ←         Flow ←
```

- **DAO**: `Flow` を返すことでデータ変更時にUIが自動更新
- **Repository**: `Entity ↔ Domain Model` の変換を担当。UI層はRoomを意識しない
- **ViewModel**: `StateFlow` で状態を公開。`SharedFlow` でワンショットイベント（Snackbar等）を通知

### 設計判断

| 判断 | 理由 |
|------|------|
| Entity と Domain Model を分離 | RoomにTypeConverterが不要。UI層がDB構造に依存しない |
| DIはHiltではなく手動 | v1の規模では過剰。Applicationクラスでシングルトン生成 |
| 画面単位でパッケージ分割 | Screen + ViewModel が1:1対応で見通しが良い |
| 集計クエリはDAOで実行 | 全件取得してKotlinで集計するより効率的 |
| `components/` に共通UIを配置 | 複数画面で使うコンポーネントの置き場所を明確にする |

## 画面構成

| 画面 | 機能 |
|------|------|
| 記録 | 単語・正しいアクセント・間違えたアクセント・メモを入力して保存 |
| 履歴 | 記録一覧の表示、スワイプ削除 |
| 分析 | アクセント型別ミス数、よく間違える単語ランキング |
