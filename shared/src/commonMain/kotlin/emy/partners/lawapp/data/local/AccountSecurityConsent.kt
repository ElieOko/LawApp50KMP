package emy.partners.lawapp.data.local

import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AccountSecurityConsentState(
    val accepted: Boolean = false,
    val version: String = AccountSecurityConsent.VERSION,
    val acceptedAtEpochMs: Long? = null,
)

object AccountSecurityConsent {
    const val VERSION = "1"
    private const val KEY = "lawapp_security_activity_consent"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }
    private val store: LocalStore by lazy { createLocalStore() }

    fun load(): AccountSecurityConsentState {
        val raw = store.getString(KEY) ?: return AccountSecurityConsentState()
        return runCatching {
            json.decodeFromString(AccountSecurityConsentState.serializer(), raw)
        }.getOrDefault(AccountSecurityConsentState())
    }

    fun isAccepted(): Boolean {
        val state = load()
        return state.accepted && state.version == VERSION
    }

    fun accept(atEpochMs: Long = Clock.System.now().toEpochMilliseconds()): AccountSecurityConsentState {
        val next = AccountSecurityConsentState(
            accepted = true,
            version = VERSION,
            acceptedAtEpochMs = atEpochMs,
        )
        store.putString(KEY, json.encodeToString(AccountSecurityConsentState.serializer(), next))
        return next
    }
}

object AccountSecurityEngagementCopy {
    const val TitleFr = "Activite de securite du compte"
    const val TitleEn = "Account security activity"
    const val CheckboxFr =
        "J'accepte le suivi de l'activite de securite de mon compte et le traitement de mes informations."
    const val CheckboxEn =
        "I accept account security activity tracking and the processing of my information."
    const val SummaryFr =
        "Cet engagement est obligatoire pour une premiere experience sure, fluide et prete pour la production."
    const val SummaryEn =
        "This commitment is required for a safe, smooth first experience that is ready for production."
    val DetailsFr = listOf(
        "LawApp50 enregistre l'activite de securite du compte : connexions, creations de compte, recuperations, preferences et pratiques d'usage.",
        "Ces informations sont hebergees dans l'ecosysteme LawApp50, y compris sur des serveurs cloud, des services SaaS et des VPS.",
        "Nous les inscrivons de facon traceable pour proteger le compte, suivre les preferences et eviter les inconvenients d'une premiere utilisation.",
        "Les donnees restent sous notre responsabilite de traitement : elles servent a la securite, a la continuite du service et a l'efficacite de l'application, pas a un usage opaque.",
        "Sans cette case cochee, la connexion ou la creation de compte ne peut pas continuer.",
    )
    val DetailsEn = listOf(
        "LawApp50 records account security activity: sign-ins, account creation, recovery, preferences and usage practices.",
        "This information is hosted in the LawApp50 ecosystem, including cloud servers, SaaS services and VPS hosts.",
        "We keep it traceable to protect the account, follow preferences and avoid friction during first use.",
        "The data stays under our processing responsibility: it is used for security, service continuity and app efficiency, not for opaque reuse.",
        "Without this checkbox, sign-in or account creation cannot continue.",
    )
}
