package com.avitrisphare.whiteboard.data.remote

import com.google.gson.JsonParser

data class SchoolUsageWallet(
    val unrestricted: Boolean,
    val usagePlanId: String?,
    val usagePlanName: String?,
    val aiTokensRemaining: Long,
    val webrtcMinutesRemaining: Long,
    val aiLocked: Boolean,
    val webrtcLocked: Boolean,
) {
    val aiBlocked: Boolean get() = !unrestricted && aiLocked
    val webrtcBlocked: Boolean get() = !unrestricted && webrtcLocked

    companion object {
        fun unrestricted() = SchoolUsageWallet(
            unrestricted = true,
            usagePlanId = null,
            usagePlanName = null,
            aiTokensRemaining = 0,
            webrtcMinutesRemaining = 0,
            aiLocked = false,
            webrtcLocked = false,
        )
    }
}

enum class UsageQuotaKind {
    AI,
    WEBRTC,
}

fun parseUsageWallet(json: String): ApiCall<SchoolUsageWallet> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        ApiCall.Ok(
            SchoolUsageWallet(
                unrestricted = root.get("unrestricted")?.asBoolean ?: true,
                usagePlanId = root.get("usagePlanId")?.takeIf { !it.isJsonNull }?.asString,
                usagePlanName = root.get("usagePlanName")?.takeIf { !it.isJsonNull }?.asString,
                aiTokensRemaining = root.get("aiTokensRemaining")?.asLong ?: 0L,
                webrtcMinutesRemaining = root.get("webrtcMinutesRemaining")?.asLong ?: 0L,
                aiLocked = root.get("aiLocked")?.asBoolean ?: false,
                webrtcLocked = root.get("webrtcLocked")?.asBoolean ?: false,
            ),
        )
    } catch (_: Exception) {
        ApiCall.Err("Could not load usage plan status")
    }
}

data class ParsedApiError(val message: String, val errorCode: String?)

fun parseApiError(json: String, fallback: String): ParsedApiError {
    return try {
        val err = JsonParser.parseString(json).asJsonObject.getAsJsonObject("error")
        ParsedApiError(
            message = err?.get("message")?.asString ?: fallback,
            errorCode = err?.get("code")?.asString,
        )
    } catch (_: Exception) {
        ParsedApiError(fallback, null)
    }
}

fun apiErrFromHttp(json: String, httpCode: Int): ApiCall.Err {
    val parsed = parseApiError(json, "Request failed ($httpCode)")
    return ApiCall.Err(parsed.message, errorCode = parsed.errorCode)
}

fun ApiCall.Err.isAiQuotaExceeded(): Boolean = errorCode == "AI_QUOTA_EXCEEDED"

fun ApiCall.Err.isWebRtcQuotaExceeded(): Boolean = errorCode == "WEBRTC_QUOTA_EXCEEDED"