package emy.partners.lawapp.presentation.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import emy.partners.lawapp.data.local.AppLanguage
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.auth.AuthSession
import emy.partners.lawapp.data.remote.auth.AuthUserProfile
import emy.partners.lawapp.data.remote.auth.PartnerRequestDto
import emy.partners.lawapp.data.remote.auth.SelectableAccountDto
import emy.partners.lawapp.data.remote.auth.UserRequestChange
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.student.NamedOption
import emy.partners.lawapp.data.remote.payment.PaymentRepository
import emy.partners.lawapp.data.remote.student.AcademicPathDto
import emy.partners.lawapp.data.remote.student.StudentRepository
import emy.partners.lawapp.data.remote.teacher.TeacherRepository
import emy.partners.lawapp.presentation.components.basics.ProfilePhotoAvatar
import emy.partners.lawapp.presentation.components.basics.rememberGalleryImagePicker
import emy.partners.lawapp.presentation.pages.auth.AuthChoiceChips
import emy.partners.lawapp.presentation.pages.auth.AuthLoadingDialog
import emy.partners.lawapp.presentation.pages.auth.AuthMessageDialog
import emy.partners.lawapp.presentation.pages.auth.AuthTextField
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.AppConfirmDialog
import emy.partners.lawapp.presentation.ui.components.Chevron
import emy.partners.lawapp.presentation.ui.components.DestructiveOutlinedButton
import emy.partners.lawapp.presentation.ui.components.ListRow
import emy.partners.lawapp.presentation.ui.components.PrimaryButton
import emy.partners.lawapp.presentation.ui.components.SkeletonList
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.presentation.ui.joinMeta
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_cancel
import lawapp.shared.generated.resources.action_change_photo
import lawapp.shared.generated.resources.action_confirm
import lawapp.shared.generated.resources.action_confirm_account_type
import lawapp.shared.generated.resources.action_edit
import lawapp.shared.generated.resources.action_save
import lawapp.shared.generated.resources.action_see_less
import lawapp.shared.generated.resources.action_sign_in
import lawapp.shared.generated.resources.action_delete_account
import lawapp.shared.generated.resources.action_sign_out
import lawapp.shared.generated.resources.common_not_specified
import lawapp.shared.generated.resources.profile_academic_path
import lawapp.shared.generated.resources.profile_account_failed
import lawapp.shared.generated.resources.profile_faculty
import lawapp.shared.generated.resources.profile_matricule
import lawapp.shared.generated.resources.profile_account_saved
import lawapp.shared.generated.resources.profile_account_type
import lawapp.shared.generated.resources.profile_account_type_confirm
import lawapp.shared.generated.resources.profile_account_type_hint
import lawapp.shared.generated.resources.profile_city
import lawapp.shared.generated.resources.profile_complete_student
import lawapp.shared.generated.resources.profile_complete_student_hint
import lawapp.shared.generated.resources.profile_complete_teacher
import lawapp.shared.generated.resources.profile_complete_teacher_hint
import lawapp.shared.generated.resources.profile_completed_title
import lawapp.shared.generated.resources.profile_department
import lawapp.shared.generated.resources.profile_email
import lawapp.shared.generated.resources.profile_failed
import lawapp.shared.generated.resources.profile_first_name
import lawapp.shared.generated.resources.profile_full_name
import lawapp.shared.generated.resources.profile_gender
import lawapp.shared.generated.resources.profile_gender_female
import lawapp.shared.generated.resources.profile_gender_male
import lawapp.shared.generated.resources.profile_guest_message
import lawapp.shared.generated.resources.profile_guest_title
import lawapp.shared.generated.resources.profile_details
import lawapp.shared.generated.resources.profile_language_english
import lawapp.shared.generated.resources.profile_language_french
import lawapp.shared.generated.resources.profile_theme_dark
import lawapp.shared.generated.resources.profile_theme_light
import lawapp.shared.generated.resources.profile_video_background
import lawapp.shared.generated.resources.profile_video_background_off
import lawapp.shared.generated.resources.profile_video_background_on
import lawapp.shared.generated.resources.profile_justificatif
import lawapp.shared.generated.resources.profile_language
import lawapp.shared.generated.resources.profile_last_name
import lawapp.shared.generated.resources.profile_delete_failed
import lawapp.shared.generated.resources.profile_delete_message
import lawapp.shared.generated.resources.profile_delete_title
import lawapp.shared.generated.resources.profile_logout_message
import lawapp.shared.generated.resources.profile_logout_title
import lawapp.shared.generated.resources.profile_photo_failed
import lawapp.shared.generated.resources.partner_become
import lawapp.shared.generated.resources.partner_request_new
import lawapp.shared.generated.resources.partner_request_pending
import lawapp.shared.generated.resources.profile_partner_account
import lawapp.shared.generated.resources.profile_phone
import lawapp.shared.generated.resources.profile_plan_premium
import lawapp.shared.generated.resources.profile_plan_standard
import lawapp.shared.generated.resources.profile_promotion
import lawapp.shared.generated.resources.profile_promotion_required_message
import lawapp.shared.generated.resources.profile_promotion_required_title
import lawapp.shared.generated.resources.profile_refresh_failed
import lawapp.shared.generated.resources.profile_refresh_title
import lawapp.shared.generated.resources.profile_required_message
import lawapp.shared.generated.resources.profile_required_title
import lawapp.shared.generated.resources.profile_save_student
import lawapp.shared.generated.resources.profile_save_teacher
import lawapp.shared.generated.resources.profile_saving
import lawapp.shared.generated.resources.profile_school
import lawapp.shared.generated.resources.profile_security
import lawapp.shared.generated.resources.profile_see_more_count
import lawapp.shared.generated.resources.profile_settings
import lawapp.shared.generated.resources.profile_student_failed
import lawapp.shared.generated.resources.profile_student_id
import lawapp.shared.generated.resources.profile_student_saved_message
import lawapp.shared.generated.resources.profile_student_saved_title
import lawapp.shared.generated.resources.profile_teacher_failed
import lawapp.shared.generated.resources.profile_teacher_saved_message
import lawapp.shared.generated.resources.profile_teacher_saved_title
import lawapp.shared.generated.resources.profile_teacher_type
import lawapp.shared.generated.resources.profile_teacher_type_required_message
import lawapp.shared.generated.resources.profile_teacher_type_required_title
import lawapp.shared.generated.resources.profile_theme
import lawapp.shared.generated.resources.profile_update_failed
import lawapp.shared.generated.resources.profile_updated_message
import lawapp.shared.generated.resources.profile_updated_title
import lawapp.shared.generated.resources.profile_user_fallback
import lawapp.shared.generated.resources.profile_username
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private data class ProfilePopup(
    val title: String,
    val message: String,
)

@Composable
fun ProfilPage(
    modifier: Modifier = Modifier,
    scrollVertical: ScrollState = rememberScrollState(),
    session: AuthSession? = AuthRepository.currentSession,
    onConnectClick: () -> Unit = {},
    onOpenSecurityEngagement: () -> Unit = {},
    onOpenPartnerRequest: () -> Unit = {},
) {
    ProfilBuild(
        modifier = modifier,
        scrollVertical = scrollVertical,
        session = session,
        onConnectClick = onConnectClick,
        onOpenSecurityEngagement = onOpenSecurityEngagement,
        onOpenPartnerRequest = onOpenPartnerRequest,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilBuild(
    modifier: Modifier = Modifier,
    scrollVertical: ScrollState = rememberScrollState(),
    session: AuthSession? = AuthRepository.currentSession,
    onConnectClick: () -> Unit = {},
    onOpenSecurityEngagement: () -> Unit = {},
    onOpenPartnerRequest: () -> Unit = {},
) {
    var currentSession by remember(session) { mutableStateOf(session) }
    val isLoggedIn = !currentSession?.accessToken.isNullOrBlank()
    val profile = currentSession?.profile.takeIf { isLoggedIn }

    var selectableAccounts by remember(profile?.userId) {
        mutableStateOf(AuthRepository.cachedSelectableAccounts().filter { it.isClaimableServiceAccount })
    }
    var selectedAccountIds by remember(profile?.userId) {
        mutableStateOf(emptySet<Long>())
    }
    var loadingAccounts by remember(profile?.userId) {
        mutableStateOf(profile?.hasAccountType != true && selectableAccounts.isEmpty())
    }
    var isSaving by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var detailsOpen by remember { mutableStateOf(false) }
    var accountTypeOpen by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf<ProfilePopup?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }
    var confirmAccountType by remember { mutableStateOf(false) }

    var promotions by remember(profile?.userId) {
        mutableStateOf(StudentRepository.cachedPromotions())
    }
    var etablissements by remember(profile?.userId) {
        mutableStateOf(StudentRepository.cachedEtablissements())
    }
    var loadingStudentCatalog by remember(profile?.userId) {
        mutableStateOf(
            profile?.isStudent == true &&
                !StudentRepository.isStudentProfileCompleted(profile.userId) &&
                StudentRepository.cachedPromotions().isEmpty(),
        )
    }
    var selectedPromotionName by remember { mutableStateOf("") }
    var selectedEtablissementName by remember { mutableStateOf("") }
    var matricule by remember { mutableStateOf("") }
    val genderMale = stringResource(Res.string.profile_gender_male)
    val genderFemale = stringResource(Res.string.profile_gender_female)
    var studentGender by remember { mutableStateOf(genderMale) }
    var studentProfileDone by remember(profile?.userId) {
        mutableStateOf(StudentRepository.isStudentProfileCompleted(profile?.userId))
    }
    var teacherTypes by remember(profile?.userId) {
        mutableStateOf(TeacherRepository.cachedTeacherTypes())
    }
    var loadingTeacherCatalog by remember(profile?.userId) {
        mutableStateOf(
            profile?.isTeacher == true &&
                !TeacherRepository.isTeacherProfileCompleted(profile.userId) &&
                TeacherRepository.cachedTeacherTypes().isEmpty(),
        )
    }
    var selectedTeacherTypeName by remember { mutableStateOf("") }
    var teacherDepartement by remember { mutableStateOf("") }
    var teacherJustificatif by remember { mutableStateOf("") }
    var teacherGender by remember { mutableStateOf(genderMale) }
    var teacherEtablissementName by remember { mutableStateOf("") }
    var subscriptionPremium by remember(profile?.userId) {
        mutableStateOf(PaymentRepository.cachedPremium() ?: profile?.premium)
    }
    var academicPath by remember(profile?.userId) {
        mutableStateOf(StudentRepository.cachedAcademicPath())
    }
    var loadingAcademicPath by remember(profile?.userId) {
        mutableStateOf(profile?.isStudent == true && StudentRepository.cachedAcademicPath() == null)
    }
    var teacherProfileDone by remember(profile?.userId) {
        mutableStateOf(TeacherRepository.isTeacherProfileCompleted(profile?.userId))
    }
    var partnerRequest by remember(profile?.userId) {
        mutableStateOf(AuthRepository.cachedPartnerRequest())
    }

    var email by remember(profile?.email) { mutableStateOf(profile?.email.orEmpty()) }
    var pseudo by remember(profile?.username) { mutableStateOf(profile?.username?.trimStart('@').orEmpty()) }
    var phone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
    var city by remember(profile?.city) { mutableStateOf(profile?.city.orEmpty()) }
    var firstName by remember(profile?.firstName) { mutableStateOf(profile?.firstName.orEmpty()) }
    var lastName by remember(profile?.lastName) { mutableStateOf(profile?.lastName.orEmpty()) }

    val partnerAccountLabel = stringResource(Res.string.profile_partner_account)
    val scope = rememberCoroutineScope()
    val pullState = rememberPullToRefreshState()

    fun applyUpdatedSession(updated: AuthSession) {
        currentSession = updated
        email = updated.profile?.email.orEmpty()
        pseudo = updated.profile?.username?.trimStart('@').orEmpty()
        phone = updated.profile?.phone.orEmpty()
        city = updated.profile?.city.orEmpty()
        firstName = updated.profile?.firstName.orEmpty()
        lastName = updated.profile?.lastName.orEmpty()
    }
    val notSpecified = stringResource(Res.string.common_not_specified)
    val fallbackName = stringResource(Res.string.profile_user_fallback)
    val strRequiredTitle = stringResource(Res.string.profile_required_title)
    val strRequiredMessage = stringResource(Res.string.profile_required_message)
    val strPromotionRequiredTitle = stringResource(Res.string.profile_promotion_required_title)
    val strPromotionRequiredMessage = stringResource(Res.string.profile_promotion_required_message)
    val strTeacherTypeRequiredTitle = stringResource(Res.string.profile_teacher_type_required_title)
    val strTeacherTypeRequiredMessage = stringResource(Res.string.profile_teacher_type_required_message)

    val pickPhoto = rememberGalleryImagePicker { image ->
        if (image != null) {
            currentSession = AuthRepository.updateAvatarUri(image.uri) ?: currentSession
            scope.launch {
                isSaving = true
                AuthRepository.updateProfileImage(
                    fileName = image.name,
                    mimeType = image.mimeType,
                    fileUri = image.uri,
                ).onSuccess { currentSession = it }
                    .onFailure { error ->
                        popup = ProfilePopup(
                            title = getString(Res.string.action_change_photo),
                            message = error.toUserMessage(getString(Res.string.profile_photo_failed)),
                        )
                    }
                isSaving = false
            }
        }
    }

    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn) return@LaunchedEffect
        AuthRepository.refreshProfile().onSuccess { updated ->
            applyUpdatedSession(updated)
            partnerRequest = AuthRepository.cachedPartnerRequest()
            subscriptionPremium = PaymentRepository.isPremium(forceRefresh = true)
                ?: updated.profile?.premium
        }
        AuthRepository.loadPartnerRequest(forceRefresh = true).onSuccess { current ->
            partnerRequest = current
        }
    }

    LaunchedEffect(isLoggedIn, profile?.userId, profile?.isStudent) {
        if (!isLoggedIn) return@LaunchedEffect
        PaymentRepository.cachedPremium()?.let { subscriptionPremium = it }
        subscriptionPremium = PaymentRepository.isPremium(forceRefresh = true) ?: subscriptionPremium
        if (profile?.isStudent == true) {
            StudentRepository.cachedAcademicPath()?.let { academicPath = it }
            loadingAcademicPath = academicPath == null
            StudentRepository.loadMyAcademicPath(forceRefresh = academicPath != null)
                .onSuccess { path ->
                    academicPath = path
                    if (path.promotionId != null) {
                        studentProfileDone = true
                    }
                }
            loadingAcademicPath = false
        } else {
            loadingAcademicPath = false
        }
    }

    LaunchedEffect(isLoggedIn, profile?.userId, profile?.hasAccountType) {
        if (!isLoggedIn || profile?.hasAccountType == true) {
            loadingAccounts = false
            return@LaunchedEffect
        }
        val cached = AuthRepository.cachedSelectableAccounts().filter { it.isClaimableServiceAccount }
        if (cached.isNotEmpty()) {
            selectableAccounts = cached
        }
        loadingAccounts = selectableAccounts.isEmpty()
        AuthRepository.getSelectableAccounts().onSuccess { accounts ->
            selectableAccounts = accounts.filter { it.isClaimableServiceAccount }
        }
        loadingAccounts = false
    }

    LaunchedEffect(isLoggedIn, profile?.isStudent, studentProfileDone) {
        if (!isLoggedIn || profile?.isStudent != true || studentProfileDone) {
            loadingStudentCatalog = false
            return@LaunchedEffect
        }
        if (promotions.isEmpty()) {
            promotions = StudentRepository.cachedPromotions()
        }
        if (etablissements.isEmpty()) {
            etablissements = StudentRepository.cachedEtablissements()
        }
        loadingStudentCatalog = promotions.isEmpty()
        val promoResult = StudentRepository.loadPromotions()
        val schoolResult = StudentRepository.loadEtablissements()
        promoResult.onSuccess { list ->
            promotions = list
            if (selectedPromotionName.isBlank()) {
                selectedPromotionName = list.firstOrNull()?.name.orEmpty()
            }
        }
        schoolResult.onSuccess { list ->
            etablissements = list
            if (selectedEtablissementName.isBlank()) {
                selectedEtablissementName = list.firstOrNull()?.name.orEmpty()
            }
        }
        loadingStudentCatalog = false
    }

    LaunchedEffect(isLoggedIn, profile?.isTeacher, teacherProfileDone) {
        if (!isLoggedIn || profile?.isTeacher != true || teacherProfileDone) {
            loadingTeacherCatalog = false
            return@LaunchedEffect
        }
        if (teacherTypes.isEmpty()) {
            teacherTypes = TeacherRepository.cachedTeacherTypes()
        }
        loadingTeacherCatalog = teacherTypes.isEmpty()
        TeacherRepository.loadTeacherTypes().onSuccess { list ->
            teacherTypes = list
            if (selectedTeacherTypeName.isBlank()) {
                selectedTeacherTypeName = list.firstOrNull()?.name.orEmpty()
            }
        }
        if (etablissements.isEmpty()) {
            StudentRepository.loadEtablissements().onSuccess { list ->
                etablissements = list
                if (teacherEtablissementName.isBlank()) {
                    teacherEtablissementName = list.firstOrNull()?.name.orEmpty()
                }
            }
        } else if (teacherEtablissementName.isBlank()) {
            teacherEtablissementName = etablissements.firstOrNull()?.name.orEmpty()
        }
        loadingTeacherCatalog = false
    }

    AuthLoadingDialog(
        visible = isSaving,
        message = stringResource(Res.string.profile_saving),
    )
    popup?.let { dialog ->
        AuthMessageDialog(
            title = dialog.title,
            message = dialog.message,
            onConfirm = { popup = null },
        )
    }
    if (confirmLogout) {
        AppConfirmDialog(
            title = stringResource(Res.string.profile_logout_title),
            message = stringResource(Res.string.profile_logout_message),
            confirmLabel = stringResource(Res.string.action_sign_out),
            cancelLabel = stringResource(Res.string.action_cancel),
            destructive = true,
            onConfirm = {
                confirmLogout = false
                AuthRepository.clearSession()
                currentSession = null
                selectableAccounts = emptyList()
                selectedAccountIds = emptySet()
                academicPath = null
                subscriptionPremium = null
                promotions = emptyList()
                etablissements = emptyList()
                teacherTypes = emptyList()
                isEditing = false
            },
            onDismiss = { confirmLogout = false },
        )
    }
    if (confirmDeleteAccount) {
        AppConfirmDialog(
            title = stringResource(Res.string.profile_delete_title),
            message = stringResource(Res.string.profile_delete_message),
            confirmLabel = stringResource(Res.string.action_delete_account),
            cancelLabel = stringResource(Res.string.action_cancel),
            destructive = true,
            onConfirm = {
                confirmDeleteAccount = false
                scope.launch {
                    isSaving = true
                    AuthRepository.deactivateAccount()
                        .onSuccess {
                            currentSession = null
                            selectableAccounts = emptyList()
                            selectedAccountIds = emptySet()
                            academicPath = null
                            subscriptionPremium = null
                            promotions = emptyList()
                            etablissements = emptyList()
                            teacherTypes = emptyList()
                            isEditing = false
                        }
                        .onFailure { error ->
                            popup = ProfilePopup(
                                title = getString(Res.string.profile_delete_title),
                                message = error.toUserMessage(getString(Res.string.profile_delete_failed)),
                            )
                        }
                    isSaving = false
                }
            },
            onDismiss = { confirmDeleteAccount = false },
        )
    }
    if (confirmAccountType) {
        AppConfirmDialog(
            title = stringResource(Res.string.profile_account_type),
            message = stringResource(Res.string.profile_account_type_confirm),
            confirmLabel = stringResource(Res.string.action_confirm),
            onConfirm = {
                confirmAccountType = false
                val accounts = selectableAccounts.filter { it.id in selectedAccountIds }
                if (accounts.isEmpty()) return@AppConfirmDialog
                isSaving = true
                scope.launch {
                    val result = AuthRepository.selectAccountTypes(accounts)
                    isSaving = false
                    result.onSuccess { updated ->
                        currentSession = updated
                        popup = ProfilePopup(
                            title = getString(Res.string.profile_completed_title),
                            message = getString(
                                Res.string.profile_account_saved,
                                updated.profile?.accountTypeLabel
                                    ?: accounts.joinToString(" · ") { it.displayLabel },
                            ),
                        )
                    }.onFailure { error ->
                        currentSession = AuthRepository.currentSession
                        popup = ProfilePopup(
                            title = getString(Res.string.profile_failed),
                            message = error.toUserMessage(getString(Res.string.profile_account_failed)),
                        )
                    }
                }
            },
            onDismiss = { confirmAccountType = false },
        )
    }

    fun refreshProfile() {
        if (!isLoggedIn || isRefreshing) return
        isRefreshing = true
        scope.launch {
            AuthRepository.refreshProfile()
                .onSuccess { updated ->
                    applyUpdatedSession(updated)
                    partnerRequest = AuthRepository.cachedPartnerRequest()
                    subscriptionPremium = PaymentRepository.isPremium(forceRefresh = true)
                        ?: updated.profile?.premium
                    if (updated.profile?.isStudent == true) {
                        StudentRepository.loadMyAcademicPath(forceRefresh = true).onSuccess { path ->
                            academicPath = path
                        }
                    }
                    AuthRepository.loadPartnerRequest(forceRefresh = true).onSuccess { current ->
                        partnerRequest = current
                    }
                }
                .onFailure { error ->
                    popup = ProfilePopup(
                        title = getString(Res.string.profile_refresh_title),
                        message = error.toUserMessage(getString(Res.string.profile_refresh_failed)),
                    )
                }
            isRefreshing = false
        }
    }

    val roleLabel = profile?.accountTypeLabel?.takeIf { it.isNotBlank() && it != "—" }
    val planLabel = if (subscriptionPremium == true || profile?.premium == true) {
        stringResource(Res.string.profile_plan_premium)
    } else {
        stringResource(Res.string.profile_plan_standard)
    }
    val headerSubtitle = if (isLoggedIn) {
        joinMeta(
            roleLabel,
            partnerAccountLabel.takeIf { profile?.isPartner == true },
            planLabel,
        )
    } else {
        stringResource(Res.string.profile_guest_message)
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { refreshProfile() },
        state = pullState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .appHorizontalSafeDrawing(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollVertical)
                .padding(horizontal = AppDimens.ScreenHorizontal)
                .padding(top = AppDimens.Space8)
                .appNavigationBars()
                .padding(bottom = AppDimens.BottomBarHeight + AppDimens.ListBottomExtra),
        ) {
            ProfileHeader(
                profile = profile,
                isLoggedIn = isLoggedIn,
                displayName = if (isLoggedIn) {
                    profile?.fullName?.takeIf { it.isNotBlank() } ?: fallbackName
                } else {
                    stringResource(Res.string.profile_guest_title)
                },
                subtitle = headerSubtitle,
                isPartner = profile?.isPartner == true,
                partnerLabel = partnerAccountLabel,
                onChangePhoto = if (isLoggedIn) pickPhoto else null,
                changePhotoLabel = stringResource(Res.string.action_change_photo),
            )
            Spacer(Modifier.height(AppDimens.Space16))

            if (isLoggedIn) {
                AppCard(contentPadding = PaddingValues(AppDimens.Space8)) {
                    ExpandableProfileRow(
                        title = stringResource(Res.string.profile_details),
                        subtitle = profile?.email.orUnspecified(notSpecified),
                        expanded = detailsOpen,
                        onToggle = { detailsOpen = !detailsOpen },
                        leadingIcon = Icons.Outlined.Person,
                    ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = {
                            if (isEditing) {
                                email = profile?.email.orEmpty()
                                pseudo = profile?.username?.trimStart('@').orEmpty()
                                phone = profile?.phone.orEmpty()
                                city = profile?.city.orEmpty()
                                firstName = profile?.firstName.orEmpty()
                                lastName = profile?.lastName.orEmpty()
                            }
                            isEditing = !isEditing
                        }) {
                            Text(
                                if (isEditing) stringResource(Res.string.action_cancel)
                                else stringResource(Res.string.action_edit),
                            )
                        }
                    }
                    if (profile?.isStudent == true && (academicPath != null || loadingAcademicPath)) {
                        Text(
                            text = stringResource(Res.string.profile_academic_path),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = AppDimens.Space4),
                        )
                        val path = academicPath
                        if (path == null) {
                            SkeletonList(count = 1)
                        } else {
                            ProfileInfoRow(
                                stringResource(Res.string.profile_faculty),
                                path.facultyName.orUnspecified(notSpecified),
                            )
                            ProfileInfoRow(
                                stringResource(Res.string.profile_school),
                                path.etablissementName.orUnspecified(notSpecified),
                            )
                            ProfileInfoRow(
                                stringResource(Res.string.profile_matricule),
                                path.matricule.orUnspecified(notSpecified),
                            )
                        }
                    }
                    if (isEditing) {
                        AuthTextField(value = email, onValueChange = { email = it }, label = stringResource(Res.string.profile_email), keyboardType = KeyboardType.Email)
                        Spacer(Modifier.height(AppDimens.Space8))
                        AuthTextField(value = pseudo, onValueChange = { pseudo = it }, label = stringResource(Res.string.profile_username))
                        Spacer(Modifier.height(AppDimens.Space8))
                        AuthTextField(value = phone, onValueChange = { phone = it }, label = stringResource(Res.string.profile_phone), keyboardType = KeyboardType.Phone)
                        Spacer(Modifier.height(AppDimens.Space8))
                        AuthTextField(value = city, onValueChange = { city = it }, label = stringResource(Res.string.profile_city))
                        Spacer(Modifier.height(AppDimens.Space8))
                        AuthTextField(value = firstName, onValueChange = { firstName = it }, label = stringResource(Res.string.profile_first_name))
                        Spacer(Modifier.height(AppDimens.Space8))
                        AuthTextField(value = lastName, onValueChange = { lastName = it }, label = stringResource(Res.string.profile_last_name))
                        Spacer(Modifier.height(AppDimens.Space12))
                        PrimaryButton(
                            text = stringResource(Res.string.action_save),
                            enabled = !isSaving,
                            onClick = {
                                if (email.isBlank() || firstName.isBlank() || lastName.isBlank() || city.isBlank() || phone.isBlank() || pseudo.isBlank()) {
                                    popup = ProfilePopup(
                                        title = strRequiredTitle,
                                        message = strRequiredMessage,
                                    )
                                    return@PrimaryButton
                                }
                                isSaving = true
                                scope.launch {
                                    val result = AuthRepository.updateProfile(
                                        UserRequestChange(
                                            email = email.trim(),
                                            pseudo = pseudo.trim(),
                                            phone = phone.trim(),
                                            city = city.trim(),
                                            firstName = firstName.trim(),
                                            lastName = lastName.trim(),
                                        )
                                    )
                                    isSaving = false
                                    result.onSuccess { updated ->
                                        currentSession = updated
                                        isEditing = false
                                        popup = ProfilePopup(
                                            title = getString(Res.string.profile_updated_title),
                                            message = getString(Res.string.profile_updated_message),
                                        )
                                    }.onFailure { error ->
                                        popup = ProfilePopup(
                                            title = getString(Res.string.profile_failed),
                                            message = error.toUserMessage(getString(Res.string.profile_update_failed)),
                                        )
                                    }
                                }
                            },
                        )
                    } else {
                        ProfileInfoRow(stringResource(Res.string.profile_email), profile?.email.orUnspecified(notSpecified))
                        ProfileInfoRow(stringResource(Res.string.profile_last_name), profile?.lastName.orUnspecified(notSpecified))
                        ProfileInfoRow(stringResource(Res.string.profile_first_name), profile?.firstName.orUnspecified(notSpecified))
                        ProfileInfoRow(stringResource(Res.string.profile_username), profile?.username?.trimStart('@').orUnspecified(notSpecified))
                        ProfileInfoRow(stringResource(Res.string.profile_phone), profile?.phone.orUnspecified(notSpecified))
                        ProfileInfoRow(stringResource(Res.string.profile_city), profile?.city.orUnspecified(notSpecified))
                        ProfileInfoRow(stringResource(Res.string.profile_full_name), profile?.fullName.orUnspecified(notSpecified))
                        if (profile?.hasAccountType == true) {
                            ProfileInfoRow(
                                stringResource(Res.string.profile_account_type),
                                roleLabel ?: profile.accountTypeLabel.orUnspecified(notSpecified),
                            )
                        }
                    }
                    }
                }

                if (profile?.hasAccountType != true) {
                    Spacer(Modifier.height(AppDimens.Space12))
                    AppCard(contentPadding = PaddingValues(AppDimens.Space8)) {
                        ExpandableProfileRow(
                            title = stringResource(Res.string.profile_account_type),
                            subtitle = stringResource(Res.string.profile_account_type_hint),
                            expanded = accountTypeOpen,
                            onToggle = { accountTypeOpen = !accountTypeOpen },
                            leadingIcon = Icons.Outlined.Badge,
                        ) {
                        if (loadingAccounts && selectableAccounts.isEmpty()) {
                            SkeletonList(count = 1)
                        } else if (selectableAccounts.isNotEmpty()) {
                            AuthChoiceChips(
                                label = stringResource(Res.string.profile_account_type),
                                options = selectableAccounts.map { it.displayLabel },
                                selected = selectableAccounts.filter { it.id in selectedAccountIds }
                                    .map { it.displayLabel }
                                    .toSet(),
                                onToggle = { label ->
                                    val account = selectableAccounts.firstOrNull {
                                        it.displayLabel.equals(label, ignoreCase = true)
                                    } ?: return@AuthChoiceChips
                                    selectedAccountIds = if (account.id in selectedAccountIds) {
                                        selectedAccountIds - account.id
                                    } else {
                                        selectedAccountIds + account.id
                                    }
                                },
                            )
                            Spacer(Modifier.height(AppDimens.Space12))
                            PrimaryButton(
                                text = stringResource(Res.string.action_confirm_account_type),
                                enabled = !isSaving && selectedAccountIds.isNotEmpty(),
                                onClick = { confirmAccountType = true },
                            )
                        }
                        }
                    }
                }

                if (profile?.isStudent == true && !studentProfileDone) {
                    Spacer(Modifier.height(AppDimens.Space16))
                    AppCard {
                        Text(
                            text = stringResource(Res.string.profile_complete_student),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(AppDimens.Space8))
                        Text(
                            text = stringResource(Res.string.profile_complete_student_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(AppDimens.Space12))
                        if (loadingStudentCatalog && promotions.isEmpty()) {
                            SkeletonList(count = 2)
                            Spacer(Modifier.height(AppDimens.Space12))
                        }
                        if (promotions.isNotEmpty()) {
                            Text(stringResource(Res.string.profile_promotion), style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(AppDimens.Space8))
                            OptionChipGrid(
                                options = promotions.map { it.name },
                                selected = selectedPromotionName.ifBlank { promotions.first().name },
                                onSelected = { selectedPromotionName = it },
                            )
                            Spacer(Modifier.height(AppDimens.Space12))
                        }
                        if (etablissements.isNotEmpty()) {
                            Text(stringResource(Res.string.profile_school), style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(AppDimens.Space8))
                            OptionChipGrid(
                                options = etablissements.map { it.name },
                                selected = selectedEtablissementName,
                                onSelected = { selectedEtablissementName = it },
                                collapsedLimit = 5,
                            )
                            Spacer(Modifier.height(AppDimens.Space12))
                        }
                        AuthTextField(
                            value = matricule,
                            onValueChange = { matricule = it },
                            label = stringResource(Res.string.profile_student_id),
                        )
                        Spacer(Modifier.height(AppDimens.Space12))
                        AuthChoiceChips(
                            label = stringResource(Res.string.profile_gender),
                            options = listOf(genderMale, genderFemale),
                            selected = studentGender,
                            onSelected = { studentGender = it },
                        )
                        Spacer(Modifier.height(AppDimens.Space12))
                        PrimaryButton(
                            text = stringResource(Res.string.profile_save_student),
                            enabled = !isSaving && selectedPromotionName.isNotBlank(),
                            onClick = {
                                val promotion = promotions.firstOrNull {
                                    it.name.equals(selectedPromotionName, ignoreCase = true)
                                }
                                if (promotion == null) {
                                    popup = ProfilePopup(
                                        title = strPromotionRequiredTitle,
                                        message = strPromotionRequiredMessage,
                                    )
                                    return@PrimaryButton
                                }
                                val school = etablissements.firstOrNull {
                                    it.name.equals(selectedEtablissementName, ignoreCase = true)
                                }
                                isSaving = true
                                scope.launch {
                                    val result = StudentRepository.completeStudentProfile(
                                        promotionId = promotion.id,
                                        etablissementId = school?.id,
                                        matricule = matricule,
                                        gender = emy.partners.lawapp.data.remote.normalizeAccountGender(studentGender)
                                            ?: "M",
                                    )
                                    isSaving = false
                                    result.onSuccess {
                                        studentProfileDone = true
                                        popup = ProfilePopup(
                                            title = getString(Res.string.profile_student_saved_title),
                                            message = getString(Res.string.profile_student_saved_message),
                                        )
                                    }.onFailure { error ->
                                        popup = ProfilePopup(
                                            title = getString(Res.string.profile_failed),
                                            message = error.toUserMessage(getString(Res.string.profile_student_failed)),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }

                if (profile?.isTeacher == true && !teacherProfileDone) {
                    Spacer(Modifier.height(AppDimens.Space16))
                    AppCard {
                        Text(
                            text = stringResource(Res.string.profile_complete_teacher),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(AppDimens.Space8))
                        Text(
                            text = stringResource(Res.string.profile_complete_teacher_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(AppDimens.Space12))
                        if (loadingTeacherCatalog && teacherTypes.isEmpty()) {
                            SkeletonList(count = 2)
                            Spacer(Modifier.height(AppDimens.Space12))
                        }
                        if (teacherTypes.isNotEmpty()) {
                            Text(stringResource(Res.string.profile_teacher_type), style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(AppDimens.Space8))
                            OptionChipGrid(
                                options = teacherTypes.map { it.name },
                                selected = selectedTeacherTypeName.ifBlank { teacherTypes.first().name },
                                onSelected = { selectedTeacherTypeName = it },
                            )
                            Spacer(Modifier.height(AppDimens.Space12))
                        }
                        if (etablissements.isNotEmpty()) {
                            Text(stringResource(Res.string.profile_school), style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(AppDimens.Space8))
                            OptionChipGrid(
                                options = etablissements.map { it.name },
                                selected = teacherEtablissementName,
                                onSelected = { teacherEtablissementName = it },
                                collapsedLimit = 5,
                            )
                            Spacer(Modifier.height(AppDimens.Space12))
                        }
                        AuthTextField(
                            value = teacherDepartement,
                            onValueChange = { teacherDepartement = it },
                            label = stringResource(Res.string.profile_department),
                        )
                        Spacer(Modifier.height(AppDimens.Space12))
                        AuthTextField(
                            value = teacherJustificatif,
                            onValueChange = { teacherJustificatif = it },
                            label = stringResource(Res.string.profile_justificatif),
                        )
                        Spacer(Modifier.height(AppDimens.Space12))
                        AuthChoiceChips(
                            label = stringResource(Res.string.profile_gender),
                            options = listOf(genderMale, genderFemale),
                            selected = teacherGender,
                            onSelected = { teacherGender = it },
                        )
                        Spacer(Modifier.height(AppDimens.Space12))
                        PrimaryButton(
                            text = stringResource(Res.string.profile_save_teacher),
                            enabled = !isSaving && (teacherTypes.isEmpty() || selectedTeacherTypeName.isNotBlank()),
                            onClick = {
                                val type = teacherTypes.firstOrNull {
                                    it.name.equals(selectedTeacherTypeName, ignoreCase = true)
                                } ?: teacherTypes.firstOrNull()
                                if (type == null) {
                                    popup = ProfilePopup(
                                        title = strTeacherTypeRequiredTitle,
                                        message = strTeacherTypeRequiredMessage,
                                    )
                                    return@PrimaryButton
                                }
                                val school = etablissements.firstOrNull {
                                    it.name.equals(teacherEtablissementName, ignoreCase = true)
                                }
                                isSaving = true
                                scope.launch {
                                    val result = TeacherRepository.completeTeacherProfile(
                                        typeTeacherId = type.id,
                                        departement = teacherDepartement,
                                        justificatif = teacherJustificatif,
                                        gender = emy.partners.lawapp.data.remote.normalizeAccountGender(teacherGender)
                                            ?: "M",
                                        etablissementId = school?.id,
                                    )
                                    isSaving = false
                                    result.onSuccess {
                                        teacherProfileDone = true
                                        popup = ProfilePopup(
                                            title = getString(Res.string.profile_teacher_saved_title),
                                            message = getString(Res.string.profile_teacher_saved_message),
                                        )
                                    }.onFailure { error ->
                                        popup = ProfilePopup(
                                            title = getString(Res.string.profile_failed),
                                            message = error.toUserMessage(getString(Res.string.profile_teacher_failed)),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }

                if (profile?.isPartner != true) {
                    Spacer(Modifier.height(AppDimens.Space8))
                    PartnerRequestCta(
                        request = partnerRequest,
                        onClick = onOpenPartnerRequest,
                    )
                }
                Spacer(Modifier.height(AppDimens.Space12))
                ProfileSettingsCard(
                    onOpenSecurityEngagement = onOpenSecurityEngagement,
                )

                Spacer(Modifier.height(AppDimens.Space16))
                DestructiveOutlinedButton(
                    text = stringResource(Res.string.action_sign_out),
                    onClick = { confirmLogout = true },
                )
                Spacer(Modifier.height(AppDimens.Space8))
                DestructiveOutlinedButton(
                    text = stringResource(Res.string.action_delete_account),
                    onClick = { confirmDeleteAccount = true },
                )
            } else {
                AppCard {
                    Text(
                        text = stringResource(Res.string.profile_guest_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(AppDimens.Space8))
                    Text(
                        text = stringResource(Res.string.profile_guest_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(AppDimens.Space12))
                    PrimaryButton(
                        text = stringResource(Res.string.action_sign_in),
                        onClick = onConnectClick,
                    )
                }
                Spacer(Modifier.height(AppDimens.Space12))
                ProfileSettingsCard(
                    onOpenSecurityEngagement = onOpenSecurityEngagement,
                )
            }
        }
    }
}

@Composable
private fun ProfileHeader(
    profile: AuthUserProfile?,
    isLoggedIn: Boolean,
    displayName: String,
    subtitle: String,
    isPartner: Boolean = false,
    partnerLabel: String = "",
    onChangePhoto: (() -> Unit)?,
    changePhotoLabel: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppDimens.Radius16))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF2563EB), Color(0xFF114884), Color(0xFF08092B)),
                ),
            )
            .padding(AppDimens.Space16),
    ) {
        Box {
            ProfilePhotoAvatar(
                uri = profile?.resolvedAvatarUri,
                initials = if (isLoggedIn) profileInitials(profile) else "LA",
                size = AppDimens.AvatarSize,
                modifier = if (onChangePhoto != null) {
                    Modifier.clickable(onClick = onChangePhoto)
                } else {
                    Modifier
                },
            )
            if (onChangePhoto != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(AppDimens.MinTouch / 2)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onChangePhoto),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "+",
                        color = Color(0xFF114884),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
            )
            if (isPartner) {
                Spacer(Modifier.height(AppDimens.Space8))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppDimens.Radius12))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space4),
                ) {
                    Box(
                        modifier = Modifier
                            .size(AppDimens.StatusDot)
                            .clip(CircleShape)
                            .background(Color(0xFF3B82F6)),
                    )
                    Icon(
                        imageVector = Icons.Outlined.Handshake,
                        contentDescription = partnerLabel,
                        tint = Color(0xFF93C5FD),
                        modifier = Modifier.size(AppDimens.IconSizeSmall),
                    )
                    Text(
                        text = partnerLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
            if (onChangePhoto != null) {
                Spacer(Modifier.height(AppDimens.Space4))
                Text(
                    text = changePhotoLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.clickable(onClick = onChangePhoto),
                )
            }
        }
    }
}

@Composable
private fun ProfileSettingsCard(
    onOpenSecurityEngagement: () -> Unit,
) {
    val ui = LocalAppUiController.current
    val darkLabel = stringResource(Res.string.profile_theme_dark)
    val lightLabel = stringResource(Res.string.profile_theme_light)
    val frenchLabel = stringResource(Res.string.profile_language_french)
    val englishLabel = stringResource(Res.string.profile_language_english)
    AppCard(contentPadding = PaddingValues(AppDimens.Space8)) {
        Text(
            text = stringResource(Res.string.profile_settings),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space8),
        )
        CompactSettingsSwitch(
            icon = if (ui.settings.darkMode) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
            title = stringResource(Res.string.profile_theme),
            subtitle = if (ui.settings.darkMode) darkLabel else lightLabel,
            checked = ui.settings.darkMode,
            onCheckedChange = { enabled ->
                ui.updateSettings(ui.settings.copy(darkMode = enabled))
            },
        )
        CompactSettingsSwitch(
            icon = Icons.Outlined.Language,
            title = stringResource(Res.string.profile_language),
            subtitle = if (ui.settings.language == AppLanguage.English) englishLabel else frenchLabel,
            checked = ui.settings.language == AppLanguage.English,
            onCheckedChange = { enabled ->
                ui.updateSettings(
                    ui.settings.copy(
                        language = if (enabled) AppLanguage.English else AppLanguage.French,
                    ),
                )
            },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12),
        ) {
            SettingsGlyphIcon(Icons.Outlined.PlayCircle)
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.profile_video_background),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(AppDimens.Space4))
                Text(
                    text = if (ui.settings.playVideoInBackground) {
                        stringResource(Res.string.profile_video_background_on)
                    } else {
                        stringResource(Res.string.profile_video_background_off)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = ui.settings.playVideoInBackground,
                onCheckedChange = { enabled ->
                    ui.updateSettings(ui.settings.copy(playVideoInBackground = enabled))
                },
                modifier = Modifier.scale(0.72f),
                colors = SwitchDefaults.colors(
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
        ListRow(
            title = stringResource(Res.string.profile_security),
            leading = { SettingsGlyphIcon(Icons.Outlined.Shield) },
            trailing = { Chevron() },
            onClick = onOpenSecurityEngagement,
        )
    }
}

@Composable
private fun ExpandableProfileRow(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AppDimens.Radius12))
                .clickable(onClick = onToggle)
                .padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12),
        ) {
            if (leadingIcon != null) {
                SettingsGlyphIcon(leadingIcon)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(AppDimens.Space4))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
            Icon(
                imageVector = if (expanded) {
                    Icons.Outlined.ExpandMore
                } else {
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(AppDimens.IconSize),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppDimens.Space8, vertical = AppDimens.Space4),
                content = content,
            )
        }
    }
}

@Composable
private fun SettingsGlyphIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        modifier = Modifier
            .size(AppDimens.StatusIcon)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(AppDimens.IconSizeSmall),
        )
    }
}

@Composable
private fun CompactSettingsSwitch(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(14.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.scale(0.72f),
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionChipGrid(
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    collapsedLimit: Int? = null,
) {
    var expanded by remember(options) { mutableStateOf(false) }
    val limit = collapsedLimit?.takeIf { it > 0 }
    val visibleOptions = if (limit != null && !expanded && options.size > limit) {
        options.take(limit)
    } else {
        options
    }
    val canToggle = limit != null && options.size > limit

    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Space8)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Space8),
        ) {
            visibleOptions.forEach { option ->
                val isSelected = option.equals(selected, ignoreCase = true)
                Text(
                    text = option,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppDimens.Radius12))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { onSelected(option) }
                        .padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space8),
                )
            }
        }
        if (canToggle) {
            Text(
                text = if (expanded) {
                    stringResource(Res.string.action_see_less)
                } else {
                    stringResource(Res.string.profile_see_more_count, options.size - (limit ?: 0))
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { expanded = !expanded }
                    .padding(vertical = AppDimens.Space4),
            )
        }
    }
}

@Composable
private fun ProfileInfoRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppDimens.Space8),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PartnerRequestCta(
    request: PartnerRequestDto?,
    onClick: () -> Unit,
) {
    val pending = request?.isPending == true
    val label = when {
        pending -> stringResource(Res.string.partner_request_pending)
        request?.isRejected == true -> stringResource(Res.string.partner_request_new)
        else -> stringResource(Res.string.partner_become)
    }
    TextButton(
        onClick = onClick,
        enabled = !pending,
        contentPadding = PaddingValues(horizontal = AppDimens.Space8, vertical = AppDimens.Space4),
    ) {
        Icon(
            imageVector = Icons.Outlined.Handshake,
            contentDescription = null,
            modifier = Modifier.size(AppDimens.IconSizeSmall),
            tint = if (pending) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
        )
        Spacer(Modifier.size(AppDimens.Space8))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (pending) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
        )
    }
}

private fun profileInitials(profile: AuthUserProfile?): String {
    val prenom = profile?.firstName?.trim()?.firstOrNull()?.uppercaseChar()
    val nom = profile?.lastName?.trim()?.firstOrNull()?.uppercaseChar()
    val username = profile?.username?.trim()?.trimStart('@').orEmpty()
    return when {
        prenom != null && nom != null -> "$prenom$nom"
        prenom != null -> "$prenom"
        username.isNotBlank() -> username.take(2).uppercase()
        else -> "LA"
    }
}

private fun String?.orUnspecified(fallback: String): String = this?.takeIf { it.isNotBlank() } ?: fallback

@Composable
@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Profil clair")
fun ProfilPreview() {
    LawAppPreview { ProfilBuild() }
}

@Composable
@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Profil sombre")
fun ProfilPreviewDark() {
    LawAppPreview(dark = true) { ProfilBuild() }
}
