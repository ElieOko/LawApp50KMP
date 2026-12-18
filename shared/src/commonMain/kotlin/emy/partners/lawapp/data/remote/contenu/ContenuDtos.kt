package emy.partners.lawapp.data.remote.contenu

import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.sanitizeServerText
import emy.partners.lawapp.data.remote.sanitizeServerTextOrEmpty
import emy.partners.lawapp.domain.models.publicAuthorLabel
import emy.partners.lawapp.domain.models.publicUserTag
import emy.partners.lawapp.domain.models.publisherFullName
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class ContenuListResponse(
    val contenu: List<ContenuFeedItemDto> = emptyList(),
)

@Serializable
data class ContenuFeedItemDto(
    val contenu: ContenuEntityDto? = null,
    val typeContenu: TypeContenuDto? = null,
    val scope: List<ScopeDto> = emptyList(),
    val user: ContenuUserDto? = null,
    val commentaires: List<ContenuCommentWrapperDto> = emptyList(),
    val likes: List<ContenuLikeWrapperDto> = emptyList(),
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ContenuEntityDto(
    val id: Long? = null,
    val userId: Long? = null,
    val typeContenuId: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val fileContent: String? = null,
    @SerialName("isActive")
    val active: Boolean? = null,
    @JsonNames("is_interactive", "isInteractive")
    val interactive: Boolean? = null,
    val createdAt: String? = null,
)

@Serializable
data class TypeContenuDto(
    val id: Long? = null,
    val name: String? = null,
    val active: Boolean? = null,
) {
    fun displayLabel(english: Boolean = false): String {
        val raw = name.sanitizeServerTextOrEmpty()
        return when (raw.uppercase()) {
            "TEXTE", "TEXT" -> if (english) "Text" else "Texte"
            "IMAGE" -> "Image"
            "VIDEO" -> if (english) "Video" else "Vidéo"
            "AUDIO" -> "Audio"
            "LIEN", "LINK" -> if (english) "Link" else "Lien"
            "STORY" -> "Story"
            "LIVE" -> "Live"
            "PDF" -> "PDF"
            else -> raw.ifBlank { "Type ${id ?: ""}" }.trim()
        }
    }
}

@Serializable
data class ScopeDto(
    val id: Long? = null,
    val name: String? = null,
)

@Serializable
data class ContenuUserDto(
    val userId: Long? = null,
    val email: String? = null,
    val username: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    @SerialName("isPremium")
    val premium: Boolean? = null,
    @SerialName("isCertified")
    val certified: Boolean? = null,
) {
    val displayName: String
        get() = publicAuthorLabel(
            username = username,
            firstName = firstName,
            lastName = lastName,
            userId = userId,
        )
}

@Serializable
data class ContenuCommentWrapperDto(
    val commentaire: ContenuCommentDto? = null,
    val user: ContenuUserDto? = null,
)

@Serializable
data class ContenuCommentDto(
    val id: Long? = null,
    val contenuId: Long? = null,
    val userId: Long? = null,
    val description: String? = null,
    @SerialName("isActive")
    val active: Boolean? = null,
    val createdAt: String? = null,
)

@Serializable
data class ContenuLikeWrapperDto(
    val like: ContenuLikeDto? = null,
    val user: ContenuUserDto? = null,
)

@Serializable
data class ContenuLikeDto(
    val id: Long? = null,
    val contenuId: Long? = null,
    val like: Boolean? = null,
    val userId: Long? = null,
    @SerialName("isActive")
    val active: Boolean? = null,
    val createdAt: String? = null,
)

@Serializable
data class LikeContenuRequest(
    val contenuId: Long,
    val userId: Long,
    val like: Boolean = true,
)

@Serializable
data class CreateCommentaireRequest(
    val contenuId: Long,
    val userId: Long,
    val description: String,
)

@Serializable
data class ContenuFeedItem(
    val id: Long,
    val title: String,
    val description: String,
    val fileContent: String?,
    val typeContenuId: Long?,
    val authorName: String,
    val authorUsername: String,
    val authorUserId: Long? = null,
    val likeCount: Int,
    val commentCount: Int,
    val comments: List<ContenuCommentUi>,
    val likedByMe: Boolean = false,
    val createdAt: String? = null,
    val interactive: Boolean = true,
) {
    val isVideo: Boolean
        get() = typeContenuId == VIDEO_TYPE_CONTENU_ID

    val hasMediaFile: Boolean
        get() = !fileContent.isNullOrBlank()
}

const val TEXT_TYPE_CONTENU_ID = 1L
const val IMAGE_TYPE_CONTENU_ID = 2L
const val VIDEO_TYPE_CONTENU_ID = 3L

const val SCOPE_FREE_ID = 1L
const val SCOPE_PREMIUM_ID = 2L

@Serializable
data class ScopeEntityDto(
    val id: Long? = null,
    val name: String? = null,
    val active: Boolean? = null,
)

data class CreateContenuPayload(
    val userId: Long,
    val typeContenuId: Long,
    val title: String,
    val description: String,
    val scopeId: Long,
    val fileName: String? = null,
    val fileMimeType: String? = null,
    val fileBytes: ByteArray? = null,
    val interactive: Boolean = false,
)

fun resolveTypeContenuId(mimeType: String?, fileName: String?): Long {
    val mime = mimeType.orEmpty().lowercase()
    val name = fileName.orEmpty().lowercase()
    return when {
        mime.startsWith("video/") ||
            name.endsWith(".mp4") ||
            name.endsWith(".mov") ||
            name.endsWith(".webm") ||
            name.endsWith(".mkv") ||
            name.endsWith(".avi") -> VIDEO_TYPE_CONTENU_ID
        mime.startsWith("image/") ||
            name.endsWith(".png") ||
            name.endsWith(".jpg") ||
            name.endsWith(".jpeg") ||
            name.endsWith(".webp") ||
            name.endsWith(".gif") -> IMAGE_TYPE_CONTENU_ID
        else -> TEXT_TYPE_CONTENU_ID
    }
}

@Serializable
data class ContenuCommentUi(
    val id: Long,
    val text: String,
    val authorName: String,
)

@Serializable
data class ContenuFeedCache(
    val likedForUserId: Long? = null,
    val items: List<ContenuFeedItem> = emptyList(),
)

@Serializable
data class LocalLikeEntry(
    val contenuId: Long,
    val liked: Boolean,
)

@Serializable
data class LocalLikesStore(
    val userId: Long? = null,
    val likes: List<LocalLikeEntry> = emptyList(),
)

fun ContenuFeedItemDto.toFeedItem(currentUserId: Long? = null): ContenuFeedItem? {
    val entity = contenu ?: return null
    val id = entity.id ?: return null
    val media = entity.fileContent?.trim()?.takeIf { it.isUsableMediaUrl() }
    val likedByMe = currentUserId != null && likes.any {
        it.like?.userId == currentUserId && it.like.like != false && it.like.active != false
    }
    return ContenuFeedItem(
        id = id,
        title = entity.title.sanitizeServerTextOrEmpty().ifBlank { "Sans titre" },
        description = entity.description.sanitizeServerTextOrEmpty(),
        fileContent = media?.let { resolveMediaUrl(it) },
        typeContenuId = entity.typeContenuId ?: typeContenu?.id,
        authorName = publisherFullName(
            firstName = user?.firstName,
            lastName = user?.lastName,
            username = user?.username,
            userId = user?.userId ?: entity.userId,
        ),
        authorUsername = user?.username
            ?.trim()
            ?.removePrefix("@")
            ?.takeIf { handle ->
                handle.isNotBlank() &&
                    !(handle.startsWith("user") && handle.removePrefix("user").all(Char::isDigit))
            }
            ?.let { "@$it" }
            .orEmpty(),
        authorUserId = user?.userId ?: entity.userId,
        likeCount = likes.count { it.like?.active != false && it.like?.like != false },
        commentCount = commentaires.count { it.commentaire?.active != false },
        comments = commentaires.mapNotNull { wrapper ->
            val comment = wrapper.commentaire ?: return@mapNotNull null
            ContenuCommentUi(
                id = comment.id ?: return@mapNotNull null,
                text = comment.description.sanitizeServerTextOrEmpty(),
                authorName = publicAuthorLabel(
                    username = wrapper.user?.username,
                    firstName = wrapper.user?.firstName,
                    lastName = wrapper.user?.lastName,
                    userId = wrapper.user?.userId ?: comment.userId,
                ),
            )
        },
        likedByMe = likedByMe,
        createdAt = entity.createdAt,
        interactive = entity.interactive != false,
    )
}

fun String.isUsableMediaUrl(): Boolean {
    val value = trim()
    if (value.isBlank()) return false
    val lowered = value.lowercase()
    if (lowered == "string" || lowered == "null" || lowered == "undefined") return false
    if (value.startsWith("http://") || value.startsWith("https://")) return true
    if (value.startsWith("/")) return true
    // Relative storage path sometimes returned without scheme.
    if (value.contains("/") && (lowered.endsWith(".png") || lowered.endsWith(".jpg") ||
            lowered.endsWith(".jpeg") || lowered.endsWith(".webp") || lowered.endsWith(".gif") ||
            lowered.endsWith(".mp4") || lowered.endsWith(".mov"))
    ) {
        return true
    }
    return false
}

fun resolveMediaUrl(raw: String): String {
    val value = raw.trim()
    return when {
        value.startsWith("http://") || value.startsWith("https://") -> value
        value.startsWith("/") -> "${ApiConfig.BASE_URL}$value"
        else -> "${ApiConfig.BASE_URL}/$value"
    }
}
