package com.avitrisphare.whiteboard.presentation.homework

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Xml
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.PanelApi
import com.avitrisphare.whiteboard.data.remote.PanelHomeworkAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipInputStream

enum class AttachmentKind { IMAGE, PDF, TEXT, DOCX, UNSUPPORTED }

fun detectAttachmentKind(attachment: PanelHomeworkAttachment): AttachmentKind {
    val mime = attachment.mimeType.lowercase(Locale.ROOT)
    val name = attachment.name.lowercase(Locale.ROOT)
    val urlPath = attachment.url.substringBefore('?').lowercase(Locale.ROOT)
    fun hasExt(vararg exts: String): Boolean = exts.any { name.endsWith(it) || urlPath.endsWith(it) }

    return when {
        mime.startsWith("image/") || hasExt(".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp") -> AttachmentKind.IMAGE
        mime == "application/pdf" || hasExt(".pdf") -> AttachmentKind.PDF
        mime.contains("wordprocessingml") || hasExt(".docx") -> AttachmentKind.DOCX
        mime.startsWith("text/") || hasExt(".txt", ".md", ".csv", ".json", ".log") -> AttachmentKind.TEXT
        else -> AttachmentKind.UNSUPPORTED
    }
}

/** Extracts plain paragraphs from a .docx ZIP's word/document.xml for in-app preview. */
fun extractDocxParagraphs(bytes: ByteArray): String {
    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            if (entry.name == "word/document.xml") {
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(zis, "UTF-8")
                val out = StringBuilder()
                var currentParagraph = StringBuilder()
                var inText = false
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            val tag = parser.name
                            if (tag == "w:p" || tag == "p") {
                                currentParagraph = StringBuilder()
                            } else if (tag == "w:t" || tag == "t") {
                                inText = true
                            } else if (tag == "w:br" || tag == "br") {
                                currentParagraph.append('\n')
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (inText) currentParagraph.append(parser.text.orEmpty())
                        }
                        XmlPullParser.END_TAG -> {
                            val tag = parser.name
                            if (tag == "w:t" || tag == "t") {
                                inText = false
                            } else if (tag == "w:p" || tag == "p") {
                                val line = currentParagraph.toString().trim()
                                if (line.isNotEmpty()) {
                                    out.append(line).append("\n\n")
                                }
                            }
                        }
                    }
                    event = parser.next()
                }
                return out.toString().trim().ifBlank { "Document has no readable text." }
            }
            entry = zis.nextEntry
        }
    }
    return "Document has no readable content."
}

@Composable
fun HomeworkAttachmentPreviewDialog(
    attachment: PanelHomeworkAttachment,
    panelApi: PanelApi,
    accessToken: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kind = remember(attachment) { detectAttachmentKind(attachment) }

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var imageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var textContent by remember { mutableStateOf<String?>(null) }
    var pdfTempFile by remember { mutableStateOf<File?>(null) }
    var pdfPageCount by remember { mutableStateOf(0) }
    val pdfRenderMutex = remember(attachment.url) { Mutex() }

    DisposableEffect(attachment.url) {
        onDispose {
            pdfTempFile?.delete()
            pdfTempFile = null
        }
    }

    LaunchedEffect(attachment.url) {
        isLoading = true
        errorMessage = null
        if (kind == AttachmentKind.UNSUPPORTED) {
            errorMessage = "Preview is not supported for this file format (${attachment.name})."
            isLoading = false
            return@LaunchedEffect
        }
        when (val res = panelApi.fetchBytes(attachment.url, accessToken)) {
            is ApiCall.Err -> errorMessage = res.message
            is ApiCall.Ok -> {
                val bytes = res.value
                withContext(Dispatchers.IO) {
                    try {
                        when (kind) {
                            AttachmentKind.IMAGE -> {
                                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                if (bmp == null) errorMessage = "Unable to decode image."
                                else imageBitmap = bmp
                            }
                            AttachmentKind.TEXT -> {
                                textContent = bytes.toString(Charsets.UTF_8)
                            }
                            AttachmentKind.DOCX -> {
                                textContent = extractDocxParagraphs(bytes)
                            }
                            AttachmentKind.PDF -> {
                                val temp = File.createTempFile("hw_preview_", ".pdf", context.cacheDir)
                                temp.writeBytes(bytes)
                                val pfd = ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY)
                                val renderer = PdfRenderer(pfd)
                                pdfTempFile = temp
                                pdfPageCount = renderer.pageCount
                                renderer.close()
                                pfd.close()
                                if (pdfPageCount == 0) {
                                    errorMessage = "PDF has no pages."
                                }
                            }
                            AttachmentKind.UNSUPPORTED -> Unit
                        }
                    } catch (e: Exception) {
                        errorMessage = "Failed to preview file: ${e.message ?: "invalid format"}"
                    }
                }
            }
        }
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (kind) {
                            AttachmentKind.IMAGE -> Icons.Default.Image
                            AttachmentKind.PDF -> Icons.Default.PictureAsPdf
                            else -> Icons.Default.Description
                        },
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = attachment.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFF0F172A)
                        )
                        val meta = buildList {
                            add("Preview only")
                            if (kind == AttachmentKind.PDF && pdfPageCount > 0) {
                                add("$pdfPageCount ${if (pdfPageCount == 1) "page" else "pages"}")
                            }
                            if (attachment.size.isNotBlank()) add(attachment.size)
                        }.joinToString(" · ")
                        Text(
                            text = meta,
                            fontSize = 11.5.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFE2E8F0))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color(0xFF334155), modifier = Modifier.size(18.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFFF1F5F9))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> CircularProgressIndicator(color = Color(0xFF2563EB))
                        errorMessage != null -> Text(
                            text = errorMessage.orEmpty(),
                            color = Color(0xFFDC2626),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        kind == AttachmentKind.IMAGE && imageBitmap != null -> {
                            Image(
                                bitmap = imageBitmap!!.asImageBitmap(),
                                contentDescription = attachment.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        kind == AttachmentKind.PDF && pdfTempFile != null && pdfPageCount > 0 -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(pdfPageCount, key = { it }) { pageIndex ->
                                    PdfScrollablePageCard(
                                        file = pdfTempFile!!,
                                        pageIndex = pageIndex,
                                        totalPages = pdfPageCount,
                                        renderMutex = pdfRenderMutex
                                    )
                                }
                            }
                        }
                        (kind == AttachmentKind.TEXT || kind == AttachmentKind.DOCX) && textContent != null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                    .padding(16.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = textContent.orEmpty(),
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    fontFamily = if (kind == AttachmentKind.TEXT) FontFamily.Monospace else FontFamily.SansSerif,
                                    color = Color(0xFF1E293B)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfScrollablePageCard(
    file: File,
    pageIndex: Int,
    totalPages: Int,
    renderMutex: Mutex
) {
    val pageBitmap by produceState<Bitmap?>(initialValue = null, file, pageIndex) {
        value = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                try {
                    val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = PdfRenderer(pfd)
                    val page = renderer.openPage(pageIndex)
                    val scale = 2
                    val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    renderer.close()
                    pfd.close()
                    bmp
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val bmp = pageBitmap
        if (bmp != null) {
            val ratio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = stringResource(R.string.hw_page_fmt, pageIndex + 1),
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF2563EB), modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.hw_page_of_fmt, pageIndex + 1, totalPages),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF64748B)
        )
    }
}
