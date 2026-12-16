package emy.partners.lawapp.presentation.pages.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import emy.partners.lawapp.data.remote.document.DocumentRepository
import emy.partners.lawapp.data.remote.document.LibraryDocument
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.presentation.components.basics.PlatformPdfViewer
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.components.EmptyState
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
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
    var localPdf by remember(documentId) { mutableStateOf<String?>(null) }
    var loading by remember(documentId) { mutableStateOf(document == null) }
    var error by remember(documentId) { mutableStateOf<String?>(null) }
    val loadingLabel = stringResource(Res.string.explore_pdf_loading)
    val errorLabel = stringResource(Res.string.explore_pdf_error)

    LaunchedEffect(documentId) {
        try {
            val loaded = document ?: DocumentRepository.loadDocument(documentId).getOrElse { cause ->
                error = cause.toUserMessage(errorLabel)
                loading = false
                return@LaunchedEffect
            }
            document = loaded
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
            loading = true
            DocumentRepository.prepareLocalPdf(fileUrl)
                .onSuccess {
                    localPdf = it
                    error = null
                }
                .onFailure { cause ->
                    localPdf = null
                    error = cause.toUserMessage(errorLabel)
                }
            loading = false
        } catch (error: kotlin.coroutines.cancellation.CancellationException) {
            throw error
        } catch (cause: Throwable) {
            error = cause.toUserMessage(errorLabel)
            loading = false
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = document?.title ?: loadingLabel,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                )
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
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.Center,
        ) {
            val current = document
            when {
                loading -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(AppDimens.Space12))
                        Text(
                            text = loadingLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                current != null && current.isImage && !current.isPdf && !current.fileUrl.isNullOrBlank() -> {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalPlatformContext.current)
                            .data(current.fileUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = current.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(AppDimens.Space8),
                    )
                }
                !localPdf.isNullOrBlank() -> {
                    PlatformPdfViewer(
                        uri = localPdf.orEmpty(),
                        modifier = Modifier.fillMaxSize(),
                    )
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
    }
}
