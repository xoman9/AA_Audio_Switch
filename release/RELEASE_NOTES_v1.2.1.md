## AA Audio Switch v1.2.1 — FM 共存實驗版

目標：USB Android Auto 投影維持，手機第三方音樂由 A2DP 送 K 歌話筒，再由話筒 FM 發射至原車機。

- 修正 FM 切換時 Gearhead 可能搶取手機永久音訊焦點而暫停播放器的路徑。
- 修正 FM 已取得車機音源時，外部媒體可能再次取得 AA 永久焦點的路徑。
- 參考真實 LOSS 與 GAIN_TRANSIENT_GUIDANCE_ONLY 回報，保留原始狀態，不把音樂送入導航聲道，不偽造車機回覆。
- 僅 K 歌模式、已成功註冊媒體 UID gate、A2DP 可用、MODE_NORMAL、可確認外部媒體，且無已知導航/語音/通話時啟用；不修改其他四種模式與重新連接 AA 的機制。
- 專用簽章與 v1.1.0／v1.2.0 相同，可覆蓋安裝。
- Redmi Note 14 Pro+ Android 14 / HyperOS 1.0.3.0 / Android Auto 17.9.664074-release。

### 驗證
直接 Android SDK 編譯、61 項純 Java 分類規則測試、APK 簽章驗證通過。完整 Gradle 與實車 FM 共存、導航、助理、通話未驗證。不同車機焦點狀態或匿名化媒體 UID 可能使保護條件無法命中。

停車測試：LSPosed 僅勾選 Gearhead；選 K 歌模式，確認話筒藍牙已連接，再重連 USB AA。播放音樂後切換 FM，確認播放進度是否持續；也測試 FM 選定後手動播放音樂是否搶走 FM。發生異常改回其他模式並重連，或停用模組並重新啟動手機。

LSPosed 日誌：FM_HU_STATE、FM_INBOUND_GUARD、FM_KEEP_PHONE_FOCUS、FM_OUTBOUND_GUARD、FM_KEEP_HU_SOURCE。可直接用手機匯出，不需車內 PC。舊正式版及舊測試版不覆蓋。
