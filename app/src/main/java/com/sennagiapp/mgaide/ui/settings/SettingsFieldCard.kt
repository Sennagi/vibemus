package com.sennagiapp.mgaide.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 与同步无关的通用输入字段卡（surfaceContainer 底、20dp 圆角、最小 56dp 高）。
 *
 * 原名 WebDavConfigFieldCard —— WebDAV 同步下线后仍在用（小镇助手转账数量/备注），
 * 故连同签名一起搬到独立文件，不随同步页删除。
 */
@Composable

internal fun SettingsFieldCard(

    icon: ImageVector? = null,

    placeholder: String,

    value: String,

    onValueChange: (String) -> Unit,

    keyboardType: KeyboardType,

    isPassword: Boolean

) {

    var passwordVisible by rememberSaveable(placeholder) { mutableStateOf(false) }

    TextField(

        value = value,

        onValueChange = onValueChange,

        label = placeholder,

        useLabelAsPlaceholder = true,

        singleLine = true,

        visualTransformation = when {

            !isPassword -> VisualTransformation.None

            passwordVisible -> VisualTransformation.None

            else -> PasswordVisualTransformation()

        },

        leadingIcon = if (icon != null) {

            {

                Icon(

                    imageVector = icon,

                    contentDescription = null,

                    tint = MaterialTheme.colorScheme.onSurfaceVariant,

                    modifier = Modifier.size(22.dp)

                )

            }

        } else {

            null

        },

        trailingIcon = if (isPassword) {

            {

                IconButton(

                    onClick = { passwordVisible = !passwordVisible },

                    modifier = Modifier.padding(end = 16.dp)

                ) {

                    Icon(

                        imageVector = if (passwordVisible) MgaideIcons.Hide else MgaideIcons.Show,

                        contentDescription = null,

                        tint = MaterialTheme.colorScheme.onSurfaceVariant

                    )

                }

            }

        } else {

            null

        },

        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),

        cornerRadius = 20.dp,

        colors = TextFieldDefaults.textFieldColors(

            backgroundColor = MiuixTheme.colorScheme.surfaceContainer

        ),

        modifier = Modifier

            .fillMaxWidth()

            .padding(vertical = 6.dp)

            .heightIn(min = 56.dp)

    )

}



@Composable

internal fun SettingsFieldCard(

    icon: ImageVector? = null,

    placeholder: String,

    value: TextFieldValue,

    onValueChange: (TextFieldValue) -> Unit,

    keyboardType: KeyboardType,

    isPassword: Boolean

) {

    var passwordVisible by rememberSaveable(placeholder) { mutableStateOf(false) }

    TextField(

        value = value,

        onValueChange = onValueChange,

        label = placeholder,

        useLabelAsPlaceholder = true,

        singleLine = true,

        visualTransformation = when {

            !isPassword -> VisualTransformation.None

            passwordVisible -> VisualTransformation.None

            else -> PasswordVisualTransformation()

        },

        leadingIcon = if (icon != null) {

            {

                Icon(

                    imageVector = icon,

                    contentDescription = null,

                    tint = MaterialTheme.colorScheme.onSurfaceVariant,

                    modifier = Modifier.size(22.dp)

                )

            }

        } else {

            null

        },

        trailingIcon = if (isPassword) {

            {

                IconButton(

                    onClick = { passwordVisible = !passwordVisible },

                    modifier = Modifier.padding(end = 16.dp)

                ) {

                    Icon(

                        imageVector = if (passwordVisible) MgaideIcons.Hide else MgaideIcons.Show,

                        contentDescription = null,

                        tint = MaterialTheme.colorScheme.onSurfaceVariant

                    )

                }

            }

        } else {

            null

        },

        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, autoCorrect = false),

        cornerRadius = 20.dp,

        colors = TextFieldDefaults.textFieldColors(

            backgroundColor = MiuixTheme.colorScheme.surfaceContainer

        ),

        modifier = Modifier

            .fillMaxWidth()

            .padding(vertical = 6.dp)

            .heightIn(min = 56.dp)

    )

}




