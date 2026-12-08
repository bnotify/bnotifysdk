package com.convex.bnotifysdk.inappmessaging

import com.convex.bnotifysdk.inappmessaging.storage.CampaignStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class InAppCacheTest {
    private val active = """
        {
          "inapp": true,
          "id": "cmp_1",
          "campaignId": "cmp_1",
          "trigger": { "event": "on_foreground" },
          "content": { "type": "modal" },
          "limits": { "maxPerDay": 10 }
        }
    """.trimIndent()

    @Test
    fun activePayloadReplacesCache() {
        assertEquals(InAppPayload.Decision.REPLACE, InAppPayload.decide(active))
    }

    @Test
    fun pausedStoppedAndEmptyPayloadsClearCache() {
        assertEquals(InAppPayload.Decision.CLEAR, InAppPayload.decide(""))
        assertEquals(InAppPayload.Decision.CLEAR, InAppPayload.decide("null"))
        assertEquals(InAppPayload.Decision.CLEAR, InAppPayload.decide("{}"))
        assertEquals(InAppPayload.Decision.CLEAR, InAppPayload.decide("[]"))
        assertEquals(InAppPayload.Decision.CLEAR, InAppPayload.decide("""{"status":"paused","id":"cmp_1"}"""))
        assertEquals(InAppPayload.Decision.CLEAR, InAppPayload.decide("""{"status":"STOPPED"}"""))
        assertEquals(InAppPayload.Decision.CLEAR, InAppPayload.decide("""{"inapp":false,"id":"cmp_1"}"""))
        assertEquals(
            InAppPayload.Decision.CLEAR,
            InAppPayload.decide(
                """
                {"status":"paused","inapp":true,"id":"cmp_1","trigger":{"event":"on_foreground"},"content":{},"limits":{}}
                """.trimIndent()
            )
        )
    }

    @Test
    fun malformedPayloadKeepsThePreviousCampaign() {
        assertEquals(InAppPayload.Decision.KEEP, InAppPayload.decide("not-json"))
        assertEquals(InAppPayload.Decision.KEEP, InAppPayload.decide("""{"hello":1}"""))
        assertEquals(InAppPayload.Decision.KEEP, InAppPayload.decide("""[{"id":"cmp_1"}]"""))
    }

    @Test
    fun impressionKeyResetsOnTheNextUtcDay() {
        val day1 = 1_765_231_200_000L // 2025-12-08T22:00:00Z
        val sameDay = day1 + 60L * 60L * 1000L
        val nextDay = day1 + 3L * 60L * 60L * 1000L
        assertEquals(
            CampaignStorage.impressionKey("cmp_1", day1),
            CampaignStorage.impressionKey("cmp_1", sameDay),
        )
        assertNotEquals(
            CampaignStorage.impressionKey("cmp_1", day1),
            CampaignStorage.impressionKey("cmp_1", nextDay),
        )
    }
}
