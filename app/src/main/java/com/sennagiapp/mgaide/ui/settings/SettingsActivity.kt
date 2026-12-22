package com.sennagiapp.mgaide.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.rememberAdvancedMaterialEnabledState
import com.sennagiapp.mgaide.ui.theme.rememberMorphTransitionEnabledState
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import com.sennagiapp.mgaide.ui.theme.setAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.setMorphTransitionEnabled
import com.sennagiapp.mgaide.ui.theme.setPredictiveBackEnabled

/**
 * 设置主页（本地播放器版）。
 *
 * 只保留三类：播放相关（音频 / 悬浮歌词 / 播放样式）、外观（主题）、应用（使用偏好 / 权限 / 语言 / 开源许可）。
 * 原版的账号 / 同步 / 下载 / MCP / 更新 / 反馈 / 打赏 / 制作人员 / 条款等在线入口已随掏空删除。
 *
 * 2026-12-22 用户「设置页是坏了吧，参考专辑页改一下」：此前是裸 LazyColumn，没有 MgListPage 壳 ——
 * 没顶栏、没页面底色（首页 tab 文字透出来）、卡片贴边无横向留白、各组之间无间距。
 * 现在与专辑页 / 其它设置二级页同一套 SettingsSecondaryPage（= MgListPage），
 * 横向 16dp 与 MGAide 设置主页的 contentPadding 一致，组间 12dp 由 item 间距承担。
 */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val navController = LocalNavController.current

    SettingsSecondaryPage(
        title = tr("设置", ja = "設定", en = "Settings", hk = "設定"),
        onBack = onBack,
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(tr("播放", ja = "再生", en = "Playback", hk = "播放"), containerPadding = 16.dp)
                SettingsGroupCard(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = tr("音频", ja = "オーディオ", en = "Audio", hk = "音訊"),
                        summary = tr("播放样式、淡入淡出、同时播放、进度条", ja = "再生スタイル・フェード・同時再生・シークバー", en = "Player style, fade, simultaneous playback, seek bar", hk = "播放樣式、淡入淡出、同時播放、進度條"),
                        onClick = { navController?.push(Route.SettingsAudio) }
                    )
                    ArrowPreference(
                        title = tr("悬浮歌词", ja = "浮動歌詞", en = "Floating lyrics", hk = "懸浮歌詞"),
                        summary = tr("桌面悬浮歌词与样式", ja = "デスクトップ浮動歌詞とスタイル", en = "Floating lyrics on the desktop and its style", hk = "桌面懸浮歌詞與樣式"),
                        onClick = { navController?.push(Route.FloatingLyrics) }
                    )
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(tr("外观", ja = "外観", en = "Appearance", hk = "外觀"), containerPadding = 16.dp)
                SettingsGroupCard(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = tr("主题", ja = "テーマ", en = "Theme", hk = "主題"),
                        summary = tr("深浅模式、主题风格、动态取色", ja = "ダークモード・テーマスタイル・ダイナミックカラー", en = "Dark mode, theme style, dynamic color", hk = "深淺模式、主題風格、動態取色"),
                        onClick = { navController?.push(Route.SettingsTheme) }
                    )
                    ArrowPreference(
                        title = tr("播放样式", ja = "再生スタイル", en = "Player style", hk = "播放樣式"),
                        summary = tr("经典 / 黑胶皮肤与底部按钮布局", ja = "クラシック / レコードのスキンと下部ボタン配置", en = "Classic / Vinyl skins and bottom button layout", hk = "經典 / 黑膠皮膚與底部按鈕佈局"),
                        onClick = { navController?.push(Route.SettingsPlaybackStyle) }
                    )
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(tr("应用", ja = "アプリ", en = "App", hk = "應用"), containerPadding = 16.dp)
                SettingsGroupCard(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = tr("使用偏好", ja = "使用設定", en = "Preferences", hk = "使用偏好"),
                        summary = tr("预测性返回、高级材质、一镜到底", ja = "予測バック・高品質マテリアル・シームレス遷移", en = "Predictive back, advanced material, seamless transitions", hk = "預測性返回、高級材質、一鏡到底"),
                        onClick = { navController?.push(Route.SettingsPreferences) }
                    )
                    ArrowPreference(
                        title = tr("权限", ja = "権限", en = "Permissions", hk = "權限"),
                        summary = tr("媒体读取与悬浮窗权限", ja = "メディア読み取りとオーバーレイ権限", en = "Media access and overlay permission", hk = "媒體讀取與懸浮窗權限"),
                        onClick = { navController?.push(Route.SettingsPermissions) }
                    )
                    ArrowPreference(
                        title = tr("语言", ja = "言語", en = "Language", hk = "語言"),
                        summary = tr("界面显示语言", ja = "表示言語", en = "Interface language", hk = "界面顯示語言"),
                        onClick = { navController?.push(Route.SettingsLanguage) }
                    )
                    ArrowPreference(
                        title = tr("开源许可", ja = "オープンソースライセンス", en = "Open source licenses", hk = "開源許可"),
                        summary = tr("本应用使用的开源组件", ja = "このアプリで使用しているオープンソースコンポーネント", en = "Open source components used in this app", hk = "本應用使用的開源組件"),
                        onClick = { navController?.push(Route.OpenSourceLicenses) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsPreferencesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val predictiveBackEnabled by rememberPredictiveBackEnabledState()
    val advancedMaterialEnabled by rememberAdvancedMaterialEnabledState()
    val morphTransitionEnabled by rememberMorphTransitionEnabledState()

    SettingsSecondaryPage(
        title = tr("使用偏好", ja = "使用設定", en = "Preferences", hk = "使用偏好"),
        onBack = onBack
    ) {
        item {
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                SettingsRowWithSwitch(
                    title = tr("预测性返回", ja = "予測バック", en = "Predictive back", hk = "預測性返回"),
                    subtitle = tr("开启后返回手势跟手缩放（需 Android 13+）", ja = "戻るジェスチャーに画面が追従して縮小します（Android 13+）", en = "Back gesture shrinks the page in real time (Android 13+)", hk = "開啟後返回手勢跟手縮放（需 Android 13+）"),
                    checked = predictiveBackEnabled,
                    onCheckedChange = { setPredictiveBackEnabled(context, it) }
                )
                SettingsRowWithSwitch(
                    title = tr("高级材质", ja = "高品質マテリアル", en = "Advanced material", hk = "高級材質"),
                    subtitle = tr("关闭后顶栏、底栏与弹窗使用实色背景", ja = "オフにするとトップバー・ボトムバー・ダイアログが単色背景になります", en = "Off: top bar, bottom bar and dialogs use solid colors", hk = "關閉後頂欄、底欄與彈窗使用實色背景"),
                    checked = advancedMaterialEnabled,
                    onCheckedChange = { setAdvancedMaterialEnabled(context, it) }
                )
                SettingsRowWithSwitch(
                    title = tr("一镜到底", ja = "シームレス遷移", en = "Seamless transition", hk = "一鏡到底"),
                    subtitle = tr("关闭后播放界面展开改为普通滑入过渡（需 Android 13+）", ja = "オフにすると再生画面の展開が通常のスライド遷移になります（Android 13+）", en = "Off: opening the player uses a plain slide transition (Android 13+)", hk = "關閉後播放界面展開改為普通滑入過渡（需 Android 13+）"),
                    checked = morphTransitionEnabled,
                    onCheckedChange = { setMorphTransitionEnabled(context, it) }
                )
            }
        }
    }
}
