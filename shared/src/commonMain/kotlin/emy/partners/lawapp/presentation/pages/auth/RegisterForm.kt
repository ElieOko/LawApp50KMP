package emy.partners.lawapp.presentation.pages.auth

data class RegisterCity(
    val name: String,
    val country: String,
) {
    val label: String get() = "$name ($country)"
}

data class RegisterIdentityErrors(
    val lastName: String? = null,
    val firstName: String? = null,
    val email: String? = null,
    val city: String? = null,
) {
    val hasError: Boolean
        get() = lastName != null || firstName != null || email != null || city != null
}

data class RegisterSecurityErrors(
    val password: String? = null,
    val confirmPassword: String? = null,
) {
    val hasError: Boolean get() = password != null || confirmPassword != null
}

data class RegisterAccountErrors(
    val accountType: String? = null,
    val privacy: String? = null,
) {
    val hasError: Boolean get() = accountType != null || privacy != null
}

internal object RegisterForm {
    val stepLabels = listOf("Infos", "Sécurité", "Compte")
    val genders = listOf("M", "F")
    val fallbackAccountLabels = listOf("Etudiant", "Enseignant", "Professionnel")

    val cities: List<RegisterCity> = listOf(
        RegisterCity("Kinshasa", "RDC"),
        RegisterCity("Lubumbashi", "RDC"),
        RegisterCity("Mbuji-Mayi", "RDC"),
        RegisterCity("Kananga", "RDC"),
        RegisterCity("Kisangani", "RDC"),
        RegisterCity("Bukavu", "RDC"),
        RegisterCity("Goma", "RDC"),
        RegisterCity("Kolwezi", "RDC"),
        RegisterCity("Tshikapa", "RDC"),
        RegisterCity("Likasi", "RDC"),
        RegisterCity("Kikwit", "RDC"),
        RegisterCity("Uvira", "RDC"),
        RegisterCity("Bunia", "RDC"),
        RegisterCity("Mbandaka", "RDC"),
        RegisterCity("Matadi", "RDC"),
        RegisterCity("Butembo", "RDC"),
        RegisterCity("Kindu", "RDC"),
        RegisterCity("Kalemie", "RDC"),
        RegisterCity("Gemena", "RDC"),
        RegisterCity("Bandundu", "RDC"),
        RegisterCity("Boma", "RDC"),
        RegisterCity("Isiro", "RDC"),
        RegisterCity("Mwene-Ditu", "RDC"),
        RegisterCity("Kabinda", "RDC"),
        RegisterCity("Kamina", "RDC"),
        RegisterCity("Brazzaville", "Congo"),
        RegisterCity("Pointe-Noire", "Congo"),
        RegisterCity("Dolisie", "Congo"),
        RegisterCity("Nkayi", "Congo"),
        RegisterCity("Ouesso", "Congo"),
        RegisterCity("Owando", "Congo"),
        RegisterCity("Paris", "France"),
        RegisterCity("Lyon", "France"),
        RegisterCity("Marseille", "France"),
        RegisterCity("Lille", "France"),
        RegisterCity("Toulouse", "France"),
        RegisterCity("Bruxelles", "Belgique"),
        RegisterCity("Liège", "Belgique"),
        RegisterCity("Anvers", "Belgique"),
        RegisterCity("Lausanne", "Suisse"),
        RegisterCity("Genève", "Suisse"),
        RegisterCity("Montréal", "Canada"),
        RegisterCity("Ottawa", "Canada"),
        RegisterCity("Dakar", "Sénégal"),
        RegisterCity("Abidjan", "Côte d'Ivoire"),
        RegisterCity("Yamoussoukro", "Côte d'Ivoire"),
        RegisterCity("Bamako", "Mali"),
        RegisterCity("Ouagadougou", "Burkina Faso"),
        RegisterCity("Lomé", "Togo"),
        RegisterCity("Cotonou", "Bénin"),
        RegisterCity("Yaoundé", "Cameroun"),
        RegisterCity("Douala", "Cameroun"),
        RegisterCity("Libreville", "Gabon"),
        RegisterCity("Kigali", "Rwanda"),
        RegisterCity("Bujumbura", "Burundi"),
        RegisterCity("Luanda", "Angola"),
        RegisterCity("Johannesburg", "Afrique du Sud"),
        RegisterCity("Le Cap", "Afrique du Sud"),
        RegisterCity("Lagos", "Nigeria"),
        RegisterCity("Nairobi", "Kenya"),
        RegisterCity("Londres", "Royaume-Uni"),
        RegisterCity("New York", "États-Unis"),
    )

    fun canContinueIdentity(
        lastName: String,
        firstName: String,
        email: String,
        city: String,
    ): Boolean = !identityErrors(lastName, firstName, email, city).hasError

    fun passwordsMatch(password: String, confirmPassword: String): Boolean =
        password.isNotBlank() && password == confirmPassword

    fun canContinueSecurity(password: String, confirmPassword: String, gender: String): Boolean =
        !securityErrors(password, confirmPassword).hasError &&
            genders.any { it.equals(gender, ignoreCase = true) }

    fun canContinueAccount(selectedAccountIds: Set<Long>, securityAccepted: Boolean): Boolean =
        !accountErrors(selectedAccountIds, securityAccepted).hasError

    fun toggleSelection(current: Set<Long>, id: Long): Set<Long> =
        if (id in current) current - id else current + id

    fun isValidEmail(email: String): Boolean {
        val value = email.trim()
        val at = value.indexOf('@')
        return at > 0 && value.indexOf('.', at) > at + 1 && !value.contains(' ')
    }

    fun resolveCity(value: String): RegisterCity? {
        val query = value.trim()
        if (query.isEmpty()) return null
        return cities.firstOrNull {
            it.name.equals(query, ignoreCase = true) || it.label.equals(query, ignoreCase = true)
        }
    }

    fun filterCities(query: String): List<RegisterCity> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return cities
        return cities.filter {
            it.name.lowercase().contains(needle) ||
                it.country.lowercase().contains(needle) ||
                it.label.lowercase().contains(needle)
        }
    }

    fun identityErrors(
        lastName: String,
        firstName: String,
        email: String,
        city: String,
    ): RegisterIdentityErrors = RegisterIdentityErrors(
        lastName = "Le nom est obligatoire.".takeIf { lastName.isBlank() },
        firstName = "Le prénom est obligatoire.".takeIf { firstName.isBlank() },
        email = when {
            email.isBlank() -> "L'e-mail est obligatoire."
            !isValidEmail(email) -> "Entrez un e-mail valide."
            else -> null
        },
        city = when {
            city.isBlank() -> "Précisez la ville."
            resolveCity(city) == null -> "Choisissez une ville dans la liste."
            else -> null
        },
    )

    fun securityErrors(password: String, confirmPassword: String): RegisterSecurityErrors =
        RegisterSecurityErrors(
            password = "Définissez un mot de passe.".takeIf { password.isBlank() },
            confirmPassword = when {
                confirmPassword.isBlank() -> "Confirmez le mot de passe."
                password.isNotBlank() && password != confirmPassword ->
                    "Les mots de passe ne correspondent pas."
                else -> null
            },
        )

    fun accountErrors(
        selectedAccountIds: Set<Long>,
        securityAccepted: Boolean,
    ): RegisterAccountErrors = RegisterAccountErrors(
        accountType = "Choisissez au moins un type de compte.".takeIf { selectedAccountIds.isEmpty() },
        privacy = "Cochez la politique de confidentialité.".takeIf { !securityAccepted },
    )

    fun stepAfterClosingPrivacy(currentStep: Int): Int =
        currentStep.coerceIn(0, stepLabels.lastIndex)
}
