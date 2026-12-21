package com.sennagiapp.mgaide.utils

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import kotlin.coroutines.resume

/** 身份确认结果。[Unavailable] = 系统这边根本没有可用的确认方式，此时不再假设有门槛。 */
enum class IdentityConfirmOutcome {
    Confirmed,
    Cancelled,
    Unavailable,
    Failed,
}

/**
 * 憨币转账发起前的系统身份确认：优先强生物识别（指纹/人脸），
 * 没录指纹时按用户口径回退到锁屏 PIN/图案/密码。
 *
 * 这里直接走系统 `android.hardware.biometrics.BiometricPrompt`（API 30 起可用，本项目 minSdk 30）：
 * AndroidX 的 BiometricPrompt 要求宿主是 FragmentActivity，而本项目主界面是 ComponentActivity，
 * 为一个确认弹窗去改 Activity 基类不值得。
 *
 * 憨币由服务端结算，这道确认只是"付钱前核实是本人"的交互门槛：
 * 设备没设锁屏、传感器不可用等情况一律放行（[IdentityConfirmOutcome.Unavailable]），
 * 不把用户卡在弹窗里；用户主动取消或验证失败则退回表单。
 */
object TownBiometricGate {

    suspend fun confirm(
        context: Context?,
        title: String,
        subtitle: String? = null,
    ): IdentityConfirmOutcome {
        val activity = context?.findActivity() ?: return IdentityConfirmOutcome.Unavailable
        // 允许「指纹或锁屏凭据」：没录指纹的用户仍然可以用 PIN/图案确认
        val allowed = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (!activity.isLockScreenSecured()) return IdentityConfirmOutcome.Unavailable

        return suspendCancellableCoroutine { continuation ->
            val cancellationSignal = CancellationSignal()
            val builder = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setAllowedAuthenticators(allowed)
                .setConfirmationRequired(false)
            if (!subtitle.isNullOrBlank()) builder.setSubtitle(subtitle)
            val prompt = builder.build()

            continuation.invokeOnCancellation {
                runCatching { cancellationSignal.cancel() }
            }
            runCatching {
                prompt.authenticate(
                    cancellationSignal,
                    Executors.newSingleThreadExecutor(),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            if (continuation.isActive) continuation.resume(IdentityConfirmOutcome.Confirmed)
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            val outcome = when (errorCode) {
                                BiometricPrompt.BIOMETRIC_ERROR_CANCELED,
                                BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ->
                                    IdentityConfirmOutcome.Cancelled

                                BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS,
                                BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL,
                                BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT,
                                BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE,
                                BiometricPrompt.BIOMETRIC_ERROR_NOT_ENABLED_FOR_APPS ->
                                    IdentityConfirmOutcome.Unavailable

                                else -> IdentityConfirmOutcome.Failed
                            }
                            if (continuation.isActive) continuation.resume(outcome)
                        }

                        // 单次指纹没认出来不算结束：系统弹窗还在，用户可以重试
                        override fun onAuthenticationFailed() = Unit
                    }
                )
            }.onFailure {
                runCatching { cancellationSignal.cancel() }
                if (continuation.isActive) continuation.resume(IdentityConfirmOutcome.Unavailable)
            }
        }
    }

    /** 没设锁屏凭据的设备无法做生物识别，也无法回退到凭据 */
    private fun Activity.isLockScreenSecured(): Boolean {
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return keyguard.isDeviceSecure
    }

    private fun Context.findActivity(): Activity? {
        var current: Context = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return current as? Activity
    }
}
