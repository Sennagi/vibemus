package com.sennagiapp.mgaide.ui.home

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.delay

/**
 * 创建歌单的居中弹窗（照抄 MGAide `NewPlaylistSheet`）。
 *
 * 收起动画语义：show=false 起退场，400ms 后才回调 onDismissRequest / onCreate
 * （调用方回调契约：都在弹窗真正收起后触发）。
 */
@Composable
fun NewPlaylistSheet(
    existingNames: List<String>,
    onDismissRequest: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var playlistName by remember { mutableStateOf("") }
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val closeKeyboard = {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    var showSheet by remember { mutableStateOf(true) }
    var pendingCreate by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            val name = pendingCreate
            if (name != null) onCreate(name) else onDismissRequest()
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val confirmCreate: () -> Unit = {
        val name = playlistName.trim()
        when {
            name.isBlank() -> Toast.makeText(
                context,
                tr("请输入歌单名称", ja = "プレイリスト名を入力してください", en = "Enter a playlist name", hk = "請輸入歌單名稱"),
                Toast.LENGTH_SHORT,
            ).show()
            existingNames.contains(name) -> Toast.makeText(
                context,
                tr("歌单名已存在", ja = "その名前は既に使われています", en = "That name already exists", hk = "歌單名已存在"),
                Toast.LENGTH_SHORT,
            ).show()
            else -> {
                closeKeyboard()
                pendingCreate = name
                showSheet = false
            }
        }
    }

    MgaideWindowDialog(
        show = showSheet,
        title = tr("创建歌单", ja = "プレイリストを作成", en = "Create playlist", hk = "建立歌單"),
        onDismissRequest = {
            closeKeyboard()
            showSheet = false
        },
    ) {
        MiuixIndicationProvider {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    singleLine = true,
                    label = tr("歌单名称", ja = "プレイリスト名", en = "Playlist name", hk = "歌單名稱"),
                    useLabelAsPlaceholder = true,
                    cornerRadius = 20.dp,
                    // miuix 官方默认配色：底色 secondaryContainer（MIUIX / 毛怪主题下是灰底，
                    // 彩色主题下跟随该主题的容器色），label / 边框走默认。
                    // 之前写成 surface（白底）与官方不一致。
                    colors = TextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .heightIn(min = 56.dp)
                        .focusRequester(focusRequester),
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = {
                            closeKeyboard()
                            showSheet = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = tr("创建", ja = "作成", en = "Create", hk = "建立"),
                        modifier = Modifier.weight(1f),
                        onClick = confirmCreate,
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}
