package emy.partners.lawapp.data.remote.document

import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.contenu.isUsableMediaUrl
import emy.partners.lawapp.data.remote.contenu.resolveMediaUrl
import emy.partners.lawapp.data.remote.sanitizeServerTextOrEmpty
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNames
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

const val DOCUMENT_RESOURCE_KIND_EXPLORE = "explore"
const val DOCUMENT_COMMISSION_PERCENT = 0.1

@Serializable
data class TypeDocumentDto(
    val id: Long? = null,
    val titre: String? = null,
    val active: Boolean? = null,
)

@Serializable
data class DeviseDto(
    val id: Long? = null,
    val name: String? = null,
    val code: String? = null,
    val tauxLocal: Double? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class DocumentEntityDto(
    val id: Long? = null,
    val userId: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val typeDocument: Long? = null,
    val backGroundImage: String? = null,
    val fileBook: String? = null,
    @JsonNames("publicUrl", "fileUrl", "url", "link")
    val publicLink: String? = null,
    val price: Long? = null,
    val deviseId: Long? = null,
    val datePublication: String? = null,
    val resourceKind: String? = null,
    @JsonNames("isActive")
    val active: Boolean? = null,
    @JsonNames("isPremium")
    val premium: Boolean? = null,
    @JsonNames("is_view")
    val view: Boolean? = null,
)

data class LibraryDocument(
    val id: Long,
    val userId: Long?,
    val title: String,
    val description: String,
    val typeDocumentId: Long?,
    val typeTitle: String,
    val backgroundUrl: String?,
    val fileUrl: String?,
    val price: Long,
    val deviseId: Long?,
    val deviseCode: String?,
    val publishedAt: String?,
    val resourceKind: String?,
    val premium: Boolean,
    val isPdf: Boolean,
    val isImage: Boolean,
    val view: Boolean = true,
)

@Serializable
data class DocumentCreateRequest(
    val userId: Long? = null,
    val title: String,
    val description: String,
    val typeDocument: Long,
    val backGroundImage: String? = null,
    val fileBook: String? = null,
    val price: Long? = null,
    val deviseId: Long? = null,
    val resourceKind: String? = null,
    val commissionPercent: Double? = null,
    @SerialName("is_view")
    val isView: Boolean? = false,
)

data class PublishDocumentPayload(
    val title: String,
    val description: String,
    val typeDocumentId: Long,
    val resourceKind: String = DOCUMENT_RESOURCE_KIND_EXPLORE,
    val price: Long,
    val deviseId: Long?,
    val commissionPercent: Double? = null,
    val fileBook: String,
    val backGroundImage: String? = null,
    val view: Boolean = false,
    val userId: Long? = null,
)

fun TypeDocumentDto.toTypeDocument(): TypeDocumentDto? {
    val id = id ?: return null
    if (active == false) return null
    val titre = titre.sanitizeServerTextOrEmpty().ifBlank { return null }
    return copy(id = id, titre = titre)
}

fun DeviseDto.toDevise(): DeviseDto? {
    val id = id ?: return null
    val label = code?.takeIf { it.isNotBlank() }
        ?: name.sanitizeServerTextOrEmpty().takeIf { it.isNotBlank() }
        ?: return null
    return copy(id = id, code = label, name = name.sanitizeServerTextOrEmpty().ifBlank { label })
}

fun DocumentEntityDto.toLibraryDocument(
    types: List<TypeDocumentDto> = emptyList(),
    devises: List<DeviseDto> = emptyList(),
): LibraryDocument? {
    val id = id ?: return null
    if (active == false) return null
    val fileRaw = resolvedFileReference()
    val backgroundRaw = backGroundImage?.trim()?.takeIf { it.isUsableDocumentUrl() }
    val type = types.firstOrNull { it.id == typeDocument }
    val devise = devises.firstOrNull { it.id == deviseId }
    val fileUrl = fileRaw?.let(::resolveDocumentUrl)
    val titleValue = title.sanitizeServerTextOrEmpty().ifBlank { "Document" }
    return LibraryDocument(
        id = id,
        userId = userId,
        title = titleValue,
        description = description.sanitizeServerTextOrEmpty(),
        typeDocumentId = typeDocument,
        typeTitle = type?.titre.sanitizeServerTextOrEmpty().ifBlank { "Document" },
        backgroundUrl = backgroundRaw?.let(::resolveDocumentUrl),
        fileUrl = fileUrl,
        price = price ?: 0L,
        deviseId = deviseId,
        deviseCode = devise?.code ?: devise?.name,
        publishedAt = datePublication,
        resourceKind = resourceKind,
        premium = premium == true || (price ?: 0L) > 0L,
        isPdf = fileUrl.isPdfUrl() || titleValue.isPdfName() || fileRaw.isPdfUrl(),
        isImage = fileUrl.isImageUrl() || fileRaw.isImageUrl(),
        view = view != false,
    )
}

fun DocumentEntityDto.resolvedFileReference(): String? {
    val candidates = listOf(publicLink, fileBook)
        .mapNotNull { it?.trim()?.takeIf { value -> value.isUsableDocumentUrl() } }
    return candidates.firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
        ?: candidates.firstOrNull()
}

fun String.isUsableDocumentUrl(): Boolean {
    val value = trim()
    if (value.isBlank()) return false
    if (value.startsWith("data:", ignoreCase = true)) return true
    if (isUsableMediaUrl()) return true
    val lowered = value.lowercase()
    if (lowered == "string" || lowered == "null" || lowered == "undefined") return false
    return lowered.endsWith(".pdf") ||
        lowered.contains(".pdf?") ||
        lowered.contains("/pdf") ||
        value.contains("/")
}

internal fun isRemoteDocumentReference(raw: String): Boolean {
    val value = raw.trim()
    return value.startsWith("http://") ||
        value.startsWith("https://") ||
        value.startsWith("/")
}

@OptIn(ExperimentalEncodingApi::class)
internal fun encodeDocumentDataUrl(mimeType: String, bytes: ByteArray): String {
    val mime = mimeType.trim().ifBlank { "application/octet-stream" }
    return "data:$mime;base64,${Base64.encode(bytes)}"
}

@OptIn(ExperimentalEncodingApi::class)
internal fun decodeDocumentDataUrl(value: String): ByteArray? {
    val trimmed = value.trim()
    if (!trimmed.startsWith("data:", ignoreCase = true)) return null
    val comma = trimmed.indexOf(',')
    if (comma <= 5) return null
    val meta = trimmed.substring(5, comma)
    if (!meta.contains("base64", ignoreCase = true)) return null
    return runCatching { Base64.decode(trimmed.substring(comma + 1)) }.getOrNull()
}

internal fun documentFileReference(sourceUri: String, mimeType: String, bytes: ByteArray): String {
    val trimmed = sourceUri.trim()
    if (isRemoteDocumentReference(trimmed)) return trimmed
    return encodeDocumentDataUrl(mimeType, bytes)
}

fun PublishDocumentPayload.toCreateRequest(): DocumentCreateRequest = DocumentCreateRequest(
    userId = userId,
    title = title,
    description = description,
    typeDocument = typeDocumentId,
    backGroundImage = backGroundImage,
    fileBook = fileBook,
    price = price,
    deviseId = deviseId,
    resourceKind = resourceKind,
    commissionPercent = commissionPercent,
    isView = view,
)

fun resolveDocumentUrl(raw: String): String {
    val value = raw.trim().trim('"').replace(" ", "%20")
    return when {
        value.startsWith("http://") || value.startsWith("https://") -> value
        value.startsWith("/") -> "${ApiConfig.BASE_URL}$value"
        else -> resolveMediaUrl(value)
    }
}

internal fun extractPublicFileUrl(bodyText: String): String? {
    val trimmed = bodyText.trim()
    if (trimmed.isBlank()) return null
    val firstLine = trimmed.lineSequence().first().trim().trim('"')
    if (firstLine.startsWith("http://") || firstLine.startsWith("https://")) {
        return resolveDocumentUrl(firstLine)
    }
    val root = runCatching { AppJson.parseToJsonElement(trimmed) }.getOrNull() ?: return null
    val objects = mutableListOf<JsonObject>()
    when (root) {
        is JsonObject -> objects.add(root)
        is JsonArray -> (root.firstOrNull() as? JsonObject)?.let(objects::add)
        else -> Unit
    }
    (objects.firstOrNull()?.get("data") as? JsonObject)?.let(objects::add)
    val keys = listOf(
        "publicLink",
        "publicUrl",
        "public_link",
        "fileUrl",
        "url",
        "link",
        "fileBook",
        "location",
        "href",
    )
    for (obj in objects) {
        for (key in keys) {
            val value = runCatching { obj[key]?.jsonPrimitive?.content }.getOrNull()
                ?.trim()
                ?.takeIf { it.isUsableDocumentUrl() }
            if (value != null) return resolveDocumentUrl(value)
        }
    }
    return null
}

internal fun ByteArray.looksLikeJson(): Boolean {
    val first = firstOrNull { byte ->
        val char = byte.toInt().toChar()
        char != ' ' && char != '\n' && char != '\r' && char != '\t'
    } ?: return false
    val char = first.toInt().toChar()
    return char == '{' || char == '['
}

internal fun ByteArray.looksLikePdf(): Boolean {
    if (size < 4) return false
    return this[0] == '%'.code.toByte() &&
        this[1] == 'P'.code.toByte() &&
        this[2] == 'D'.code.toByte() &&
        this[3] == 'F'.code.toByte()
}

internal fun looksLikePlainUrl(text: String): Boolean {
    val trimmed = text.trim().trim('"')
    return trimmed.startsWith("http://") || trimmed.startsWith("https://")
}

internal fun shouldRetryFileWithAuth(url: String): Boolean {
    val host = ApiConfig.BASE_URL.removePrefix("https://").removePrefix("http://").lowercase()
    val value = url.lowercase()
    return value.contains(host) && value.contains("/api/")
}

fun String?.isPdfUrl(): Boolean {
    val value = orEmpty().lowercase()
    if (value.isBlank()) return false
    return value.contains("application/pdf") ||
        value.startsWith("data:application/pdf") ||
        value.endsWith(".pdf") ||
        value.contains(".pdf?") ||
        value.contains("/pdf")
}

fun String?.isPdfName(): Boolean = orEmpty().lowercase().endsWith(".pdf")

fun String?.isImageUrl(): Boolean {
    val value = orEmpty().lowercase()
    if (value.isBlank()) return false
    return value.contains("image/") ||
        value.endsWith(".png") ||
        value.endsWith(".jpg") ||
        value.endsWith(".jpeg") ||
        value.endsWith(".webp") ||
        value.endsWith(".gif") ||
        value.contains(".png?") ||
        value.contains(".jpg?") ||
        value.contains(".jpeg?")
}

fun pdfFileNameFrom(original: String): String {
    val base = original.substringBeforeLast('.').ifBlank { "document" }
    return "$base.pdf"
}

fun prepareFileBook(
    fileName: String,
    fileMimeType: String?,
    bytes: ByteArray,
): Triple<String, String, ByteArray>? {
    if (bytes.isEmpty()) return null
    val mime = fileMimeType.orEmpty().lowercase()
    val name = fileName.lowercase()
    val isPdf = mime == "application/pdf" || name.endsWith(".pdf")
    if (isPdf) {
        return Triple(
            fileName.ifBlank { "document.pdf" },
            "application/pdf",
            bytes,
        )
    }
    val isImage = mime.startsWith("image/") ||
        name.endsWith(".png") ||
        name.endsWith(".jpg") ||
        name.endsWith(".jpeg") ||
        name.endsWith(".webp") ||
        name.endsWith(".gif")
    if (!isImage) return null
    val pdfBytes = convertImageBytesToPdf(bytes) ?: return null
    return Triple(pdfFileNameFrom(fileName), "application/pdf", pdfBytes)
}
