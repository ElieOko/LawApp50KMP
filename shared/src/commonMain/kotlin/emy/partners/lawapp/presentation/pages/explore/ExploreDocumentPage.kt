package emy.partners.lawapp.presentation.pages.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import emy.partners.lawapp.data.remote.document.DocumentRepository
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.presentation.components.basics.PlatformPdfViewer
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.components.EmptyState
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.explore_by_author
import lawapp.shared.generated.resources.explore_pdf_error
import lawapp.shared.generated.resources.explore_pdf_loading
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreDocumentPage(
    documentId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    var document by remember(documentId) {
        mutableStateOf(DocumentRepository.documentById(documentId))
    }
    var localPdf by remember(documentId) {
        mutableStateOf(document?.fileUrl?.let(DocumentRepository::cachedLocalPdf))
    }
    val isImageDoc = document?.isImage == true && document?.isPdf != true
    var loading by remember(documentId) {
        mutableStateOf(
            when {
                isImageDoc -> false
                !localPdf.isNullOrBlank() -> false
                else -> true
            },
        )
    }
    var error by remember(documentId) { mutableStateOf<String?>(null) }
    val loadingLabel = stringResource(Res.string.explore_pdf_loading)
    val errorLabel = stringResource(Res.string.explore_pdf_error)
    val publisherNames by DocumentRepository.observePublisherNames().collectAsState()
    val publisher = document?.publisherName?.takeIf { it.isNotBlank() }
        ?: document?.userId?.let { publisherNames[it] }.orEmpty()

    LaunchedEffect(documentId) {
        try {
            val loaded = document ?: DocumentRepository.loadDocument(documentId).getOrElse { cause ->
                error = cause.toUserMessage(errorLabel)
                loading = false
                return@LaunchedEffect
            }
            document = loaded
            loaded.userId?.let { DocumentRepository.resolvePublisherName(it) }
            val fileUrl = loaded.fileUrl
            if (fileUrl.isNullOrBlank()) {
                loading = false
                error = errorLabel
                return@LaunchedEffect
            }
            if (loaded.isImage && !loaded.isPdf) {
                localPdf = null
                loading = false
                error = null
                return@LaunchedEffect
            }
            val cached = DocumentRepository.cachedLocalPdf(fileUrl)
            if (!cached.isNullOrBlank()) {
                localPdf = cached
                loading = false
                error = null
                return@LaunchedEffect
            }
            loading = localPdf.isNullOrBlank()
            DocumentRepository.prepareLocalPdf(fileUrl)
                .onSuccess {
                    localPdf = it
                    error = null
                }
                .onFailure { cause ->
                    if (localPdf.isNullOrBlank()) {
                        error = cause.toUserMessage(errorLabel)
                    }
                }
            loading = false
        } catch (error: kotlin.coroutines.cancellation.CancellationException) {
            throw error
        } catch (cause: Throwable) {
            error = cause.toUserMessage(errorLabel)
            loading = false
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.Center,
        ) {
            val current = document
            when {
                !localPdf.isNullOrBlank() -> {
                    PlatformPdfViewer(
                        uri = localPdf.orEmpty(),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                current != null && current.isImage && !current.isPdf && !current.fileUrl.isNullOrBlank() -> {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalPlatformContext.current)
                            .data(current.fileUrl)
                            .build(),
                        contentDescription = current.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(AppDimens.Space8),
                    )
                }
                loading -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (!current?.backgroundUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalPlatformContext.current)
                                    .data(current?.backgroundUrl)
                                    .build(),
                                contentDescription = current?.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(AppDimens.Space24),
                            )
                        } else {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(AppDimens.Space12))
                            Text(
                                text = loadingLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                else -> {
                    EmptyState(
                        title = current?.title ?: errorLabel,
                        message = error ?: errorLabel,
                        actionLabel = null,
                    )
                }
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = document?.title ?: loadingLabel,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (publisher.isNotBlank()) {
                            Text(
                                text = stringResource(Res.string.explore_by_author, publisher),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        }
    }
}
