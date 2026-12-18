package emy.partners.lawapp.data.remote.document

import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.domain.models.publisherFullName
import emy.partners.lawapp.data.remote.createFileHttpClient
import emy.partners.lawapp.data.remote.createHttpClient
import emy.partners.lawapp.data.remote.extractArray
import emy.partners.lawapp.data.remote.extractMessage
import emy.partners.lawapp.data.remote.extractObject
import emy.partners.lawapp.data.remote.formatApiError
import emy.partners.lawapp.data.remote.runCatchingExceptCancellation
import emy.partners.lawapp.data.remote.withBearerToken
import emy.partners.lawapp.data.remote.withMultipartBearerToken
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement

class DocumentApiException(message: String) : Exception(message)

class DocumentApi(
    private val client: HttpClient = createHttpClient(),
    private val fileClient: HttpClient = createFileHttpClient(),
    private val json: Json = AppJson,
) {
    suspend fun listTypeDocuments(accessToken: String): Result<List<TypeDocumentDto>> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/type-document")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw DocumentApiException(
                formatApiError(body, response.status.value, "Chargement des types de document impossible")
            )
        }
        json.extractArray(body, "typeDocuments", "typeDocument", "types", "data", "content", "items")
            .mapNotNull { element ->
                runCatching { json.decodeFromJsonElement(TypeDocumentDto.serializer(), element) }.getOrNull()
            }
            .mapNotNull { it.toTypeDocument() }
    }

    suspend fun listDevises(): Result<List<DeviseDto>> = runCatching {
        val response = client.get("${ApiConfig.BASE_URL}/api/v1/public/payment/devises")
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw DocumentApiException(
                formatApiError(body, response.status.value, "Chargement des devises impossible")
            )
        }
        json.extractArray(body, "devises", "devise", "data", "content", "items")
            .mapNotNull { element ->
                runCatching { json.decodeFromJsonElement(DeviseDto.serializer(), element) }.getOrNull()
            }
            .mapNotNull { it.toDevise() }
    }

    suspend fun listDocuments(
        accessToken: String,
        resourceKind: String? = DOCUMENT_RESOURCE_KIND_EXPLORE,
    ): Result<List<DocumentEntityDto>> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/document")
            withBearerToken(accessToken)
            if (!resourceKind.isNullOrBlank()) {
                parameter("resourceKind", resourceKind)
            }
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw DocumentApiException(
                formatApiError(body, response.status.value, "Chargement des documents impossible")
            )
        }
        decodeDocuments(body)
    }

    suspend fun getDocument(accessToken: String, id: Long): Result<DocumentEntityDto> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/private/document/$id")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw DocumentApiException(
                formatApiError(body, response.status.value, "Chargement du document impossible")
            )
        }
        val obj = json.extractObject(body, "document", "data", "content")
            ?: throw DocumentApiException("Document introuvable")
        json.decodeFromJsonElement(DocumentEntityDto.serializer(), obj)
    }

    suspend fun uploadDocument(
        accessToken: String,
        payload: PublishDocumentPayload,
    ): Result<DocumentEntityDto> = runCatching {
        val response = client.submitFormWithBinaryData(
            url = "${ApiConfig.BASE_URL}/api/v1/private/document/upload",
            formData = formData {
                append("title", payload.title)
                append("description", payload.description)
                append("typeDocument", payload.typeDocumentId.toString())
                append("resourceKind", payload.resourceKind)
                append("price", payload.price.toString())
                payload.deviseId?.let { append("deviseId", it.toString()) }
                payload.commissionPercent?.let { append("commissionPercent", it.toString()) }
                append("is_view", payload.view.toString())
                append("view", payload.view.toString())
                append(
                    key = "fileBook",
                    value = payload.fileBytes,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, payload.fileMimeType)
                        append(HttpHeaders.ContentDisposition, "filename=\"${payload.fileName}\"")
                    },
                )
                val backgroundBytes = payload.backgroundBytes
                if (backgroundBytes != null && backgroundBytes.isNotEmpty()) {
                    append(
                        key = "backGroundImage",
                        value = backgroundBytes,
                        headers = Headers.build {
                            append(
                                HttpHeaders.ContentType,
                                payload.backgroundMimeType?.takeIf { it.isNotBlank() } ?: "image/jpeg",
                            )
                            append(
                                HttpHeaders.ContentDisposition,
                                "filename=\"${payload.backgroundFileName ?: "cover.jpg"}\"",
                            )
                        },
                    )
                }
            },
        ) {
            withMultipartBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw DocumentApiException(
                formatApiError(body, response.status.value, "Publication du document impossible")
            )
        }
        val obj = json.extractObject(body, "document", "data", "content")
        if (obj != null) {
            json.decodeFromJsonElement(DocumentEntityDto.serializer(), obj)
        } else {
            decodeDocuments(body).firstOrNull()
                ?: DocumentEntityDto(title = payload.title, description = payload.description)
        }
    }

    suspend fun downloadBytes(url: String, accessToken: String?): ByteArray {
        decodeDocumentDataUrl(url)?.takeIf { it.isNotEmpty() }?.let { return it }
        val visited = mutableSetOf<String>()
        var current = resolveDocumentUrl(url)
        var lastError: String? = null
        repeat(4) {
            if (!visited.add(current)) {
                throw DocumentApiException(lastError ?: "Téléchargement du fichier impossible")
            }
            when (val outcome = fetchPublicFile(current)) {
                is FileFetch.Bytes -> return outcome.bytes
                is FileFetch.Redirect -> {
                    lastError = outcome.error
                    current = outcome.nextUrl
                }
                is FileFetch.Failed -> {
                    lastError = outcome.error
                    val token = accessToken?.takeIf { it.isNotBlank() }
                    if (token == null || !shouldRetryFileWithAuth(current)) {
                        throw DocumentApiException(lastError)
                    }
                    when (val auth = fetchPublicFile(current, token)) {
                        is FileFetch.Bytes -> return auth.bytes
                        is FileFetch.Redirect -> {
                            lastError = auth.error
                            current = auth.nextUrl
                        }
                        is FileFetch.Failed -> {
                            throw DocumentApiException(auth.error)
                        }
                    }
                }
            }
        }
        throw DocumentApiException(lastError ?: "Téléchargement du fichier impossible")
    }

    private suspend fun fetchPublicFile(fileUrl: String, accessToken: String? = null): FileFetch {
        val response = fileClient.get {
            url.takeFrom(fileUrl)
            headers.remove(HttpHeaders.ContentType)
            headers.remove(HttpHeaders.Authorization)
            if (!accessToken.isNullOrBlank()) {
                withBearerToken(accessToken)
            }
            header(HttpHeaders.Accept, "application/pdf,application/octet-stream,image/*,*/*")
        }
        val bytes = runCatching { response.bodyAsBytes() }.getOrDefault(ByteArray(0))
        val text = runCatching { bytes.decodeToString() }.getOrNull().orEmpty()
        val publicLink = if (bytes.looksLikeJson() || looksLikePlainUrl(text) || !response.status.isSuccess()) {
            extractPublicFileUrl(text)?.takeIf { it != fileUrl }
        } else {
            null
        }
        if (publicLink != null) {
            return FileFetch.Redirect(publicLink, "Lien public")
        }
        if (!response.status.isSuccess()) {
            val message = json.extractMessage(text)
                ?: "Téléchargement du fichier impossible (${response.status.value})"
            return FileFetch.Failed(message)
        }
        if (bytes.isEmpty()) {
            return FileFetch.Failed("Fichier vide")
        }
        if (bytes.looksLikeJson()) {
            return FileFetch.Failed("Le serveur a renvoyé un lien public invalide.")
        }
        return FileFetch.Bytes(bytes)
    }

    private sealed class FileFetch {
        class Bytes(val bytes: ByteArray) : FileFetch()
        class Redirect(val nextUrl: String, val error: String?) : FileFetch()
        class Failed(val error: String) : FileFetch()
    }

    private fun decodeDocuments(body: String): List<DocumentEntityDto> {
        return json.extractArray(
            body,
            "documents",
            "document",
            "data",
            "content",
            "items",
        ).mapNotNull { element ->
            runCatching { json.decodeFromJsonElement(DocumentEntityDto.serializer(), element) }.getOrNull()
        }
    }
}

object DocumentRepository {
    private val api = DocumentApi()

    private val documentsState = MutableStateFlow<List<LibraryDocument>>(emptyList())
    private val typesState = MutableStateFlow<List<TypeDocumentDto>>(emptyList())
    private val devisesState = MutableStateFlow<List<DeviseDto>>(emptyList())
    private val publisherNames = MutableStateFlow<Map<Long, String>>(emptyMap())

    fun cachedDocuments(): List<LibraryDocument> = documentsState.value
    fun cachedTypes(): List<TypeDocumentDto> = typesState.value
    fun cachedDevises(): List<DeviseDto> = devisesState.value
    fun observeDocuments(): StateFlow<List<LibraryDocument>> = documentsState
    fun observeTypes(): StateFlow<List<TypeDocumentDto>> = typesState
    fun observeDevises(): StateFlow<List<DeviseDto>> = devisesState
    fun observePublisherNames(): StateFlow<Map<Long, String>> = publisherNames

    fun documentById(id: Long): LibraryDocument? = documentsState.value.firstOrNull { it.id == id }

    fun cachedLocalPdf(url: String): String? {
        val value = url.trim()
        if (value.isEmpty()) return null
        if (value.startsWith("content:") || value.startsWith("file:") || value.startsWith("/")) {
            return value
        }
        return cachedCacheFile(documentCacheFileName(value))
    }

    fun clearSessionData() {
        documentsState.value = emptyList()
        publisherNames.value = emptyMap()
    }

    suspend fun loadTypes(forceRefresh: Boolean = false): Result<List<TypeDocumentDto>> {
        if (!forceRefresh) {
            typesState.value.takeIf { it.isNotEmpty() }?.let { return Result.success(it) }
        }
        val token = requireToken() ?: return Result.failure(
            DocumentApiException("Connectez-vous pour charger les types de document.")
        )
        return api.listTypeDocuments(token).onSuccess { typesState.value = it }
    }

    suspend fun loadDevises(forceRefresh: Boolean = false): Result<List<DeviseDto>> {
        if (!forceRefresh) {
            devisesState.value.takeIf { it.isNotEmpty() }?.let { return Result.success(it) }
        }
        return api.listDevises().onSuccess { devisesState.value = it }
    }

    suspend fun loadDocuments(forceRefresh: Boolean = false): Result<List<LibraryDocument>> {
        val epoch = UserDataScope.snapshot()
        return runCatchingExceptCancellation {
            if (!forceRefresh) {
                documentsState.value.takeIf { it.isNotEmpty() }?.let { return Result.success(it) }
            }
            val token = requireToken() ?: throw DocumentApiException(
                "Connectez-vous pour voir la bibliothèque Explorer."
            )
            val types = typesState.value.ifEmpty { loadTypes().getOrDefault(emptyList()) }
            val devises = devisesState.value.ifEmpty { loadDevises().getOrDefault(emptyList()) }
            val filtered = api.listDocuments(token, DOCUMENT_RESOURCE_KIND_EXPLORE)
            val entities = if (filtered.isSuccess) {
                val items = filtered.getOrDefault(emptyList())
                if (items.isNotEmpty()) {
                    items
                } else {
                    api.listDocuments(token, resourceKind = null).getOrDefault(items)
                }
            } else {
                api.listDocuments(token, resourceKind = null).getOrElse {
                    throw filtered.exceptionOrNull() ?: it
                }
            }
            val mapped = entities.mapNotNull { it.toLibraryDocument(types, devises) }
                .sortedByDescending { it.publishedAt.orEmpty() }
            if (UserDataScope.isCurrent(epoch)) {
                documentsState.value = mapped
            }
            mapped
        }.onFailure { error ->
            AuthRepository.clearSessionIfAuthFailure(error)
        }
    }

    suspend fun refreshDocuments(): Result<List<LibraryDocument>> = loadDocuments(forceRefresh = true)

    suspend fun loadDocument(id: Long): Result<LibraryDocument> {
        documentById(id)?.let { return Result.success(it) }
        val token = requireToken() ?: return Result.failure(
            DocumentApiException("Connectez-vous pour ouvrir ce document.")
        )
        val types = typesState.value.ifEmpty { loadTypes().getOrDefault(emptyList()) }
        val devises = devisesState.value.ifEmpty { loadDevises().getOrDefault(emptyList()) }
        return api.getDocument(token, id).mapCatching { dto ->
            dto.toLibraryDocument(types, devises)
                ?: throw DocumentApiException("Document introuvable")
        }.onSuccess { loaded ->
            val current = documentsState.value
            documentsState.value = listOf(loaded) + current.filterNot { it.id == loaded.id }
        }
    }

    suspend fun publishDocument(
        title: String,
        description: String,
        typeDocumentId: Long,
        price: Long,
        deviseId: Long?,
        fileName: String,
        fileMimeType: String?,
        fileUri: String,
        backgroundFileName: String? = null,
        backgroundMimeType: String? = null,
        backgroundUri: String? = null,
        view: Boolean = false,
    ): Result<LibraryDocument> {
        val token = requireToken() ?: return Result.failure(
            DocumentApiException("Connectez-vous pour publier un document.")
        )
        val originalBytes = emy.partners.lawapp.data.remote.contenu.readUriBytes(fileUri)
        if (originalBytes == null || originalBytes.isEmpty()) {
            return Result.failure(DocumentApiException("Impossible de lire le fichier sélectionné."))
        }
        val prepared = prepareFileBook(
            fileName = fileName,
            fileMimeType = fileMimeType,
            bytes = originalBytes,
        ) ?: return Result.failure(
            DocumentApiException("Le fichier doit être un PDF. Les images sont converties automatiquement.")
        )
        val backgroundBytes = backgroundUri?.takeIf { it.isNotBlank() }?.let { uri ->
            emy.partners.lawapp.data.remote.contenu.readUriBytes(uri)
        }
        val safePrice = price.coerceAtLeast(0L)
        val payload = PublishDocumentPayload(
            title = title.trim(),
            description = description.trim(),
            typeDocumentId = typeDocumentId,
            price = safePrice,
            deviseId = deviseId,
            commissionPercent = DOCUMENT_COMMISSION_PERCENT.takeIf { safePrice > 0L },
            fileName = prepared.first,
            fileMimeType = prepared.second,
            fileBytes = prepared.third,
            backgroundFileName = backgroundFileName,
            backgroundMimeType = backgroundMimeType,
            backgroundBytes = backgroundBytes,
            view = view,
        )
        val types = typesState.value.ifEmpty { loadTypes().getOrDefault(emptyList()) }
        val devises = devisesState.value.ifEmpty { loadDevises().getOrDefault(emptyList()) }
        return api.uploadDocument(token, payload).mapCatching { dto ->
            dto.toLibraryDocument(types, devises) ?: LibraryDocument(
                id = dto.id ?: 0L,
                userId = dto.userId,
                title = title.trim(),
                description = description.trim(),
                typeDocumentId = typeDocumentId,
                typeTitle = types.firstOrNull { it.id == typeDocumentId }?.titre.orEmpty().ifBlank { "Document" },
                backgroundUrl = null,
                fileUrl = null,
                price = price,
                deviseId = deviseId,
                deviseCode = devises.firstOrNull { it.id == deviseId }?.code,
                publishedAt = dto.datePublication,
                resourceKind = DOCUMENT_RESOURCE_KIND_EXPLORE,
                premium = price > 0L,
                isPdf = true,
                isImage = false,
                view = view,
                publisherName = AuthRepository.currentSession?.profile?.let { profile ->
                    publisherFullName(
                        firstName = profile.firstName,
                        lastName = profile.lastName,
                        fullName = profile.fullName,
                        username = profile.username,
                        userId = profile.userId,
                    )
                }.orEmpty(),
            )
        }.onSuccess { created ->
            val current = documentsState.value
            documentsState.value = listOf(created) + current.filterNot { it.id == created.id }
        }
    }

    suspend fun resolvePublisherName(userId: Long): String? {
        if (userId <= 0L) return null
        publisherNames.value[userId]?.let { return it }
        val self = AuthRepository.currentSession?.profile?.takeIf { it.userId == userId }
        val profile = self ?: AuthRepository.fetchProfileById(userId)
        val name = publisherFullName(
            firstName = profile?.firstName,
            lastName = profile?.lastName,
            fullName = profile?.fullName,
            username = profile?.username,
            userId = profile?.userId ?: userId,
        ).takeUnless { it.isBlank() || it.startsWith("user") }
        if (!name.isNullOrBlank()) {
            publisherNames.value = publisherNames.value + (userId to name)
            documentsState.value = documentsState.value.map { document ->
                if (document.userId == userId && document.publisherName.isBlank()) {
                    document.copy(publisherName = name)
                } else {
                    document
                }
            }
        }
        return name
    }

    suspend fun prepareLocalPdf(url: String): Result<String> = runCatchingExceptCancellation {
        val value = url.trim()
        if (value.startsWith("content:") || value.startsWith("file:") || value.startsWith("/")) {
            return@runCatchingExceptCancellation value
        }
        cachedCacheFile(documentCacheFileName(value))?.let { return@runCatchingExceptCancellation it }
        decodeDocumentDataUrl(value)?.takeIf { it.isNotEmpty() }?.let { bytes ->
            val suffix = if (bytes.looksLikePdf()) "pdf" else "bin"
            return@runCatchingExceptCancellation writeCacheFile(bytes, "explore-data.${value.hashCode()}.$suffix")
                ?: throw DocumentApiException("Impossible d’enregistrer le PDF localement.")
        }
        val token = AuthRepository.liveAccessToken()
        val bytes = api.downloadBytes(resolveDocumentUrl(value), token)
        val suffix = if (bytes.looksLikePdf()) "pdf" else "bin"
        writeCacheFile(bytes, "explore-${value.hashCode()}.$suffix")
            ?: throw DocumentApiException("Impossible d’enregistrer le PDF localement.")
    }

    private fun requireToken(): String? = AuthRepository.liveAccessToken()
}
