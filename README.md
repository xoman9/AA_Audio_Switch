# AA Audio Switch v1.1.0

LSPosed 模組，適用 Redmi Note 14 Pro+ / Android 14 / HyperOS 1.0.3.0 / Android Auto 17.9.664074-release。
套件 com.xoman9.aaudioswitch，versionCode 2。作用域只選 com.google.android.projection.gearhead。

## 版本更新
加入四種媒體輸出設定，經由 LSPosed API 93+ 的 New XSharedPreferences 讀取。設定僅在 Android Auto 新 AudioPolicy 註冊時採用，不是即時切換；儲存後重新接 USB。必要時停車後強制停止 AA，再重新連線。

| 模式 | 行為 |
|---|---|
| 車機 | 不修改原媒體 mix |
| 手機藍牙 | A2DP 可用時加入 MEDIA/GAME UID gate，讓第三方媒體回到 Android 預設媒體輸出，無 A2DP 時恢復車機 |
| 手機喇叭 | 有內建喇叭且無其他外接輸出時才套用 UID gate；先斷開藍牙及其他外接媒體裝置，並確認系統實際由喇叭輸出 |
| 自動 | 註冊時有 A2DP 套用 gate，否則車機 |

不強制切換系統音訊裝置，不改系統 XML，不 hook system_server。僅在 Android 14、指定 Gearhead 版本、兩個精確符合的 player loopback mix（MEDIA/GAME 與 NAV/ASSISTANT）才修改媒體規則。導航、助理、通話規則保持不變。沒有設定或設定讀取失敗時使用原 AA 音訊路由。
此版本不依傳輸方式判斷，因此無線 AA 相同政策也可能套用。播放中如藍牙中斷，由 Android 自行選擇其他輸出，不能保證立即回車機。

## 安裝與測試
1. v1.0.0 使用一次性測試簽章，v1.1.0 以新的專用簽章建置；若出現簽名衝突，先停用模組、解除安裝舊版再安裝新版。未來應沿用 v1.1.0 私鑰；私鑰不在 GitHub。
2. LSPosed 啟用新版並僅勾 Gearhead，重啟手機。
3. 開啟 AA Audio Switch 程式，首次成功建立設定時預設手機藍牙；選擇模式並儲存。
4. 確認裝置連線條件，重新接上 USB AA。停車測試音樂、導航、助理及通話。
5. 日誌：
```bat
adb -s AYF6L7NFXSZDO7Z5 logcat -d -s AAAudioSwitch:I > aa_switch_log.txt & adb -s AYF6L7NFXSZDO7Z5 shell dumpsys audio > aa_switch_audio.txt & adb -s AYF6L7NFXSZDO7Z5 shell dumpsys media.audio_policy > aa_switch_policy.txt & adb -s AYF6L7NFXSZDO7Z5 shell dumpsys media.audio_flinger > aa_switch_flinger.txt
```
預期 MODE=bluetooth、PATCH、REGISTER_OK，車機模式 MODE=car、SKIP car mode。未讀到設定則 MODE=null、SKIP missing/invalid settings。
若音訊異常，停用模組並重啟手機恢復原生政策。
UI 顯示已儲存的偏好，非即時音訊路由或 Hook 成功確認。LSPosed 未支援共享設定時 UI 禁用儲存。

## 編譯
Android Studio，JDK 17、Android SDK Platform 34、AGP 8.5.2、Gradle 8.7 wrapper。
Windows: gradlew.bat :app:assembleRelease
Linux/macOS: ./gradlew :app:assembleRelease
Xposed API 82 JAR 僅為 compileOnly，來源為 Aliyun 公共 Maven mirror de/robv/android/xposed/api/82/api-82.jar；框架需 LSPosed API 93+。Gradle 產生未簽章 APK；正式簽署須用專用私鑰。
首次導入的 release/ APK 是同份原始碼直接使用 Android SDK 34 ECJ/D8/AAPT2/zipalign/apksigner 編譯、簽署之驗證版本。CI 會獨立 Gradle 建置及規則測試，驗證簽章後將該 APK 發佈 Release。未來應設定私密簽章金鑰以使用 CI 簽署新版本。

## 驗證
v1.0.0 的 MEDIA/GAME UID gate 已有使用者實機音訊日誌佐證。
v1.1.0 已通過 ECJ Java 編譯、D8、AAPT2、簽章驗證、9 個 mix matcher 測試及 12 個模式決策測試；尚未確認實機 UI、LSPosed 設定共享及四種模式的實際路由。導航與通話實際功能尚需測試。
LSPosed New XSharedPreferences 參考：https://github.com/LSPosed/LSPosed/wiki/New-XSharedPreferences
