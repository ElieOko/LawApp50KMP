package emy.partners.lawapp

import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.document.DOCUMENT_COMMISSION_PERCENT
import emy.partners.lawapp.data.remote.document.DOCUMENT_RESOURCE_KIND_EXPLORE
import emy.partners.lawapp.data.remote.document.DeviseDto
import emy.partners.lawapp.data.remote.document.DocumentEntityDto
import emy.partners.lawapp.data.remote.document.PublishDocumentPayload
import emy.partners.lawapp.data.remote.document.TypeDocumentDto
import emy.partners.lawapp.data.remote.document.decodeDocumentDataUrl
import emy.partners.lawapp.data.remote.document.documentCacheFileName
import emy.partners.lawapp.data.remote.document.extractPublicFileUrl
import emy.partners.lawapp.data.remote.document.looksLikePdf
import emy.partners.lawapp.data.remote.document.pdfFileNameFrom
import emy.partners.lawapp.data.remote.document.prepareFileBook
import emy.partners.lawapp.data.remote.document.shouldRetryFileWithAuth
import emy.partners.lawapp.data.remote.document.toDevise
import emy.partners.lawapp.data.remote.document.toLibraryDocument
import emy.partners.lawapp.data.remote.document.toTypeDocument
import emy.partners.lawapp.data.remote.extractArray
import kotlinx.serialization.json.decodeFromJsonElement
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DocumentLibraryMappingTest {

    private val json = AppJson

    @Test
    fun parsesTypesDevisesAndDocumentsFromProdShapes() {
        val typesBody = """
            {"typeDocuments":[
              {"id":3,"titre":"Livre","active":true},
              {"id":4,"titre":"Masque","active":false}
            ]}
        """.trimIndent()
        val types = json.extractArray(typesBody, "typeDocuments", "types", "data")
            .map { json.decodeFromJsonElement(TypeDocumentDto.serializer(), it) }
            .mapNotNull { it.toTypeDocument() }
        assertEquals(1, types.size)
        assertEquals(3L, types.first().id)
        assertEquals("Livre", types.first().titre)

        val devisesBody = """
            {"devises":[
              {"id":2,"name":"Dollar Americain","code":"USD","tauxLocal":1.0},
              {"id":1,"name":"Franc Congolais","code":"CDF","tauxLocal":2250.0}
            ]}
        """.trimIndent()
        val devises = json.extractArray(devisesBody, "devises", "data")
            .map { json.decodeFromJsonElement(DeviseDto.serializer(), it) }
            .mapNotNull { it.toDevise() }
        assertEquals(2, devises.size)
        assertEquals("USD", devises.first().code)

        val documentsBody = """
            {"documents":[{
              "id":12,
              "userId":8,
              "title":"Code civil",
              "description":"Recueil",
              "typeDocument":3,
              "backGroundImage":"/files/cover.png",
              "fileBook":"/files/code-civil.pdf",
              "price":1500,
              "deviseId":1,
              "datePublication":"2026-12-11T10:00:00",
              "resourceKind":"explore",
              "active":true,
              "premium":true
            }]}
        """.trimIndent()
        val documents = json.extractArray(documentsBody, "documents", "document", "data")
            .map { json.decodeFromJsonElement(DocumentEntityDto.serializer(), it) }
            .mapNotNull { it.toLibraryDocument(types, devises) }
        assertEquals(1, documents.size)
        val document = documents.first()
        assertEquals(12L, document.id)
        assertEquals("Livre", document.typeTitle)
        assertEquals("CDF", document.deviseCode)
        assertEquals(1500L, document.price)
        assertTrue(document.premium)
        assertTrue(document.isPdf)
        assertTrue(document.fileUrl.orEmpty().endsWith("/files/code-civil.pdf"))
        assertTrue(document.backgroundUrl.orEmpty().endsWith("/files/cover.png"))
        assertEquals(DOCUMENT_RESOURCE_KIND_EXPLORE, document.resourceKind)
        assertEquals("", document.publisherName)
    }

    @Test
    fun mapsPublisherFullNameFromNestedUser() {
        val body = """
            {"id":12,"title":"Code civil","active":true,"userId":8,
             "user":{"userId":8,"firstName":"Ada","lastName":"Okito","username":"ada.okito"}}
        """.trimIndent()
        val dto = json.decodeFromString(
            emy.partners.lawapp.data.remote.document.DocumentEntityDto.serializer(),
            body,
        )
        val mapped = dto.toLibraryDocument()
        assertNotNull(mapped)
        assertEquals("Ada Okito", mapped.publisherName)
        assertEquals(8L, mapped.userId)
    }

    @Test
    fun prepareFileBookKeepsPdfAndRejectsVideo() {
        val pdf = prepareFileBook(
            fileName = "notes.pdf",
            fileMimeType = "application/pdf",
            bytes = byteArrayOf(37, 80, 68, 70),
        )
        assertNotNull(pdf)
        assertEquals("notes.pdf", pdf.first)
        assertEquals("application/pdf", pdf.second)

        val rejected = prepareFileBook(
            fileName = "clip.mp4",
            fileMimeType = "video/mp4",
            bytes = byteArrayOf(1, 2, 3),
        )
        assertNull(rejected)
        assertEquals("cover.pdf", pdfFileNameFrom("cover.png"))
    }

    @Test
    fun inactiveOrPlaceholderDocumentsAreIgnored() {
        val dto = DocumentEntityDto(
            id = 1,
            title = "Masque",
            fileBook = "string",
            active = false,
        )
        assertNull(dto.toLibraryDocument())
        val placeholder = DocumentEntityDto(
            id = 2,
            title = "Sans fichier",
            fileBook = "string",
            active = true,
        )
        val mapped = placeholder.toLibraryDocument()
        assertNotNull(mapped)
        assertFalse(mapped.isPdf)
        assertEquals(null, mapped.fileUrl)
    }

    @Test
    fun prefersPublicLinkOverStorageKey() {
        val dto = DocumentEntityDto(
            id = 4,
            title = "Code",
            fileBook = "documents/code.pdf",
            publicLink = "https://cdn.lawapp50.com/public/code.pdf",
            active = true,
        )
        val mapped = dto.toLibraryDocument()
        assertNotNull(mapped)
        assertEquals("https://cdn.lawapp50.com/public/code.pdf", mapped.fileUrl)
        assertTrue(mapped.isPdf)
    }

    @Test
    fun extractsPublicLinkFromJsonPayload() {
        val nested = """{"data":{"publicLink":"https://files.example.com/book.pdf"}}"""
        assertEquals("https://files.example.com/book.pdf", extractPublicFileUrl(nested))
        assertEquals(
            "https://cdn.example.com/a.pdf",
            extractPublicFileUrl("https://cdn.example.com/a.pdf"),
        )
        assertTrue("%PDF-1.4".encodeToByteArray().looksLikePdf())
        assertFalse(shouldRetryFileWithAuth("https://cdn.lawapp50.com/public/code.pdf"))
        assertTrue(shouldRetryFileWithAuth("https://backend.lawapp50.com/api/v1/private/document/1"))
    }

    @Test
    fun uploadPayloadKeepsBinariesAndOmitsCommissionOnFreeDocs() {
        val pdf = byteArrayOf(37, 80, 68, 70, 45)
        val cover = byteArrayOf(0xFF.toByte(), 0xD8.toByte())
        val paid = PublishDocumentPayload(
            title = "Code civil",
            description = "Recueil",
            typeDocumentId = 3L,
            price = 1500L,
            deviseId = 1L,
            commissionPercent = DOCUMENT_COMMISSION_PERCENT.takeIf { 1500L > 0L },
            fileName = "code-civil.pdf",
            fileMimeType = "application/pdf",
            fileBytes = pdf,
            backgroundFileName = "cover.jpg",
            backgroundMimeType = "image/jpeg",
            backgroundBytes = cover,
            view = true,
        )
        assertEquals(DOCUMENT_RESOURCE_KIND_EXPLORE, paid.resourceKind)
        assertEquals(0.1, paid.commissionPercent)
        assertEquals("code-civil.pdf", paid.fileName)
        assertTrue(paid.fileBytes.contentEquals(pdf))
        assertTrue(paid.backgroundBytes?.contentEquals(cover) == true)

        val free = PublishDocumentPayload(
            title = "Notes",
            description = "Cours",
            typeDocumentId = 3L,
            price = 0L,
            deviseId = null,
            commissionPercent = DOCUMENT_COMMISSION_PERCENT.takeIf { 0L > 0L },
            fileName = "notes.pdf",
            fileMimeType = "application/pdf",
            fileBytes = pdf,
            view = false,
        )
        assertNull(free.commissionPercent)
        assertNull(free.deviseId)
        assertNull(free.backgroundBytes)
        assertTrue(free.fileBytes.contentEquals(pdf))
    }

    @OptIn(ExperimentalEncodingApi::class)
    @Test
    fun decodeDocumentDataUrlReadsExistingInlineFiles() {
        val pdf = byteArrayOf(37, 80, 68, 70, 45)
        val encoded = "data:application/pdf;base64,${Base64.encode(pdf)}"
        assertTrue(decodeDocumentDataUrl(encoded).contentEquals(pdf))
        assertNull(decodeDocumentDataUrl("https://cdn.lawapp50.com/public/code.pdf"))
    }

    @Test
    fun documentCacheFileNameStaysStableForPrefetch() {
        val url = "https://cdn.lawapp50.com/public/code-civil.pdf"
        assertEquals("explore-${url.hashCode()}.pdf", documentCacheFileName(url))
        assertTrue(documentCacheFileName("data:application/pdf;base64,AAA").startsWith("explore-data."))
    }
}
