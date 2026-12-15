package emy.partners.lawapp.presentation.pages.auth

internal object RegisterForm {
    val stepLabels = listOf("Infos", "Sécurité", "Compte")
    val genders = listOf("M", "F")
    val fallbackAccountLabels = listOf("Etudiant", "Enseignant", "Professionnel")

    fun canContinueIdentity(
        lastName: String,
        firstName: String,
        email: String,
        city: String,
    ): Boolean =
        lastName.isNotBlank() &&
            firstName.isNotBlank() &&
            email.isNotBlank() &&
            city.isNotBlank()

    fun passwordsMatch(password: String, confirmPassword: String): Boolean =
        password.isNotBlank() && password == confirmPassword

    fun canContinueSecurity(password: String, confirmPassword: String, gender: String): Boolean =
        passwordsMatch(password, confirmPassword) && genders.any { it.equals(gender, ignoreCase = true) }

    fun canContinueAccount(selectedAccountIds: Set<Long>, securityAccepted: Boolean): Boolean =
        selectedAccountIds.isNotEmpty() && securityAccepted

    fun toggleSelection(current: Set<Long>, id: Long): Set<Long> =
        if (id in current) current - id else current + id
}
