# データベース設計書（Java SE Silver 学習支援アプリケーション）

## 1. データベース設計方針
* **RDBMS**: H2 Database（ファイル永続化モード：`jdbc:h2:file:./data/silver_db`）
  * ※ローカル完結で環境構築の手間を省きつつ、標準SQL（ANSI SQL）に準拠したDDL・型定義を採用することで、将来的なPostgreSQLやMySQLへの移行性を確保する。
* **命名規則**:
  * テーブル名は複数形のスネークケース（例：`questions`, `study_logs`）とする。
  * カラム名は単数形のスネークケース（例：`question_text`, `is_unconfident`）とする。
  * 主キーは原則としてサロゲートキー（自動採番の `id`）を採用し、外部CSV取込時のデータ重複・更新制御用に業務キー（`question_code`, `term_name`）に一意制約（UNIQUE）を付与する。

---

## 2. ER図（Entity-Relationship Diagram）
GitHub上でレンダリング可能なMermaid記法によるER図を以下に示す。

```mermaid
erDiagram
    QUESTIONS ||--|{ CHOICES : "1問につき複数の選択肢を持つ"
    QUESTIONS ||--o{ STUDY_LOGS : "1問につき0件以上の学習履歴を持つ"
    TERMS }o..o{ QUESTIONS : "問題文・解説文内のキーワードで論理参照"

    QUESTIONS {
        bigint id PK "問題ID（自動採番）"
        varchar question_code UK "問題コード（CSV連携用一意キー）"
        varchar category "出題ジャンル（Enum名）"
        text question_text "問題文"
        text code_snippet "ソースコード部（任意）"
        text explanation "解説文"
        boolean is_mock_exam "模擬試験用フラグ"
        boolean is_multiple_choice "複数選択問題フラグ"
        timestamp created_at "作成日時"
        timestamp updated_at "更新日時"
    }

    CHOICES {
        bigint id PK "選択肢ID（自動採番）"
        bigint question_id FK "問題ID"
        int display_order "表示順（1, 2, 3...）"
        text choice_text "選択肢テキスト"
        boolean is_correct "正解フラグ"
    }

    STUDY_LOGS {
        bigint id PK "学習履歴ID（自動採番）"
        bigint question_id FK "問題ID"
        varchar study_mode "実施モード（LEARNING / EXAM_FULL / EXAM_HALF）"
        boolean is_correct "正誤結果（true:正解, false:不正解）"
        boolean is_unconfident "自信なしフラグ（REQ-03対応）"
        timestamp answered_at "解答日時"
    }

    TERMS {
        bigint id PK "用語ID（自動採番）"
        varchar term_name UK "Java専門用語名（例：ポリモーフィズム）"
        varchar category "関連ジャンル（Enum名）"
        varchar summary "一言要約（Tooltip表示用）"
        text detail "詳細解説・コード例（Modal表示用）"
        timestamp created_at "作成日時"
        timestamp updated_at "更新日時"
    }
```

---

## 3. テーブル定義書

### 3.1 `questions`（問題マスタ）

| No | 論理名 | 物理名 | データ型 | 桁数 | NULL | キー / 制約 | デフォルト値 | 備考・説明 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | 問題ID | `id` | `BIGINT` | - | NOT NULL | `PK`, `AUTO_INCREMENT` | - | サロゲートキー |
| 2 | 問題コード | `question_code` | `VARCHAR` | 50 | NOT NULL | `UNIQUE` | - | CSV取込時のUPSERT識別用（例：`CH01_001`） |
| 3 | 出題ジャンル | `category` | `VARCHAR` | 50 | NOT NULL | - | - | JavaのEnum値（例：`BASICS`, `DATA_TYPES`） |
| 4 | 問題文 | `question_text` | `TEXT` | - | NOT NULL | - | - | 設問のテキスト本文 |
| 5 | ソースコード | `code_snippet` | `TEXT` | - | NULL可 | - | `NULL` | 設問に付随するJavaコード |
| 6 | 解説文 | `explanation` | `TEXT` | - | NOT NULL | - | - | 解答後に表示する解説テキスト |
| 7 | 模擬試験用フラグ | `is_mock_exam` | `BOOLEAN` | - | NOT NULL | - | `FALSE` | `true`: テストモード出題対象、`false`: 通常学習用 |
| 8 | 複数選択フラグ | `is_multiple_choice` | `BOOLEAN` | - | NOT NULL | - | `FALSE` | `true`: チェックボックス、`false`: ラジオボタン |
| 9 | 作成日時 | `created_at` | `TIMESTAMP` | - | NOT NULL | - | `CURRENT_TIMESTAMP` | レコード初回登録日時 |
| 10 | 更新日時 | `updated_at` | `TIMESTAMP` | - | NOT NULL | - | `CURRENT_TIMESTAMP` | レコード最終更新日時 |

### 3.2 `choices`（選択肢マスタ）

| No | 論理名 | 物理名 | データ型 | 桁数 | NULL | キー / 制約 | デフォルト値 | 備考・説明 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | 選択肢ID | `id` | `BIGINT` | - | NOT NULL | `PK`, `AUTO_INCREMENT` | - | サロゲートキー |
| 2 | 問題ID | `question_id` | `BIGINT` | - | NOT NULL | `FK` (`questions.id`) | - | 親テーブル削除時はカスケード削除 |
| 3 | 表示順 | `display_order` | `INT` | - | NOT NULL | - | - | 選択肢の表示順序（1〜6程度を想定） |
| 4 | 選択肢テキスト | `choice_text` | `TEXT` | - | NOT NULL | - | - | 選択肢の文章またはコード片 |
| 5 | 正解フラグ | `is_correct` | `BOOLEAN` | - | NOT NULL | - | `FALSE` | `true`: 正解の選択肢 |

### 3.3 `study_logs`（学習履歴トランザクション）

| No | 論理名 | 物理名 | データ型 | 桁数 | NULL | キー / 制約 | デフォルト値 | 備考・説明 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | 学習履歴ID | `id` | `BIGINT` | - | NOT NULL | `PK`, `AUTO_INCREMENT` | - | サロゲートキー |
| 2 | 問題ID | `question_id` | `BIGINT` | - | NOT NULL | `FK` (`questions.id`) | - | 解答対象となった問題のID |
| 3 | 実施モード | `study_mode` | `VARCHAR` | 30 | NOT NULL | - | - | `LEARNING`, `EXAM_FULL`, `EXAM_HALF` |
| 4 | 正誤結果 | `is_correct` | `BOOLEAN` | - | NOT NULL | - | - | `true`: 正解、`false`: 不正解 |
| 5 | 自信なしフラグ | `is_unconfident` | `BOOLEAN` | - | NOT NULL | - | `FALSE` | `true`: 「自信なし」チェックあり |
| 6 | 解答日時 | `answered_at` | `TIMESTAMP` | - | NOT NULL | - | `CURRENT_TIMESTAMP` | 解答を実行した日時 |

### 3.4 `terms`（Java専門用語マスタ）

| No | 論理名 | 物理名 | データ型 | 桁数 | NULL | キー / 制約 | デフォルト値 | 備考・説明 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | 用語ID | `id` | `BIGINT` | - | NOT NULL | `PK`, `AUTO_INCREMENT` | - | サロゲートキー |
| 2 | Java専門用語名 | `term_name` | `VARCHAR` | 100 | NOT NULL | `UNIQUE` | - | 自動検出の検索キーとなる用語名 |
| 3 | 関連ジャンル | `category` | `VARCHAR` | 50 | NOT NULL | - | - | JavaのEnum値 |
| 4 | 一言要約 | `summary` | `VARCHAR` | 255 | NOT NULL | - | - | Tooltipに吹き出し表示する簡潔な説明文 |
| 5 | 詳細解説 | `detail` | `TEXT` | - | NOT NULL | - | - | Modalおよび用語集画面に表示する詳細解説 |
| 6 | 作成日時 | `created_at` | `TIMESTAMP` | - | NOT NULL | - | `CURRENT_TIMESTAMP` | レコード初回登録日時 |
| 7 | 更新日時 | `updated_at` | `TIMESTAMP` | - | NOT NULL | - | `CURRENT_TIMESTAMP` | レコード最終更新日時 |

---

## 4. インデックス設計

| インデックス名 | 対象テーブル | 対象カラム | 付与理由・想定クエリ |
| :--- | :--- | :--- | :--- |
| `idx_questions_category_mock` | `questions` | `category`, `is_mock_exam` | 学習モード・テストモードでの条件指定出題の高速化 |
| `idx_choices_question_id` | `choices` | `question_id` | 問題取得時の選択肢JOINの高速化 |
| `idx_study_logs_question_id` | `study_logs` | `question_id` | 問題ごとの正答率集計および苦手問題抽出の高速化 |
| `idx_study_logs_answered_at` | `study_logs` | `answered_at` | 直近履歴ソートおよび「直近解答の自信なし判定」取得の高速化 |
| `idx_terms_category` | `terms` | `category` | Java用語集画面（`SCR-07`）でのカテゴリ別フィルタリングの高速化 |
