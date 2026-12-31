package com.together.app.core.network

import android.os.Build

object ApiConfig {
    const val API_PREFIX = "/v1"
    const val API_ENCRYPT_ENABLED = false

    // MARK: - 极光推送（对齐 iOS APIConfig.jpushAppKey）
    // 极光控制台获取；留空则 PushManager.isEnabled=false，SDK 静默跳过，App 内消息仍走 WebSocket/轮询
    const val JPUSH_APPKEY = ""
    const val JPUSH_CHANNEL = "developer"

    val uploadFolders = listOf("common", "avatar", "course", "post", "work", "studio", "cert")

    var customBaseUrl: String? = null

    // Android 模拟器访问宿主机须用 10.0.2.2，127.0.0.1 指向模拟器自身
    private val isEmulator: Boolean
        get() = Build.FINGERPRINT.orEmpty().let {
            it.startsWith("generic") || it.startsWith("unknown") ||
                Build.MODEL.contains("Emulator") ||
                Build.MODEL.contains("google_sdk") ||
                Build.MODEL.contains("Android SDK built for x86") ||
                Build.MANUFACTURER.contains("Genymotion") ||
                Build.HARDWARE.contains("goldfish") ||
                Build.HARDWARE.contains("ranchu")
        }

    // 真机走 Mac 局域网 IP（换网络后需更新；当前网络 192.168.1.x）
    val hostBaseUrl: String
        get() = customBaseUrl ?: if (isEmulator) "http://10.0.2.2:3001" else "http://192.168.1.15:3001"

    val baseUrl: String
        get() = hostBaseUrl + API_PREFIX + "/"

    val imageBaseUrl: String
        get() = hostBaseUrl
}
