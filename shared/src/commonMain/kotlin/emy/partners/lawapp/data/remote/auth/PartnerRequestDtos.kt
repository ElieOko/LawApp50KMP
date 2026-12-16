package emy.partners.lawapp.data.remote.auth

import emy.partners.lawapp.data.remote.AppJson
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

internal const val PARTNER_REQUEST_STATUS_PENDING = "pending"
internal const val PARTNER_REQUEST_STATUS_ACCEPTED = "accepted"
internal const val PARTNER_REQUEST_STATUS_REJECTED = "rejected"

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class PartnerRequestSubmitRequest(
    val message: String? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class PartnerRequestDto(
    val id: Long? = null,
    val userId: Long? = null,
    val status: String? = null,
    val message: String? = null,
    val rejectionReason: String? = null,
    val createdAt: String? = null,
    val reviewedAt: String? = null,
) {
    val normalizedStatus: String
        get() = status?.trim()?.lowercase().orEmpty()

    val isPending: Boolean
        get() = normalizedStatus == PARTNER_REQUEST_STATUS_PENDING

    val isAccepted: Boolean
        get() = normalizedStatus == PARTNER_REQUEST_STATUS_ACCEPTED

    val isRejected: Boolean
        get() = normalizedStatus == PARTNER_REQUEST_STATUS_REJECTED
}

internal data class MeSnapshot(
    val profile: AuthUserProfile,
    val partnerRequest: PartnerRequestDto?,
)

internal fun PartnerRequestDto?.canSubmit(isPartner: Boolean): Boolean =
    !isPartner && this?.isPending != true

internal fun parsePartnerRequest(
    bodyText: String,
    json: Json = AppJson,
): PartnerRequestDto? {
    if (bodyText.isBlank()) return null
    val root = runCatching { json.parseToJsonElement(bodyText) }.getOrNull() as? JsonObject
        ?: return null
    val data = runCatching { root["data"]?.jsonObject }.getOrNull()
    val candidates = listOf(
        root["request"],
        root["partnerRequest"],
        data?.get("request"),
        data?.get("partnerRequest"),
        root.takeIf { it.containsKey("status") || it.containsKey("id") },
    )
    for (candidate in candidates) {
        when (candidate) {
            null, is JsonNull -> continue
            is JsonObject -> {
                val decoded = runCatching {
                    json.decodeFromJsonElement(PartnerRequestDto.serializer(), candidate)
                }.getOrNull()
                if (decoded != null && (!decoded.status.isNullOrBlank() || decoded.id != null)) {
                    return decoded
                }
            }
            else -> Unit
        }
    }
    return null
}
