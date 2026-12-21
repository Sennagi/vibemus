package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * iMessage 风格的滑动删除组件
 * 
 * 特性：
 * - 左滑显示红色删除按钮
 * - 继续滑动超过阈值可触发删除
 * - 平滑的弹性动画
 * - 点击删除按钮触发删除
 */
@Composable
fun SwipeToDeleteBox(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    deleteThreshold: Float = 0.5f, // 滑动超过删除按钮宽度的此比例时触发删除
    backgroundColor: Color = Color(0xFFFF3B30), // iOS 红色
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    
    // 滑动偏移量
    val offsetX = remember { Animatable(0f) }
    // 删除按钮的宽度（根据内容计算）
    var deleteButtonWidth by remember { mutableFloatStateOf(0f) }
    // 是否已被删除（用于动画）
    var isDeleted by remember { mutableStateOf(false) }
    
    // 计算阈值
    val threshold = deleteButtonWidth * deleteThreshold
    
    // 当标记为删除时，执行滑出动画
    LaunchedEffect(isDeleted) {
        if (isDeleted) {
            offsetX.animateTo(
                targetValue = -density.run { 300.dp.toPx() },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            )
            onDelete()
        }
    }
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
    ) {
        // 删除按钮背景层
        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                modifier = Modifier
                    .onSizeChanged { deleteButtonWidth = it.width.toFloat() }
                    .padding(end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = tr("删除", ja = "削除", en = "Delete", hk = "刪除"),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        
        // 内容层（可滑动）
        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    isDeleted -> { /* 已经在删除中 */ }
                                    -offsetX.value > threshold -> {
                                        // 超过阈值，触发删除
                                        isDeleted = true
                                    }
                                    -offsetX.value > deleteButtonWidth * 0.3f -> {
                                        // 展开删除按钮
                                        offsetX.animateTo(
                                            targetValue = -deleteButtonWidth,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                    else -> {
                                        // 回弹到原位
                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                }
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val newOffset = (offsetX.value + dragAmount).coerceAtMost(0f)
                                offsetX.snapTo(newOffset)
                            }
                        }
                    )
                },
            color = MiuixTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp)
        ) {
            content()
        }
    }
}

/**
 * 带有自动关闭功能的滑动删除组件
 * 当其他项打开时，可以自动关闭当前项
 */
@Composable
fun SwipeToDeleteBox(
    onDelete: () -> Unit,
    isOtherOpened: Boolean,
    onOpened: () -> Unit,
    modifier: Modifier = Modifier,
    deleteThreshold: Float = 0.5f,
    backgroundColor: Color = Color(0xFFFF3B30),
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    
    val offsetX = remember { Animatable(0f) }
    var deleteButtonWidth by remember { mutableFloatStateOf(0f) }
    var isDeleted by remember { mutableStateOf(false) }
    var isOpened by remember { mutableStateOf(false) }
    
    val threshold = deleteButtonWidth * deleteThreshold
    
    // 当其他项打开时，关闭当前项
    LaunchedEffect(isOtherOpened) {
        if (isOtherOpened && isOpened && !isDeleted) {
            offsetX.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            )
            isOpened = false
        }
    }
    
    LaunchedEffect(isDeleted) {
        if (isDeleted) {
            offsetX.animateTo(
                targetValue = -density.run { 300.dp.toPx() },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            )
            onDelete()
        }
    }
    
    // 监听 offset 变化，更新 opened 状态
    LaunchedEffect(offsetX.value) {
        val wasOpened = isOpened
        isOpened = -offsetX.value > deleteButtonWidth * 0.3f
        if (isOpened && !wasOpened) {
            onOpened()
        }
    }
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                modifier = Modifier
                    .onSizeChanged { deleteButtonWidth = it.width.toFloat() }
                    .padding(end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = tr("删除", ja = "削除", en = "Delete", hk = "刪除"),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        
        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    isDeleted -> { }
                                    -offsetX.value > threshold -> {
                                        isDeleted = true
                                    }
                                    -offsetX.value > deleteButtonWidth * 0.3f -> {
                                        offsetX.animateTo(
                                            targetValue = -deleteButtonWidth,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                    else -> {
                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                }
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val newOffset = (offsetX.value + dragAmount).coerceAtMost(0f)
                                offsetX.snapTo(newOffset)
                            }
                        }
                    )
                },
            color = MiuixTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp)
        ) {
            content()
        }
    }
}
