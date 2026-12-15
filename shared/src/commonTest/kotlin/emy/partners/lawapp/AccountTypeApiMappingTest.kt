package emy.partners.lawapp

import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.auth.AuthUserProfile
import emy.partners.lawapp.data.remote.auth.SelectAccountRequest
import emy.partners.lawapp.data.remote.auth.SelectableAccountDto
import emy.partners.lawapp.data.remote.auth.parseSelectableAccounts
import emy.partners.lawapp.data.remote.normalizeAccountGender
import emy.partners.lawapp.presentation.pages.auth.RegisterForm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AccountTypeApiMappingTest {

    @Test
    fun selectAccountUsesProtectedSwaggerPath() {
        assertEquals("/api/v1/public/accounts/selectable", ApiConfig.SELECTABLE_ACCOUNTS_PATH)
        assertEquals("/api/v1/protected/accounts", ApiConfig.SELECT_ACCOUNT_PATH)
        assertEquals(
            "https://backend.lawapp50.com/api/v1/protected/accounts",
            "${ApiConfig.BASE_URL}${ApiConfig.SELECT_ACCOUNT_PATH}",
        )
    }

    @Test
    fun selectAccountRequestSerializesSwaggerBody() {
        val encoded = AppJson.encodeToString(
            SelectAccountRequest.serializer(),
            SelectAccountRequest(userId = 12L, accountId = 2L),
        )
        assertTrue(encoded.contains("\"userId\":12"))
        assertTrue(encoded.contains("\"accountId\":2"))
    }

    @Test
    fun parsesSelectableAccountsFromLiveSwaggerShape() {
        val body = """
            {
              "accounts": [
                {
                  "id": 2,
                  "name": "student",
                  "typeAccount": { "typeAccountId": 1, "name": "AcademicUser" }
                },
                {
                  "id": 3,
                  "name": "teacher",
                  "typeAccount": { "typeAccountId": 1, "name": "AcademicUser" }
                },
                {
                  "id": 7,
                  "name": "professional",
                  "typeAccount": { "typeAccountId": 3, "name": "Professional" }
                },
                {
                  "id": 4,
                  "name": "admin",
                  "typeAccount": { "typeAccountId": 2, "name": "PrivilegedUser" }
                }
              ]
            }
        """.trimIndent()

        val accounts = parseSelectableAccounts(body)
        assertEquals(listOf(2L, 3L, 7L, 4L), accounts.map { it.id })
        val claimable = accounts.filter { it.isClaimableServiceAccount }
        assertEquals(listOf("student", "teacher", "professional"), claimable.map { it.name })
        assertEquals("Etudiant", claimable[0].displayLabel)
        assertEquals("Enseignant", claimable[1].displayLabel)
        assertEquals("Professionnel", claimable[2].displayLabel)
        assertFalse(accounts.first { it.name == "admin" }.isClaimableServiceAccount)
    }

    @Test
    fun parsesSelectableAccountsFromDataWrapper() {
        val body = """
            {
              "data": [
                { "id": 2, "name": "student" },
                { "id": 3, "name": "teacher" }
              ]
            }
        """.trimIndent()
        val accounts = parseSelectableAccounts(body)
        assertEquals(2, accounts.size)
        assertEquals("Etudiant", accounts.first().displayLabel)
    }

    @Test
    fun claimableAccountsExcludePrivilegedRoles() {
        val admin = SelectableAccountDto(id = 4, name = "admin")
        val student = SelectableAccountDto(id = 2, name = "Etudiant")
        assertFalse(admin.isClaimableServiceAccount)
        assertTrue(student.isClaimableServiceAccount)
        assertEquals("Etudiant", student.displayLabel)
    }

    @Test
    fun multipleAccountTypesAreJoinedAndDetected() {
        val profile = AuthUserProfile(accountName = "student,professional")
        assertTrue(profile.isStudent)
        assertTrue(profile.isProfessional)
        assertFalse(profile.isTeacher)
        assertEquals("Etudiant · Professionnel", profile.accountTypeLabel)
    }

    @Test
    fun genderKeepsOnlyMandF() {
        assertEquals("M", normalizeAccountGender("Masculin"))
        assertEquals("F", normalizeAccountGender("f"))
        assertEquals(null, normalizeAccountGender("X"))
        assertEquals(null, normalizeAccountGender("non-binaire"))
        assertEquals(listOf("M", "F"), RegisterForm.genders)
    }

    @Test
    fun registerFormGroupsFieldsIntoSteps() {
        assertEquals(listOf("Infos", "Sécurité", "Compte"), RegisterForm.stepLabels)
        assertFalse(RegisterForm.canContinueIdentity("", "Ada", "a@b.c", "Kinshasa"))
        assertTrue(RegisterForm.canContinueIdentity("Okito", "Ada", "a@b.c", "Kinshasa"))
        assertTrue(RegisterForm.canContinueSecurity("secret1", "secret1", "M"))
        assertFalse(RegisterForm.canContinueSecurity("secret1", "secret2", "M"))
        assertTrue(RegisterForm.canContinueAccount(setOf(2L, 7L), securityAccepted = true))
        assertFalse(RegisterForm.canContinueAccount(setOf(2L), securityAccepted = false))
        assertEquals(setOf(2L, 7L), RegisterForm.toggleSelection(setOf(2L), 7L))
        assertEquals(setOf(2L), RegisterForm.toggleSelection(setOf(2L, 7L), 7L))
        assertTrue(RegisterForm.fallbackAccountLabels.contains("Professionnel"))
    }

    @Test
    fun closingPrivacyPolicyKeepsTheAccountStep() {
        val accountStep = RegisterForm.stepLabels.lastIndex
        assertEquals("Compte", RegisterForm.stepLabels[accountStep])
        assertEquals(accountStep, RegisterForm.stepAfterClosingPrivacy(accountStep))
        assertEquals(0, RegisterForm.stepAfterClosingPrivacy(0))
    }

    @Test
    fun registerShowsFieldErrorsInsteadOfBlockingOnEmptyCity() {
        val errors = RegisterForm.identityErrors(
            lastName = "",
            firstName = "Ada",
            email = "ada",
            city = "",
        )
        assertEquals("Le nom est obligatoire.", errors.lastName)
        assertEquals(null, errors.firstName)
        assertEquals("Entrez un e-mail valide.", errors.email)
        assertEquals("Précisez la ville.", errors.city)
        assertTrue(errors.hasError)
        assertEquals("Définissez un mot de passe.", RegisterForm.securityErrors("", "").password)
        assertEquals(
            "Cochez la politique de confidentialité.",
            RegisterForm.accountErrors(setOf(2L), securityAccepted = false).privacy,
        )
    }

    @Test
    fun registerCitiesIncludeKinshasaBrazzavilleAndParis() {
        val names = RegisterForm.cities.map { it.name }
        assertTrue(names.contains("Kinshasa"))
        assertTrue(names.contains("Lubumbashi"))
        assertTrue(names.contains("Brazzaville"))
        assertTrue(names.contains("Pointe-Noire"))
        assertTrue(names.contains("Paris"))
        assertEquals("Kinshasa", RegisterForm.resolveCity("Kinshasa (RDC)")?.name)
        assertEquals("Paris", RegisterForm.filterCities("par").first().name)
        assertTrue(RegisterForm.canContinueIdentity("Okito", "Ada", "ada@law.app", "Kinshasa"))
        assertFalse(RegisterForm.canContinueIdentity("Okito", "Ada", "ada@law.app", "VilleInconnue"))
    }
}
