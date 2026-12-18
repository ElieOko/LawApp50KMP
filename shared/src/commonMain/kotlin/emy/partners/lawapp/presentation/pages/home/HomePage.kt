package emy.partners.lawapp.presentation.pages.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.imageLoader
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.contenu.ContenuFeedItem
import emy.partners.lawapp.data.remote.contenu.ContenuRepository
import emy.partners.lawapp.data.remote.document.DocumentRepository
import emy.partners.lawapp.domain.models.Comment
import emy.partners.lawapp.domain.models.ExtraContent
import emy.partners.lawapp.domain.models.User
import emy.partners.lawapp.domain.models.UserGeneratedContent
import emy.partners.lawapp.presentation.components.basics.CommentsSheet
import emy.partners.lawapp.presentation.components.basics.FeedVideoPlayer
import emy.partners.lawapp.presentation.pages.auth.LocalAuthActions
import emy.partners.lawapp.presentation.components.basics.ContentPublication
import emy.partners.lawapp.presentation.components.basics.IconColumnPub
import emy.partners.lawapp.presentation.media.feedMediaImageRequest
import emy.partners.lawapp.presentation.share.shareLawAppInviteWithPoster
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.home_empty
import lawapp.shared.generated.resources.justice
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun HomePage(
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    createdContents: List<UserGeneratedContent> = emptyList(),
    homeRefreshTick: Int = 0,
) {
    HomeBuild(
        modifier = modifier,
        isActive = isActive,
        createdContents = createdContents,
        homeRefreshTick = homeRefreshTick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeBuild(
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    createdContents: List<UserGeneratedContent> = emptyList(),
    homeRefreshTick: Int = 0,
) {
    val sessionEpoch by UserDataScope.epoch.collectAsState()
    var feed by remember(sessionEpoch.generation) { mutableStateOf(ContenuRepository.cachedFeed()) }
    var localLikeOverrides by remember(sessionEpoch.generation) { mutableStateOf<Map<Long, LikeOverride>>(emptyMap()) }
    var isInitialLoading by remember(sessionEpoch.generation) { mutableStateOf(feed.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember(sessionEpoch.generation) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val authActions = LocalAuthActions.current
    val isLoggedIn = sessionEpoch.userId != null &&
        !AuthRepository.currentSession?.accessToken.isNullOrBlank()
    var isSubmittingComment by remember(sessionEpoch.generation) { mutableStateOf(false) }
    var commentError by remember(sessionEpoch.generation) { mutableStateOf<String?>(null) }
    val liquidState = rememberLiquidState()
    val pullState = rememberPullToRefreshState()

    // Recalcule le feed quand le compte connecte change (sans flash de l'ancien profil).
    LaunchedEffect(sessionEpoch.generation) {
        localLikeOverrides = emptyMap()
        val cached = ContenuRepository.cachedFeed()
        feed = cached
        isInitialLoading = cached.isEmpty()
        if (cached.isNotEmpty()) {
            isInitialLoading = false
            return@LaunchedEffect
        }
        ContenuRepository.loadHomeFeed()
            .onSuccess {
                feed = it
                errorMessage = null
            }
            .onFailure {
                errorMessage = it.toUserMessage("Impossible de charger les contenus")
            }
        isInitialLoading = false
    }

    val publisherNames by DocumentRepository.observePublisherNames().collectAsState()
    LaunchedEffect(feed.map { it.id to it.authorUserId }) {
        feed.forEach { item ->
            val userId = item.authorUserId ?: return@forEach
            val known = publisherNames[userId] ?: item.authorName
            if (known.isBlank() || known.startsWith("user")) {
                launch { DocumentRepository.resolvePublisherName(userId) }
            }
        }
    }

    val displayFeed = remember(feed, localLikeOverrides) {
        buildDisplayFeed(feed, localLikeOverrides)
    }
    val initialPage = remember {
        ContenuRepository.indexOfLastViewed(displayFeed)
            .coerceIn(0, (displayFeed.size - 1).coerceAtLeast(0))
    }
    val pagerState: PagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { displayFeed.size.coerceAtLeast(1) },
    )
    var didRestorePage by remember(sessionEpoch.generation) { mutableStateOf(false) }

    // Conserve le contenu en cours quand on quitte Home (autre onglet / page).
    LaunchedEffect(pagerState.currentPage, displayFeed) {
        displayFeed.getOrNull(pagerState.currentPage)?.let { item ->
            ContenuRepository.rememberLastViewedContenuId(item.id)
        }
    }

    // Si le feed arrive apres le montage, revenir au contenu en cours.
    LaunchedEffect(displayFeed) {
        if (didRestorePage || displayFeed.isEmpty()) return@LaunchedEffect
        val target = ContenuRepository.indexOfLastViewed(displayFeed)
        if (target != pagerState.currentPage) {
            pagerState.scrollToPage(target)
        }
        didRestorePage = true
    }


    fun refreshFeed() {
        if (isRefreshing) return
        isRefreshing = true
        scope.launch {
            ContenuRepository.refreshHomeFeed()
                .onSuccess {
                    feed = it
                    errorMessage = null
                    val nextFeed = buildDisplayFeed(it, localLikeOverrides)
                    if (nextFeed.isNotEmpty()) {
                        nextFeed.firstOrNull()?.let { first ->
                            ContenuRepository.rememberLastViewedContenuId(first.id)
                        }
                        pagerState.scrollToPage(homeRefreshTargetPage())
                    }
                }
                .onFailure {
                    if (feed.isEmpty()) {
                        errorMessage = it.toUserMessage("Impossible de rafraichir les contenus")
                    }
                }
            isRefreshing = false
        }
    }

    LaunchedEffect(homeRefreshTick) {
        if (homeRefreshTick > 0) refreshFeed()
    }

    val imageContext = LocalPlatformContext.current
    LaunchedEffect(pagerState.currentPage, displayFeed) {
        adjacentFeedIndexes(pagerState.currentPage, displayFeed.size).forEach { index ->
            val item = displayFeed.getOrNull(index) ?: return@forEach
            if (!item.hasMediaFile || item.isVideo) return@forEach
            imageContext.imageLoader.enqueue(feedMediaImageRequest(imageContext, item.fileContent))
        }
    }

    val pullColors = homePullRefreshColors()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { refreshFeed() },
        state = pullState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                modifier = Modifier.align(Alignment.TopCenter),
                isRefreshing = isRefreshing,
                state = pullState,
                containerColor = pullColors.container,
                color = pullColors.indicator,
            )
        },
        modifier = modifier.fillMaxSize().background(Color.Black)
    ) {
        when {
            isInitialLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
            errorMessage != null && displayFeed.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(errorMessage.orEmpty(), color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
            displayFeed.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.home_empty), color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
            else -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = homeFeedBeyondViewportPageCount(),
                    ) { pageIndex ->
                        val item = displayFeed[pageIndex]
                        var showComments by remember(item.id) { mutableStateOf(false) }
                        val isRemote = feed.any { it.id == item.id }

                        Box(Modifier.fillMaxSize().background(Color.Black)) {
                            var captionExpanded by remember(item.id) { mutableStateOf(false) }
                            ContenuMedia(
                                item = item,
                                isActivePage = isActive && pagerState.currentPage == pageIndex,
                                onMediaClick = { showComments = false },
                                liquidModifier = Modifier.fillMaxSize().liquefiable(liquidState),
                                overlay = {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.58f),
                                                    )
                                                )
                                            )
                                            .padding(start = 10.dp, end = 4.dp, top = 28.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        ContentPublication(
                                            username = homeAuthorDisplayName(
                                                resolved = item.authorUserId?.let { publisherNames[it] },
                                                authorName = item.authorName,
                                                authorUsername = item.authorUsername,
                                            ),
                                            member = "",
                                            title = item.title.takeIf { it.isNotBlank() && it != "Sans titre" }.orEmpty(),
                                            description = item.description,
                                            expanded = captionExpanded,
                                            onToggleExpand = { captionExpanded = !captionExpanded },
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (item.interactive) {
                                            IconColumnPub(
                                                extra = ExtraContent(
                                                    like = item.likeCount,
                                                    comment = item.commentCount,
                                                ),
                                                liked = item.likedByMe,
                                                onLikeClick = {
                                                    if (!isLoggedIn) {
                                                        authActions.openLogin()
                                                    } else {
                                                        scope.launch {
                                                            if (isRemote) {
                                                                ContenuRepository.toggleLike(item.id)
                                                                    .onSuccess { updated -> feed = updated }
                                                            } else {
                                                                localLikeOverrides = toggleLocalLike(localLikeOverrides, item)
                                                            }
                                                        }
                                                    }
                                                },
                                                eventComment = { showComments = true },
                                                onShareClick = {
                                                    scope.launch { shareLawAppInviteWithPoster() }
                                                },
                                            )
                                        }
                                    }
                                },
                            )
                        }

                        if (showComments) {
                            CommentsSheet(
                                comments = item.comments.map { comment ->
                                    Comment(
                                        id = comment.id,
                                        comment = comment.text,
                                        user = User(
                                            userId = 0,
                                            username = comment.authorName,
                                            profile = "",
                                        )
                                    )
                                },
                                onDismiss = {
                                    showComments = false
                                    commentError = null
                                },
                                canComment = isLoggedIn,
                                isSubmitting = isSubmittingComment,
                                errorMessage = commentError,
                                onLoginRequired = {
                                    showComments = false
                                    authActions.openLogin()
                                },
                                onSubmitComment = { text ->
                                    if (!isLoggedIn) {
                                        showComments = false
                                        authActions.openLogin()
                                        return@CommentsSheet
                                    }
                                    isSubmittingComment = true
                                    commentError = null
                                    scope.launch {
                                        ContenuRepository.addComment(item.id, text)
                                            .onSuccess { updated ->
                                                feed = updated
                                            }
                                            .onFailure { error ->
                                                commentError = error.toUserMessage("Impossible d'envoyer le commentaire")
                                            }
                                        isSubmittingComment = false
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class LikeOverride(
    val liked: Boolean,
    val likeCount: Int,
)

private fun toggleLocalLike(
    current: Map<Long, LikeOverride>,
    item: ContenuFeedItem,
): Map<Long, LikeOverride> {
    val existing = current[item.id]
    val likedNow = existing?.liked ?: item.likedByMe
    val countNow = existing?.likeCount ?: item.likeCount
    val nextLiked = !likedNow
    val nextCount = if (nextLiked) countNow + 1 else (countNow - 1).coerceAtLeast(0)
    return current + (item.id to LikeOverride(nextLiked, nextCount))
}

private fun buildDisplayFeed(
    feed: List<ContenuFeedItem>,
    localLikeOverrides: Map<Long, LikeOverride>,
): List<ContenuFeedItem> {
    // Les publications API n'apparaissent qu'apres pull-to-refresh (pas de doublon local).
    return feed.map { item ->
        val override = localLikeOverrides[item.id] ?: return@map item
        item.copy(likedByMe = override.liked, likeCount = override.likeCount)
    }
}

@Composable
private fun ContenuMedia(
    item: ContenuFeedItem,
    isActivePage: Boolean,
    onMediaClick: () -> Unit,
    liquidModifier: Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    when {
        item.isVideo && item.hasMediaFile -> {
            FeedVideoPlayer(
                url = item.fileContent.orEmpty(),
                isActive = isActivePage,
                modifier = liquidModifier,
                onTap = onMediaClick,
                overlay = overlay,
            )
        }
        item.hasMediaFile -> {
            Box(liquidModifier) {
                AsyncImage(
                    model = feedMediaImageRequest(LocalPlatformContext.current, item.fileContent),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(
                        ColorMatrix().apply { setToSaturation(0.85f) }
                    ),
                    modifier = Modifier.fillMaxSize().clickable(onClick = onMediaClick),
                )
                overlay()
            }
        }
        else -> {
            Box(modifier = liquidModifier.clickable(onClick = onMediaClick)) {
                Image(
                    painter = painterResource(Res.drawable.justice),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(
                        ColorMatrix().apply { setToSaturation(0.55f) }
                    ),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Black.copy(alpha = 0.75f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (item.title.isNotBlank() && item.title != "Sans titre") {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        text = item.description.ifBlank { "Publication LawApp50" },
                        color = Color.White.copy(alpha = 0.94f),
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center
                    )
                }
                overlay()
            }
        }
    }
}

internal fun homeRefreshTargetPage(): Int = 0

internal fun homeFeedBeyondViewportPageCount(): Int = 1

internal fun adjacentFeedIndexes(current: Int, size: Int): List<Int> =
    listOf(current - 1, current, current + 1).filter { it in 0 until size }

internal data class HomePullRefreshColors(
    val container: Color,
    val indicator: Color,
)

internal fun homePullRefreshColors(): HomePullRefreshColors = HomePullRefreshColors(
    container = Color.White,
    indicator = Color(0xFF0F172A),
)

internal fun isHomeTabReselect(
    selectedId: String,
    clickedId: String,
    onTabRoot: Boolean,
): Boolean = selectedId == "Home" && clickedId == "Home" && onTabRoot

internal fun homeAuthorDisplayName(
    resolved: String?,
    authorName: String,
    authorUsername: String,
): String {
    fun usable(value: String?): String? {
        val text = value?.trim().orEmpty()
        if (text.isBlank()) return null
        val handle = text.removePrefix("@")
        if (handle.startsWith("user") && handle.removePrefix("user").all { it.isDigit() }) return null
        return if (text.startsWith("@")) handle else text
    }
    return usable(resolved) ?: usable(authorName) ?: usable(authorUsername) ?: authorName
}

@Composable
@Preview(showBackground = true)
fun HomePreview() {
    HomeBuild()
}
