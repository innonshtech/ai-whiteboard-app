package com.avitrisphare.whiteboard.presentation.threed

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.Toast
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.avitrisphare.whiteboard.domain.model.ThreeDModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Caches decoded thumbnails by their resource id or URL so scrolling the library grid never
 * re-decodes a bundled resource or re-downloads a remote thumbnail that is already in memory.
 */
private object ThumbnailCache {
    private val cache = LruCache<String, Bitmap>(32)

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

private val LibraryBg = Color(0xFFF6F7FB)
private val LibraryCard = Color(0xFFFFFFFF)
private val LibraryInk = Color(0xFF172033)
private val LibraryMuted = Color(0xFF64748B)
private val LibraryAccent = Color(0xFF4F46E5)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreeDLibraryDialog(
    onDismiss: () -> Unit,
    onAddToBoard: (ThreeDModel) -> Unit,
    viewModel: ThreeDViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val models by viewModel.models.collectAsStateWithLifecycle()
    val ready by viewModel.catalogReady.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val notice by viewModel.message.collectAsStateWithLifecycle()
    var opening by remember { mutableStateOf<String?>(null) }

    fun openOnBoard(model: ThreeDModel) {
        if (opening != null) return
        opening = model.id
        scope.launch {
            val localPath = viewModel.ensureLocalFile(model.id)
            opening = null
            if (localPath != null) {
                onAddToBoard(model.copy(localGlbPath = localPath, isDownloaded = true))
            } else {
                Toast.makeText(
                    context,
                    "This model's file is missing on this device and could not be restored. Try Sync catalog.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember(models) {
        listOf("All") + models.map { it.category }.distinct().sorted()
    }
    LaunchedEffect(categories) {
        if (selectedCategory !in categories) selectedCategory = "All"
    }
    LaunchedEffect(notice) {
        notice?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.consumeMessage()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(26.dp),
            color = LibraryBg,
            shadowElevation = 24.dp
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 14.dp, top = 18.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF6366F1), Color(0xFF0EA5E9))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.ViewInAr,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.threed_library_title),
                            color = LibraryInk,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            stringResource(R.string.threed_library_sub_fmt, models.size),
                            color = LibraryMuted,
                            fontSize = 12.5.sp
                        )
                    }
                    if (syncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = LibraryAccent
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        IconButton(onClick = { viewModel.syncCatalog() }) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.threed_sync_catalog),
                                tint = LibraryAccent
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close), tint = LibraryMuted)
                    }
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories.size) { index ->
                        val category = categories[index]
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = {
                                Text(
                                    category,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selectedCategory == category) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Medium
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (category == "All") Icons.Default.Public else Icons.Outlined.Science,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFE0E7FF),
                                selectedLabelColor = Color(0xFF312E81),
                                selectedLeadingIconColor = Color(0xFF4338CA),
                                containerColor = Color(0xFFFFFFFF),
                                labelColor = LibraryMuted
                            )
                        )
                    }
                }

                if (!ready && models.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = LibraryAccent)
                            Spacer(Modifier.height(12.dp))
                            Text("Preparing bundled models…", color = LibraryMuted)
                        }
                    }
                } else {
                    val filtered = if (selectedCategory == "All") {
                        models
                    } else {
                        models.filter { it.category == selectedCategory }
                    }
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = LibraryMuted,
                                    modifier = Modifier.size(42.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text("No models in this category yet", color = LibraryMuted)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { viewModel.syncCatalog() }) {
                                    Text("Sync catalog")
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 205.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                top = 10.dp,
                                bottom = 22.dp
                            )
                        ) {
                            items(filtered, key = { it.id }) { model ->
                                ThreeDModelCard(
                                    model = model,
                                    bundled = model.id in viewModel.bundledModelIds,
                                    downloadProgress = downloadProgress[model.id],
                                    opening = opening == model.id,
                                    thumbnailResId = viewModel.thumbnailResId(model.id),
                                    onDownload = { viewModel.download(model.id) },
                                    onAdd = { openOnBoard(model) }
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
private fun ThreeDModelCard(
    model: ThreeDModel,
    bundled: Boolean,
    downloadProgress: Float?,
    opening: Boolean,
    thumbnailResId: Int,
    onDownload: () -> Unit,
    onAdd: () -> Unit
) {
    val downloaded = model.hasLocalFile
    val downloading = downloadProgress != null
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
            .clickable {
                when {
                    downloaded && !opening -> onAdd()
                    !downloaded && !downloading -> onDownload()
                }
            },
        shape = RoundedCornerShape(18.dp),
        color = LibraryCard,
        shadowElevation = 2.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFEEF2FF), Color(0xFFE0F2FE))
                        )
                    )
            ) {
                ModelThumbnail(
                    model = model,
                    thumbnailResId = thumbnailResId,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = if (bundled) stringResource(R.string.threed_bundled) else stringResource(R.string.threed_cloud),
                        tint = if (bundled) Color(0xFF15803D) else Color(0xFF0369A1),
                        bg = if (bundled) Color(0xFFDCFCE7) else Color(0xFFE0F2FE)
                    )
                    if (model.supportsAnimation) {
                        StatusPill(
                            text = stringResource(R.string.threed_animated),
                            tint = Color(0xFF7C3AED),
                            bg = Color(0xFFEDE9FE)
                        )
                    }
                }
                if (downloaded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = stringResource(R.string.threed_downloaded),
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
            Column(Modifier.padding(12.dp)) {
                Text(
                    model.title,
                    color = LibraryInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    model.category,
                    color = LibraryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    model.description,
                    color = LibraryMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(31.dp)
                )
                Spacer(Modifier.height(8.dp))
                if (downloading) {
                    LinearProgressIndicator(
                        progress = downloadProgress ?: 0f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = LibraryAccent,
                        trackColor = Color(0xFFE2E8F0)
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "Downloading ${((downloadProgress ?: 0f) * 100).toInt()}%",
                        color = LibraryAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Button(
                        onClick = { if (downloaded) onAdd() else onDownload() },
                        enabled = !opening,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (downloaded) LibraryAccent else Color(0xFF0F172A)
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        if (opening) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.threed_opening), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(
                                if (downloaded) Icons.Outlined.ViewInAr else Icons.Default.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (downloaded) {
                                    stringResource(R.string.threed_add_to_board)
                                } else {
                                    "Download · ${formatBytes(model.fileSizeBytes)}"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = downloaded) {
                    Text(
                        stringResource(R.string.threed_ready_offline),
                        color = Color(0xFF16A34A),
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, tint: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(text, color = tint, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ModelThumbnail(
    model: ThreeDModel,
    thumbnailResId: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cacheKey = if (thumbnailResId != 0) "res:$thumbnailResId" else "url:${model.thumbnailUrl}"
    var bitmap by remember(cacheKey) { mutableStateOf(ThumbnailCache.get(cacheKey)) }
    LaunchedEffect(cacheKey) {
        if (bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            if (thumbnailResId != 0) {
                runCatching {
                    context.resources.openRawResource(thumbnailResId).use(BitmapFactory::decodeStream)
                }.getOrNull()
            } else {
                loadRemoteBitmap(model.thumbnailUrl)
            }
        }
        if (loaded != null) {
            ThumbnailCache.put(cacheKey, loaded)
            bitmap = loaded
        }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = model.title,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(modifier, contentAlignment = Alignment.Center) {
            Icon(
                if (model.category.equals("Astronomy", true)) {
                    Icons.Default.Public
                } else {
                    Icons.Outlined.Category
                },
                contentDescription = null,
                tint = Color(0xFF6366F1).copy(alpha = 0.55f),
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

private fun loadRemoteBitmap(url: String?): Bitmap? {
    if (url.isNullOrBlank()) return null
    return runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 5_000
        connection.readTimeout = 8_000
        connection.instanceFollowRedirects = true
        connection.inputStream.use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "—"
    val kb = bytes / 1024.0
    return if (kb < 1024) {
        String.format(Locale.US, "%.0f KB", kb)
    } else {
        String.format(Locale.US, "%.1f MB", kb / 1024.0)
    }
}
