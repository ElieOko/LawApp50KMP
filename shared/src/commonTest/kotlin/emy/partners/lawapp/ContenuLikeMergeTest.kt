package emy.partners.lawapp

import emy.partners.lawapp.data.remote.contenu.ContenuFeedItem
import emy.partners.lawapp.data.remote.contenu.encodeLikeContenuBody
import emy.partners.lawapp.data.remote.contenu.mergeServerLikesWithLocal
import emy.partners.lawapp.presentation.share.buildShareText
import emy.partners.lawapp.presentation.share.detectShareImageMime
import emy.partners.lawapp.presentation.share.guessShareImageMime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContenuLikeMergeTest {

    @Test
    fun encodesLikeTrueInJsonBody() {
        assertEquals(
            """{"contenuId":42,"userId":7,"like":true}""",
            encodeLikeContenuBody(contenuId = 42, userId = 7, liked = true),
        )
        assertEquals(
            """{"contenuId":42,"userId":7,"like":false}""",
            encodeLikeContenuBody(contenuId = 42, userId = 7, liked = false),
        )
    }

    @Test
    fun keepsServerCountWhenLocalLikeAlreadyMatches() {
        val server = listOf(feedItem(id = 1, likeCount = 2, likedByMe = true))
        val result = mergeServerLikesWithLocal(server, mapOf(1L to true))
        assertEquals(2, result.items.single().likeCount)
        assertTrue(result.items.single().likedByMe)
        assertTrue(result.pendingLocalLikes.isEmpty())
    }

    @Test
    fun overlaysPendingLikeOnceFromServerBaseline() {
        val server = listOf(feedItem(id = 1, likeCount = 1, likedByMe = false))
        val result = mergeServerLikesWithLocal(server, mapOf(1L to true))
        assertEquals(2, result.items.single().likeCount)
        assertTrue(result.items.single().likedByMe)
        assertEquals(mapOf(1L to true), result.pendingLocalLikes)
    }

    @Test
    fun doesNotKeepIncrementingWhenLocalAndServerAgreeAfterRefresh() {
        val first = mergeServerLikesWithLocal(
            listOf(feedItem(id = 1, likeCount = 0, likedByMe = false)),
            mapOf(1L to true),
        )
        assertEquals(1, first.items.single().likeCount)

        val confirmed = mergeServerLikesWithLocal(
            listOf(feedItem(id = 1, likeCount = 1, likedByMe = true)),
            first.pendingLocalLikes,
        )
        assertEquals(1, confirmed.items.single().likeCount)
        assertTrue(confirmed.items.single().likedByMe)
        assertTrue(confirmed.pendingLocalLikes.isEmpty())

        val again = mergeServerLikesWithLocal(
            listOf(feedItem(id = 1, likeCount = 1, likedByMe = true)),
            confirmed.pendingLocalLikes,
        )
        assertEquals(1, again.items.single().likeCount)
    }

    @Test
    fun overlaysPendingUnlikeWithoutGoingNegative() {
        val server = listOf(feedItem(id = 1, likeCount = 0, likedByMe = true))
        val result = mergeServerLikesWithLocal(server, mapOf(1L to false))
        assertEquals(0, result.items.single().likeCount)
        assertFalse(result.items.single().likedByMe)
        assertEquals(mapOf(1L to false), result.pendingLocalLikes)
    }

    @Test
    fun buildsShareTextWithoutRemoteUrl() {
        assertEquals(
            "Titre\nDescription",
            buildShareText("Titre", "Description"),
        )
        assertEquals(
            "",
            buildShareText("Sans titre", "  "),
        )
    }

    @Test
    fun detectsShareImageMimeFromUrlAndBytes() {
        assertEquals(
            "image/jpeg",
            guessShareImageMime("https://storage.googleapis.com/bucket/photo.JPG?X-Goog-Signature=abc"),
        )
        assertEquals("image/png", guessShareImageMime("https://cdn.example/a.png"))
        assertEquals(null, guessShareImageMime("https://storage.googleapis.com/bucket/video.mp4"))
        val jpegHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
        assertEquals("image/jpeg", detectShareImageMime(jpegHeader, "https://storage.googleapis.com/x"))
    }

    private fun feedItem(
        id: Long,
        likeCount: Int,
        likedByMe: Boolean,
    ) = ContenuFeedItem(
        id = id,
        title = "Post",
        description = "",
        fileContent = null,
        typeContenuId = 2,
        authorName = "Auteur",
        authorUsername = "@auteur",
        likeCount = likeCount,
        commentCount = 0,
        comments = emptyList(),
        likedByMe = likedByMe,
    )
}
