package com.lladlam.melox.ui.account

import org.junit.Assert.assertEquals
import org.junit.Test

class MeloXAccountLinkTest {
    @Test
    fun `level details uses the official netease page`() {
        assertEquals(
            "https://music.163.com/#/user/level",
            NeteaseLevelDetailsUrl,
        )
    }
}
