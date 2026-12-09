package emy.partners.lawapp.data.remote.payment

import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.createHttpClient
import emy.partners.lawapp.data.remote.extractMessage
import emy.partners.lawapp.data.remote.extractObject
import emy.partners.lawapp.data.remote.withBearerToken
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement

@Serializable
data class SubscriptionStatusDto(
    val premium: Boolean? = null,
    val subscriptionAmountUsd: Int? = null,
)

class PaymentApi(
    private val client: HttpClient = createHttpClient(),
    private val json: Json = AppJson,
) {
    suspend fun subscriptionStatus(accessToken: String): Result<SubscriptionStatusDto> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/payment/subscription/status")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw PaymentApiException(json.extractMessage(body) ?: "Statut d’abonnement indisponible")
        }
        val obj = json.extractObject(body, "status", "subscription", "data", "content")
        obj?.let {
            runCatching { json.decodeFromJsonElement(SubscriptionStatusDto.serializer(), it) }.getOrNull()
        } ?: json.decodeFromString(SubscriptionStatusDto.serializer(), body)
    }
}

class PaymentApiException(message: String) : Exception(message)

object PaymentRepository {
    private val api = PaymentApi()

    suspend fun isPremium(): Boolean? {
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() } ?: return null
        return api.subscriptionStatus(token).getOrNull()?.premium
    }
}
