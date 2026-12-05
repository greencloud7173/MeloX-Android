package com.lladlam.melox.core.network

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NeteaseMessageContactParsingTest {
    private val client = NeteaseMusicOperationsClient(cookieProvider = { "MUSIC_U=test" })

    @Test
    fun `null remark name falls back to real nickname`() {
        val contact = client.parseMessageContact(
            JSONObject()
                .put("userId", 42L)
                .put("remarkName", JSONObject.NULL)
                .put("nickname", "Alice"),
        )

        assertEquals("Alice", contact?.name)
    }

    @Test
    fun `nested user profile supplies id and nickname`() {
        val contact = client.parseMessageContact(
            JSONObject()
                .put("remarkName", "null")
                .put(
                    "user",
                    JSONObject()
                        .put("userId", 7L)
                        .put("nickname", "Bob")
                        .put("signature", "hello"),
                ),
        )

        assertEquals(7L, contact?.id)
        assertEquals("Bob", contact?.name)
        assertEquals("hello", contact?.signature)
    }

    @Test
    fun `literal null names never escape to UI`() {
        val contact = client.parseMessageContact(
            JSONObject()
                .put("userId", 9L)
                .put("remarkName", "null")
                .put("nickname", "null"),
        )

        assertEquals("网易云用户", contact?.name)
    }
}
