package com.sennagiapp.mgaide

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ApplicationIdentityTest {
    @Test
    fun installedVariantUsesItsOwnApplicationId() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val expected = if (BuildConfig.DEBUG) "com.sennagi.mgaide.debug" else "com.sennagi.mgaide"
        assertEquals(expected, context.packageName)
        assertTrue(context.applicationContext is MGAideApplication)
    }
}
