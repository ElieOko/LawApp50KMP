package emy.partners.lawapp.presentation.pages.explore

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import emy.partners.lawapp.data.Constants.blog
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.document.DocumentRepository
import emy.partners.lawapp.data.remote.document.LibraryDocument
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.domain.models.Blog
import emy.partners.lawapp.domain.models.ContentDestination
import emy.partners.lawapp.domain.models.UserGeneratedContent
import emy.partners.lawapp.domain.models.buildExploreCatalog
import emy.partners.lawapp.domain.models.defaultExploreTopics
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.appFilterChipBorder
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.explore_all_types
import lawapp.shared.generated.resources.explore_by_author
import lawapp.shared.generated.resources.explore_document_free
import lawapp.shared.generated.resources.explore_document_price
import lawapp.shared.generated.resources.explore_empty_message
import lawapp.shared.generated.resources.explore_empty_title
import lawapp.shared.generated.resources.explore_featured
import lawapp.shared.generated.resources.explore_featured_count
import lawapp.shared.generated.resources.explore_library
import lawapp.shared.generated.resources.explore_library_count
import lawapp.shared.generated.resources.explore_library_empty_message
import lawapp.shared.generated.resources.explore_library_empty_title
import lawapp.shared.generated.resources.explore_library_loading
import lawapp.shared.generated.resources.explore_library_subtitle
import lawapp.shared.generated.resources.explore_login_library
import lawapp.shared.generated.resources.explore_new
import lawapp.shared.generated.resources.explore_pdf
import lawapp.shared.generated.resources.explore_reading
import lawapp.shared.generated.resources.explore_reading_count
import lawapp.shared.generated.resources.explore_search
import lawapp.shared.generated.resources.explore_see_more_count
import lawapp.shared.generated.resources.explore_title
import lawapp.shared.generated.resources.explore_your_posts
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ExplorePage(
    modifier: Modifier = Modifier,
    scrollVertical: ScrollState = rememberScrollState(),
    createdContents: List<UserGeneratedContent> = emptyList(),
    onBlogClick: (Blog) -> Unit = {},
    onDocumentClick: (LibraryDocument) -> Unit = {},
) {
    ExploreBuild(modifier, scrollVertical, createdContents, onBlogClick, onDocumentClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreBuild(
    modifier: Modifier = Modifier,
    scrollVertical: ScrollState = rememberScrollState(),
    createdContents: List<UserGeneratedContent> = emptyList(),
    onBlogClick: (Blog) -> Unit = {},
    onDocumentClick: (LibraryDocument) -> Unit = {},
) {
    val exploreContents = remember(createdContents) {
        createdContents.filter { it.destination == ContentDestination.Explore }
    }
    val documents by DocumentRepository.observeDocuments().collectAsState()
    val documentTypes by DocumentRepository.observeTypes().collectAsState()
    var libraryError by remember { mutableStateOf<String?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    val sessionEpoch by UserDataScope.epoch.collectAsState()
    val loggedIn = sessionEpoch.userId != null &&
        AuthRepository.currentSession?.accessToken?.isNotBlank() == true
    var libraryLoading by remember { mutableStateOf(loggedIn && documents.isEmpty()) }
    val scope = rememberCoroutineScope()
    val pullState = rememberPullToRefreshState()
    val topics = remember { defaultExploreTopics() }
    var selectedTypeId by remember { mutableStateOf(0L) }
    var selectedTopicId by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val selectedTopic = topics.firstOrNull { it.id == selectedTopicId } ?: topics.first()
    val catalog = remember(selectedTopicId, query, expanded, blog) {
        buildExploreCatalog(
            blogs = blog,
            topic = selectedTopic,
            query = query,
            expanded = expanded,
        )
    }
    val visibleDocuments = remember(documents, selectedTypeId, query) {
        val needle = query.trim().lowercase()
        documents.filter { document ->
            val typeOk = selectedTypeId == 0L || document.typeDocumentId == selectedTypeId
            val queryOk = needle.isEmpty() ||
                document.title.lowercase().contains(needle) ||
                document.description.lowercase().contains(needle) ||
                document.typeTitle.lowercase().contains(needle)
            typeOk && queryOk
        }
    }
    suspend fun reloadLibrary(force: Boolean) {
        try {
            DocumentRepository.loadTypes(force)
            DocumentRepository.loadDocuments(force)
                .onSuccess { libraryError = null }
                .onFailure { cause ->
                    libraryError = cause.toUserMessage()
                }
        } catch (error: kotlin.coroutines.cancellation.CancellationException) {
            throw error
        } catch (error: Throwable) {
            libraryError = error.toUserMessage()
        }
    }

    LaunchedEffect(sessionEpoch.generation) {
        if (!loggedIn) {
            libraryLoading = false
            libraryError = null
            return@LaunchedEffect
        }
        if (documents.isNotEmpty()) {
            libraryLoading = false
            return@LaunchedEffect
        }
        libraryLoading = true
        reloadLibrary(force = false)
        libraryLoading = false
    }

    LaunchedEffect(documents.map { it.id }) {
        documents.take(8).forEach { document ->
            launch {
                document.userId?.let { DocumentRepository.resolvePublisherName(it) }
                if (document.isPdf) {
                    document.fileUrl?.let { DocumentRepository.prepareLocalPdf(it) }
                }
            }
        }
    }

    val scheme = MaterialTheme.colorScheme
    val libraryState = when {
        libraryLoading && visibleDocuments.isEmpty() -> LibraryBodyState.Loading
        visibleDocuments.isNotEmpty() -> LibraryBodyState.Grid
        loggedIn && libraryError == null -> LibraryBodyState.Empty
        else -> LibraryBodyState.Idle
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            if (refreshing) return@PullToRefreshBox
            refreshing = true
            scope.launch {
                if (loggedIn) reloadLibrary(force = true)
                refreshing = false
            }
        },
        state = pullState,
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .appHorizontalSafeDrawing(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollVertical)
                .appNavigationBars()
                .padding(bottom = AppDimens.BottomBarHeight + AppDimens.ListBottomExtra),
        ) {
            Column(Modifier.padding(horizontal = AppDimens.ScreenHorizontal)) {
                Text(
                    text = stringResource(Res.string.explore_title).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(AppDimens.Space4))
                Text(
                    text = stringResource(Res.string.explore_library),
                    style = MaterialTheme.typography.headlineMedium,
                    color = scheme.onBackground,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(AppDimens.Space4))
                Text(
                    text = stringResource(Res.string.explore_library_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(AppDimens.Space16))
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        expanded = false
                    },
                    placeholder = { Text(stringResource(Res.string.explore_search)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(AppDimens.Radius16),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = scheme.primary.copy(alpha = 0.45f),
                        unfocusedBorderColor = scheme.outlineVariant,
                    ),
                )
            }
            Spacer(Modifier.height(AppDimens.Space12))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = AppDimens.Space8),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
            ) {
                LibraryTypeChip(
                    label = stringResource(Res.string.explore_all_types),
                    selected = selectedTypeId == 0L,
                    onClick = { selectedTypeId = 0L },
                    kind = LibraryTypeKind.All,
                )
                documentTypes.forEach { type ->
                    val typeId = type.id ?: return@forEach
                    LibraryTypeChip(
                        label = type.titre.orEmpty(),
                        selected = selectedTypeId == typeId,
                        onClick = { selectedTypeId = typeId },
                        kind = ExploreCardLayout.typeKind(type.titre),
                    )
                }
            }

            Spacer(Modifier.height(AppDimens.Space20))
            Column(Modifier.padding(horizontal = AppDimens.ScreenHorizontal)) {
                LibrarySectionHeader(
                    title = stringResource(Res.string.explore_library),
                    caption = when {
                        !loggedIn -> stringResource(Res.string.explore_login_library)
                        libraryLoading -> stringResource(Res.string.explore_library_loading)
                        libraryError != null && visibleDocuments.isEmpty() -> libraryError.orEmpty()
                        else -> stringResource(Res.string.explore_library_count, visibleDocuments.size)
                    },
                )
                if (exploreContents.isNotEmpty()) {
                    Spacer(Modifier.height(AppDimens.Space16))
                    Text(
                        text = stringResource(Res.string.explore_your_posts),
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(AppDimens.Space8))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12),
                        contentPadding = PaddingValues(end = AppDimens.Space4),
                    ) {
                        items(exploreContents, key = { "local-${it.id}" }) { content ->
                            UserExploreCard(content = content)
                        }
                    }
                }
            }
            Spacer(Modifier.height(AppDimens.Space12))
            Box(Modifier.padding(horizontal = AppDimens.Space8)) {
                AnimatedContent(
                    targetState = libraryState,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(140))
                    },
                    label = "library-body",
                ) { state ->
                    when (state) {
                        LibraryBodyState.Loading -> LibraryLoadingGrid()
                        LibraryBodyState.Grid -> ExploreLibraryGrid(
                            documents = visibleDocuments,
                            onDocumentClick = onDocumentClick,
                        )
                        LibraryBodyState.Empty -> EmptyState(
                            title = stringResource(Res.string.explore_library_empty_title),
                            message = stringResource(Res.string.explore_library_empty_message),
                            actionLabel = null,
                        )
                        LibraryBodyState.Idle -> Spacer(Modifier.height(AppDimens.Space4))
                    }
                }
            }

            if (catalog.total > 0) {
                Spacer(Modifier.height(AppDimens.Space24))
                Column(Modifier.padding(horizontal = AppDimens.ScreenHorizontal)) {
                LibrarySectionHeader(
                    title = if (selectedTopicId == 0) {
                        stringResource(Res.string.explore_featured)
                    } else {
                        selectedTopic.name
                    },
                    caption = stringResource(Res.string.explore_featured_count, catalog.featured.size),
                )
                Spacer(Modifier.height(AppDimens.Space12))
                if (catalog.featured.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12)) {
                        items(catalog.featured, key = { it.id }) { item ->
                            ExploreStoryCard(blog = item, onClick = { onBlogClick(item) })
                        }
                    }
                } else if (catalog.total == 0) {
                    EmptyState(
                        title = stringResource(Res.string.explore_empty_title),
                        message = stringResource(Res.string.explore_empty_message),
                        actionLabel = null,
                    )
                }

                Spacer(Modifier.height(AppDimens.Space20))
                LibrarySectionHeader(
                    title = stringResource(Res.string.explore_reading),
                    caption = stringResource(Res.string.explore_reading_count, catalog.list.size),
                )
                Spacer(Modifier.height(AppDimens.Space12))
                catalog.list.forEach { item ->
                    ExploreListRow(blog = item, onClick = { onBlogClick(item) })
                    Spacer(Modifier.height(AppDimens.Space8))
                }
                if (catalog.hiddenCount > 0) {
                    TextButton(onClick = { expanded = true }) {
                        Text(stringResource(Res.string.explore_see_more_count, catalog.hiddenCount))
                    }
                }
                }
            }
        }
    }
}

private enum class LibraryBodyState { Loading, Grid, Empty, Idle }

@Composable
private fun LibrarySectionHeader(title: String, caption: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(AppDimens.Space4))
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExploreStoryCard(blog: Blog, onClick: () -> Unit) {
    AppCard(
        onClick = onClick,
        modifier = Modifier.width(AppDimens.ExploreFeaturedCardWidth),
        contentPadding = PaddingValues(0.dp),
    ) {
        Box {
            Image(
                painter = painterResource(blog.background),
                contentDescription = blog.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDimens.LibraryCardCoverHeight),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.4f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.45f),
                        )
                    ),
            )
            StatusBadge(
                text = blog.type,
                tone = StatusBadgeTone.Info,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(AppDimens.Space8),
            )
        }
        Column(Modifier.padding(AppDimens.Space12)) {
            Text(
                text = blog.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                text = blog.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ExploreListRow(blog: Blog, onClick: () -> Unit) {
    AppCard(onClick = onClick, contentPadding = PaddingValues(AppDimens.Space8)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(blog.background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(AppDimens.AvatarSize)
                    .clip(RoundedCornerShape(AppDimens.Radius12)),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    blog.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AppDimens.Space4))
                Text(
                    blog.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AppDimens.Space4))
                Text(
                    stringResource(Res.string.explore_by_author, blog.author.username),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ExploreLibraryGrid(
    documents: List<LibraryDocument>,
    onDocumentClick: (LibraryDocument) -> Unit,
) {
    val scope = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val available = maxWidth.value.toInt()
        val columns = ExploreCardLayout.columns(available)
        val cardWidth = ExploreCardLayout.cardWidthDp(available, columns).dp
        Column {
            documents.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        ExploreCardLayout.GapDp.dp,
                    ),
                ) {
                    rowItems.forEach { document ->
                        LibraryDocumentCard(
                            document = document,
                            onClick = {
                                scope.launch {
                                    document.fileUrl?.takeIf { document.isPdf }?.let {
                                        DocumentRepository.prepareLocalPdf(it)
                                    }
                                }
                                onDocumentClick(document)
                            },
                            modifier = Modifier.width(cardWidth),
                        )
                    }
                }
                Spacer(Modifier.height(ExploreCardLayout.GapDp.dp))
            }
        }
    }
}

@Composable
private fun LibraryLoadingGrid() {
    val pulse = rememberInfiniteTransition(label = "library-loading")
    val alpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "library-loading-alpha",
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val available = maxWidth.value.toInt()
        val columns = ExploreCardLayout.columns(available)
        val cardWidth = ExploreCardLayout.cardWidthDp(available, columns).dp
        Column {
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ExploreCardLayout.GapDp.dp),
                ) {
                    repeat(columns) {
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .height(AppDimens.LibraryCardCoverHeight)
                                .clip(RoundedCornerShape(AppDimens.Radius16))
                                .alpha(alpha)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(AppDimens.Space12)
                                    .fillMaxWidth(0.7f)
                                    .height(AppDimens.Space16)
                                    .clip(RoundedCornerShape(AppDimens.Radius12))
                                    .background(Color.White.copy(alpha = 0.28f)),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(ExploreCardLayout.GapDp.dp))
            }
        }
    }
}

@Composable
private fun LibraryDocumentCard(
    document: LibraryDocument,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(AppDimens.Radius16)
    val publisherNames by DocumentRepository.observePublisherNames().collectAsState()
    val publisher = document.publisherName.ifBlank {
        document.userId?.let { publisherNames[it] }.orEmpty()
    }
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(AppDimens.StrokeWidth, scheme.outline.copy(alpha = 0.35f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(AppDimens.LibraryCardCoverHeight),
        ) {
            DocumentCover(
                url = document.backgroundUrl,
                title = document.title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.28f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.72f),
                        )
                    ),
            )
            LibraryOverlayChip(
                text = document.typeTitle.ifBlank { stringResource(Res.string.explore_library) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(AppDimens.Space8),
            )
            if (document.isPdf) {
                LibraryOverlayChip(
                    text = stringResource(Res.string.explore_pdf),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(AppDimens.Space8),
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = AppDimens.Space8, vertical = AppDimens.Space8),
            ) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (publisher.isNotBlank()) {
                    Spacer(Modifier.height(AppDimens.Space4))
                    Text(
                        text = stringResource(Res.string.explore_by_author, publisher),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (document.view) {
                    Spacer(Modifier.height(AppDimens.Space4))
                    Text(
                        text = documentPriceLabel(document),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryOverlayChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(AppDimens.Radius12))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = AppDimens.Space8, vertical = AppDimens.Space4),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryTypeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    kind: LibraryTypeKind,
) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = libraryTypeIcon(kind),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        shape = RoundedCornerShape(AppDimens.Radius16),
        border = appFilterChipBorder(selected),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            selectedContainerColor = Color.Transparent,
            labelColor = scheme.onSurface,
            selectedLabelColor = scheme.primary,
            iconColor = scheme.onSurface,
            selectedLeadingIconColor = scheme.primary,
            selectedTrailingIconColor = scheme.primary,
        ),
    )
}

private fun libraryTypeIcon(kind: LibraryTypeKind): ImageVector {
    return when (kind) {
        LibraryTypeKind.All -> Icons.Outlined.Apps
        LibraryTypeKind.Pdf -> Icons.Outlined.PictureAsPdf
        LibraryTypeKind.Audio -> Icons.Outlined.Headphones
        LibraryTypeKind.Article -> Icons.Outlined.Article
        LibraryTypeKind.Video -> Icons.Outlined.Movie
        LibraryTypeKind.Image -> Icons.Outlined.Image
        LibraryTypeKind.Book -> Icons.Outlined.MenuBook
        LibraryTypeKind.File -> Icons.Outlined.InsertDriveFile
    }
}

@Composable
private fun DocumentCover(url: String?, title: String, modifier: Modifier = Modifier) {
    if (!url.isNullOrBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(LocalPlatformContext.current)
                .data(url)
                .crossfade(true)
                .build(),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        MaterialTheme.colorScheme.primaryContainer,
                    )
                )
            ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                    modifier = Modifier.size(AppDimens.IconSize),
                )
                Spacer(Modifier.height(AppDimens.Space8))
                Text(
                    text = title.take(1).uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun documentPriceLabel(document: LibraryDocument): String {
    return if (document.premium && document.price > 0L) {
        stringResource(
            Res.string.explore_document_price,
            document.price.toString(),
            document.deviseCode.orEmpty().ifBlank { "USD" },
        )
    } else {
        stringResource(Res.string.explore_document_free)
    }
}

@Composable
private fun UserExploreCard(content: UserGeneratedContent) {
    val scheme = MaterialTheme.colorScheme
    AppCard(
        modifier = Modifier.width(AppDimens.ExploreFeaturedCardWidth),
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .background(scheme.primaryContainer),
            contentAlignment = Alignment.CenterStart,
        ) {
            StatusBadge(
                text = stringResource(Res.string.explore_new),
                tone = StatusBadgeTone.Info,
                modifier = Modifier.padding(AppDimens.Space12),
            )
        }
        Column(Modifier.padding(AppDimens.Space12)) {
            Text(
                content.title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                content.description,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(max = AppDimens.AvatarSize),
            )
            Spacer(Modifier.height(AppDimens.Space8))
            Text(
                stringResource(Res.string.explore_by_author, content.author),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
@Preview(showBackground = true)
fun ExplorePreview() {
    LawAppPreview { ExploreBuild() }
}

@Composable
@Preview(showBackground = true)
fun ExplorePreviewDark() {
    LawAppPreview(dark = true) { ExploreBuild() }
}
