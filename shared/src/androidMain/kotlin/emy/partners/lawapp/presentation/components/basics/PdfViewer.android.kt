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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.pdf_loading
import lawapp.shared.generated.resources.pdf_page_missing
import lawapp.shared.generated.resources.pdf_page_next
import lawapp.shared.generated.resources.pdf_page_previous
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
    val holder = remember(uri) { openPdfHolder(context, uri) }
    DisposableEffect(holder) {
        onDispose {
            holder?.renderer?.close()
            holder?.descriptor?.close()
        }
    }
    var scale by remember(uri) { mutableFloatStateOf(1f) }
    var offsetX by remember(uri) { mutableFloatStateOf(0f) }
    var offsetY by remember(uri) { mutableFloatStateOf(0f) }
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

    when {
        holder == null -> {
            Text(
                text = stringResource(Res.string.pdf_loading),
                color = Color(0xFF334155),
                fontSize = 12.sp,
                modifier = modifier.padding(AppPdfPadding),
            )
        }

        holder.error != null -> {
            Text(
                text = holder.error,
                color = Color(0xFFB91C1C),
                fontSize = 12.sp,
                modifier = modifier.padding(AppPdfPadding),
            )
        }

        holder.renderer != null && holder.descriptor != null -> {
            val renderer = holder.renderer
            val pageCount = renderer.pageCount.coerceAtLeast(1)
            val pagerState = rememberPagerState(pageCount = { pageCount })
            val scope = rememberCoroutineScope()
            val maxWidth = context.resources.displayMetrics.widthPixels.coerceAtLeast(1)
            LaunchedEffect(pagerState.currentPage) {
                scale = 1f
                offsetX = 0f
                offsetY = 0f
            }
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(0xFFE2E8F0)),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY,
                        )
                        .transformable(state = transformableState),
                    beyondViewportPageCount = 1,
                    userScrollEnabled = scale <= 1.01f,
                ) { page ->
                    PdfPageImage(
                        renderer = renderer,
                        index = page,
                        maxWidth = maxWidth,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(AppPdfPadding)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White),
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 88.dp, end = 8.dp),
                    color = Color.Transparent,
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Row {
                        PdfSymbolButton(
                            onClick = { scale = (scale - 0.25f).coerceAtLeast(1f) },
                            icon = Icons.Outlined.ZoomOut,
                            description = stringResource(Res.string.pdf_zoom_out),
                        )
                        PdfSymbolButton(
                            onClick = {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            },
                            icon = Icons.Outlined.FitScreen,
                            description = stringResource(Res.string.pdf_zoom_reset),
                        )
                        PdfSymbolButton(
                            onClick = { scale = (scale + 0.25f).coerceAtMost(5f) },
                            icon = Icons.Outlined.ZoomIn,
                            description = stringResource(Res.string.pdf_zoom_in),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PdfSymbolButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    (pagerState.currentPage - 1).coerceAtLeast(0),
                                )
                            }
                        },
                        icon = Icons.Outlined.ChevronLeft,
                        description = stringResource(Res.string.pdf_page_previous),
                        enabled = pagerState.currentPage > 0,
                    )
                    Text(
                        text = "${pagerState.currentPage + 1} / $pageCount",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    PdfSymbolButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    (pagerState.currentPage + 1).coerceAtMost(pageCount - 1),
                                )
                            }
                        },
                        icon = Icons.Outlined.ChevronRight,
                        description = stringResource(Res.string.pdf_page_next),
                        enabled = pagerState.currentPage < pageCount - 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfSymbolButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.clip(CircleShape),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.Transparent,
            contentColor = Color(0xFF0F172A),
            disabledContentColor = Color(0xFF0F172A).copy(alpha = 0.28f),
        ),
    ) {
        Icon(imageVector = icon, contentDescription = description)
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
            contentScale = ContentScale.Fit,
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

private data class PdfHolder(
    val renderer: PdfRenderer? = null,
    val descriptor: ParcelFileDescriptor? = null,
    val error: String? = null,
)

private fun openPdfHolder(
    context: android.content.Context,
    uri: String,
): PdfHolder {
    return try {
        val descriptor = openPdfDescriptor(context, uri)
            ?: return PdfHolder(error = "Impossible d'ouvrir le PDF.")
        PdfHolder(renderer = PdfRenderer(descriptor), descriptor = descriptor)
    } catch (_: Throwable) {
        PdfHolder(error = "Lecture PDF indisponible pour ce fichier.")
    }
}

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
