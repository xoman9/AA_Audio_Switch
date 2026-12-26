## v1.2.0 K 歌模式（實驗版）
- 保留 v1.1.0 四種音訊模式與重新連接 AA 生效機制。
- 第五種「K 歌模式（藍牙＋FM）」：保留手機 A2DP 媒體 UID gate，僅在成功建立 gate 且 A2DP 保持連線、AudioManager MODE_NORMAL 時，針對 Gearhead 17.9.664074-release 內兩個已確認的外部焦點分類方法，忽略第三方 MEDIA/GAME 非語音內容的永久 gain 事件。
- 不修改車機導航與助理 mix、不攔截或偽造車機焦點回覆、不改動手機 AudioManager 焦點；電話/導航/助理/暫時焦點不符合篩選條件，照原流程處理。
- 有可能仍因 Gearhead 初始焦點或車機播放來源政策導致 FM 靜音；FM 共存尚未實機驗證。
- 保持 v1.1.0 同一簽章，直接覆蓋安裝。
- LSPosed 日誌標記 KARAOKE_GATE_ACTIVE / KARAOKE_FILTER / KARAOKE_HU_REQUEST，供停車後查看。無需車內連接 PC。
- 35 項純 Java 測試通過；直接 SDK 工具建置與簽章驗證通過。
