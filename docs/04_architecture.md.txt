# システム方式・アーキテクチャ設計書（Java SE Silver 学習支援アプリケーション）

## 1. システム全体構成（方式設計）
```mermaid
flowchart LR
    subgraph Client ["クライアント環境（PCブラウザ）"]
        Browser["Chrome / Edge<br/>(HTML5 / Bootstrap 5 / Vanilla JS)"]
    end

    subgraph Server ["アプリケーションサーバー（Embedded Tomcat / Java 17+）"]
        Controller["Presentation層<br/>(Controller / Form)"]
        Service["Application / Domain層<br/>(Service / Logic)"]
        Repository["Infrastructure層<br/>(Spring Data JPA Repository)"]
        Loader["起動時バッチ / CSVローダー<br/>(CommandLineRunner)"]
    end

    subgraph Storage ["永続化ストレージ（ローカルファイルシステム）"]
        H2[("H2 Database<br/>(./data/silver_db.mv.db)")]
        CSV["ローカル専用CSV<br/>(.gitignore除外対象)"]
        SampleCSV["公開用サンプルCSV<br/>(src/main/resources/data/)"]
    end

    Browser <-->|"HTTP (GET / POST)<br/>Thymeleaf SSR"| Controller
    Controller --> Service
    Service --> Repository
    Repository <-->|"JDBC / SQL"| H2
    Loader -->|"起動時自動取込"| Service
    CSV -.->|"優先読込（存在時）"| Loader
    SampleCSV -->|"デフォルト読込"| Loader
```

---

## 2. アプリケーションアーキテクチャ（レイヤード構造）

| レイヤー名 | パッケージ | 主な責務 | 禁止事項（設計ルール） |
| :--- | :--- | :--- | :--- |
| **Presentation層** | `controller`, `form` | HTTPリクエストの受付、入力バリデーション、セッション制御、Serviceの呼び出し、Viewへのデータ受け渡し | ビジネスロジックの記述、Repositoryの直接呼び出し |
| **Service層** | `service`, `dto` | ビジネスロジックの実装（出題抽出、採点、苦手問題判定、弱点キーワード集計、用語注釈HTML生成、CSV取込制御）、トランザクション境界の管理 | `HttpServletRequest` や `HttpSession` などWeb層固有オブジェクトへの依存 |
| **Infrastructure層** | `repository`, `entity` | Spring Data JPAを用いたデータベースへの永続化・検索処理、Entityとテーブルのマッピング | ビジネスロジックや画面表示用フォーマット処理の記述 |
| **Domain / Common層** | `enums`, `exception`, `config` | 全レイヤーから参照される列挙型（Enum）、独自例外クラス、設定クラス | 特定レイヤーへの逆依存 |

---

## 3. パッケージ構成
```text
src/main/java/com/example/silversupport/
├── SilverSupportApplication.java       # エントリポイント
├── config/                             # アプリケーション設定・起動時処理
│   ├── DataInitializer.java            # 起動時CSV自動取込コンポーネント
│   └── WebMvcConfig.java               # 共通Web設定
├── controller/                         # Presentation層
│   ├── HomeController.java             # トップ画面（SCR-01）
│   ├── StudyController.java            # 学習モード（SCR-02, SCR-03）
│   ├── ExamController.java             # テストモード（SCR-04, SCR-05）
│   ├── AnalyticsController.java        # 学習履歴・分析ダッシュボード（SCR-06）
│   └── TermController.java             # Java用語集（SCR-07）
├── form/                               # 画面入力フォーム
├── service/                            # Service層（ビジネスロジック）
│   ├── StudyService.java
│   ├── ExamService.java
│   ├── AnalyticsService.java
│   ├── TermAnnotationService.java
│   ├── TermService.java
│   └── CsvImportService.java
├── dto/                                # レイヤー間データ転送オブジェクト
├── repository/                         # Infrastructure層（Repository）
├── entity/                             # DBテーブル対応Entity
├── enums/                              # 業務区分定義（列挙型）
│   ├── QuestionCategory.java
│   ├── StudyMode.java
│   └── StudyFilterType.java
└── exception/                          # 独自例外・共通エラーハンドリング
```

---

## 4. Enum（列挙型）設計

### 4.1 `QuestionCategory`（出題ジャンル）

| Enum定数名 | 表示名（`displayName`） | 章番号（`chapterNo`） |
| :--- | :--- | :--- |
| `BASICS` | Javaの基本 | 1 |
| `DATA_TYPES` | 基本データ型と文字列操作 | 2 |
| `OPERATORS` | 演算子と判定構造 | 3 |
| `LOOPS` | 制御構造（ループ） | 4 |
| `ARRAYS` | 配列の操作 | 5 |
| `INSTANCES_METHODS` | インスタンスとメソッド | 6 |
| `INHERITANCE` | クラスの継承・インタフェース | 7 |
| `FUNCTIONAL_LAMBDA` | 関数型インタフェースとラムダ式 | 8 |
| `API_COLLECTIONS` | APIとコレクション操作 | 9 |
| `EXCEPTIONS` | 例外処理 | 10 |

### 4.2 `StudyMode`（実施モード・模擬試験設定）

| Enum定数名 | 表示名（`displayName`） | 出題数 | 制限時間（分） | 合否判定対象 |
| :--- | :--- | :--- | :--- | :--- |
| `LEARNING` | 学習モード | 任意指定 | `0` | 対象外 |
| `EXAM_FULL` | テストモード（本番準拠フル模試） | `80` | `180` | 対象（合格ライン63%） |
| `EXAM_HALF` | テストモード（ハーフ模試） | `40` | `90` | 対象（合格ライン63%） |

### 4.3 `StudyFilterType`（学習モード出題対象フィルタ）
* `ALL`（すべての問題） / `UNANSWERED`（未解答の問題のみ） / `WEAK_ONLY`（苦手問題のみ）

---

## 5. 横断的関心事（共通処理方針）
* **トランザクション管理**: `CsvImportService` には `@Transactional(rollbackFor = Exception.class)` を付与し、1行でも不正データがあれば全件ロールバックする（REQ-11）。
* **セッション保護**: `server.servlet.session.timeout: 180m` を設定し、フル模試中のセッションタイムアウトによる解答消失を防止する。
* **外部データ取込の優先順位**: 起動時に `./local-data/questions.csv`（`.gitignore`除外）を優先探索し、存在しない場合は公開用サンプルCSV（`src/main/resources/data/sample_questions.csv`）を自動ロードする。
