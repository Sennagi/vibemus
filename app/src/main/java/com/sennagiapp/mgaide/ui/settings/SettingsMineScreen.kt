package com.sennagiapp.mgaide.ui.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置 → 我的（2026-11-14 用户口径「设置页在工具下面新增一个『我的』，里面加一个开关：
 * 标题：隐藏tab，副标题：开启后仅显示自定义小部件」）。
 *
 * 目前只有这一个开关：打开后「我的」页顶部那条分类胶囊整条不画，可见分类收敛成只有
 * 「自定义」，页面上就只剩自定义小部件（读取侧见 MineScreen 的 mineTabBarHidden）。
 * 开关写在 SharedPreferences（[setMineTabBarHidden]），「我的」页通过
 * [rememberMineTabBarHiddenState] 监听同一个 key，改完立刻生效，不用重启页面。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun SettingsMineScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val tabBarHidden = rememberMineTabBarHiddenState()

    SettingsSecondaryPage(
        title = tr("我的", ja = "マイ", en = "Mine", hk = "我的"),
        onBack = onBack,
    ) {
        item {
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    // 卡片外边距对齐「设置-音频」（16dp，原来是 20dp）
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 行内边距对齐音频页口径（水平 16dp、垂直 12dp，原来是 18/10）
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("隐藏tab", ja = "タブを隠す", en = "Hide tabs", hk = "隱藏tab"),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tr("开启后仅显示自定义小部件", ja = "オンにするとカスタムウィジェットのみ表示します", en = "Show only custom widgets when enabled", hk = "開啟後僅顯示自訂小部件"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                        )
                    }
                    // 开关前固定 12dp，与「设置-音频」的标题/开关间距一致
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = tabBarHidden.value,
                        onCheckedChange = { setMineTabBarHidden(context, it) },
                    )
                }
            }
        }
    }
}
