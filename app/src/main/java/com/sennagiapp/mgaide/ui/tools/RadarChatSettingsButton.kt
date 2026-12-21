package com.sennagiapp.mgaide.ui.tools

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.data.radar.RadarBlockStore
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarPeerStore
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss
import com.sennagiapp.mgaide.ui.mine.nexioSheetBottomCropCompensationDp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons

import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 备注最大字数：超出不再接受输入（回填旧备注时按此截断，避免超长值卡住编辑） */
private const val REMARK_MAX_LEN = 10

/**
 * 私聊设置弹窗本体（可复用）：顶栏设置按钮与雷达页列表长按共用。
 * 备注对端 / 复制 UID / 屏蔽用户（双向）/ 清除对话数据。
 */
@Composable
internal fun RadarChatSettingsSheet(
    peerUid: String,
    peerName: String,
    show: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetDismiss = LocalTemplateActionSheetDismiss.current
    // 对端档案（原名/备注）：响应式流，昵称后到也能刷新提示文案
    val peerProfiles by RadarPeerStore.profiles.collectAsState()
    // 提示文案恒为「原名」：档案昵称优先（路由带入的名字可能已经是备注，故不作首选）
    val originalName = peerProfiles[peerUid]?.name?.takeIf { it.isNotBlank() }
        ?: peerName.takeIf { it.isNotBlank() }
        ?: "未知用户"
    // 必须持有 TextFieldValue（含 selection）：只存 String 再包成新值时，每次重组
    // 都会得到 selection=0 的新值 → 光标被拽回第一位，后面的文字改不了
    var remarkEditing by remember(peerUid) { mutableStateOf(TextFieldValue("")) }

    // 档案表按需从磁盘加载：保证冷启动直接进会话时备注/原名不为空
    LaunchedEffect(Unit) { RadarPeerStore.ensureLoaded(context) }

    if (!show) return
    // 每次打开：输入框回填已存备注（未设置过则为空），光标落在末尾可直接续写
    LaunchedEffect(peerUid) {
        val stored = RadarPeerStore.load(context)[peerUid]?.remark.orEmpty()
            .take(REMARK_MAX_LEN)
        remarkEditing = TextFieldValue(stored, selection = TextRange(stored.length))
    }

    TemplateActionSheet(
        // 标题直接显示对方原名（避免与输入框占位文案重复成「私聊设置」这种泛化标题）
        title = originalName,
        // 弹窗是浮层 → 底色用卡片色（surfaceContainer，与顶栏/底栏浮动态同规则）。
        // 因此弹窗内的列表分组卡必须改用背景色（background）才能与弹窗底色区分开
        // —— 两者都用卡片色会糊成一片白/一片深灰，看不出分组边界。
        sheetBackgroundColor = MiuixTheme.colorScheme.surfaceContainer,
        leftIcon = MgaideIcons.Close,
        rightIcon = MgaideIcons.Close,
        showRightButton = false,
        onDismissRequest = onDismiss,
        onLeftClick = onDismiss,
        onRightClick = onDismiss
    ) {
        // 2026-12-02 用户附图「备注输入框直接压在标题上，布局明显错乱」：
        // NexioUI 的标题栏是**浮在内容之上**的独立层，不参与内容的布局测量，
        // 所以弹窗内容必须自己让出标题栏高度（同 MgaideBlurBottomSheet 里的说明）。
        // 这里原来第一个节点就是 TextField，于是它被标题「千凪 Sennagi」压住。
        Spacer(modifier = Modifier.height(sheetTitleBarInset))

        // miuix 规范：偏好项（ArrowPreference/SwitchPreference）分组放进 Card；
        // 破坏性操作红色标题；对话框确认键用主色
        var blocked by remember(peerUid) { mutableStateOf(RadarBlockStore.isBlocked(context, peerUid)) }

        // 备注组：输入框（每次进入回填已存备注；提示文案恒为对方原名）+ 主色确认键
        TextField(
            value = remarkEditing,
            onValueChange = { if (it.text.length <= REMARK_MAX_LEN) remarkEditing = it },
            modifier = Modifier.fillMaxWidth(),
            label = originalName,
            // true：纯占位符——空时显示原名，一旦输入就隐藏，不做「上浮为小标签」的动画
            useLabelAsPlaceholder = true,
            singleLine = true,
            cornerRadius = 20.dp
        )
        TextButton(
            text = "保存备注",
            onClick = {
                val newRemark = remarkEditing.text.trim()
                if (newRemark.isNotEmpty()) {
                    RadarPeerStore.setRemark(context, peerUid, newRemark)
                    Toast.makeText(context, "备注已保存", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "备注为空，未保存", Toast.LENGTH_SHORT).show()
                }
                // 不清空输入框：保存后保留已存文字
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            colors = ButtonDefaults.textButtonColorsPrimary(),
            cornerRadius = 16.dp
        )

        Spacer(modifier = Modifier.padding(top = 12.dp))

        // 操作组：分组卡用背景色（弹窗底是卡片色，见上），与弹窗底色形成分组边界
        Card(
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.background),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ArrowPreference(
                title = "复制 UID",
                summary = peerUid,
                onClick = {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                        as? android.content.ClipboardManager
                    cm?.setPrimaryClip(
                        android.content.ClipData.newPlainText("uid", peerUid)
                    )
                    Toast.makeText(context, "UID 已复制", Toast.LENGTH_SHORT).show()
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                }
            )
            SwitchPreference(
                checked = blocked,
                onCheckedChange = { next ->
                    blocked = next
                    if (next) {
                        RadarBlockStore.block(context, peerUid)
                        Toast.makeText(context, "已屏蔽：互相不可见", Toast.LENGTH_SHORT).show()
                    } else {
                        RadarBlockStore.unblock(context, peerUid)
                        Toast.makeText(context, "已取消屏蔽", Toast.LENGTH_SHORT).show()
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                },
                title = "屏蔽用户",
                summary = if (blocked) "已屏蔽，互相不可见" else "屏蔽后互相不可见"
            )
            ArrowPreference(
                title = "清除对话数据",
                titleColor = BasicComponentDefaults.titleColor(color = MiuixTheme.colorScheme.error),
                onClick = {
                    RadarChat.clearHistory(peerUid)
                    RadarPeerStore.remove(context, peerUid)
                    remarkEditing = TextFieldValue("")
                    Toast.makeText(context, "对话数据已清除", Toast.LENGTH_SHORT).show()
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    sheetDismiss { onDismiss() }
                }
            )
        }

        // NexioUI 整卡下移探出屏幕（状态栏+5dp）：TemplateActionSheet 的 32dp 底距会被裁掉，
        // 末尾补回裁切补偿，否则最后一组卡贴住屏幕底缘压手势条
        Spacer(modifier = Modifier.height(nexioSheetBottomCropCompensationDp()))
    }
}

/**
 * 私聊子页顶栏右侧的设置入口：点击打开 [RadarChatSettingsSheet]
 * （大屏悬浮窗，TemplateActionSheet 同管线）。
 *
 * 2026-12-05 用户「私聊页右上角设置呼出的弹窗还是飞到右上角了」：
 * 弹窗本体原来在本组件里跟着组合 —— 而 actions 槽是顶栏里一个只有按钮大小的
 * 小盒子，Nexio 弹窗就地绘制时被这个小盒子的约束/坐标定位，整卡飞到右上角。
 * 现在按钮只负责上抛打开动作，弹窗改由页面根部渲染（与雷达页长按同一挂法）。
 *
 * 2026-12-08 用户「雷达私聊页右上角的设置按钮没有 miuix 0.9.5 的特性，上滑套圆形背景。
 * 重写一下这一块为 0.9.5 的顶栏按钮」：
 * 原来这里是裸 `IconButton + MgaideIcons.Settings` —— 透明底、无胶囊，滚动时左侧返回钮
 * 会随顶栏 band 浮出玻璃质感，右侧这颗却始终是一块裸图标，两边材质不同步。
 * 改用 [MgGlassTopBarAction]（内部就是 miuix `GlassIconButton`）：
 * 外壳尺寸/材质从 `LocalGlassTopAppBarContext` 继承，与返回钮天然同一套；
 * 上滑时随 band 一起套出圆形玻璃背景，正是用户要的 0.9.5 观感。
 *
 * 图标换成玻璃图标集 `MgaideIcons.SettingsOutline` 并显式给 28dp：
 * 玻璃图标按 28dp 网格绘制，留在默认 22dp 会显小显钝、比左侧返回钮小一圈
 * （见 [MgGlassTopBarAction] 的 KDoc 口径）。
 */
@Composable
internal fun RadarChatSettingsButton(
    peerUid: String,
    peerName: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 不触发触感反馈：顶栏这个入口只负责打开弹窗，震动交弹窗内的具体操作
    // （保存备注 / 复制 UID / 屏蔽 / 清除）去发，点开就有一下震动显得多余
    MgGlassTopBarAction(
        icon = MgaideIcons.SettingsOutline,
        contentDescription = "私聊设置",
        iconSize = 28.dp,
        modifier = modifier,
        onClick = onOpenSettings,
    )
}
