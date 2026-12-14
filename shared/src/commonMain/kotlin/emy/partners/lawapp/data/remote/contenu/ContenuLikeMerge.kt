package emy.partners.lawapp.data.remote.contenu

/**
 * Overlay local like intents onto a **server** snapshot.
 *
 * If the stored like already matches the server, the server count is kept as-is
 * (no extra +1) and that overlay is dropped. A pending like that the server has
 * not recorded yet keeps the heart filled and adjusts the count once from the
 * server baseline.
 */
data class LikeMergeResult(
    val items: List<ContenuFeedItem>,
    val pendingLocalLikes: Map<Long, Boolean>,
)

internal fun mergeServerLikesWithLocal(
    serverItems: List<ContenuFeedItem>,
    localLikes: Map<Long, Boolean>,
): LikeMergeResult {
    if (localLikes.isEmpty()) {
        return LikeMergeResult(serverItems, emptyMap())
    }
    val remaining = localLikes.toMutableMap()
    val items = serverItems.map { item ->
        val localLiked = remaining[item.id] ?: return@map item
        if (localLiked == item.likedByMe) {
            remaining.remove(item.id)
            item
        } else {
            item.copy(
                likedByMe = localLiked,
                likeCount = if (localLiked) {
                    item.likeCount + 1
                } else {
                    (item.likeCount - 1).coerceAtLeast(0)
                },
            )
        }
    }
    return LikeMergeResult(items, remaining)
}

internal fun encodeLikeContenuBody(contenuId: Long, userId: Long, liked: Boolean): String =
    """{"contenuId":$contenuId,"userId":$userId,"like":$liked}"""
