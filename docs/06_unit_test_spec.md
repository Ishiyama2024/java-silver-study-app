# 単体テスト仕様書（WBS 5.1）

## 1. テスト方針・対象選定の根拠

本プロジェクトでは、V字モデルの単体テスト工程としてすべての画面・CRUD処理を網羅するのではなく、**「手動の結合テストでは見落としやすい境界値・異常系」および「バグ発生時にデータ不整合やセキュリティリスクに直結するコアロジック」**に絞って JUnit 5 による自動テストを設計・実施した。

| 対象クラス | 関連要件 | 選定根拠 |
| :--- | :--- | :--- |
| `CsvImportService` | `REQ-11` | フォーマット不正時のトランザクションロールバック（途中行エラー時にDBへ不完全なデータが残らないこと）は画面操作だけでは検証困難なため。 |
| `StudyService` | `REQ-09` | 苦手問題抽出（「正答率60%未満」OR「最新履歴が自信なし」）は複合条件であり、境界値（60%ちょうど／未満）とフラグ優先順位の検証が必須なため。 |
| `TermAnnotationService` | `REQ-12` | Java解説文に頻出する `<T>` 等の記号やスクリプト混入を防ぐHTMLエスケープ安全性、および用語の包含関係（最長一致）の正確性を担保するため。 |

---

## 2. テスト環境・ツール

* **テストフレームワーク**: JUnit 5 (JUnit Jupiter) / Mockito / Spring Boot Test (`@SpringBootTest`)
* **実行環境**: Windows 11 / Java 17 / Eclipse 2022-12
* **テストコード配置パス**: `src/test/java/com/example/silversupport/service/`

---

## 3. 単体テストケース一覧および実施結果

**実施日**: 2026年12月15日  
**総合結果**: 全 7 件中 7 件合格（エラー 0 件 / 失敗 0 件）

### 3.1 `SilversupportApplicationTests`（コンテキスト起動検証）

| No | テストメソッド名 | テスト観点・入力条件 | 期待結果 | 結果 |
| :--- | :--- | :--- | :--- | :---: |
| UT-00 | `contextLoads` | Spring Boot アプリケーションコンテキストおよび初期マスタ投入（`DataInitializer`）の起動 | 例外が発生せず正常に起動完了すること | **OK** |

### 3.2 `CsvImportServiceTest`（CSV一括取込・異常系ロールバック検証）

| No | テストメソッド名 | テスト観点・入力条件 | 期待結果 | 結果 |
| :--- | :--- | :--- | :--- | :---: |
| UT-01 | `importQuestions_success` | **正常系**：有効な9列形式の問題CSV（1件・選択肢2つ・正解番号2）を入力 | 戻り値が `1` となり、`questions` / `choices` テーブルに正しく保存され、2番目の選択肢のみ `isCorrect=true` となること | **OK** |
| UT-02 | `importQuestions_rollbackOnInvalidRow` | **異常系ロールバック（`REQ-11`）**：1行目は正常、2行目（ファイル3行目）に不正なカテゴリ値（`INVALID_CATEGORY`）を含むCSVを入力 | `CsvImportException` がスローされ、メッセージに「`3行目`」が含まれること。また、トランザクションロールバックにより正常な1行目を含めDB保存件数が `0` 件であること | **OK** |

### 3.3 `StudyServiceTest`（苦手問題抽出ロジック境界値検証）

| No | テストメソッド名 | テスト観点・入力条件 | 期待結果 | 結果 |
| :--- | :--- | :--- | :--- | :---: |
| UT-03 | `isWeakQuestion_boundary60Percent_false` | **境界値（60%ちょうど）**：5回中3回正解（正答率60.0%）、かつ最新履歴が `isUnconfident=false` | 苦手問題と判定されないこと（`false` を返す） | **OK** |
| UT-04 | `isWeakQuestion_below60Percent_true` | **境界値（60%未満）**：5回中2回正解（正答率40.0%）、かつ最新履歴が `isUnconfident=false` | 苦手問題と判定されること（`true` を返す） | **OK** |
| UT-05 | `isWeakQuestion_latestUnconfident_true` | **確信度フラグ優先判定**：2回中2回正解（正答率100.0%）だが、最新履歴（リスト先頭）が `isUnconfident=true` | 正答率に関わらず苦手問題と判定されること（`true` を返す） | **OK** |

### 3.4 `TermAnnotationServiceTest`（自動注釈HTML生成・XSS防止検証）

| No | テストメソッド名 | テスト観点・入力条件 | 期待結果 | 結果 |
| :--- | :--- | :--- | :--- | :---: |
| UT-06 | `annotateText_safeEscapeAndLongestMatch` | **HTMLエスケープ＆最長一致（`REQ-12`）**：登録用語に「インタフェース」「関数型インタフェース」が存在する状態で、入力文字列 `Predicate<T>は関数型インタフェースです。<script>alert(1)</script>` を変換 | `<T>` が `&lt;T&gt;` に変換され、`<script>` タグが無害化されること。また、短い方の「インタフェース」ではなく長い方の「関数型インタフェース」が優先されて `data-term-name="関数型インタフェース"` の `<span>` タグへ置換されること | **OK** |
