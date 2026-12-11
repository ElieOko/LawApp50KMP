package emy.partners.lawapp.data.remote.document

/**
 * Converts a picked image (PNG/JPEG/WebP) into a single-page PDF for the document API.
 */
expect fun convertImageBytesToPdf(imageBytes: ByteArray): ByteArray?

/**
 * Writes bytes to a cache file and returns a local path the PDF viewer can open.
 */
expect fun writeCacheFile(bytes: ByteArray, fileName: String): String?
