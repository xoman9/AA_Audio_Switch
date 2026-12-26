# AA Audio Switch v1.2.1（實驗版）

LSPosed 模組，適用 Redmi Note 14 Pro+ / Android 14 / HyperOS 1.0.3.0 / Android Auto 17.9.664074-release。
套件 com.xoman9.aaudioswitch，versionCode 4。作用域只選 com.google.android.projection.gearhead。

## 版本更新
加入五種媒體輸出設定，經由 LSPosed API 93+ 的 New XSharedPreferences 讀取。設定僅在 Android Auto 新 AudioPolicy 註冊時採用，不是即時切換；儲存後重新接 USB。必要時停車後強制停止 AA，再重新連線。

| 模式 | 行為 |
|---|---|
| 車機 | 不修改原媒體 mix |
| 手機藍牙 | A2DP 可用時加入 MEDIA/GAME UID gate，讓第三方媒體回到 Android 預設媒體輸出，無 A2DP 時恢復車機 |
| 手機喇叭 | 有內建喇叭且無其他外接輸出時才套用 UID gate；先斷開藍牙及其他外接媒體裝置，並確認系統實際由喇叭輸出 |
| 自動 | 註冊時有 A2DP 套用 gate，否則車機 |
| K 歌模式 | 保留 A2DP gate，保留第三方媒體播放並嘗試避免搶回車機永久焦點，以便 FM 話筒經車機播出 |

不強制切換系統音訊裝置，不改系統 XML，不 hook system_server。僅在 Android 14、指定 Gearhead 版本、兩個精確符合的 player loopback mix（MEDIA/GAME 與 NAV/ASSISTANT）才修改媒體規則。導航、助理、通話規則保持不變。沒有設定或設定讀取失敗時使用原 AA 音訊路由。
此版本不依傳輸方式判斷，因此無線 AA 相同政策也可能套用。播放中如藍牙中斷，由 Android 自行選擇其他輸出，不能保證立即回車機。

## K 歌模式（v1.2.0～v1.2.1）
目的為手機 A2DP → K 歌話筒（混音、FM 發射）→ 原車機 FM，而非將音樂送到導航通道。
針對使用者提供的 Gearhead 17.9.664074-release DEX，確認 AFM 的 izc.e(AudioFocusInfo) 與 roj.g(AudioFocusInfo) 分類入口及 ixf.l／qzj.h 向 HU 發送焦點的入口。
K 歌模式只有在媒體 UID gate 成功註冊、A2DP 仍然可用、AudioManager.MODE_NORMAL 時，才將原本允許的第三方 MEDIA/GAME、非 speech、長時間 gain 的分類結果改為 false；不改其他模式、不攔截導航、助理或通話、也不偽造 HU 回覆。僅記錄出站請求類型。若初始焦點或車機來源規則仍靜音 FM，可能無效。
實驗版尚未實機驗證，請停車測試並在 LSPosed 管理器的日誌匯出 AAAudioSwitch 訊息，無需車內連接 PC。若導航或電話異常立即改回 v1.1.0 原有模式並重新連接 AA。
KARAOKE_GATE_ACTIVE：藍牙 gate 已註冊；KARAOKE_FILTER：第三方長時間媒體焦點分類已被過濾；KARAOKE_HU_REQUEST：真正的出站請求類型。
這些日誌不等於 FM 一定出聲。

### v1.2.1 雙向焦點處理

- 保留 v1.2.0 的外部媒體焦點分類篩選。
- 車機切換 FM：在實際收到非強制、非請求回應的 LOSS 或 GAIN_TRANSIENT_GUIDANCE_ONLY 時，若確認外部媒體及 A2DP 可用，僅略過該處理堆疊中的 Gearhead 長時間 Android 音訊焦點請求，避免第三方播放器被搶焦點暫停。
- FM 已取得音源：在車機真實處於上述兩種狀態之一時，僅阻止符合外部媒體條件的永久焦點再請求。保留真正車機狀態與暫時性焦點流程，不偽造協定回應，不把音樂改送導航聲道。
- 依據 Gearhead 17.9 的 ixf.i / qzj.b、iyz.b / roi.b、ixf.m / qzj.i；在 Gearhead 自身通話狀態、已知語音狀態或導航／語音正在播放時不攔截。
- 無 A2DP、非 MODE_NORMAL、無法確認外部媒體、反射出錯時維持原行為。不修改其他四種模式或 USB 重連機制。
- LSPosed 診斷：FM_HU_STATE、FM_INBOUND_GUARD、FM_KEEP_PHONE_FOCUS、FM_OUTBOUND_GUARD、FM_KEEP_HU_SOURCE。若兩邊仍互斥，匯出手機 LSPosed 日誌供分析。
- 不保證所有車機協定或匿名化播放 UID 都能命中；尚未實車確認。

## 安裝與測試
1. v1.0.0 使用一次性測試簽章，v1.1.0 以新的專用簽章建置；若出現簽名衝突，先停用模組、解除安裝舊版再安裝新版。v1.2.0 / v1.2.1 沿用 v1.1.0 同一私鑰，可直接覆蓋安裝；私鑰不在 GitHub。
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
首次導入的 release/ APK 是同份原始碼直接使用 Android SDK 34 ECJ/D8/AAPT2/zipalign/apksigner 編譯、簽署之驗證版本。CI 使用 Android SDK 直接獨立建置及規則測試（避免 Maven 下載限制），驗證簽章後將該 APK 發佈 Release。未來應設定私密簽章金鑰以使用 CI 簽署新版本。

## 驗證
v1.0.0 的 MEDIA/GAME UID gate 已有使用者實機音訊日誌佐證。
v1.1.0 四種模式已回報可用。v1.2.0 已通過 ECJ、D8、AAPT2、簽章驗證、9 個 mix matcher、12 個模式決策、14 個 K 歌篩選測試；實機 FM 共存以及實際導航、助理和通話待測試。
LSPosed New XSharedPreferences 參考：https://github.com/LSPosed/LSPosed/wiki/New-XSharedPreferences

v1.2.1 本機已通過直接 SDK 編譯、簽章驗證及 61 項純 Java 規則測試（9 + 12 + 14 + 26）。未執行完整 Android Studio Gradle 建置、未連接實車，焦點 Hook 與 FM 共存仍須由使用者測試。
