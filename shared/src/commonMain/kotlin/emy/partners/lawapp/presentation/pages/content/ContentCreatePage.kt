package emy.partners.lawapp.presentation.pages.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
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
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.contenu.ContenuRepository
import emy.partners.lawapp.data.remote.contenu.SCOPE_FREE_ID
import emy.partners.lawapp.data.remote.contenu.SCOPE_PREMIUM_ID
import emy.partners.lawapp.domain.models.ContentAttachment
import emy.partners.lawapp.domain.models.ContentDestination
import emy.partners.lawapp.domain.models.UserGeneratedContentDraft
import emy.partners.lawapp.presentation.components.basics.PickedFile
import emy.partners.lawapp.presentation.components.basics.rememberFilePickerLauncher
import emy.partners.lawapp.presentation.pages.auth.AuthChoiceChips
import emy.partners.lawapp.presentation.pages.auth.AuthMessageDialog
import emy.partners.lawapp.presentation.pages.auth.AuthTextField
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.FieldError
import emy.partners.lawapp.presentation.ui.components.PrimaryButton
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
import lawapp.shared.generated.resources.publish_failed
import lawapp.shared.generated.resources.publish_field_description
import lawapp.shared.generated.resources.publish_field_title
import lawapp.shared.generated.resources.publish_free
import lawapp.shared.generated.resources.publish_in
import lawapp.shared.generated.resources.publish_login_required_message
import lawapp.shared.generated.resources.publish_login_required_title
import lawapp.shared.generated.resources.publish_premium
import lawapp.shared.generated.resources.publish_progress
import lawapp.shared.generated.resources.publish_success_message
import lawapp.shared.generated.resources.publish_success_title
import lawapp.shared.generated.resources.publish_title
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private data class PublishPopup(
    val title: String,
    val message: String,
    val success: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentCreatePage(
    modifier: Modifier = Modifier,
    initialDestination: ContentDestination = ContentDestination.Home,
    onBack: () -> Unit = {},
    onPublish: (UserGeneratedContentDraft) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val session = AuthRepository.currentSession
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
    var isPublishing by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf<PublishPopup?>(null) }
    var submitted by remember { mutableStateOf(false) }

    val freeLabel = stringResource(Res.string.publish_free)
    val premiumLabel = stringResource(Res.string.publish_premium)
    var scopeLabel by remember { mutableStateOf(freeLabel) }
    val homeLabel = stringResource(Res.string.house)
    val exploreLabel = stringResource(Res.string.discovery)
    val mediaError = stringResource(Res.string.publish_error_media)
    val titleError = stringResource(Res.string.publish_error_title)
    val descriptionError = stringResource(Res.string.publish_error_description)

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
    }
    val scopeId = if (scopeLabel == premiumLabel) premiumScopeId else freeScopeId
    val canPublish = title.isNotBlank() && description.isNotBlank() && selectedFile != null && !isPublishing
    val showTitleError = submitted && title.isBlank()
    val showDescriptionError = submitted && description.isBlank()
    val showMediaError = submitted && selectedFile == null

    val pickMedia = rememberFilePickerLauncher { files ->
        val media = files.firstOrNull { file ->
            file.isImageLike() || file.isVideoLike()
        } ?: files.firstOrNull()
        selectedFile = media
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
                        val currentSession = session
                        val userId = currentSession?.profile?.userId
                        val media = selectedFile
                        if (currentSession == null || userId == null || currentSession.accessToken.isBlank()) {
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
                            ContenuRepository.publishContenu(
                                title = title,
                                description = description,
                                scopeId = scopeId,
                                fileName = media!!.name,
                                fileMimeType = media.mimeType,
                                fileUri = media.uri,
                            ).onSuccess {
                                popup = PublishPopup(
                                    title = getString(Res.string.publish_success_title),
                                    message = getString(Res.string.publish_success_message),
                                    success = true,
                                )
                            }.onFailure { error ->
                                popup = PublishPopup(
                                    title = getString(Res.string.publish_title),
                                    message = error.message ?: getString(Res.string.publish_failed),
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
                .padding(top = AppDimens.Space8, bottom = AppDimens.Space16),
        ) {
            AppCard {
                MediaDropzone(
                    file = selectedFile,
                    error = if (showMediaError) mediaError else null,
                    onPick = pickMedia,
                    onRemove = { selectedFile = null },
                )
            }
            Spacer(Modifier.height(AppDimens.Space16))
            AppCard {
                AuthTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(Res.string.publish_field_title),
                )
                if (showTitleError) FieldError(titleError)
                Spacer(Modifier.height(AppDimens.Space12))
                PublishMultilineField(
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(Res.string.publish_field_description),
                    isError = showDescriptionError,
                )
                if (showDescriptionError) FieldError(descriptionError)
            }
            Spacer(Modifier.height(AppDimens.Space16))
            AppCard {
                AuthChoiceChips(
                    label = stringResource(Res.string.publish_in),
                    options = listOf(homeLabel, exploreLabel),
                    selected = if (destination == ContentDestination.Home) homeLabel else exploreLabel,
                    onSelected = {
                        destination = if (it == exploreLabel) {
                            ContentDestination.Explore
                        } else {
                            ContentDestination.Home
                        }
                    },
                )
                Spacer(Modifier.height(AppDimens.Space16))
                AuthChoiceChips(
                    label = stringResource(Res.string.publish_access),
                    options = listOf(freeLabel, premiumLabel),
                    selected = scopeLabel.ifBlank { freeLabel },
                    onSelected = { scopeLabel = it },
                )
            }
        }
    }
}

@Composable
private fun MediaDropzone(
    file: PickedFile?,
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
                .heightIn(min = AppDimens.DropzoneHeight)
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
                .padding(AppDimens.Space16),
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
                        text = stringResource(Res.string.action_add_media),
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
            .heightIn(min = AppDimens.DropzoneHeight - AppDimens.Space32),
        minLines = 4,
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

private fun PickedFile.isImageLike(): Boolean {
    val mime = mimeType.orEmpty().lowercase()
    val uriValue = uri.lowercase()
    val nameValue = name.lowercase()
    return mime.startsWith("image/") ||
        uriValue.endsWith(".png") || uriValue.endsWith(".jpg") ||
        uriValue.endsWith(".jpeg") || uriValue.endsWith(".webp") ||
        uriValue.endsWith(".gif") ||
        nameValue.endsWith(".png") || nameValue.endsWith(".jpg") ||
        nameValue.endsWith(".jpeg") || nameValue.endsWith(".webp") ||
        nameValue.endsWith(".gif")
}

private fun PickedFile.isVideoLike(): Boolean {
    val mime = mimeType.orEmpty().lowercase()
    val uriValue = uri.lowercase()
    val nameValue = name.lowercase()
    return mime.startsWith("video/") ||
        uriValue.endsWith(".mp4") || uriValue.endsWith(".mov") ||
        uriValue.endsWith(".webm") || uriValue.endsWith(".mkv") ||
        uriValue.endsWith(".avi") ||
        nameValue.endsWith(".mp4") || nameValue.endsWith(".mov") ||
        nameValue.endsWith(".webm") || nameValue.endsWith(".mkv") ||
        nameValue.endsWith(".avi")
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
