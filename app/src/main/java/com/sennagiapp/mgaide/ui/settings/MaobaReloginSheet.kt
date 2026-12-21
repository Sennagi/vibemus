package com.sennagiapp.mgaide.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.mgaideSheetContentInset
import com.sennagiapp.mgaide.ui.components.sheetContentBottomInset
import com.sennagiapp.mgaide.ui.i18n.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons


import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 毛怪俱乐部重登弹窗（2026-12-16 用户口径）。
 *
 * 动态页点赞等操作依赖毛怪俱乐部 token；token 失效后账号页毛怪俱乐部行出现「重登」，
 * 打开这个底部悬浮弹窗（与居住/歌单弹窗同款 [MgaideBlurBottomSheet]）：
 * - UID 已从当前账号取到，直接填好且不可更改（想换号请走「退出账号」）；
 * - 只需输入密码，提交后走正常登录流程（成功后自动清掉 hanser 失效标记）。
 */
@Composable
internal fun MaobaReloginSheet(
    show: Boolean,
    uid: String,
    onDismissRequest: () -> Unit,
    onSubmit: suspend (password: String) -> Result<Unit>,
) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }

    // 每次打开都清空草稿与错误提示
    LaunchedEffect(show) {
        if (show) {
            password = ""
            errorText = null
            submitting = false
            delay(200)
            runCatching { focusRequester.requestFocus() }
        }
    }

    val isTabletSheet = LocalConfiguration.current.smallestScreenWidthDp >= 600

    MgaideBlurBottomSheet(
        show = show,
        title = tr(
            "重新登录毛怪俱乐部",
            ja = "MG Club に再ログイン",
            en = "Sign in to MG Club again",
            hk = "重新登入毛怪俱樂部",
        ),
        backdrop = null,
        onDismissRequest = { if (!submitting) onDismissRequest() },
        startAction = {
            SheetGlassIconButton(
                onClick = { if (!submitting) onDismissRequest() },
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            )
        },
    ) {
        MiuixIndicationProvider {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .then(if (isTabletSheet) Modifier else Modifier.navigationBarsPadding())
                    .mgaideSheetContentInset()
                    .sheetContentBottomInset(isTablet = isTabletSheet)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp),
            ) {
                // UID 已获取直接填好，不可更改；换号逻辑收敛在「退出账号」
                TextField(
                    value = uid,
                    onValueChange = {},
                    enabled = false,
                    label = tr("UID", ja = "UID", en = "UID", hk = "UID"),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    cornerRadius = 20.dp,
                    colors = TextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .heightIn(min = 56.dp),
                )

                Spacer(modifier = Modifier.height(12.dp))

                TextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorText = null
                    },
                    label = tr("密码", ja = "パスワード", en = "Password", hk = "密碼"),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    enabled = !submitting,
                    cornerRadius = 20.dp,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.padding(end = 16.dp),
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) MgaideIcons.Hide else MgaideIcons.Show,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    colors = TextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .heightIn(min = 56.dp)
                        .focusRequester(focusRequester),
                )

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = { if (!submitting) onDismissRequest() },
                        modifier = Modifier.weight(1f),
                        cornerRadius = 16.dp,
                    )
                    Button(
                        onClick = {
                            if (submitting) return@Button
                            if (password.isEmpty()) {
                                errorText = tr("请输入密码", ja = "パスワードを入力してください", en = "Enter your password", hk = "請輸入密碼")
                                return@Button
                            }
                            submitting = true
                            errorText = null
                            scope.launch {
                                val result = onSubmit(password)
                                submitting = false
                                if (result.isSuccess) {
                                    password = ""
                                    onDismissRequest()
                                } else {
                                    errorText = result.exceptionOrNull()?.message
                                        ?: tr("登录失败", ja = "ログインに失敗", en = "Sign-in failed", hk = "登入失敗")
                                }
                            }
                        },
                        enabled = !submitting,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        cornerRadius = 16.dp,
                    ) {
                        Text(
                            text = tr("登录", ja = "ログイン", en = "Sign in", hk = "登入"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
