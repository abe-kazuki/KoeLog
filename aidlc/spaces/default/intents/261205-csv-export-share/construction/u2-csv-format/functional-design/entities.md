# Entities — U2 u2-csv-format

U2 は新しい保存データを作らない。読むのは既存の練習記録（セッションと、その子の種目記録・間違い）だけで、作るのは CSV の「行」という書き出し用の形だけ（`requirements.md` NFR3）。下の YAML が正。

```yaml
entities:
  - name: PracticeSession
    description: 既存。1 日の練習の記録（入力。変えない）
    attributes:
      - { name: id, type: integer, required: true, unique: true, note: 並び順の最後の決め手にだけ使い、CSV には書かない }
      - { name: date, type: date, required: true }
      - { name: warmupMemo, type: text, required: true, default: "" }
      - { name: readingMemo, type: text, required: true, default: "" }
      - { name: createdAt, type: datetime, required: true, note: 同じ日の並び順にだけ使い、CSV には書かない }
    relationships:
      - { to: DrillRecord, cardinality: "1:N", direction: session → drill }
      - { to: Mistake, cardinality: "1:N", direction: session → mistake }

  - name: DrillRecord
    description: 既存。種目 1 件の記録（入力。変えない）
    attributes:
      - { name: id, type: integer, required: true, note: セッション内の並び順にだけ使う }
      - { name: exerciseName, type: text, required: true }
      - { name: bpm, type: integer, required: false, note: 未入力は値なし（0 とは別） }
      - { name: vowelClarity, type: integer, required: false }
      - { name: consonantClarity, type: integer, required: false }
      - { name: resonance, type: integer, required: false }
      - { name: weakSounds, type: "list of KanaRow", required: true, default: empty }
      - { name: memo, type: text, required: true, default: "" }

  - name: Mistake
    description: 既存。アクセントの間違い 1 件（入力。変えない）
    attributes:
      - { name: id, type: integer, required: true, note: セッション内の並び順にだけ使う }
      - { name: word, type: text, required: true }
      - { name: correctAccent, type: AccentType, required: true }
      - { name: wrongAccent, type: AccentType, required: true }
      - { name: memo, type: text, required: true, default: "" }

  - name: CsvRow
    description: 新規（書き出し用の形だけ。保存しない）。CSV の 1 行。14 個のセルを決まった順に持つ
    attributes:
      - { name: date, type: text, required: true, format: yyyy-MM-dd }
      - { name: kind, type: text, required: true, allowed: [種目, 間違い, メモのみ] }
      - { name: exerciseName, type: text, required: false, note: 「種目」の行だけ }
      - { name: bpm, type: text, required: false, note: 「種目」の行で値があるときだけ数字 }
      - { name: vowelClarity, type: text, required: false }
      - { name: consonantClarity, type: text, required: false }
      - { name: resonance, type: text, required: false }
      - { name: weakSounds, type: text, required: false, note: 表示名を「・」でつなぐ }
      - { name: word, type: text, required: false, note: 「間違い」の行だけ }
      - { name: correctAccent, type: text, required: false, note: 表示名 }
      - { name: wrongAccent, type: text, required: false, note: 表示名 }
      - { name: detailMemo, type: text, required: false, note: 「種目」「間違い」の行のメモ }
      - { name: warmupMemo, type: text, required: true, note: 親セッションの値を繰り返す }
      - { name: readingMemo, type: text, required: true, note: 親セッションの値を繰り返す }
    constraints:
      - セルの数はいつも 14 で、順は見出しと同じ
      - 種類ごとに、埋める列と空にする列が決まっている（rules.md BR1.2〜BR1.4）
    relationships:
      - { to: PracticeSession, cardinality: "N:1", direction: row → session（親のメモと日付を繰り返す） }
      - { to: DrillRecord, cardinality: "0..1:1", direction: 「種目」の行 → 種目記録 }
      - { to: Mistake, cardinality: "0..1:1", direction: 「間違い」の行 → 間違い }
```

## まとめ

- 入力の 3 つ（セッション・種目記録・間違い）は既存のまま読むだけ。ID と作成日時は並び順を決めるためだけに使い、CSV には出さない。
- `CsvRow` は関数の中だけの考え方で、型として作るかどうかは実装に任せる。1 行は必ず 14 セル。
- 1 つのセッションから、種目記録の数 + 間違いの数の行ができる。どちらも 0 件なら「メモのみ」の 1 行になる。
