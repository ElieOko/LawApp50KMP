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

data class PrivacyPolicySection(
    val titleFr: String,
    val titleEn: String,
    val bodyFr: String,
    val bodyEn: String,
)

object AccountSecurityEngagementCopy {
    const val TitleFr = "Politique de confidentialité"
    const val TitleEn = "Privacy policy"
    const val CheckboxFr = "J’accepte la politique de confidentialité."
    const val CheckboxEn = "I accept the privacy policy."
    const val SummaryFr = "Vos données servent à créer le compte, sécuriser l’accès et faire fonctionner LawApp50."
    const val SummaryEn = "Your data is used to create the account, secure access and run LawApp50."
    const val SeeMoreFr = "Lire la politique"
    const val SeeMoreEn = "Read the policy"
    val Sections = listOf(
        PrivacyPolicySection(
            titleFr = "Données collectées",
            titleEn = "Data we collect",
            bodyFr = "LawApp50 enregistre les informations du compte : identité, connexions, récupération, préférences et usage de l’application.",
            bodyEn = "LawApp50 records account information: identity, sign-ins, recovery, preferences and app usage.",
        ),
        PrivacyPolicySection(
            titleFr = "Hébergement",
            titleEn = "Hosting",
            bodyFr = "Ces informations sont hébergées dans l’écosystème LawApp50, y compris sur des serveurs cloud, des services SaaS et des VPS.",
            bodyEn = "This information is hosted in the LawApp50 ecosystem, including cloud servers, SaaS services and VPS hosts.",
        ),
        PrivacyPolicySection(
            titleFr = "Utilisation",
            titleEn = "How we use it",
            bodyFr = "Nous les utilisons pour protéger le compte, assurer la continuité du service et améliorer l’application, pas pour un usage opaque.",
            bodyEn = "We use it to protect the account, keep the service running and improve the app, not for opaque reuse.",
        ),
        PrivacyPolicySection(
            titleFr = "Votre choix",
            titleEn = "Your choice",
            bodyFr = "La création de compte demande d’accepter cette politique. La connexion d’un compte existant n’impose pas de la relire.",
            bodyEn = "Creating an account requires accepting this policy. Signing in to an existing account does not.",
        ),
    )
    val DetailsFr = Sections.map { it.bodyFr }
    val DetailsEn = Sections.map { it.bodyEn }
}
