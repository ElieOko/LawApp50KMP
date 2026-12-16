package emy.partners.lawapp.presentation.pages.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import emy.partners.lawapp.PlatformVideoPlayer
import emy.partners.lawapp.data.local.AppLanguage
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.contenu.ContenuRepository
import emy.partners.lawapp.data.remote.contenu.SCOPE_FREE_ID
import emy.partners.lawapp.data.remote.contenu.SCOPE_PREMIUM_ID
import emy.partners.lawapp.data.remote.contenu.TypeContenuDto
import emy.partners.lawapp.data.remote.document.DeviseDto
import emy.partners.lawapp.data.remote.document.DocumentRepository
import emy.partners.lawapp.data.remote.document.TypeDocumentDto
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.domain.models.ContentAttachment
import emy.partners.lawapp.domain.models.ContentDestination
import emy.partners.lawapp.domain.models.UserGeneratedContentDraft
import emy.partners.lawapp.presentation.components.basics.PickedFile
import emy.partners.lawapp.presentation.components.basics.rememberFilePickerLauncher
import emy.partners.lawapp.presentation.pages.auth.AuthChoiceChips
import emy.partners.lawapp.presentation.pages.auth.AuthMessageDialog
import emy.partners.lawapp.presentation.pages.auth.AuthTextField
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.FieldError
import emy.partners.lawapp.presentation.ui.components.PrimaryButton
import emy.partners.lawapp.presentation.ui.components.appFilterChipBorder
import emy.partners.lawapp.presentation.ui.components.appFilterChipColors
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_add_media
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.action_change_media
import lawapp.shared.generated.resources.action_publish
import lawapp.shared.generated.resources.action_remove_media
import lawapp.shared.generated.resources.close
import lawapp.shared.generated.resources.discovery
import lawapp.shared.generated.resources.house
import lawapp.shared.generated.resources.ic_add_media
import lawapp.shared.generated.resources.ic_change_media
import lawapp.shared.generated.resources.publish_access
import lawapp.shared.generated.resources.publish_author_me
import lawapp.shared.generated.resources.publish_error_description
import lawapp.shared.generated.resources.publish_error_media
import lawapp.shared.generated.resources.publish_error_title
import lawapp.shared.generated.resources.publish_error_type_contenu
import lawapp.shared.generated.resources.publish_failed
import lawapp.shared.generated.resources.publish_field_description
import lawapp.shared.generated.resources.publish_field_title
import lawapp.shared.generated.resources.publish_field_type_contenu
import lawapp.shared.generated.resources.publish_type_contenu_empty
import lawapp.shared.generated.resources.publish_type_contenu_loading
import lawapp.shared.generated.resources.publish_type_contenu_placeholder
import lawapp.shared.generated.resources.publish_free
import lawapp.shared.generated.resources.publish_in
import lawapp.shared.generated.resources.publish_in_quiz
import lawapp.shared.generated.resources.publish_quiz_cta
import lawapp.shared.generated.resources.publish_quiz_hint
import lawapp.shared.generated.resources.publish_login_required_message
import lawapp.shared.generated.resources.publish_login_required_title
import lawapp.shared.generated.resources.publish_premium
import lawapp.shared.generated.resources.publish_progress
import lawapp.shared.generated.resources.publish_success_message
import lawapp.shared.generated.resources.publish_success_title
import lawapp.shared.generated.resources.publish_title
import lawapp.shared.generated.resources.publish_add_background
import lawapp.shared.generated.resources.publish_add_pdf
import lawapp.shared.generated.resources.publish_error_devise
import lawapp.shared.generated.resources.publish_error_file_explore
import lawapp.shared.generated.resources.publish_error_price
import lawapp.shared.generated.resources.publish_error_type_document
import lawapp.shared.generated.resources.publish_explore_hint
import lawapp.shared.generated.resources.publish_field_background
import lawapp.shared.generated.resources.publish_field_devise
import lawapp.shared.generated.resources.publish_field_price
import lawapp.shared.generated.resources.publish_field_type_document
import lawapp.shared.generated.resources.publish_success_explore
import lawapp.shared.generated.resources.publish_interactive
import lawapp.shared.generated.resources.publish_interactive_hint
import lawapp.shared.generated.resources.publish_show_price
import lawapp.shared.generated.resources.publish_show_price_hint
import lawapp.shared.generated.resources.action_ok
import lawapp.shared.generated.resources.partner_become
import lawapp.shared.generated.resources.partner_required_message
import lawapp.shared.generated.resources.partner_required_pending_message
import lawapp.shared.generated.resources.partner_request_pending_title
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private data class PublishPopup(
    val title: String,
    val message: String,
    val success: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContentCreatePage(
    modifier: Modifier = Modifier,
    initialDestination: ContentDestination = ContentDestination.Home,
    onBack: () -> Unit = {},
    onRequestPartnership: () -> Unit = {},
    onCreateQuiz: () -> Unit = {},
    onPublish: (UserGeneratedContentDraft) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var session by remember { mutableStateOf(AuthRepository.currentSession) }
    var partnerRequest by remember { mutableStateOf(AuthRepository.cachedPartnerRequest()) }
    LaunchedEffect(Unit) {
        if (!AuthRepository.liveAccessToken().isNullOrBlank()) {
            AuthRepository.refreshProfile().onSuccess { current ->
                session = current
            }
            session = AuthRepository.currentSession
            AuthRepository.loadPartnerRequest(forceRefresh = true).onSuccess { current ->
                partnerRequest = current
            }
        }
    }
    val authorMe = stringResource(Res.string.publish_author_me)
    val authorName = remember(session, authorMe) {
        session?.profile?.let { profile ->
            listOfNotNull(
                profile.firstName?.takeIf { it.isNotBlank() },
                profile.lastName?.takeIf { it.isNotBlank() },
            ).joinToString(" ").ifBlank {
                profile.username?.trimStart('@').orEmpty()
            }
        }.orEmpty().ifBlank { authorMe }
    }

    var destination by remember { mutableStateOf(initialDestination) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedFile by remember { mutableStateOf<PickedFile?>(null) }
    var backgroundFile by remember { mutableStateOf<PickedFile?>(null) }
    var documentTypes by remember { mutableStateOf(DocumentRepository.cachedTypes()) }
    var devises by remember { mutableStateOf(DocumentRepository.cachedDevises()) }
    var selectedTypeId by remember { mutableStateOf<Long?>(documentTypes.firstOrNull()?.id) }
    var contenuTypes by remember { mutableStateOf(ContenuRepository.cachedTypeContenus()) }
    var selectedContenuTypeId by remember { mutableStateOf<Long?>(contenuTypes.firstOrNull()?.id) }
    var contenuTypesLoading by remember { mutableStateOf(contenuTypes.isEmpty()) }
    var selectedDeviseId by remember { mutableStateOf<Long?>(devises.firstOrNull()?.id) }
    var priceText by remember { mutableStateOf("") }
    var isInteractive by remember { mutableStateOf(false) }
    var isView by remember { mutableStateOf(false) }
    var isPublishing by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf<PublishPopup?>(null) }
    var submitted by remember { mutableStateOf(false) }

    val freeLabel = stringResource(Res.string.publish_free)
    val premiumLabel = stringResource(Res.string.publish_premium)
    var scopeLabel by remember { mutableStateOf(freeLabel) }
    val homeLabel = stringResource(Res.string.house)
    val exploreLabel = stringResource(Res.string.discovery)
    val quizLabel = stringResource(Res.string.publish_in_quiz)
    val canCreateQuiz = session?.profile?.canCreateQuizzes == true
    val mediaError = stringResource(Res.string.publish_error_media)
    val exploreFileError = stringResource(Res.string.publish_error_file_explore)
    val titleError = stringResource(Res.string.publish_error_title)
    val descriptionError = stringResource(Res.string.publish_error_description)
    val typeError = stringResource(Res.string.publish_error_type_document)
    val contenuTypeError = stringResource(Res.string.publish_error_type_contenu)
    val priceError = stringResource(Res.string.publish_error_price)
    val deviseError = stringResource(Res.string.publish_error_devise)
    val exploreHint = stringResource(Res.string.publish_explore_hint)
    val isExplore = destination == ContentDestination.Explore
    val isPremium = scopeLabel == premiumLabel

    var freeScopeId by remember { mutableStateOf(SCOPE_FREE_ID) }
    var premiumScopeId by remember { mutableStateOf(SCOPE_PREMIUM_ID) }
    LaunchedEffect(Unit) {
        ContenuRepository.loadScopes().onSuccess { scopes ->
            scopes.firstOrNull { scope ->
                val name = scope.name.orEmpty()
                name.contains("prem", ignoreCase = true) || name.contains("pay", ignoreCase = true)
            }?.id?.let { premiumScopeId = it }
            scopes.firstOrNull { scope ->
                val name = scope.name.orEmpty()
                name.contains("free", ignoreCase = true) ||
                    name.contains("grat", ignoreCase = true) ||
                    name.contains("public", ignoreCase = true)
            }?.id?.let { freeScopeId = it }
        }
        ContenuRepository.loadTypeContenus().onSuccess { loaded ->
            contenuTypes = loaded
            if (selectedContenuTypeId == null) selectedContenuTypeId = loaded.firstOrNull()?.id
        }
        contenuTypesLoading = false
    }
    LaunchedEffect(isExplore) {
        if (!isExplore) return@LaunchedEffect
        DocumentRepository.loadTypes().onSuccess { loaded ->
            documentTypes = loaded
            if (selectedTypeId == null) selectedTypeId = loaded.firstOrNull()?.id
        }
        DocumentRepository.loadDevises().onSuccess { loaded ->
            devises = loaded
            if (selectedDeviseId == null) selectedDeviseId = loaded.firstOrNull()?.id
        }
    }
    val scopeId = if (isPremium) premiumScopeId else freeScopeId
    val parsedPrice = priceText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val exploreFileReady = selectedFile != null && (selectedFile?.isPdfLike() == true || selectedFile?.isImageLike() == true)
    val canPublish = title.isNotBlank() &&
        description.isNotBlank() &&
        !isPublishing &&
        if (isExplore) {
            exploreFileReady &&
                selectedTypeId != null &&
                (!isView || !isPremium || (parsedPrice > 0L && selectedDeviseId != null))
        } else {
            selectedFile != null && selectedContenuTypeId != null
        }
    val showTitleError = submitted && title.isBlank()
    val showDescriptionError = submitted && description.isBlank()
    val showMediaError = submitted && if (isExplore) !exploreFileReady else selectedFile == null
    val showContenuTypeError = submitted && !isExplore && selectedContenuTypeId == null
    val showTypeError = submitted && isExplore && selectedTypeId == null
    val showPriceError = submitted && isExplore && isView && isPremium && parsedPrice <= 0L
    val showDeviseError = submitted && isExplore && isView && isPremium && selectedDeviseId == null

    val pickMedia = rememberFilePickerLauncher(
        mimeTypes = if (isExplore) {
            listOf("application/pdf", "image/*")
        } else {
            listOf("image/*", "video/*")
        },
    ) { files ->
        val media = if (isExplore) {
            files.firstOrNull { it.isPdfLike() || it.isImageLike() }
        } else {
            files.firstOrNull { it.isImageLike() || it.isVideoLike() }
        } ?: files.firstOrNull()
        selectedFile = media
    }
    val pickBackground = rememberFilePickerLauncher(
        mimeTypes = listOf("image/*"),
    ) { files ->
        backgroundFile = files.firstOrNull { it.isImageLike() } ?: files.firstOrNull()
    }

    val liveSession = session
    if (liveSession != null && liveSession.profile?.canPublishContent != true) {
        val pendingRequest = partnerRequest?.isPending == true
        AuthMessageDialog(
            title = stringResource(
                if (pendingRequest) {
                    Res.string.partner_request_pending_title
                } else {
                    Res.string.partner_become
                }
            ),
            message = stringResource(
                if (pendingRequest) {
                    Res.string.partner_required_pending_message
                } else {
                    Res.string.partner_required_message
                }
            ),
            confirmLabel = stringResource(Res.string.action_ok),
            onConfirm = if (pendingRequest) onBack else onRequestPartnership,
            onDismiss = onBack,
            compact = true,
        )
    }
    popup?.let { dialog ->
        AuthMessageDialog(
            title = dialog.title,
            message = dialog.message,
            onConfirm = {
                val wasSuccess = dialog.success
                val draftTitle = title
                val draftDescription = description
                val draftFile = selectedFile
                val draftDestination = destination
                popup = null
                if (wasSuccess) {
                    onPublish(
                        UserGeneratedContentDraft(
                            destination = draftDestination,
                            title = draftTitle.trim(),
                            description = draftDescription.trim(),
                            author = authorName,
                            attachment = draftFile?.toAttachment(),
                        )
                    )
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.publish_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(AppDimens.MinTouch),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                windowInsets = WindowInsets.statusBars,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = AppDimens.ScreenHorizontal, vertical = AppDimens.Space12),
            ) {
                if (isPublishing) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AppDimens.ProgressHeight)
                            .clip(RoundedCornerShape(AppDimens.Radius12)),
                    )
                    Spacer(Modifier.height(AppDimens.Space8))
                    Text(
                        text = stringResource(Res.string.publish_progress),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(AppDimens.Space8))
                }
                PrimaryButton(
                    text = stringResource(Res.string.action_publish),
                    onClick = {
                        submitted = true
                        val currentSession = AuthRepository.currentSession
                        val userId = currentSession?.profile?.userId
                        val media = selectedFile
                        if (currentSession == null || userId == null || AuthRepository.liveAccessToken().isNullOrBlank()) {
                            scope.launch {
                                popup = PublishPopup(
                                    title = getString(Res.string.publish_login_required_title),
                                    message = getString(Res.string.publish_login_required_message),
                                )
                            }
                            return@PrimaryButton
                        }
                        if (!canPublish) return@PrimaryButton
                        isPublishing = true
                        scope.launch {
                            val result = if (isExplore) {
                                val typeId = selectedTypeId
                                if (typeId == null) {
                                    Result.failure(IllegalStateException(getString(Res.string.publish_error_type_document)))
                                } else {
                                    DocumentRepository.publishDocument(
                                        title = title,
                                        description = description,
                                        typeDocumentId = typeId,
                                        price = if (isView && isPremium) parsedPrice else 0L,
                                        deviseId = if (isView) selectedDeviseId else null,
                                        fileName = media!!.name,
                                        fileMimeType = media.mimeType,
                                        fileUri = media.uri,
                                        backgroundFileName = backgroundFile?.name,
                                        backgroundMimeType = backgroundFile?.mimeType,
                                        backgroundUri = backgroundFile?.uri,
                                        view = isView,
                                    ).map { }
                                }
                            } else {
                                val typeId = selectedContenuTypeId
                                if (typeId == null) {
                                    Result.failure(IllegalStateException(getString(Res.string.publish_error_type_contenu)))
                                } else {
                                    ContenuRepository.publishContenu(
                                        title = title,
                                        description = description,
                                        scopeId = scopeId,
                                        typeContenuId = typeId,
                                        fileName = media!!.name,
                                        fileMimeType = media.mimeType,
                                        fileUri = media.uri,
                                        interactive = isInteractive,
                                    )
                                }
                            }
                            result.onSuccess {
                                popup = PublishPopup(
                                    title = getString(Res.string.publish_success_title),
                                    message = getString(
                                        if (isExplore) {
                                            Res.string.publish_success_explore
                                        } else {
                                            Res.string.publish_success_message
                                        }
                                    ),
                                    success = true,
                                )
                            }.onFailure { error ->
                                popup = PublishPopup(
                                    title = getString(Res.string.publish_title),
                                    message = error.toUserMessage(getString(Res.string.publish_failed)),
                                )
                            }
                            isPublishing = false
                        }
                    },
                    enabled = !isPublishing,
                    visuallyEnabled = canPublish,
                    loading = isPublishing,
                )
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .appHorizontalSafeDrawing()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.ScreenHorizontal)
                .padding(top = AppDimens.Space4, bottom = AppDimens.Space8),
        ) {
            AppCard(contentPadding = PaddingValues(AppDimens.Space8)) {
                MediaDropzone(
                    file = selectedFile,
                    hint = if (isExplore) {
                        stringResource(Res.string.publish_add_pdf)
                    } else {
                        stringResource(Res.string.action_add_media)
                    },
                    error = if (showMediaError) {
                        if (isExplore) exploreFileError else mediaError
                    } else {
                        null
                    },
                    onPick = pickMedia,
                    onRemove = { selectedFile = null },
                )
                if (isExplore) {
                    Spacer(Modifier.height(AppDimens.Space8))
                    Text(
                        text = exploreHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(AppDimens.Space8))
                AuthTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(Res.string.publish_field_title),
                )
                if (showTitleError) FieldError(titleError)
                if (!isExplore) {
                    Spacer(Modifier.height(AppDimens.Space8))
                    TypeContenuDropdown(
                        types = contenuTypes,
                        selectedId = selectedContenuTypeId,
                        onSelected = { selectedContenuTypeId = it },
                        isError = showContenuTypeError,
                        loading = contenuTypesLoading,
                    )
                    if (showContenuTypeError) FieldError(contenuTypeError)
                }
                Spacer(Modifier.height(AppDimens.Space8))
                PublishMultilineField(
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(Res.string.publish_field_description),
                    isError = showDescriptionError,
                )
                if (showDescriptionError) FieldError(descriptionError)
            }
            Spacer(Modifier.height(AppDimens.Space8))
            AppCard(contentPadding = PaddingValues(AppDimens.Space8)) {
                AuthChoiceChips(
                    label = stringResource(Res.string.publish_in),
                    options = if (canCreateQuiz) {
                        listOf(homeLabel, exploreLabel, quizLabel)
                    } else {
                        listOf(homeLabel, exploreLabel)
                    },
                    selected = if (destination == ContentDestination.Home) homeLabel else exploreLabel,
                    onSelected = {
                        if (it == quizLabel) {
                            onCreateQuiz()
                            return@AuthChoiceChips
                        }
                        destination = if (it == exploreLabel) {
                            ContentDestination.Explore
                        } else {
                            ContentDestination.Home
                        }
                        if (destination == ContentDestination.Explore && selectedFile?.isVideoLike() == true) {
                            selectedFile = null
                        }
                    },
                )
                if (canCreateQuiz) {
                    Spacer(Modifier.height(AppDimens.Space8))
                    Text(
                        text = stringResource(Res.string.publish_quiz_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(AppDimens.Space8))
                    PrimaryButton(
                        text = stringResource(Res.string.publish_quiz_cta),
                        onClick = onCreateQuiz,
                    )
                }
                Spacer(Modifier.height(AppDimens.Space8))
                AuthChoiceChips(
                    label = stringResource(Res.string.publish_access),
                    options = listOf(freeLabel, premiumLabel),
                    selected = scopeLabel.ifBlank { freeLabel },
                    onSelected = { scopeLabel = it },
                )
                if (!isExplore) {
                    Spacer(Modifier.height(AppDimens.Space8))
                    PublishFlagRow(
                        checked = isInteractive,
                        onCheckedChange = { isInteractive = it },
                        title = stringResource(Res.string.publish_interactive),
                        subtitle = stringResource(Res.string.publish_interactive_hint),
                    )
                }
                if (isExplore) {
                    Spacer(Modifier.height(AppDimens.Space8))
                    ExploreDocumentFields(
                        types = documentTypes,
                        selectedTypeId = selectedTypeId,
                        onTypeSelected = { selectedTypeId = it },
                        showTypeError = showTypeError,
                        typeError = typeError,
                        backgroundFile = backgroundFile,
                        onPickBackground = pickBackground,
                        onRemoveBackground = { backgroundFile = null },
                        isView = isView,
                        onViewChange = { isView = it },
                        isPremium = isPremium,
                        priceText = priceText,
                        onPriceChange = { value -> priceText = value.filter { char -> char.isDigit() } },
                        showPriceError = showPriceError,
                        priceError = priceError,
                        devises = devises,
                        selectedDeviseId = selectedDeviseId,
                        onDeviseSelected = { selectedDeviseId = it },
                        showDeviseError = showDeviseError,
                        deviseError = deviseError,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeContenuDropdown(
    types: List<TypeContenuDto>,
    selectedId: Long?,
    onSelected: (Long) -> Unit,
    isError: Boolean,
    loading: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = types.firstOrNull { it.id == selectedId }
    val canOpen = !loading && types.isNotEmpty()
    val english = LocalAppUiController.current.settings.language == AppLanguage.English
    val displayValue = when {
        loading -> stringResource(Res.string.publish_type_contenu_loading)
        selected != null -> selected.displayLabel(english)
        else -> ""
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        errorBorderColor = MaterialTheme.colorScheme.error,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ExposedDropdownMenuBox(
        expanded = expanded && canOpen,
        onExpandedChange = { next ->
            if (canOpen) expanded = next
        },
    ) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            enabled = !loading,
            singleLine = true,
            label = { Text(stringResource(Res.string.publish_field_type_contenu)) },
            placeholder = { Text(stringResource(Res.string.publish_type_contenu_placeholder)) },
            trailingIcon = {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(AppDimens.Space16),
                        strokeWidth = AppDimens.ProgressHeight,
                    )
                } else {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && canOpen)
                }
            },
            isError = isError,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(
                    type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                    enabled = canOpen,
                ),
            shape = RoundedCornerShape(AppDimens.Radius16),
            colors = fieldColors,
        )
        ExposedDropdownMenu(
            expanded = expanded && canOpen,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = AppDimens.Space16 * 18),
        ) {
            if (types.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.publish_type_contenu_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = { expanded = false },
                    enabled = false,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            } else {
                types.forEach { type ->
                    val id = type.id ?: return@forEach
                    val isSelected = id == selectedId
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = type.displayLabel(english),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        },
                        onClick = {
                            onSelected(id)
                            expanded = false
                        },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            null
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ExploreDocumentFields(
    types: List<TypeDocumentDto>,
    selectedTypeId: Long?,
    onTypeSelected: (Long) -> Unit,
    showTypeError: Boolean,
    typeError: String,
    backgroundFile: PickedFile?,
    onPickBackground: () -> Unit,
    onRemoveBackground: () -> Unit,
    isView: Boolean,
    onViewChange: (Boolean) -> Unit,
    isPremium: Boolean,
    priceText: String,
    onPriceChange: (String) -> Unit,
    showPriceError: Boolean,
    priceError: String,
    devises: List<DeviseDto>,
    selectedDeviseId: Long?,
    onDeviseSelected: (Long) -> Unit,
    showDeviseError: Boolean,
    deviseError: String,
) {
    Text(
        text = stringResource(Res.string.publish_field_type_document),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(AppDimens.Space8))
    if (types.isEmpty()) {
        Text(
            text = typeError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Space8),
        ) {
            types.forEach { type ->
                val id = type.id ?: return@forEach
                val selected = id == selectedTypeId
                FilterChip(
                    selected = selected,
                    onClick = { onTypeSelected(id) },
                    label = { Text(type.titre.orEmpty()) },
                    border = appFilterChipBorder(selected),
                    colors = appFilterChipColors(),
                )
            }
        }
    }
    if (showTypeError) FieldError(typeError)
    Spacer(Modifier.height(AppDimens.Space8))
    Text(
        text = stringResource(Res.string.publish_field_background),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(AppDimens.Space8))
    MediaDropzone(
        file = backgroundFile,
        hint = stringResource(Res.string.publish_add_background),
        error = null,
        onPick = onPickBackground,
        onRemove = onRemoveBackground,
    )
    Spacer(Modifier.height(AppDimens.Space8))
    PublishFlagRow(
        checked = isView,
        onCheckedChange = onViewChange,
        title = stringResource(Res.string.publish_show_price),
        subtitle = stringResource(Res.string.publish_show_price_hint),
    )
    if (isView) {
        Spacer(Modifier.height(AppDimens.Space8))
        AuthTextField(
            value = priceText,
            onValueChange = onPriceChange,
            label = stringResource(Res.string.publish_field_price),
            keyboardType = KeyboardType.Number,
        )
        if (showPriceError) FieldError(priceError)
        Spacer(Modifier.height(AppDimens.Space8))
        Text(
            text = stringResource(Res.string.publish_field_devise),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(AppDimens.Space8))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Space8),
        ) {
            devises.forEach { devise ->
                val id = devise.id ?: return@forEach
                val label = listOfNotNull(devise.code, devise.name?.takeIf { it != devise.code })
                    .joinToString(" · ")
                FilterChip(
                    selected = id == selectedDeviseId,
                    onClick = { onDeviseSelected(id) },
                    label = { Text(label) },
                    border = appFilterChipBorder(id == selectedDeviseId),
                    colors = appFilterChipColors(),
                )
            }
        }
        if (showDeviseError) FieldError(deviseError)
    }
}

@Composable
private fun MediaDropzone(
    file: PickedFile?,
    hint: String = stringResource(Res.string.action_add_media),
    error: String?,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val borderColor = if (error != null) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.outline
    }
    val shape = RoundedCornerShape(AppDimens.Radius16)
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .clip(shape)
                .clickable(role = Role.Button, onClick = onPick)
                .drawBehind {
                    val stroke = Stroke(
                        width = AppDimens.StrokeWidth.toPx() * 2,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(AppDimens.DashOn.toPx(), AppDimens.DashOff.toPx()),
                        ),
                    )
                    drawRoundRect(
                        color = borderColor,
                        style = stroke,
                        cornerRadius = CornerRadius(AppDimens.Radius16.toPx()),
                    )
                }
                .padding(AppDimens.Space8),
            contentAlignment = Alignment.Center,
        ) {
            if (file == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_add_media),
                        contentDescription = stringResource(Res.string.action_add_media),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(AppDimens.IconSize),
                    )
                    Spacer(Modifier.height(AppDimens.Space8))
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    MediaPreview(file = file)
                    Spacer(Modifier.height(AppDimens.Space8))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onPick, modifier = Modifier.size(AppDimens.MinTouch)) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_change_media),
                                contentDescription = stringResource(Res.string.action_change_media),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = onRemove, modifier = Modifier.size(AppDimens.MinTouch)) {
                            Icon(
                                painter = painterResource(Res.drawable.close),
                                contentDescription = stringResource(Res.string.action_remove_media),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
        FieldError(error)
    }
}

@Composable
private fun PublishMultilineField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = isError,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp),
        minLines = 3,
        shape = RoundedCornerShape(AppDimens.Radius16),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            errorBorderColor = MaterialTheme.colorScheme.error,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

@Composable
private fun MediaPreview(file: PickedFile) {
    when {
        file.isVideoLike() -> {
            PlatformVideoPlayer(
                url = file.uri,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDimens.MediaPreviewHeight)
                    .clip(RoundedCornerShape(AppDimens.Radius16)),
                isPlaying = true,
                isLooping = true,
                showControls = true,
            )
        }
        file.isImageLike() -> {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .data(file.uri)
                    .crossfade(true)
                    .build(),
                contentDescription = file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = AppDimens.MediaPreviewHeight + AppDimens.Space32)
                    .clip(RoundedCornerShape(AppDimens.Radius16)),
            )
        }
        else -> {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PublishFlagRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun PickedFile.toAttachment() = ContentAttachment(
    name = name,
    uri = uri,
    mimeType = mimeType,
)

@Composable
@Preview(showBackground = true, name = "Publier clair")
fun ContentCreatePreview() {
    LawAppPreview {
        ContentCreatePage()
    }
}

@Composable
@Preview(showBackground = true, name = "Publier sombre")
fun ContentCreatePreviewDark() {
    LawAppPreview(dark = true) {
        ContentCreatePage()
    }
}
