package emy.partners.lawapp.presentation.components.basics

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.pdf_loading
import lawapp.shared.generated.resources.pdf_page_missing
import lawapp.shared.generated.resources.pdf_zoom_in
import lawapp.shared.generated.resources.pdf_zoom_out
import lawapp.shared.generated.resources.pdf_zoom_reset
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun PlatformPdfViewer(
    uri: String,
    modifier: Modifier
) {
    val context = LocalContext.current
    var holder by remember(uri) { mutableStateOf<PdfHolder?>(null) }
    var errorMessage by remember(uri) { mutableStateOf<String?>(null) }
    var scale by remember(uri) { mutableFloatStateOf(1f) }
    var offsetX by remember(uri) { mutableFloatStateOf(0f) }
    var offsetY by remember(uri) { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    val transformableState = rememberTransformableState { zoomChange, offsetChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 5f)
        if (newScale <= 1f) {
            offsetX = 0f
            offsetY = 0f
        } else {
            offsetX += offsetChange.x
            offsetY += offsetChange.y
        }
        scale = newScale
    }

    DisposableEffect(uri) {
        try {
            val descriptor = openPdfDescriptor(context, uri)
            if (descriptor == null) {
                errorMessage = "Impossible d'ouvrir le PDF."
            } else {
                val renderer = PdfRenderer(descriptor)
                holder = PdfHolder(renderer = renderer, descriptor = descriptor)
                errorMessage = null
            }
        } catch (_: Throwable) {
            errorMessage = "Lecture PDF indisponible pour ce fichier."
        }

        onDispose {
            holder?.renderer?.close()
            holder?.descriptor?.close()
            holder = null
        }
    }

    val pdf = holder
    when {
        errorMessage != null -> {
            Text(
                text = errorMessage ?: "",
                color = Color(0xFFB91C1C),
                fontSize = 12.sp,
                modifier = modifier.padding(AppPdfPadding),
            )
        }

        pdf == null -> {
            Text(
                text = stringResource(Res.string.pdf_loading),
                color = Color(0xFF334155),
                fontSize = 12.sp,
                modifier = modifier.padding(AppPdfPadding),
            )
        }

        else -> {
            val pageCount = pdf.renderer.pageCount.coerceAtLeast(1)
            val maxWidth = context.resources.displayMetrics.widthPixels.coerceAtLeast(1)
            val visiblePage = (listState.firstVisibleItemIndex + 1).coerceIn(1, pageCount)
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(0xFFE2E8F0)),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY,
                        )
                        .transformable(state = transformableState),
                    contentPadding = PaddingValues(
                        start = AppPdfPadding,
                        end = AppPdfPadding,
                        top = 52.dp,
                        bottom = 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(pageCount, key = { it }) { index ->
                        PdfPageImage(
                            renderer = pdf.renderer,
                            index = index,
                            maxWidth = maxWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Text(
                            text = "$visiblePage / $pageCount",
                            color = Color(0xFF334155),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { scale = (scale - 0.25f).coerceAtLeast(1f) }) {
                                Text(stringResource(Res.string.pdf_zoom_out), fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                },
                            ) {
                                Text(stringResource(Res.string.pdf_zoom_reset), fontSize = 12.sp)
                            }
                            TextButton(onClick = { scale = (scale + 0.25f).coerceAtMost(5f) }) {
                                Text(stringResource(Res.string.pdf_zoom_in), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageImage(
    renderer: PdfRenderer,
    index: Int,
    maxWidth: Int,
    modifier: Modifier = Modifier,
) {
    var bitmap by remember(renderer, index, maxWidth) { mutableStateOf<Bitmap?>(null) }
    DisposableEffect(renderer, index, maxWidth) {
        bitmap = renderPdfPage(renderer, index, maxWidth)
        onDispose {
            bitmap?.recycle()
            bitmap = null
        }
    }
    val page = bitmap
    if (page != null) {
        Image(
            bitmap = page.asImageBitmap(),
            contentDescription = "Page ${index + 1}",
            contentScale = ContentScale.FillWidth,
            modifier = modifier.fillMaxWidth(),
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.pdf_page_missing), color = Color(0xFF64748B), fontSize = 12.sp)
        }
    }
}

private val AppPdfPadding = 8.dp
private val pdfRenderLock = Any()

private fun openPdfDescriptor(
    context: android.content.Context,
    uri: String,
): ParcelFileDescriptor? {
    val value = uri.trim()
    if (value.isEmpty()) return null
    if (!value.contains("://") && (value.startsWith("/") || File(value).exists())) {
        return ParcelFileDescriptor.open(File(value), ParcelFileDescriptor.MODE_READ_ONLY)
    }
    val parsed = Uri.parse(value)
    return when (parsed.scheme?.lowercase()) {
        "content", "android.resource" -> context.contentResolver.openFileDescriptor(parsed, "r")
        "file" -> {
            val path = parsed.path ?: return null
            ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY)
        }
        else -> context.contentResolver.openFileDescriptor(parsed, "r")
    }
}

private data class PdfHolder(
    val renderer: PdfRenderer,
    val descriptor: ParcelFileDescriptor
)

private fun renderPdfPage(renderer: PdfRenderer, index: Int, maxWidth: Int): Bitmap? {
    if (index !in 0 until renderer.pageCount) return null
    return synchronized(pdfRenderLock) {
        val page = renderer.openPage(index)
        try {
            val scale = (maxWidth.toFloat() / page.width.toFloat()).coerceIn(1f, 2.5f)
            val width = (page.width * scale).toInt().coerceAtLeast(1)
            val height = (page.height * scale).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(android.graphics.Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        } finally {
            page.close()
        }
    }
}
