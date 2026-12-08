# 詳細設計書（Java SE Silver 学習支援アプリケーション）

## 1. 苦手問題＆弱点キーワードTOP5集計ロジック（`AnalyticsService`）

### 1.1 業務ロジック仕様
1. **苦手問題の判定条件（REQ-09）**:
   * 対象問題に対する過去の学習履歴リスト（件数 N ≥ 1）において、**「正答率 < 60%（0.60）」** または **「最新履歴の `isUnconfident == true`」** のいずれかを満たす問題を苦手問題と判定する。
2. **弱点キーワードTOP5の抽出条件（REQ-10）**:
   * 「不正解（`isCorrect == false`）」または「自信なし（`isUnconfident == true`）」の履歴に紐づく問題文・解説文に対し、用語マスタ登録済みの用語名が含まれているか判定する（1履歴内の重複出現は1カウントとする）。出現回数降順の上位5件を抽出する。

### 1.2 処理シーケンス図
```mermaid
sequenceDiagram
    autonumber
    actor User as ユーザー
    participant Ctrl as AnalyticsController
    participant Svc as AnalyticsService
    participant LogRepo as StudyLogRepository
    participant TermRepo as TermRepository

    User->>Ctrl: GET /analytics（ダッシュボード表示）
    Ctrl->>Svc: getAnalyticsSummary()
    Svc->>LogRepo: findAllWithQuestionOrderByAnsweredAtDesc()
    Note right of LogRepo: JOIN FETCHでN+1問題を防止
    LogRepo-->>Svc: List<StudyLog>
    Svc->>TermRepo: findAll()
    TermRepo-->>Svc: List<Term>

    rect rgb(240, 248, 255)
        Note over Svc: Stream APIによるインメモリ集計処理
        Svc->>Svc: extractWeakQuestions(logs)
        Svc->>Svc: extractTopWeakTerms(logs, terms)
    end

    Svc-->>Ctrl: AnalyticsSummaryDto
    Ctrl-->>User: analytics/index.html レンダリング
```

---

## 2. Java専門用語の自動注釈HTML生成ロジック（`TermAnnotationService`）

### 2.1 解決すべき技術的課題とアルゴリズム
1. **XSSの防止**: `HtmlUtils.htmlEscape()` で入力テキストおよび属性値を先に無害化する。
2. **部分一致の優先順位制御**: 「`インタフェース`」と「`関数型インタフェース`」の衝突を防ぐため、用語リストを文字数降順（長い順）にソートしてから正規表現を構築する（最長一致）。
3. **二重置換の防止**: 全用語を1つの正規表現パターンにまとめ、`Matcher.find()` と `Matcher.appendReplacement()` による単一パス走査で置換することで、`<span>` タグの属性内が再走査されるバグを構造上排除する。

### 2.2 処理フロー図
```mermaid
flowchart TD
    Start([開始: rawText, terms]) --> Check{rawTextが空 or<br/>termsが空?}
    Check -- Yes --> ReturnRaw([rawTextをエスケープして返却])
    Check -- No --> Escape["1. HtmlUtils.htmlEscape(rawText)"]
    Escape --> Sort["2. termsをtermNameの文字数降順にソート"]
    Sort --> BuildRegex["3. Pattern.quote()で (用語1|用語2|...) の正規表現を構築"]
    BuildRegex --> MatchLoop["4. Matcher.find() で単一パス走査ループ"]
    MatchLoop -- マッチあり --> BuildSpan["5. Bootstrap Tooltip & Modal用 <span> タグ生成"]
    BuildSpan --> Append["Matcher.appendReplacement() で置換追加"]
    Append --> MatchLoop
    MatchLoop -- 走査完了 --> Tail["Matcher.appendTail() で残り文字列を結合"]
    Tail --> End([終了: 安全なHTML文字列を返却])
```
