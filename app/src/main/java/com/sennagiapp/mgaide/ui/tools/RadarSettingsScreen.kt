package com.sennagiapp.mgaide.ui.tools

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import android.widget.Toast
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.radar.RadarBlockStore
import com.sennagiapp.mgaide.data.radar.RadarPrefs
import com.sennagiapp.mgaide.data.radar.RadarScanner
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.service.RadarService
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import com.sennagiapp.mgaide.ui.components.MgGlassDropdownPreference
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.settings.SettingsSecondaryPage
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card

import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.components.BackDismissCascadingListPopup
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState

/** 通知内容下拉浮层定位（与设置-音频页 AudioPopupPositionProvider 同款：贴右侧、优先展开在下） */
@Suppress("UnusedPrivateProperty")
private val RadarSettingsPopupPositionProvider = object : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowBounds: IntRect,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
        popupMargin: IntRect,
        alignment: PopupPositionProvider.Align
    ): IntOffset {
        val offsetX = anchorBounds.right - popupContentSize.width - popupMargin.right
        val x = offsetX.coerceIn(
            windowBounds.left + popupMargin.left,
            (windowBounds.right - popupContentSize.width - popupMargin.right)
                .coerceAtLeast(windowBounds.left + popupMargin.left)
        )
        val offsetY = if (windowBounds.bottom - anchorBounds.bottom > popupContentSize.height) {
            anchorBounds.bottom + popupMargin.bottom
        } else if (anchorBounds.top - windowBounds.top > popupContentSize.height) {
            anchorBounds.top - popupContentSize.height - popupMargin.top
        } else {
            anchorBounds.top + anchorBounds.height / 2 - popupContentSize.height / 2
        }
        val y = offsetY.coerceIn(
            (windowBounds.top + popupMargin.top)
                .coerceAtMost(windowBounds.bottom - popupContentSize.height - popupMargin.bottom),
            windowBounds.bottom - popupContentSize.height - popupMargin.bottom
        )
        return IntOffset(x, y)
    }

    override fun getMargins() = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)
}

/**
 * 雷达设置二级页（样式对齐设置-音频页）：
 * 持续雷达 / 雷达通知 / 应用内也通知。
 */
@Composable
internal fun RadarSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val navController = LocalNavController.current

    val musicViewModel = remember {
        (context.applicationContext as MGAideApplication).sharedMusicViewModel
    }
    val myProfile by musicViewModel.mgProfile.collectAsState()
    val isAdmin = myProfile?.uid == "Dev000" || myProfile?.username == "管理员"

    var persistentEnabled by remember { mutableStateOf(RadarPrefs.isPersistent(context)) }
    var notificationEnabled by remember { mutableStateOf(RadarPrefs.isNotificationEnabled(context)) }
    val haptic = LocalHapticFeedback.current
    val actionColor = MiuixTheme.colorScheme.onSurfaceVariantActions
    // 「重要通知：手动授权」引导卡（点"不再提示"后永久关闭）
    var authNoticeDismissed by remember { mutableStateOf(RadarPrefs.isAuthNoticeDismissed(context)) }
    // 屏蔽名单人数：入口摘要展示，从名单页返回后即时更新
    val blockedUids by RadarBlockStore.blocked.collectAsState()
    androidx.compose.runtime.LaunchedEffect(Unit) { RadarBlockStore.load(context) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    val radarUid = RadarPrefs.resolveRadarUid(context)
    val radarName = RadarPrefs.resolveRadarName(context)

    SettingsSecondaryPage(
        title = "雷达设置",
        onBack = onBack
    ) {
        item {
            if (!authNoticeDismissed) {
                SmallTitle(text = "重要通知", modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
                Card(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(
                            text = "手动授权",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "为确保您能第一时间看到消息，请自行在权限设置里开启悬浮通知和震动，并且设置后台无限制",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Image(
                            painter = painterResource(R.drawable.radar_manual_auth_guide),
                            contentDescription = "系统设置示意图：开启悬浮通知和震动、省电策略设为无限制",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                authNoticeDismissed = true
                                RadarPrefs.setAuthNoticeDismissed(context)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                color = MiuixTheme.colorScheme.background
                            ),
                            cornerRadius = 14.dp
                        ) {
                            Text(
                                text = "不再提示",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            // 2026-12-16 用户「点了不再提示重要通知后把"通知"小标题去掉（除非点击了再次展开）」：
            // 折叠后不再渲染「通知」小标题；点下方「点击即可展开」会恢复 authNoticeDismissed=false。
            if (!authNoticeDismissed) {
                SmallTitle(text = "通知", modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
            }
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        checked = persistentEnabled,
                        onCheckedChange = { v ->
                            RadarPrefs.setPersistent(context, v)
                            persistentEnabled = v
                            if (v) {
                                // 持续模式：前台服务接管，离开页面/退到后台仍可被发现
                                RadarService.start(context, radarUid, radarName, isAdmin)
                            } else {
                                RadarService.stop(context)
                                RadarScanner.stopScan()
                                RadarScanner.startScan(radarUid, radarName, isAdmin)
                            }
                        },
                        title = "持续雷达",
                        summary = "离开雷达页乃至退到后台后，仍可被附近用户发现"
                    )
                    SwitchPreference(
                        checked = notificationEnabled,
                        onCheckedChange = { v ->
                            if (v && Build.VERSION.SDK_INT >= 33) {
                                notificationPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                            RadarPrefs.setNotificationEnabled(context, v)
                            notificationEnabled = v
                        },
                        title = "雷达通知",
                        summary = "开启后，请自行在系统设置打开悬浮通知和震动，来增强通知效果"
                    )
                    // 应用内也通知已常态化（2026-12-16 用户「把应用内也通知常态化，不需要开关了，去掉」），
                    // 前台发现提醒恒发 Toast，不再提供开关
                    // 通知样式下拉：仅 Android 16+ 展示；默认普通通知，实况通知（常驻岛）需用户手动切换后生效
                    //
                    // 2026-11-25 全局查漏补缺（用户「优化像厦门设置页-地图选择 这种下拉菜单为新控件，
                    // 我看好像只有设置-音频页换了，其它页面没换，你全局查漏补缺一下」）：
                    // 旧实现 BasicComponent 触发行 + Overlay/BackDismiss 两套 CascadingListPopup
                    // （按预测性返回分叉、无玻璃材质），换成与「设置-音频」同一个 miuix 新控件
                    // [GlassDropdownPreference]，动画与浮层全部交给库。
                    if (Build.VERSION.SDK_INT >= 36) {
                        val styleLabels = listOf("普通通知", "实况通知")
                        var notifStyle by remember { mutableStateOf(RadarPrefs.getNotificationStyle(context)) }
                        MgGlassDropdownPreference(
                            title = "样式选择",
                            summary = "发现毛怪时的通知展示形式",
                            items = styleLabels,
                            selectedIndex = notifStyle.coerceIn(0, styleLabels.lastIndex),
                            onSelectedIndexChange = { index ->
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                notifStyle = index
                                RadarPrefs.setNotificationStyle(context, index)
                            },
                            backdrop = LocalSecondaryPageBackdrop.current,
                        )
                    }
                    // 屏蔽名单：融合在同一张 Card 内；摘要带人数，点进二级页逐个解除
                    ArrowPreference(
                        title = "屏蔽名单",
                        summary = if (blockedUids.isEmpty()) {
                            "查看已屏蔽的用户，可在此解除屏蔽"
                        } else {
                            "已屏蔽 ${blockedUids.size} 人，点击可解除屏蔽"
                        },
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            navController?.push(Route.RadarBlockList)
                        }
                    )
                }
            }
        }
        item {
            // 「不再提示」后的折叠提示：点一下恢复上方的重要通知卡（并清除永久关闭标记）
            if (authNoticeDismissed) {
                Text(
                    text = "已折叠一条设置，点击即可展开",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            authNoticeDismissed = false
                            RadarPrefs.setAuthNoticeDismissed(context, false)
                        }
                        .padding(vertical = 12.dp)
                )
            }
        }
    }
}
