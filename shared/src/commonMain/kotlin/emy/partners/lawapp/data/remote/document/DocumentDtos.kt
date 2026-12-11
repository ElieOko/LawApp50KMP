package emy.partners.lawapp.data.remote.document

import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.contenu.isUsableMediaUrl
import emy.partners.lawapp.data.remote.contenu.resolveMediaUrl
import emy.partners.lawapp.data.remote.sanitizeServerTextOrEmpty
import kotlinx.serialization.Serializable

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

@Serializable
data class DocumentEntityDto(
    val id: Long? = null,
    val userId: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val typeDocument: Long? = null,
    val backGroundImage: String? = null,
    val fileBook: String? = null,
    val price: Long? = null,
    val deviseId: Long? = null,
    val datePublication: String? = null,
    val resourceKind: String? = null,
    val active: Boolean? = null,
    val premium: Boolean? = null,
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
)

data class PublishDocumentPayload(
    val title: String,
    val description: String,
    val typeDocumentId: Long,
    val resourceKind: String = DOCUMENT_RESOURCE_KIND_EXPLORE,
    val price: Long,
    val deviseId: Long?,
    val commissionPercent: Double = DOCUMENT_COMMISSION_PERCENT,
    val fileName: String,
    val fileMimeType: String,
    val fileBytes: ByteArray,
    val backgroundFileName: String? = null,
    val backgroundMimeType: String? = null,
    val backgroundBytes: ByteArray? = null,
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
    val fileRaw = fileBook?.trim()?.takeIf { it.isUsableDocumentUrl() }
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
        isPdf = fileUrl.isPdfUrl() || titleValue.isPdfName(),
        isImage = fileUrl.isImageUrl(),
    )
}

fun String.isUsableDocumentUrl(): Boolean {
    val value = trim()
    if (value.isBlank()) return false
    if (isUsableMediaUrl()) return true
    val lowered = value.lowercase()
    if (lowered == "string" || lowered == "null" || lowered == "undefined") return false
    return lowered.endsWith(".pdf") ||
        lowered.contains(".pdf?") ||
        lowered.contains("/pdf") ||
        value.contains("/")
}

fun resolveDocumentUrl(raw: String): String {
    val value = raw.trim()
    return when {
        value.startsWith("http://") || value.startsWith("https://") -> value
        value.startsWith("/") -> "${ApiConfig.BASE_URL}$value"
        else -> resolveMediaUrl(value)
    }
}

fun String?.isPdfUrl(): Boolean {
    val value = orEmpty().lowercase()
    if (value.isBlank()) return false
    return value.contains("application/pdf") ||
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
