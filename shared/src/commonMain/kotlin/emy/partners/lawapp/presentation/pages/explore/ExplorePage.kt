package emy.partners.lawapp.presentation.pages.explore

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import emy.partners.lawapp.data.Constants.blog
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.document.DocumentRepository
import emy.partners.lawapp.data.remote.document.LibraryDocument
import emy.partners.lawapp.domain.models.Blog
import emy.partners.lawapp.domain.models.ContentDestination
import emy.partners.lawapp.domain.models.UserGeneratedContent
import emy.partners.lawapp.domain.models.buildExploreCatalog
import emy.partners.lawapp.domain.models.defaultExploreTopics
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.BrandHeader
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.appFilterChipBorder
import emy.partners.lawapp.presentation.ui.components.appFilterChipColors
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.explore_by_author
import lawapp.shared.generated.resources.explore_empty_message
import lawapp.shared.generated.resources.explore_empty_title
import lawapp.shared.generated.resources.explore_featured
import lawapp.shared.generated.resources.explore_featured_count
import lawapp.shared.generated.resources.explore_new
import lawapp.shared.generated.resources.explore_reading
import lawapp.shared.generated.resources.explore_reading_count
import lawapp.shared.generated.resources.explore_search
import lawapp.shared.generated.resources.explore_see_more_count
import lawapp.shared.generated.resources.explore_subtitle
import lawapp.shared.generated.resources.explore_title
import lawapp.shared.generated.resources.explore_your_posts
import lawapp.shared.generated.resources.explore_all_types
import lawapp.shared.generated.resources.explore_document_free
import lawapp.shared.generated.resources.explore_document_price
import lawapp.shared.generated.resources.explore_library
import lawapp.shared.generated.resources.explore_library_count
import lawapp.shared.generated.resources.explore_library_loading
import lawapp.shared.generated.resources.explore_login_library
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
            BrandHeader(
                title = stringResource(Res.string.explore_title),
                stats = stringResource(Res.string.explore_subtitle),
            )
            Spacer(Modifier.height(AppDimens.Space16))
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    expanded = false
                },
                label = { Text(stringResource(Res.string.explore_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AppDimens.Radius12),
            )
            Spacer(Modifier.height(AppDimens.Space12))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
            ) {
                FilterChip(
                    selected = selectedTypeId == 0L,
                    onClick = { selectedTypeId = 0L },
                    label = { Text(stringResource(Res.string.explore_all_types), style = MaterialTheme.typography.labelLarge) },
                    shape = RoundedCornerShape(AppDimens.Radius12),
                    border = appFilterChipBorder(selectedTypeId == 0L),
                    colors = appFilterChipColors(),
                )
                documentTypes.forEach { type ->
                    val typeId = type.id ?: return@forEach
                    val selected = selectedTypeId == typeId
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTypeId = typeId },
                        label = { Text(type.titre.orEmpty(), style = MaterialTheme.typography.labelLarge) },
                        shape = RoundedCornerShape(AppDimens.Radius12),
                        border = appFilterChipBorder(selected),
                        colors = appFilterChipColors(),
                    )
                }
            }

            Spacer(Modifier.height(AppDimens.Space16))
            Text(
                text = stringResource(Res.string.explore_library),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                text = when {
                    !loggedIn -> stringResource(Res.string.explore_login_library)
                    libraryLoading -> stringResource(Res.string.explore_library_loading)
                    libraryError != null && visibleDocuments.isEmpty() -> libraryError.orEmpty()
                    else -> stringResource(Res.string.explore_library_count, visibleDocuments.size)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (exploreContents.isNotEmpty()) {
                Spacer(Modifier.height(AppDimens.Space16))
                Text(
                    text = stringResource(Res.string.explore_your_posts),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(AppDimens.Space8))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                    contentPadding = PaddingValues(end = AppDimens.Space4),
                ) {
                    items(exploreContents, key = { "local-${it.id}" }) { content ->
                        UserExploreCard(content = content)
                    }
                }
            }
            if (libraryLoading && visibleDocuments.isEmpty()) {
                Spacer(Modifier.height(AppDimens.Space16))
                LibraryLoadingGrid()
            } else if (visibleDocuments.isNotEmpty()) {
                Spacer(Modifier.height(AppDimens.Space16))
                ExploreLibraryGrid(
                    documents = visibleDocuments,
                    onDocumentClick = onDocumentClick,
                )
            } else if (loggedIn && libraryError == null) {
                Spacer(Modifier.height(AppDimens.Space12))
                EmptyState(
                    title = stringResource(Res.string.explore_empty_title),
                    message = stringResource(Res.string.explore_empty_message),
                    actionLabel = null,
                )
            }

            if (catalog.total > 0) {
            Spacer(Modifier.height(AppDimens.Space16))
            Text(
                text = if (selectedTopicId == 0) {
                    stringResource(Res.string.explore_featured)
                } else {
                    selectedTopic.name
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                text = if (catalog.total == 0) {
                    stringResource(Res.string.explore_empty_message)
                } else {
                    stringResource(Res.string.explore_featured_count, catalog.featured.size)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

            Spacer(Modifier.height(AppDimens.Space16))
            Text(
                text = stringResource(Res.string.explore_reading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                text = stringResource(Res.string.explore_reading_count, catalog.list.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun ExploreStoryCard(blog: Blog, onClick: () -> Unit) {
    AppCard(
        onClick = onClick,
        modifier = Modifier.width(AppDimens.ExploreFeaturedCardWidth),
        contentPadding = PaddingValues(0.dp),
    ) {
        Image(
            painter = painterResource(blog.background),
            contentDescription = blog.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(AppDimens.LibraryCardCoverHeight),
        )
        Column(Modifier.padding(AppDimens.Space12)) {
            StatusBadge(text = blog.type, tone = StatusBadgeTone.Info)
            Spacer(Modifier.height(AppDimens.Space8))
            Text(
                text = blog.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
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
    AppCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12)) {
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
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val available = maxWidth.value.toInt()
        val columns = ExploreCardLayout.columns(available)
        val cardWidth = ExploreCardLayout.cardWidthDp(available, columns).dp
        documents.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    AppDimens.Space12,
                    Alignment.CenterHorizontally,
                ),
            ) {
                rowItems.forEach { document ->
                    LibraryDocumentCard(
                        document = document,
                        onClick = { onDocumentClick(document) },
                        modifier = Modifier.width(cardWidth),
                    )
                }
            }
            Spacer(Modifier.height(AppDimens.Space12))
        }
    }
}

@Composable
private fun LibraryLoadingGrid() {
    val pulse = rememberInfiniteTransition(label = "library-loading")
    val alpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "library-loading-alpha",
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(AppDimens.IconSize),
            strokeWidth = AppDimens.ProgressHeight,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(AppDimens.Space12))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val available = maxWidth.value.toInt()
            val columns = ExploreCardLayout.columns(available)
            val cardWidth = ExploreCardLayout.cardWidthDp(available, columns).dp
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        AppDimens.Space12,
                        Alignment.CenterHorizontally,
                    ),
                ) {
                    repeat(columns) {
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .height(AppDimens.LibraryCardHeight)
                                .clip(RoundedCornerShape(AppDimens.Radius16))
                                .alpha(alpha)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                }
                Spacer(Modifier.height(AppDimens.Space12))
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
    AppCard(
        onClick = onClick,
        modifier = modifier.height(AppDimens.LibraryCardHeight),
        contentPadding = PaddingValues(0.dp),
        contentFillsHeight = true,
    ) {
        DocumentCover(
            url = document.backgroundUrl,
            title = document.title,
            modifier = Modifier
                .fillMaxWidth()
                .height(AppDimens.LibraryCardCoverHeight),
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(AppDimens.Space12),
        ) {
            StatusBadge(text = document.typeTitle, tone = StatusBadgeTone.Info)
            Spacer(Modifier.height(AppDimens.Space8))
            Text(
                text = document.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (document.view) documentPriceLabel(document) else "\u00A0",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
        Column(
            modifier = modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(AppDimens.Space8),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(
                text = title.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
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
    AppCard(modifier = Modifier.width(AppDimens.ExploreFeaturedCardWidth)) {
        StatusBadge(text = stringResource(Res.string.explore_new), tone = StatusBadgeTone.Info)
        Spacer(Modifier.height(AppDimens.Space8))
        Text(
            content.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppDimens.Space4))
        Text(
            content.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.heightIn(max = AppDimens.AvatarSize),
        )
        Spacer(Modifier.height(AppDimens.Space8))
        Text(
            stringResource(Res.string.explore_by_author, content.author),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
