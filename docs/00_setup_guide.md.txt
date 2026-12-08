# 開発環境・プロジェクト管理基盤 セットアップ手順書

## 1. 目的
本手順書は、Windows 11環境において「Java SE Silver 学習支援アプリケーション」のタスク管理基盤（GitHub Projects）およびローカル開発環境（Git / JDK / Spring Boot）を構築するための標準手順を定めるものである。

---

## 2. プロジェクト管理基盤の構築（GitHub Web作業）

### 2.1 リモートリポジトリの作成
1. [GitHub](https://github.com) にログインし、右上の **「+」＞「New repository」** をクリックする。
2. 以下の通り設定し、**「Create repository」** を押下する。
   * **Repository name**: `java-silver-study-app`
   * **Description**: `Java SE Silver学習支援Webアプリ（要件定義・基本設計・詳細設計書含む）`
   * **Public / Private**: `Public`（ポートフォリオ公開用）
   * **Add a README file**: チェックを入れる
   * **Add .gitignore**: `Java` を選択

### 2.2 GitHub Projects（WBS・ガントチャート）の作成
1. 作成したリポジトリ上部の **「Projects」タブ** ＞ **「New project」** をクリックする。
2. テンプレート選択画面で **「Table」** を選択し、プロジェクト名を `Java Silver Study App WBS` に設定して作成する。
3. 右上 **「…」＞「Settings」＞「+ New field」** より、以下のカスタムフィールドを追加する。
   * `WBS ID`（Text）
   * `Phase`（Single select：選択肢に `1.要件定義`, `2.基本設計`, `3.詳細設計`, `4.製造`, `5.単体テスト`, `6.結合・総合テスト` を登録）
   * `Start Date`（Date）
   * `End Date`（Date）
   * `Est. Hours`（Number）
   * `Act. Hours`（Number）
4. ビュー設定：
   * デフォルトのTableビュー名を `WBS・予実管理` に変更し、`Group by: Phase` を設定して **「Save」** を押下する。
   * 新規ビュー（**「+」＞「Roadmap」**）を追加し、名称を `ガントチャート` に変更。`Date fields` に `Start Date` と `End Date` を紐づけて **「Save」** を押下する。

### 2.3 Milestone（工程）および Issue（タスク）の登録
1. リポジトリの **「Issues」タブ ＞「Milestones」＞「New milestone」** より、WBSの大工程（`1. 要件定義` 〜 `6. 結合・総合テスト`）を作成する。
2. **「Issues」タブ ＞「New issue」** より、WBSタスクを起票する。
   * **タイトル命名規則**: `[WBS 1.1] システム要件定義書の作成` のようにWBS番号を先頭に付与する。
   * **右サイドバー設定**: `Projects` に作成したProjectを選択し、`Milestone` に該当工程を紐づける。

---

## 3. ローカル開発環境の構築（Windows 11 PC作業）

### 3.1 Gitのインストールと初期設定
1. [Git for Windows](https://gitforwindows.org) よりインストーラーをダウンロードし、デフォルト設定（すべてNext）でインストールする。
2. Windowsスタートメニューより **「Git Bash」** を起動し、以下のコマンドでユーザー情報を登録する。
   ```bash
   git config --global user.name "あなたのGitHubユーザー名"
   git config --global user.email "あなたのGitHub登録メールアドレス"
   ```

### 3.2 リポジトリのクローンと著作権除外設定
1. Git Bash上で作業用ディレクトリ（例：`C:\work`）を作成・移動し、リポジトリをクローンする。
   ```bash
   mkdir -p /c/work
   cd /c/work
   git clone https://github.com
   cd java-silver-study-app
   ```
2. プロジェクト直下の `.gitignore` をテキストエディタで開き、末尾に以下の2行を追記して保存する（市販問題集データの誤コミット防止・非機能要件 4.4対応）。
   ```text
   # Local study data (Copyright protection)
   local-data/
   data/
   ```

### 3.3 上流工程ドキュメント（`/docs`）の初回格納
1. プロジェクト直下に `docs` フォルダを作成し、作成済みの設計書ファイル（`00_setup_guide.md`, `01_requirements.md` 〜 `05_detail_design.md`）を配置する。
2. Git Bashで初回コミットおよびプッシュを実行する（初回プッシュ時はブラウザの認証画面でログインを許可する）。
   ```bash
   git add .
   git commit -m "docs: セットアップ手順書および上流工程設計書を格納"
   git push origin main
   ```

---

## 4. Java / Spring Boot プロジェクト構築・起動確認

### 4.1 JDK および IDE の準備
1. **JDK**: Java 17 または Java 21（Eclipse Temurin 等）をインストールし、コマンドプロンプトで `java -version` が表示されることを確認する。
2. **IDE**: IntelliJ IDEA Community Edition（または Eclipse / VS Code）をインストールする。

### 4.2 Spring Initializr によるプロジェクト生成
1. ブラウザで [Spring Initializr](https://spring.io) にアクセスし、以下の構成を設定する。
   * **Project**: `Maven`
   * **Language**: `Java`
   * **Spring Boot**: `3.x.x`（最新の安定版）
   * **Project Metadata**:
     * Group: `com.example`
     * Artifact: `silversupport`
     * Packaging: `Jar`
     * Java: `17`（またはインストールしたバージョン）
   * **Dependencies（右上の ADD DEPENDENCIES から追加）**:
     * `Spring Web`
     * `Thymeleaf`
     * `Spring Data JPA`
     * `H2 Database`
     * `Validation`
     * `Lombok`
2. **「GENERATE」** を押下してダウンロードされた `silversupport.zip` を解凍し、中身（`pom.xml`, `src/` フォルダ等）を `C:\work\java-silver-study-app` 直下へコピーする。

### 4.3 起動確認（疎通テスト）
1. IDEで `C:\work\java-silver-study-app`（`pom.xml`）をMavenプロジェクトとしてインポートする。
2. `SilverSupportApplication.java` を実行し、コンソールに `Started SilverSupportApplication in ... seconds` と出力され、エラーなく起動することを確認する。
3. 確認後、ブランチを切って初期プロジェクト構成をプッシュする（詳細は運用ルールに従う）。

---

## 5. 日常開発の運用ルール（GitHub Flow）
実装フェーズ以降の作業は、必ず以下の手順で進めること。

1. **着手**: GitHub Projects上で対象Issueの `Status` を `In Progress` に変更する。
2. **ブランチ作成**: `main` ブランチが最新であることを確認（`git pull origin main`）した上で、作業ブランチを作成する。
   * 命名規則：`feature/<Issue番号>-<作業概要>`（例：`git checkout -b feature/5-entity-setup`）
3. **実装・コミット**: 機能実装と単体テストを行い、コミットメッセージにプレフィックスを付与してコミットする。
   * プレフィックス：`feat:`（機能追加）, `fix:`（バグ修正）, `docs:`（ドキュメント）, `test:`（テスト追加）, `refactor:`（リファクタリング）
4. **Pull Request（PR）作成**: GitHub上で `main` ブランチ宛てのPRを作成する。PR本文に `Closes #<Issue番号>` を記載し、マージと同時にIssueが自動クローズされるようにする。
5. **実績記録**: マージ完了後、GitHub Projectsの `Act. Hours` に実績工数を入力する。
