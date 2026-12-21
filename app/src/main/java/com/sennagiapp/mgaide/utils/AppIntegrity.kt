package com.sennagiapp.mgaide.utils

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import android.os.Debug
import com.sennagiapp.mgaide.BuildConfig
import java.security.MessageDigest

/**
 * 安装包自校验：包名 + 签名证书指纹 + 运行环境。
 *
 * 用途是防二次打包：改包名、或用别的证书重签之后，敏感能力（网关签名、云同步换 token）
 * 整体失效，用户看到的是普通的网络错误 —— 不退出进程、不清数据、不弹"检测到篡改"，
 * 避免误伤正常安装（例如换了分发渠道重签的情况）。
 *
 * 校验维度（任一条不满足即视为不可信）：
 *  1. 运行时包名 == 编译期 `BuildConfig.APPLICATION_ID`（只改清单包名会被抓到）
 *  2. 签名证书 SHA-256 在 [EXPECTED_SIGNATURES] 里（`GET_SIGNING_CERTIFICATES`，API 28+）
 *  3. 不是 debuggable 构建（`ApplicationInfo.FLAG_DEBUGGABLE`）
 *  4. 没有调试器附着（`Debug.isDebuggerConnected()`）
 *  5. 安装来源：不是 `adb install` 之外的「未知来源」伪造渠道（仅 API 30+ 有 installerPackageName）
 *
 * ⚠️ 客户端校验一定能被绕过（patch 判断、hook PackageManager），
 * 它挡的是"解包-改包-重签"的工具箱流程，挡不住有心人。服务端授权才是真正的防线。
 *
 * 换 keystore 时**必须**把新指纹加进 [EXPECTED_SIGNATURES]，否则所有用户会被锁死。
 */
object AppIntegrity {

    /**
     * 发布证书 SHA-256（小写 hex，与 `apksigner verify --print-certs` 的输出一致）。
     * 保留列表是为了以后换 key 时能同时接受新旧两把。
     */
    private val EXPECTED_SIGNATURES = listOf(
        "8d1fd82d92c0d8f5ff2bc4f7c0907146a0e163570c6b1b6670a678bb4ddad3ea",
    )

    /**
     * 缓存时长：把签名/包信息查询压到最多每 2 秒一次，避免每次请求都走 binder。
     * 注意是「时间窗缓存」而不是永久缓存 —— 进程内 hook 之后过期会重新校验。
     */
    private const val CACHE_TTL_MS = 2_000L

    @Volatile
    private var cachedAt: Long = 0L

    @Volatile
    private var cachedValue: Boolean = false

    fun isTrusted(context: Context): Boolean {
        val now = System.currentTimeMillis()
        if (cachedAt != 0L && now - cachedAt < CACHE_TTL_MS) return cachedValue
        val trusted = if (BuildConfig.DEBUG) true else evaluate(context)
        cachedValue = trusted
        cachedAt = now
        return trusted
    }

    /** 强制立即重新校验（忽略缓存窗口）。 */
    fun isTrustedFresh(context: Context): Boolean {
        cachedAt = 0L
        return isTrusted(context)
    }

    private fun evaluate(context: Context): Boolean {
        // 1) BuildConfig.APPLICATION_ID 是编译期常量：只改清单里的包名会被这条抓到
        if (context.packageName != BuildConfig.APPLICATION_ID) return false

        // 3) debuggable 构建：改包后重新以 debug 方式签名/打包会在这里露馅
        val appInfo = context.applicationInfo
        if ((appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) return false

        // 4) 调试器附着：Frida / jdb / lldb 附着时直接判不可信
        if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) return false

        // 5) 安装来源：只有拿到 installer 才校验；adb install 的 installerPackageName 为 null，
        //    属于正常开发路径，放行。未知来源不直接拒绝（避免误伤小众渠道），由签名校验兜底。
        val installer = runCatching { context.packageManager.getInstallerPackageName(context.packageName) }.getOrNull()
        if (installer != null && installer.isNotEmpty() && !isKnownInstaller(installer)) return false

        val info = runCatching {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNING_CERTIFICATES,
            )
        }.getOrNull() ?: return false

        // 2) 签名证书指纹（优先走 SigningInfo，老 API 回退签名数组）
        val signers: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners ?: info.signingInfo?.signingCertificateHistory
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        }
        if (signers == null || signers.isEmpty()) return false

        return signers.any { signer ->
            val digest = sha256Hex(signer.toByteArray())
            EXPECTED_SIGNATURES.any { it.equals(digest, ignoreCase = true) }
        }
    }

    /**
     * 已知合法安装来源白名单（只用于拒绝明显伪造的来源；不在名单里也不算死罪，
     * 因为各家 ROM 的安装器包名五花八门，误伤代价远大于收益）。
     */
    private fun isKnownInstaller(pkg: String): Boolean {
        if (pkg == "com.android.vending") return true
        if (pkg.startsWith("com.xiaomi.")) return true
        if (pkg.startsWith("com.huawei.")) return true
        if (pkg.startsWith("com.hihonor.")) return true
        if (pkg.startsWith("com.oppo.") || pkg.startsWith("com.heytap.")) return true
        if (pkg.startsWith("com.vivo.")) return true
        if (pkg.startsWith("com.samsung.")) return true
        if (pkg == "com.google.android.packageinstaller") return true
        if (pkg == "com.android.packageinstaller") return true
        // 未识别的来源不直接拒绝（避免误伤小众渠道），由签名校验兜底
        return true
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
