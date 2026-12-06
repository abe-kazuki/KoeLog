# アクセシビリティ確認表 — CSV 書き出し

目標は WCAG 2.1 AA 相当（Android ではTalkBack とフォント拡大で確かめる）。チームは画面のテストを書かないため（`aidlc/spaces/default/intents/261205-csv-export-share/inception/practices-discovery/team-practices.md`）、下の「確かめ方」がエミュレータの項目は PR の「未確認」欄に書く。

| # | 項目 | 対応 | 確かめ方 |
|---|---|---|---|
| A1 | ボタンに読み上げ用の名前がある | 見える文字「CSV で書き出す」が名前になる。アイコンは `contentDescription = null` で二重に読ませない | エミュレータ（TalkBack） |
| A2 | 書き出し中であることが伝わる | 文字が「書き出し中…」に替わり、押せない状態として読まれる。色や回転表示だけに頼らない | エミュレータ（TalkBack） |
| A3 | 結果の知らせが読まれる | Snackbar は TalkBack に読み上げられる（Material3 標準） | エミュレータ（TalkBack） |
| A4 | 押せる大きさ | ボタンの高さは最小 48dp（Material3 の最小タッチ領域） | コードの確認 |
| A5 | 文字を大きくしても使える | フォントサイズ最大でも文字が欠けず、ボタンが押せる | エミュレータ（設定 → フォントサイズ） |
| A6 | 色のコントラスト | テーマ色（Dynamic Color を含む）を使い、独自の色を持ち込まない | コードの確認 |
| A7 | フォーカスの順序 | ボタンは画面の先頭にあり、フォーカス順でも最初に来る。共有シートを閉じるとボタンに戻る | エミュレータ（外付けキーボードの Tab） |
| A8 | 時間制限が無い | 書き出しにも Snackbar にも、操作が必要な時間制限は無い | コードの確認 |
| A9 | 受け取る人が読める | BOM 付き UTF-8 で文字化けしない。値は日本語の表示名で、番号や記号を使わない（US2.1、US2.3） | ユニットテスト + Excel で開く |

## Sources

- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`（US1.1, US1.2, US2.1, US2.3, US3.1, US3.2）
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`
- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/refined-mockups-questions.md`（Q3 [Q3]）
- 部品の仕様: `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/interaction-spec.md`
