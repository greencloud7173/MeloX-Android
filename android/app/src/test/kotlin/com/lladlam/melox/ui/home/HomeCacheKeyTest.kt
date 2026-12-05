package com.lladlam.melox.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class HomeCacheKeyTest {
    @Test
    fun `same account area and podcast setting reuse the same cache`() {
        assertEquals(
            buildNeteaseHomeCacheKey("MUSIC_U=account-a", "华语", true),
            buildNeteaseHomeCacheKey("MUSIC_U=account-a", "华语", true),
        )
    }

    @Test
    fun `account area and podcast changes select different home caches`() {
        val baseline = buildNeteaseHomeCacheKey("MUSIC_U=account-a", "华语", true)

        assertNotEquals(
            baseline,
            buildNeteaseHomeCacheKey("MUSIC_U=account-b", "华语", true),
        )
        assertNotEquals(
            baseline,
            buildNeteaseHomeCacheKey("MUSIC_U=account-a", "欧美", true),
        )
        assertNotEquals(
            baseline,
            buildNeteaseHomeCacheKey("MUSIC_U=account-a", "华语", false),
        )
    }
}
