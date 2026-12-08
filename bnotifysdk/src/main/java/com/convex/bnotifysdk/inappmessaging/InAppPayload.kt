package com.convex.bnotifysdk.inappmessaging

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

/**
 * Decides what an `inapp:show` body means.
 *
 * A paused or stopped campaign often arrives as silence (no event). An explicit
 * inactive payload must still drop the cached campaign instead of being shown.
 */
internal object InAppPayload {
    enum class Decision {
        REPLACE,
        CLEAR,
        KEEP,
    }

    private val inactiveStatuses = setOf(
        "pause",
        "paused",
        "stop",
        "stopped",
        "inactive",
        "ended",
        "disabled",
        "cancelled",
        "canceled",
    )

    fun decide(raw: String?): Decision {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed == "null" || trimmed == "{}" || trimmed == "[]") {
            return Decision.CLEAR
        }
        val element = try {
            Json.parseToJsonElement(trimmed)
        } catch (_: Exception) {
            return Decision.KEEP
        }
        if (element is JsonArray) {
            return if (element.isEmpty()) Decision.CLEAR else Decision.KEEP
        }
        val obj = element as? JsonObject ?: return Decision.KEEP
        if (obj.containsKey("inapp") && obj["inapp"].booleanOrNull() == false) {
            return Decision.CLEAR
        }
        val status = obj["status"].textOrNull()?.lowercase()
        if (status != null && status in inactiveStatuses) {
            return Decision.CLEAR
        }
        val id = obj["id"].textOrNull()?.takeIf { it.isNotBlank() }
            ?: obj["campaignId"].textOrNull()?.takeIf { it.isNotBlank() }
        val event = (obj["trigger"] as? JsonObject)?.get("event").textOrNull()
            ?.takeIf { it.isNotBlank() }
        val hasBody = obj["content"] is JsonObject && obj["limits"] is JsonObject
        return if (id != null && event != null && hasBody) Decision.REPLACE else Decision.KEEP
    }

    private fun kotlinx.serialization.json.JsonElement?.textOrNull(): String? {
        return (this as? JsonPrimitive)?.contentOrNull
    }

    private fun kotlinx.serialization.json.JsonElement?.booleanOrNull(): Boolean? {
        return (this as? JsonPrimitive)?.booleanOrNull
    }
}
