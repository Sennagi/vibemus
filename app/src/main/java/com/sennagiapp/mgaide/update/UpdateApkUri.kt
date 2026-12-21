package com.sennagiapp.mgaide.update

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

fun apkUriForFile(context: Context, file: File): Uri {
    val appContext = context.applicationContext
    return FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
}

