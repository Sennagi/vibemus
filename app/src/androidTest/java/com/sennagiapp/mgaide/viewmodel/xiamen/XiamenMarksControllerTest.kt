package com.sennagiapp.mgaide.viewmodel.xiamen

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.data.model.XiamenMarksStore
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XiamenMarksControllerTest {
    @Test fun detailEditsSurviveReloadAndRemovingTheLastFlagWritesADeletion() = runBlocking {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = Files.createTempDirectory(target.cacheDir.toPath(), "marks-").toFile()
        val context = object : ContextWrapper(target) {
            override fun getFilesDir(): File = dir
        }
        val job = SupervisorJob()
        try {
            val scope = CoroutineScope(job + Dispatchers.Default)
            val detail = XiamenMarksController(context, scope)
            val shop = DishItem("店铺", "测试", "", null, null, shopId = "shop-42")
            detail.update(shop, favorite = true, checkedIn = null)
            detail.update(shop, favorite = null, checkedIn = true)
            val saved = detail.marks.value.single()
            assertTrue(saved.favorite && saved.checkedIn)
            assertEquals("shop-42", saved.shopId)

            val reopened = XiamenMarksController(context, scope)
            reopened.ensureLoaded()
            assertEquals(saved, withTimeout(5000) { reopened.marks.first { it.isNotEmpty() }.single() })
            reopened.update(shop, favorite = false, checkedIn = null)
            assertTrue(reopened.marks.value.single().checkedIn)
            reopened.update(shop, favorite = null, checkedIn = false)
            assertTrue(reopened.marks.value.isEmpty())
            assertTrue(XiamenMarksStore.load(context).isEmpty())
            val deletion = XiamenMarksStore.loadDeletes(context).single()
            assertEquals("shop-42", deletion.key)
            assertTrue(deletion.deletedAt >= saved.updatedAt)
        } finally {
            job.cancelAndJoin()
            dir.deleteRecursively()
        }
    }
}
