package com.sennagiapp.mgaide.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.MgContentPage
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.ui.i18n.tr

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuizScreen(
    onBack: () -> Unit,
    onComplete: () -> Unit
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    // 2026-11-29 用户「保留 2、3、5、6 其它删掉」「新增一题接在第五点之后」：
    // 题库从 6 题变成 5 题，编号按新顺序 1~5 ——
    //   ① 原 2（民间独立产物，对/错）
    //   ② 原 3（在哪里反馈，**改多选**：反馈群 / 毛怪俱乐部 / 邮箱）
    //   ③ 原 5（歌曲是否官方正版）
    //   ④ 新题：我可以在毛怪俱乐部分享毛怪助手（可以 / 不可以）
    //   ⑤ 原 6（同人作品怎么用，多选）
    var q1Answer by remember { mutableStateOf<Boolean?>(null) }
    var q2Answers by remember { mutableStateOf(setOf<Int>()) }
    var q3Answer by remember { mutableStateOf<Int?>(null) }
    var q4Answer by remember { mutableStateOf<Int?>(null) }
    var q5Answers by remember { mutableStateOf(setOf<Int>()) }

    var showErrors by remember { mutableStateOf(false) }

    // 交卷跳转用：实测滚动容器原点与各题卡片顶边位置。卡片 positionInRoot 含滚动平移，
    // 与容器原点相减即卡片当前在视口中的位置 —— 替代旧的高度估算（估算大幅失准导致乱跳）
    var scrollContainerY by remember { mutableStateOf(0f) }
    val cardYPositions = remember { mutableStateMapOf<Int, Float>() }
    val density = LocalDensity.current

    val allAnswered = q1Answer != null && q2Answers.isNotEmpty() &&
        q3Answer != null && q4Answer != null && q5Answers.isNotEmpty()

    // 唯一判定源：交卷成败与标红共用，避免两处条件不一致
    fun collectErrors(): List<Int> {
        val errors = mutableListOf<Int>()
        if (q1Answer != true) errors.add(0)
        if (q2Answers != setOf(0, 2)) errors.add(1)
        if (q3Answer != 1) errors.add(2)
        if (q4Answer != 1) errors.add(3)
        if (q5Answers != setOf(1, 2, 3, 4)) errors.add(4)
        return errors
    }

    fun onSubmit() {
        if (!allAnswered) return
        val errors = collectErrors()

        if (errors.isEmpty()) {
            showErrors = false
            onComplete()
        } else {
            showErrors = true
            // 跳到最前面的错题；该题顶边已在视口内（如只有最后一题错、交卷时正看着它）则不回跳
            cardYPositions[errors.first()]?.let { cardY ->
                val relativeTop = cardY - scrollContainerY
                val gapPx = with(density) { 12.dp.toPx() }
                if (relativeTop < 0f || relativeTop > scrollState.viewportSize) {
                    scope.launch {
                        scrollState.animateScrollTo(
                            (scrollState.value + relativeTop - gapPx).toInt()
                                .coerceIn(0, scrollState.maxValue)
                        )
                    }
                }
            }
        }
    }

    // 标红随作答实时重算：交卷后改对立即消除标红，改错立即标红
    val errorIndices = if (showErrors) collectErrors() else emptyList()

    // 2026-11-29 用户「使用常识测试的顶栏没有用新的沉浸式渐进式模糊顶栏，请优化」：
    // 原来走 [ToolPageWrapper]（旧的 TopAppBar + textureBlur 整块磨砂），
    // 与全站已迁移的 MgListPage / MgContentPage 不是一套。
    // 换成 [MgContentPage]（GlassTopAppBar + 渐进模糊 + 折叠大标题），
    // 顶距走 content padding，内容从标题下滚过去才有模糊。
    //
    // 2026-11-30 用户「使用常识测试页的折叠标题不会折叠，而且上滑列表也没看见
    // 顶部的渐进式淡化模糊」：补两处
    //  ① 传 scrollState —— 本页正文是 verticalScroll，没有 LazyListState，
    //     不传的话 MgContentPage 判定「没有滚动源」，模糊与折叠全部不激活；
    //  ② Modifier 顺序改成 nestedScroll **在** verticalScroll 之前 ——
    //     modifier 从外到内生效，滚动事件先经外层的 nestedScroll 再进内层的
    //     verticalScroll 才能被顶栏折叠逻辑消费；写反了滚动全被内层吃掉。
    MgContentPage(
        title = tr("使用常识测试", ja = "常識テストについて", en = "Common sense test", hk = "使用常識測試"),
        onBack = onBack,
        showLargeTitle = true,
        scrollState = scrollState,
    ) { padding, nestedScrollConnection ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { scrollContainerY = it.positionInRoot().y }
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 16.dp))

            Text(
                text = tr(
                    "为确保用户能在使用时保有一定的使用常识，必须要有该环节。如若不会，你可以问AI，也可以在哔哩哔哩私聊 千凪Sennagi。此环节验证你是否有搜索和询问的能力。",
                    ja = "一定の常識を持って使っていただくため、このステップは必須です。分からない場合は AI に聞くか、bilibili で 千凪Sennagi にメッセージしてください。検索し質問する力を確認します。",
                    en = "This step is required so that users have basic common sense when using the app. If unsure, ask an AI, or message 千凪Sennagi on bilibili. It checks your ability to search and ask.",
                    hk = "為確保用戶使用時有一定嘅常識，必須要有呢個環節。如果唔識，你可以問 AI，亦可以喺嗶哩嗶哩私訊 千凪Sennagi。呢個環節驗證你有冇搜尋同詢問嘅能力。"
                ),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            QuizQuestionCard(
                question = tr("1. 毛怪助手是民间独立产物，和毛怪俱乐部没有任何关系", ja = "1. MG アシスタントは有志による独立したもので、MGクラブとは一切関係ありません", en = "1. MGAide is an independent fan project with no connection to the MG Club", hk = "1. 毛怪助手係民間獨立產物，同毛怪俱樂部冇任何關係"),
                isError = 0 in errorIndices,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { cardYPositions[0] = it.positionInRoot().y }
            ) {
                QuizOptionButton(text = tr("对", ja = "正しい", en = "True", hk = "啱"), isSelected = q1Answer == true, onClick = { q1Answer = true }, modifier = Modifier.weight(1f))
                QuizOptionButton(text = tr("错", ja = "誤り", en = "False", hk = "錯"), isSelected = q1Answer == false, onClick = { q1Answer = false }, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            QuizQuestionCard(
                question = tr("2. 有问题我将在____里进行反馈\n（多选）", ja = "2. 問題は ____ で報告します\n（複数選択）", en = "2. I will report issues in ____\n(multiple choice)", hk = "2. 有問題我會喺____入面反饋\n（多選）"),
                isError = 1 in errorIndices,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { cardYPositions[1] = it.positionInRoot().y }
            ) {
                // 2026-11-29 用户「新增一个『邮箱』，然后提示是多选」：三选项、正确项 = 反馈群 + 邮箱
                Column(modifier = Modifier.fillMaxWidth()) {
                    QuizMultiOptionButton(
                        text = tr("毛怪助手反馈群", ja = "MG アシスタント報告グループ", en = "MGAide feedback group", hk = "毛怪助手反饋群"),
                        isSelected = 0 in q2Answers,
                        onClick = { q2Answers = 0.toggleIn(q2Answers) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QuizMultiOptionButton(
                        text = tr("毛怪俱乐部", ja = "MGクラブ", en = "MG Club", hk = "毛怪俱樂部"),
                        isSelected = 1 in q2Answers,
                        onClick = { q2Answers = 1.toggleIn(q2Answers) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QuizMultiOptionButton(
                        text = tr("邮箱", ja = "メール", en = "Email", hk = "電郵"),
                        isSelected = 2 in q2Answers,
                        onClick = { q2Answers = 2.toggleIn(q2Answers) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            QuizQuestionCard(
                question = tr("3. 毛怪助手的歌曲都是官方正版", ja = "3. MG アシスタントの曲はすべて公式の正規版です", en = "3. All songs in MGAide are official releases", hk = "3. 毛怪助手嘅歌曲全部係官方正版"),
                isError = 2 in errorIndices,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { cardYPositions[2] = it.positionInRoot().y }
            ) {
                QuizOptionButton(text = tr("对的对的", ja = "そのとおり", en = "Yes, of course", hk = "啱嘅啱嘅"), isSelected = q3Answer == 0, onClick = { q3Answer = 0 }, modifier = Modifier.weight(1f))
                QuizOptionButton(text = tr("只是提取的低音质", ja = "抽出した低音質のものです", en = "They are extracted low-bitrate files", hk = "只係提取嘅低音質"), isSelected = q3Answer == 1, onClick = { q3Answer = 1 }, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2026-11-29 新增题（接在原第五题之后）：正确答案 = 不可以
            QuizQuestionCard(
                question = tr("4. 我可以在毛怪俱乐部分享毛怪助手", ja = "4. MGクラブで MG アシスタントを共有してもよい", en = "4. I may share MGAide in the MG Club", hk = "4. 我可以喺毛怪俱樂部分享毛怪助手"),
                isError = 3 in errorIndices,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { cardYPositions[3] = it.positionInRoot().y }
            ) {
                QuizOptionButton(text = tr("可以", ja = "できる", en = "Yes", hk = "可以"), isSelected = q4Answer == 0, onClick = { q4Answer = 0 }, modifier = Modifier.weight(1f))
                QuizOptionButton(text = tr("不可以", ja = "できない", en = "No", hk = "唔可以"), isSelected = q4Answer == 1, onClick = { q4Answer = 1 }, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            QuizQuestionCard(
                question = tr("5. 拿到精美的同人作品我可以___？\n（多选）", ja = "5. 素敵な同人作品を手に入れたら ___？\n（複数選択）", en = "5. When I get nice fan art, I may ___?\n(multiple choice)", hk = "5. 攞到靚嘅同人作品我可以___？\n（多選）"),
                isError = 4 in errorIndices,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { cardYPositions[4] = it.positionInRoot().y }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    QuizMultiOptionButton(
                        text = tr("做成周边倒卖", ja = "グッズにして転売する", en = "Make merch and resell it", hk = "整成周邊倒賣"),
                        isSelected = 0 in q5Answers,
                        onClick = {
                            q5Answers = if (0 in q5Answers) q5Answers - 0 else q5Answers + 0
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QuizMultiOptionButton(
                        text = tr("保存做手机壁纸", ja = "保存して壁紙にする", en = "Save it as a wallpaper", hk = "儲起做手機壁紙"),
                        isSelected = 1 in q5Answers,
                        onClick = {
                            q5Answers = if (1 in q5Answers) q5Answers - 1 else q5Answers + 1
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QuizMultiOptionButton(
                        text = tr("做成谷子，自己留念", ja = "グッズにして自分用に取っておく", en = "Make merch to keep for myself", hk = "整成穀子，自己留念"),
                        isSelected = 2 in q5Answers,
                        onClick = {
                            q5Answers = if (2 in q5Answers) q5Answers - 2 else q5Answers + 2
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QuizMultiOptionButton(
                        text = tr("做成物料免费发放", ja = "無料配布用の物品を作る", en = "Make free handouts", hk = "整成物料免費派發"),
                        isSelected = 3 in q5Answers,
                        onClick = {
                            q5Answers = if (3 in q5Answers) q5Answers - 3 else q5Answers + 3
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QuizMultiOptionButton(
                        text = tr("听从Hanser指示，必要时向Hanser咨询事宜再进行批量制作派发", ja = "Hanser の指示に従い、必要なら相談してからまとめて制作・配布する", en = "Follow Hanser's instructions and ask before mass producing or handing out", hk = "聽從Hanser指示，有需要先問Hanser再進行批量製作派發"),
                        isSelected = 4 in q5Answers,
                        onClick = {
                            q5Answers = if (4 in q5Answers) q5Answers - 4 else q5Answers + 4
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val haptic = LocalHapticFeedback.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (allAnswered) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    )
                    .combinedClickable(
                        onClick = { onSubmit() },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onComplete()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("交卷", ja = "提出する", en = "Submit", hk = "交卷"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (allAnswered) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuizQuestionCard(
    question: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    // 列表卡片填充卡片色（surfaceContainer）；出错时混入错误色并亮起错误描边
    val backgroundColor = if (isError)
        lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.error, 0.08f)
    else
        MaterialTheme.colorScheme.surfaceContainer
    val borderColor = if (isError) MaterialTheme.colorScheme.error else Color.Transparent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = if (isError) 2.dp else 0.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            text = question,
            fontSize = 15.sp,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            lineHeight = 22.sp,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}


@Composable
private fun QuizOptionButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 2026-11-29 用户「选中的那个要做成强调色填充，文字色用白色」：
    // 原来只描一圈主色边、底色仍是 surface，选中态不够明显。
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = modifier.height(44.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                color = contentColor,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun QuizMultiOptionButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 同 QuizOptionButton：选中 = 强调色填充 + 白字
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                color = contentColor,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                lineHeight = 20.sp
            )
        }
    }
}

/** 多选集合的单选切换。 */
private fun Int.toggleIn(set: Set<Int>): Set<Int> = if (this in set) set - this else set + this
