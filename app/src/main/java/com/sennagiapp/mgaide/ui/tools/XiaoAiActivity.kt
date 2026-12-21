package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.theme.MGAideTheme

@Composable
internal fun XiaoAiScreen(onBack: () -> Unit) {
    MgListPage(
        // 工具页那张卡改叫「超级小爱」（2026-11-14），子页面标题与它统一
        title = tr("超级小爱", ja = "スーパー小愛", en = "Super XiaoAi", hk = "超級小愛"),
        onBack = onBack
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    colors = CardDefaults.defaultColors(color = Color.Transparent),
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.xiaoai_header),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        item {
            InfoCardXiaoAi(
                title = tr("简介", ja = "概要", en = "About", hk = "簡介"),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Text(
                    text = tr(
                        "小米&Hanser 联动音色，即刻添加为您的小爱音色，让Hanser常伴你左右~",
                        ja = "Xiaomi × Hanser のコラボ音声。今すぐ追加して、いつもHanserを身近に。",
                        en = "A Xiaomi × Hanser collab voice. Add it now and keep Hanser by your side.",
                        hk = "小米&Hanser 聯動音色，即刻新增為您的小愛音色，讓Hanser常伴你左右~",
                    ),
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp
                )
            }
        }

        item {
            InfoCardXiaoAi(
                title = tr("可以试试彩蛋语音", ja = "隠しボイスを試してみる", en = "Try the easter-egg lines", hk = "可以試試彩蛋語音"),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Text(
                    text = tr("· 憨憨你在哪", ja = "・ハンハンどこ？", en = "· Hanser, where are you?", hk = "· 憨憨你在哪"),
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            val context = LocalContext.current
            Button(
                onClick = {
                    openUrlInBrowser(
                        context,
                        "https://speech.ai.xiaomi.com/speech/v1.0/ptts/share?token=eyJ2IjoiVjAiLCJuIjoiYlMifQ.DJOG2kBFtRqW4zLMEhYaQaqEDDDYoFWn6JkOk4zJn33_EjXLMVFSvSue2_bzVj7sviHs-qp-GwkUKNhEfAd_d-HGhnla4ccBPD6Dpaki3gf8N-PYIjXW1D-sRNk997Pe-N6cyPujS-QQRAfo9Sd_0qAf4iEldG3kPuxOBReMtI0DqXGiUUfJzApwlLspq1p8-WhjWIqlRrSqxxSiy-Px6ghuBqw89oSa4EC8Zo0r8LCK8G3lmBU8VovCvpRddvoU_dwu2GojX2ILf7ocwOvdpT2ZEgyCS2AefIc2GarGpvLCPAlvWZRdiETLe4M1exHmqjVEmGeeIL2K5K0k0DNW5Nz4AyYPRmKZ81po4W6MU31rtJ0O_e2Z3vZV_zthaG2X2DurBKrQnWrRCsdi78J1fV7n3EZC4giQ9bbcgU5paFk.Gn4ZnYXkUVw7N8yLquybVw&request_id=ptts_37c9206003834b548734b5bbd85dd628#/home"
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 20.dp),
                colors = ButtonDefaults.buttonColorsPrimary(
                    color = MaterialTheme.colorScheme.primary
                ),
                cornerRadius = 16.dp
            ) {
                Text(
                    text = tr("添加音色", ja = "音声を追加", en = "Add voice", hk = "新增音色"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun InfoCardXiaoAi(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
