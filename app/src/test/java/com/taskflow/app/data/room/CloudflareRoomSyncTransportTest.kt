package com.taskflow.app.data.room

import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.RoomMessageKind
import com.taskflow.app.data.model.RoomSyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class CloudflareRoomSyncTransportTest {

    @Test
    fun normalizeBaseUrlEnforcesHttpsAndTrimsTrailingSlash() {
        assertEquals(
            "https://taskflow-room-api.demo.workers.dev",
            CloudflareRoomApi.normalizeBaseUrl("https://taskflow-room-api.demo.workers.dev/")
        )
        assertEquals(
            "https://api.example.com/v1",
            CloudflareRoomApi.normalizeBaseUrl("  https://api.example.com/v1///  ")
        )
        assertNull(CloudflareRoomApi.normalizeBaseUrl("http://insecure.workers.dev"))
        assertNull(CloudflareRoomApi.normalizeBaseUrl(""))
        assertNull(CloudflareRoomApi.normalizeBaseUrl("not-a-url"))
    }

    @Test
    fun parseJoinAndMessagesResponsesMapCloudflarePayloads() {
        val joinJson = """
            {
              "room": {
                "roomCode": "48291034",
                "name": "Proyek Cloudflare",
                "description": "Sinkronisasi tim",
                "icon": "code",
                "colorHex": 4279079048,
                "ownerAccountId": "11223344",
                "createdAt": 1767000000000,
                "updatedAt": 1767000005000
              },
              "members": ["Arkline (#11223344)", "Kina (#55667788)"]
            }
        """.trimIndent()
        val joined = CloudflareRoomApi.parseJoinResponse(joinJson).getOrThrow()
        assertEquals("48291034", joined.roomCode)
        assertEquals("Proyek Cloudflare", joined.name)
        assertEquals(PlanKind.COLLABORATION, joined.kind)
        assertEquals("11223344", joined.ownerAccountId)
        assertEquals(2, joined.members.size)

        val messagesJson = """
            {
              "messages": [
                {
                  "senderAccountId": "11223344",
                  "senderName": "Arkline",
                  "body": "Halo dari Cloudflare!",
                  "kind": "CHAT",
                  "createdAt": 1767000010000
                }
              ],
              "members": ["Arkline (#11223344)", "Kina (#55667788)"]
            }
        """.trimIndent()
        val pulled = CloudflareRoomApi.parseMessagesResponse(messagesJson, planId = 9L).getOrThrow()
        assertEquals(1, pulled.messages.size)
        val msg = pulled.messages.single()
        assertEquals(9L, msg.planId)
        assertEquals("Halo dari Cloudflare!", msg.body)
        assertEquals(RoomMessageKind.CHAT, msg.kind)
        assertEquals(RoomSyncState.SYNCED, msg.syncState)
        assertEquals(2, pulled.members.size)
    }

    @Test
    fun generateAuthTokenReturns64HexChars() {
        val token = AccountIds.generateAuthToken(Random(7L))
        assertEquals(64, token.length)
        assertTrue(token.matches(Regex("^[0-9a-f]{64}$")))
    }
}
