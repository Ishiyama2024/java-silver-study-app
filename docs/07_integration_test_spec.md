# 結合・総合テスト仕様書（WBS 6.1 / 6.2）

## 1. テスト方針・環境
- **目的**: 画面遷移・セッション保持・DB永続化・UI操作が要件定義書（REQ-01〜REQ-13）通りに動作することを実機で確認する。
- **環境**: Windows 11 / Google Chrome / Spring Boot 3.4.3 / H2 Database
- **実施日**: 2026年12月15日

## 2. 結合・総合テスト項目（IT-01〜IT-14）

1. **IT-01（初期取込・REQ-11）**: アプリ起動後にトップ画面を開き、問題・用語データが自動登録されて0件超で表示されることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/ba43f660-d47b-4d46-855b-8e1d63b58d91" />

2. **IT-02（画面遷移・REQ-01）**: トップ画面の各ボタンおよび上部ナビゲーションから、全機能画面へエラーなく遷移できることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/211a2b6b-51f8-4e11-ae18-b0afc7640c93" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/2d9b65dc-95da-4c63-9020-1818a71daa04" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/a98b2f97-45fc-42ed-8774-3dc7b7c6578f" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/7eb3bbbf-96f0-490d-9d79-a1bcfb9de4a8" />

3. **IT-03（学習条件抽出・REQ-02）**: 学習条件設定画面で章別ジャンル・出題数・対象フィルタを指定し、条件通りの問題のみ出題されることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/0be0ca59-529f-4a67-8a1e-c70bbe5a0d7d" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/9ff491b7-d38f-447e-8e00-0e750931a36a" />

4. **IT-04（UI切替・未選択ガード・REQ-03）**: 単一選択はラジオボタン、複数選択はチェックボックスで表示され、未選択送信時に警告メッセージが出ることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/0c181bd8-1806-4c5c-add9-0e334105a54c" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/c7c53685-887a-4aa9-83bd-77f99b9a6994" />

5. **IT-05（即時採点・確信度・REQ-03, REQ-04, REQ-08）**: 「自信なし」にチェックを入れて解答し、正誤判定・解説・記録済みバッジが表示されることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/7942e23b-6f1d-466b-94c0-f3b035736099" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/4260740a-4628-4a13-941f-d776ae6c5847" />

6. **IT-06（完了画面・統計反映・REQ-08）**: 全問解答後の完了画面に今回の成績が表示され、トップ画面の総解答数・全体正答率が更新されることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/711573e3-7d51-4e12-845b-df7468ea984c" />

7. **IT-07（模試開始・タイマー・REQ-05, REQ-06）**: フル模試（80問/180分）とハーフ模試（40問/90分）が開始でき、残り時間が1秒ごとに減ることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/1c0503f7-8f8b-4c41-b465-d25107ce612e" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/65f24b76-4185-4a8b-ac01-2a58ec89aa99" />

8. **IT-08（見直しフラグ・ジャンプ・REQ-07）**: 「あとで見直す」チェック後に番号ナビゲーションで別問題へ移動し、元の問題へ戻っても選択とフラグが保持されることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/1793cd3a-3580-4597-b879-4484a1cbe261" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/05466030-315b-4190-bba8-dfd6095c6dfc" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/b62b1eb3-7aaf-45e8-9380-8bd8e882c545" />

9. **IT-09（一括採点・合否判定・REQ-06, REQ-08）**: 「試験を終了して採点」から確定し、63.0%以上で合格・未満で不合格と判定され、全問解説と履歴保存が行われることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/7d8a89ee-2c0c-4553-96c8-9595475f9fdd" />

10. **IT-10（試験中の注釈無効化・REQ-12）**: 模擬試験の解答実施中は、問題文や選択肢の専門用語にハイライトや注釈が出ないことを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/cbbf8ffe-ae16-4a74-80cb-a4169b6b36b3" />

11. **IT-11（解説時の自動注釈・REQ-12）**: 学習モード解説時とテスト結果画面で、専門用語のホバー要約（Tooltip）とクリック詳細（Modal）が動作し、`<T>` 等の記号も崩れないことを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/d9d05eac-a620-474f-a4d4-27b81223dbcb" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/b5696612-8843-42a1-9346-c2a6ec7dff68" />

12. **IT-12（用語集検索・REQ-13）**: 用語集画面で章別カテゴリ絞り込み・キーワード検索・クリアボタンが正常に動作することを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/d61e163e-c5c5-4420-877f-f1fd666787ea" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/0c16461c-9ae3-43e3-a2c4-d424f230652a" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/93ed1653-c9d4-4a72-936c-796e3aae0e36" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/b1fe8019-c40c-4237-abf3-8a458d25b279" />

13. **IT-13（分析ダッシュボード・REQ-10）**: 分析画面で第1章〜第10章の習熟度バーと弱点キーワードTOP5が表示され、用語クリックで用語集の該当検索へ遷移することを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/ee73300d-6e5d-438d-bfb4-bce4c05d3878" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/6feb5102-085b-49f6-a5aa-dd3419afed40" />

14. **IT-14（苦手問題一覧・復習導線・REQ-09, REQ-10）**: 苦手問題一覧に該当問題が表示され、「苦手問題だけを今すぐ演習する」ボタンから該当問題のみの演習が始まることを確認する。（結果: OK）
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/8552a4b6-cc1a-47c0-9980-e44a797ec44b" />
<img width="2560" height="1392" alt="image" src="https://github.com/user-attachments/assets/05945321-a1ae-46f5-97fd-259dee836754" />

## 3. 総合判定
- **実施結果**: （OK）
- **残課題・不具合**: なし
