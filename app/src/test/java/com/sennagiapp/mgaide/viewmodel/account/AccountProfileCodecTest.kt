package com.sennagiapp.mgaide.viewmodel.account

import com.sennagiapp.mgaide.data.model.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.CardProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountProfileCodecTest {
    @Test fun legacyNumericUidAndStringUidReadTheSameProfile() {
        val expected = MgUserProfile("73", "Test", null)
        assertEquals(expected, decodeAccountProfile("""{"uid":73,"username":" Test "}"""))
        assertEquals(expected, decodeAccountProfile("""{"uid":"73","username":"Test","avatarUrl":" "}"""))
        assertNull(decodeAccountProfile("""{"uid":"73","username":" "}"""))
        assertNull(decodeAccountProfile("broken"))
    }

    @Test fun cardProfileKeepsRemoteStyleAndCleansStoredPlaceholder() {
        assertEquals(
            CardProfile("杭州", "", 3, "card-2"),
            decodeCardProfile("""{"residence":" 杭州 ","message":"这只毛怪很懒","cardStyle":3,"webCardId":" card-2 "}"""),
        )
        assertEquals(CardProfile(), decodeCardProfile("[]"))
    }
}
