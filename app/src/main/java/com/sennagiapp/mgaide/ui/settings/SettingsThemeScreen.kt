package com.sennagiapp.mgaide.ui.settings

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import top.yukonga.miuix.kmp.basic.Switch
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.MgCheckbox
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.AppThemeMode
import com.sennagiapp.mgaide.ui.theme.AppThemeStyle
import com.sennagiapp.mgaide.ui.theme.AccentOrange
import com.sennagiapp.mgaide.ui.theme.CardBackgroundDark
import com.sennagiapp.mgaide.ui.theme.CardBackgroundLight
import com.sennagiapp.mgaide.ui.theme.ThunderPurple
import com.sennagiapp.mgaide.ui.theme.ThunderRed
import com.sennagiapp.mgaide.ui.theme.ThunderV2Blue
import com.sennagiapp.mgaide.ui.theme.ThunderV2Red
import com.sennagiapp.mgaide.ui.theme.ThunderV3Cyan
import com.sennagiapp.mgaide.ui.theme.ThunderV3Lime
import com.sennagiapp.mgaide.ui.theme.LoveThorPurple
import com.sennagiapp.mgaide.ui.theme.LoveThorYellow
import com.sennagiapp.mgaide.ui.theme.RgbBlue
import com.sennagiapp.mgaide.ui.theme.RgbGreen
import com.sennagiapp.mgaide.ui.theme.RgbPink
import com.sennagiapp.mgaide.ui.theme.RgbYellow
import com.sennagiapp.mgaide.ui.theme.rememberRgbFlowEnabledState
import com.sennagiapp.mgaide.ui.theme.rememberThemeModeState
import com.sennagiapp.mgaide.ui.theme.rememberThemeStyleState
import com.sennagiapp.mgaide.ui.theme.setDynamicColorEnabled
import com.sennagiapp.mgaide.ui.theme.setThemeMode
import com.sennagiapp.mgaide.ui.theme.setThemeStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable

internal fun SettingsThemeScreen(onBack: () -> Unit) {

    val context = LocalContext.current

    val hapticFeedback = LocalHapticFeedback.current

    val themeStyleState = rememberThemeStyleState()

    val themeModeState = rememberThemeModeState()

    val systemDark = isSystemInDarkTheme()

    val effectiveDarkTheme =

        when (themeModeState.value) {

            AppThemeMode.FollowSystem -> systemDark

            AppThemeMode.Light -> false

            AppThemeMode.Dark -> true

        }



    @Composable

    fun resolveAccentColor(style: AppThemeStyle): Color {

        return when (style) {

            AppThemeStyle.MaoGuai -> AccentOrange

            AppThemeStyle.BlackWhite -> if (effectiveDarkTheme) Color.White else Color.Black

            AppThemeStyle.Wallpaper -> {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

                    val base =

                        if (effectiveDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

                    base.primary

                } else {

                    AccentOrange

                }

            }

            AppThemeStyle.Thunder -> ThunderPurple

            AppThemeStyle.ThunderV2 -> ThunderV2Blue

            AppThemeStyle.ThunderV3 -> ThunderV3Cyan

            AppThemeStyle.LoveThor -> LoveThorPurple

            AppThemeStyle.Rgb -> RgbPink

            AppThemeStyle.RgbGradient -> RgbPink

            AppThemeStyle.Miuix -> if (effectiveDarkTheme) Color(0xFF277AF7) else Color(0xFF3482FF)

        }

    }



    fun resolveCardColor(style: AppThemeStyle): Color {

        return when (style) {

            AppThemeStyle.MaoGuai -> if (effectiveDarkTheme) CardBackgroundDark else CardBackgroundLight

            AppThemeStyle.BlackWhite -> if (effectiveDarkTheme) CardBackgroundDark else Color.White

            AppThemeStyle.Wallpaper -> {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

                    val base =

                        if (effectiveDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

                    base.surfaceContainerLow

                } else {

                    if (effectiveDarkTheme) CardBackgroundDark else CardBackgroundLight

                }

            }

            AppThemeStyle.Thunder -> if (effectiveDarkTheme) Color(0xFFDD0000) else Color(0xFFFF4444)

            AppThemeStyle.ThunderV2 -> if (effectiveDarkTheme) Color(0xFF2E00C4) else Color(0xFF4A1AFF)

            AppThemeStyle.ThunderV3 -> if (effectiveDarkTheme) Color(0xFF6BE8D8) else Color(0xFFA0FFF4)

            AppThemeStyle.LoveThor -> Color(0xFF4A148C)

            AppThemeStyle.Rgb -> if (effectiveDarkTheme) Color(0xFF1C0B33) else Color(0xFFEFE3F8)

            AppThemeStyle.RgbGradient -> if (effectiveDarkTheme) Color(0xFF1C0B33) else Color(0xFFEFE3F8)

            AppThemeStyle.Miuix -> if (effectiveDarkTheme) Color(0xFF242424) else Color(0xFFF7F7F7)

        }

    }



    SettingsSecondaryPage(

        title = tr("主题", ja = "テーマ", en = "Theme", hk = "主題"),

        onBack = onBack,

        showLargeTitle = true

    ) {

        item {

            HomePreview(effectiveDarkTheme = effectiveDarkTheme)

        }

        item {

            val items = listOf(

                tr("跟随系统", ja = "システムに従う", en = "System", hk = "跟隨系統") to AppThemeMode.FollowSystem,

                tr("浅色模式", ja = "ライト", en = "Light", hk = "淺色模式") to AppThemeMode.Light,

                tr("深色模式", ja = "ダーク", en = "Dark", hk = "深色模式") to AppThemeMode.Dark

            )

            MiuixIndicationProvider {

                Row(

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(horizontal = 20.dp),

                    horizontalArrangement = Arrangement.spacedBy(10.dp)

                ) {

                    items.forEach { (title, mode) ->

                        val selected = mode == themeModeState.value

                        val containerColor =

                            if (selected) MaterialTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer

                        val titleColor =

                            if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground

                        Card(

                            onClick = {

                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)

                                setThemeMode(context, mode)

                            },

                            colors = CardDefaults.defaultColors(color = containerColor),

                            showIndication = true,

                            cornerRadius = 14.dp,

                            modifier = Modifier

                                .weight(1f)

                                .height(44.dp),


                        ) {

                            Box(

                                modifier = Modifier.fillMaxSize(),

                                contentAlignment = Alignment.Center

                            ) {

                                Text(

                                    text = title,

                                    color = titleColor,

                                    fontSize = 14.sp,

                                    fontWeight = FontWeight.Bold,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            }

                        }

                    }

                }

            }

        }

        items(

            items = listOf(

                ThemeOption(tr("毛怪", ja = "MG", en = "MG", hk = "毛怪"), AppThemeStyle.MaoGuai),

                ThemeOption("MIUIX", AppThemeStyle.Miuix),

                ThemeOption(tr("黑白", ja = "モノクロ", en = "Monochrome", hk = "黑白"), AppThemeStyle.BlackWhite),

                ThemeOption(tr("壁纸", ja = "壁紙", en = "Wallpaper", hk = "壁紙"), AppThemeStyle.Wallpaper),

                ThemeOption(tr("雷霆色V1", ja = "サンダー V1", en = "Thunder V1", hk = "雷霆色V1"), AppThemeStyle.Thunder),

                ThemeOption(tr("雷霆色V2", ja = "サンダー V2", en = "Thunder V2", hk = "雷霆色V2"), AppThemeStyle.ThunderV2),

                ThemeOption(tr("雷霆色V3", ja = "サンダー V3", en = "Thunder V3", hk = "雷霆色V3"), AppThemeStyle.ThunderV3),

                ThemeOption(tr("爱上雷神", ja = "Isolation", en = "Isolation", hk = "Isolation"), AppThemeStyle.LoveThor),

                ThemeOption(tr("RGB动态光", ja = "RGB ダイナミック", en = "RGB dynamic", hk = "RGB動態光"), AppThemeStyle.Rgb),

                ThemeOption(tr("破损版", ja = "グランジ", en = "Grunge", hk = "破損版"), AppThemeStyle.RgbGradient)

            )

        ) { option ->
            val selected = option.style == themeStyleState.value

            val accentColor = resolveAccentColor(option.style)

            val cardColor = resolveCardColor(option.style)

            val contentColor = if (accentColor.luminance() < 0.5f) Color.White else Color.Black

            val themeColors = when (option.style) {
                AppThemeStyle.MaoGuai -> listOf(AccentOrange, AccentOrange.copy(alpha = 0.7f), CardBackgroundLight, CardBackgroundDark)
                AppThemeStyle.Miuix -> listOf(Color(0xFF3482FF), Color(0xFF5D9BFF), Color(0xFF99C7F1), Color(0xFFAECDFF))
                AppThemeStyle.BlackWhite -> listOf(Color.Black, Color(0xFF666666), Color(0xFFAAAAAA), Color.White)
                AppThemeStyle.Wallpaper -> listOf(accentColor, accentColor.copy(alpha = 0.7f), cardColor, if (effectiveDarkTheme) CardBackgroundDark else CardBackgroundLight)
                AppThemeStyle.Thunder -> listOf(ThunderRed, ThunderPurple, Color(0xFFAA0000), Color(0xFF8844AA))
                AppThemeStyle.ThunderV2 -> listOf(ThunderV2Blue, ThunderV2Red, Color(0xFF2E00C4), Color(0xFF7722FF))
                AppThemeStyle.ThunderV3 -> listOf(ThunderV3Cyan, ThunderV3Lime, Color(0xFF3AD8C8), Color(0xFF88FFEE))
                AppThemeStyle.LoveThor -> listOf(LoveThorYellow, LoveThorPurple, Color(0xFF6B21A8), Color(0xFFD4AF37))
                AppThemeStyle.Rgb -> listOf(RgbPink, RgbYellow, RgbGreen, RgbBlue)

                AppThemeStyle.RgbGradient -> listOf(RgbBlue, RgbGreen, RgbYellow, RgbPink)
            }

            val titleColor = when (option.style) {

                AppThemeStyle.MaoGuai -> Color.White

                AppThemeStyle.Thunder -> ThunderPurple

                AppThemeStyle.ThunderV2 -> ThunderV2Red

                AppThemeStyle.ThunderV3 -> ThunderV3Lime

                AppThemeStyle.LoveThor -> LoveThorYellow

                AppThemeStyle.Rgb -> Color.White

                AppThemeStyle.RgbGradient -> Color.White

                AppThemeStyle.Miuix -> if (effectiveDarkTheme) Color(0xFF99C7F1) else Color(0xFF3482FF)

                else -> contentColor

            }

            val subtitleColor = when (option.style) {

                AppThemeStyle.MaoGuai -> Color.White.copy(alpha = 0.75f)

                AppThemeStyle.Thunder -> ThunderPurple.copy(alpha = 0.8f)

                AppThemeStyle.ThunderV2 -> ThunderV2Red.copy(alpha = 0.8f)

                AppThemeStyle.ThunderV3 -> ThunderV3Lime.copy(alpha = 0.8f)

                AppThemeStyle.LoveThor -> LoveThorYellow.copy(alpha = 0.8f)

                AppThemeStyle.Rgb -> Color.White.copy(alpha = 0.85f)

                AppThemeStyle.RgbGradient -> Color.White.copy(alpha = 0.85f)

                AppThemeStyle.Miuix -> if (effectiveDarkTheme) Color(0xFF99C7F1).copy(alpha = 0.85f) else Color(0xFF3482FF).copy(alpha = 0.85f)

                else -> contentColor.copy(alpha = 0.7f)

            }

            val shape = remember { RoundedCornerShape(20.dp) }



            Card(

                onClick = {

                    setThemeStyle(context, option.style)

                    setDynamicColorEnabled(context, option.style == AppThemeStyle.Wallpaper)

                },

                colors = CardDefaults.defaultColors(
                    color = if (option.style == AppThemeStyle.Wallpaper ||
                        option.style == AppThemeStyle.Rgb || option.style == AppThemeStyle.RgbGradient
                    ) {
                        Color.Transparent
                    } else {
                        MiuixTheme.colorScheme.surfaceContainer
                    }
                ),

                cornerRadius = 20.dp,

                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .heightIn(min = 90.dp)
                    .then(
                        when (option.style) {
                            AppThemeStyle.Wallpaper -> Modifier.background(
                                brush = Brush.horizontalGradient(listOf(accentColor, cardColor)),
                                shape = RoundedCornerShape(20.dp)
                            )
                            AppThemeStyle.Rgb -> Modifier.background(
                                brush = Brush.linearGradient(listOf(RgbPink, RgbYellow, RgbGreen, RgbBlue)),
                                shape = RoundedCornerShape(20.dp)
                            )
                            AppThemeStyle.RgbGradient -> Modifier.background(
                                brush = Brush.verticalGradient(listOf(RgbBlue, RgbGreen, RgbYellow, RgbPink)),
                                shape = RoundedCornerShape(20.dp)
                            )
                            else -> Modifier
                        }
                    ),


            ) {

                Row(

                    modifier = Modifier

                        .fillMaxSize()

                        .padding(horizontal = 24.dp, vertical = 20.dp),

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Column(modifier = Modifier.weight(1f)) {

                        Text(

                            text = option.title,

                            color = if (option.style == AppThemeStyle.Rgb ||
                                option.style == AppThemeStyle.RgbGradient
                            ) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },

                            fontSize = 18.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(

                            horizontalArrangement = Arrangement.spacedBy(6.dp)

                        ) {

                            themeColors.take(4).forEach { color ->

                                Box(

                                    modifier = Modifier

                                        .size(16.dp)

                                        .clip(CircleShape)

                                        .background(color)

                                )

                            }

                        }

                    }

                    MgCheckbox(

                        checked = selected,

                        onCheckedChange = null,

                        modifier = Modifier.padding(start = 8.dp).size(26.dp)

                    )

                }

            }

        }

    }

}

/** 主题页顶部的预览卡片：一枚放大 4.2 倍的开关，直观呈现当前配色（从原 SettingsActivity.kt 迁入）。 */
@Composable
internal fun HomePreview(
    effectiveDarkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerShape = RoundedCornerShape(28.dp)
    var checked by rememberSaveable { mutableStateOf(true) }
    Surface(
        color = MiuixTheme.colorScheme.surfaceContainer,
        shape = containerShape,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .height(220.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Switch(
                checked = checked,
                onCheckedChange = { checked = it },
                modifier = Modifier.scale(4.2f)
            )
        }
    }
}
