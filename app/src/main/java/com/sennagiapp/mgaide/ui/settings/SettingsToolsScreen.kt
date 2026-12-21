package com.sennagiapp.mgaide.ui.settings

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.model.NavPreferenceStore
import top.yukonga.miuix.kmp.basic.Switch
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)


@Composable

internal fun SettingsToolsScreen(onBack: () -> Unit) {

    val context = LocalContext.current

    val hideToolsPageState = rememberHideToolsPageState()

    var navPrefIndex by rememberSaveable { mutableStateOf(0) }



    LaunchedEffect(Unit) {

        navPrefIndex = NavPreferenceStore.get(context)

    }



    SettingsSecondaryPage(

        title = tr("工具", ja = "ツール", en = "Tools", hk = "工具"),

        onBack = onBack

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

                        // 行内边距对齐音频页口径（16/12，原来 18/10）
                        .padding(horizontal = 16.dp, vertical = 12.dp),

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Column(modifier = Modifier.weight(1f)) {

                        Text(

                            text = tr("隐藏该页", ja = "このページを隠す", en = "Hide this page", hk = "隱藏該頁"),

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = tr("开启后相当于变音乐App", ja = "オンにすると音楽アプリだけになります", en = "On: turns into a pure music app", hk = "開啟後相當於變音樂App"),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp

                        )

                    }

                    Switch(

                        checked = hideToolsPageState.value,

                        onCheckedChange = { enabled -> setHideToolsPageEnabled(context, enabled) }

                    )

                }

            }

        }

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    // 卡片外边距对齐「设置-音频」（16dp，原来是 20dp）
                    .padding(horizontal = 16.dp),

                insideMargin = PaddingValues(0.dp)

            ) {

                NavPreferenceDropdownRow(

                    selectedIndex = navPrefIndex,

                    onSelect = {

                        navPrefIndex = it

                        NavPreferenceStore.set(context, it)

                    }

                )

            }

        }

    }

}
