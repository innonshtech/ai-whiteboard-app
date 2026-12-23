package com.avitrisphare.whiteboard.presentation.aiteacher

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.PptGenerateResult
import com.avitrisphare.whiteboard.data.remote.PptStyle
import com.avitrisphare.whiteboard.presentation.canvas.BitmapCache
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import com.avitrisphare.whiteboard.presentation.canvas.boardFieldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val STYLE_OPTIONS = listOf(PptStyle.PROFESSIONAL, PptStyle.COLOURFUL, PptStyle.MINIMAL)

private fun PptStyle.label() = when (this) {
    PptStyle.PROFESSIONAL -> "Professional"
    PptStyle.COLOURFUL -> "Colourful"
    PptStyle.MINIMAL -> "Minimal"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PptGeneratorPanel(
    viewModel: CanvasViewModel,
    isDark: Boolean,
    worldPoint: () -> Offset,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var topic by remember { mutableStateOf("") }
    var className by remember { mutableStateOf(viewModel.currentClassroomLabel()) }
    var slideCount by remember { mutableIntStateOf(8) }
    var style by remember { mutableStateOf(PptStyle.PROFESSIONAL) }
    var includeImages by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<PptGenerateResult?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var placed by remember { mutableStateOf(false) }
    var previewIndex by remember { mutableIntStateOf(0) }
    var openingDeck by remember { mutableStateOf(false) }
    var placingSlides by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val fieldColors = boardFieldColors(isDark)

    fun canGenerate() = topic.isNotBlank() && className.isNotBlank() && !isLoading

    fun generate() {
        if (!canGenerate()) return
        scope.launch {
            isLoading = true
            errorMessage = null
            previewIndex = 0
            when (
                val response = viewModel.generatePptDeck(
                    topic.trim(),
                    className.trim(),
                    slideCount.coerceIn(5, 20),
                    includeImages,
                    style
                )
            ) {
                is ApiCall.Ok -> {
                    result = response.value
                    placed = false
                }
                is ApiCall.Err -> errorMessage = response.message
            }
            isLoading = false
        }
    }

    val current = result
    AiSplitWorkspace(
        title = "PPT Generator",
        subtitle = if (placed) "Slides on the board" else "Slides + deck export",
        isDark = isDark,
        onBack = onBack,
        onClose = onDismiss,
        previewTitle = if (isLoading) null else "Preview",
        modifier = modifier,
        leftPane = {
            Column(
                modifier = Modifier
                    .heightIn(max = AiPanelMaxHeight)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "COMPOSE",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = aiSubColor(isDark)
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors = fieldColors
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it },
                    label = { Text("Class") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    colors = fieldColors
                )
                Spacer(Modifier.height(14.dp))
                Text("Slides", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F3F7))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    PptStepperButton(Icons.Default.Remove, isDark, enabled = slideCount > 5) {
                        slideCount = (slideCount - 1).coerceAtLeast(5)
                    }
                    Text("$slideCount", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = aiTitleColor(isDark))
                    PptStepperButton(Icons.Default.Add, isDark, enabled = slideCount < 20) {
                        slideCount = (slideCount + 1).coerceAtMost(20)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Style", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    STYLE_OPTIONS.forEach { option ->
                        AiChoiceChip(option.label(), style == option, isDark) { style = option }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Include images", fontSize = 13.sp, color = aiTitleColor(isDark))
                    Switch(checked = includeImages, onCheckedChange = { includeImages = it })
                }
                Spacer(Modifier.height(18.dp))
                AiPrimaryButton(
                    text = "Generate deck",
                    useSparkleLogo = true,
                    enabled = canGenerate(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { generate() }
                )
            }
        },
        rightPane = {
            when {
                isLoading -> Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AiLoadingState(
                        isDark = isDark,
                        label = "Building your slides...",
                        subtitle = "Creating a ${slideCount}-slide deck for \"${topic.trim()}\"."
                    )
                }
                errorMessage != null -> AiDashedPreviewBox(isDark = isDark) {
                    AiErrorState(errorMessage.orEmpty(), isDark, onRetry = { generate() })
                }
                placed && current != null -> PptPlacedState(
                    result = current,
                    isDark = isDark,
                    onAddAnother = {
                        placed = false
                        result = null
                    },
                    onDone = onDismiss
                )
                current != null -> PptPreviewPane(
                    result = current,
                    previewIndex = previewIndex,
                    onPreviewIndexChange = { previewIndex = it },
                    isDark = isDark,
                    openingDeck = openingDeck,
                    placingSlides = placingSlides,
                    onOpenDeck = {
                        scope.launch {
                            openingDeck = true
                            when (
                                val open = viewModel.openGeneratedPptxOnCanvas(current.pptxUrl, 0f, 0f)
                            ) {
                                is ApiCall.Err -> Toast.makeText(context, open.message, Toast.LENGTH_LONG).show()
                                is ApiCall.Ok -> {
                                    placed = true
                                    Toast.makeText(context, "Deck opened on the board", Toast.LENGTH_SHORT).show()
                                }
                            }
                            openingDeck = false
                        }
                    },
                    onDownloadPdf = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(current.pdfUrl))
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(context, "Couldn't open PDF", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onPlaceSlideImages = {
                        scope.launch {
                            placingSlides = true
                            viewModel.placePptSlidePreviews(current.slideImageUrls, worldPoint())
                            placed = true
                            placingSlides = false
                        }
                    },
                    onRegenerate = { generate() }
                )
                else -> AiDashedPreviewBox(isDark = isDark) {
                    AiEmptyPreviewState(
                        title = "Your deck will appear here",
                        subtitle = "Enter a topic on the left, then tap Generate deck.",
                        isDark = isDark
                    )
                }
            }
        }
    )
}

@Composable
private fun PptPreviewPane(
    result: PptGenerateResult,
    previewIndex: Int,
    onPreviewIndexChange: (Int) -> Unit,
    isDark: Boolean,
    openingDeck: Boolean,
    placingSlides: Boolean,
    onOpenDeck: () -> Unit,
    onDownloadPdf: () -> Unit,
    onPlaceSlideImages: () -> Unit,
    onRegenerate: () -> Unit
) {
    val imageUrls = result.slideImageUrls
    val safeIndex = previewIndex.coerceIn(0, (imageUrls.size - 1).coerceAtLeast(0))
    val slideMeta = result.slides.getOrNull(safeIndex)

    Column {
        AiGradientTopCard(isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    result.topic.ifBlank { "Presentation" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = aiTitleColor(isDark)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${result.slideCount} slides · ${result.style.label()} · ${result.className}",
                    fontSize = 12.sp,
                    color = aiSubColor(isDark)
                )
                Spacer(Modifier.height(12.dp))
                if (imageUrls.isNotEmpty()) {
                    PptSlideImage(imageUrls[safeIndex], slideMeta?.title ?: "Slide ${safeIndex + 1}")
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x0F000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Slideshow, contentDescription = null, tint = aiSubColor(isDark), modifier = Modifier.size(40.dp))
                    }
                }
                slideMeta?.let { slide ->
                    if (slide.title.isNotBlank() || slide.bullets.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(slide.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = aiTitleColor(isDark))
                        slide.bullets.take(4).forEach { bullet ->
                            Text("• $bullet", fontSize = 12.5.sp, color = aiSubColor(isDark), lineHeight = 17.sp)
                        }
                    }
                }
            }
        }
        if (imageUrls.size > 1) {
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(imageUrls) { index, url ->
                    val selected = index == safeIndex
                    Box(
                        modifier = Modifier
                            .width(92.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) AiGradientStart.copy(alpha = 0.18f) else Color.Transparent)
                            .clickableNoRipple { onPreviewIndexChange(index) }
                            .padding(2.dp)
                    ) {
                        PptSlideImage(url, "Thumb ${index + 1}", modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiPrimaryButton(
                text = if (openingDeck) "Opening…" else "Open on board",
                useSparkleLogo = true,
                enabled = !openingDeck && result.pptxUrl.isNotBlank(),
                modifier = Modifier.weight(1.2f),
                onClick = onOpenDeck
            )
            AiSecondaryButton(
                text = if (placingSlides) "Placing…" else "Place images",
                isDark = isDark,
                enabled = !placingSlides && imageUrls.isNotEmpty(),
                modifier = Modifier.weight(1f),
                onClick = onPlaceSlideImages
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiSecondaryButton(
                text = "PDF",
                isDark = isDark,
                icon = Icons.Default.Download,
                enabled = result.pdfUrl.isNotBlank(),
                modifier = Modifier.weight(0.7f),
                onClick = onDownloadPdf
            )
            AiSecondaryButton(
                text = "Regenerate",
                isDark = isDark,
                icon = Icons.Default.Refresh,
                modifier = Modifier.weight(1f),
                onClick = onRegenerate
            )
        }
    }
}

@Composable
private fun PptSlideImage(url: String, contentDescription: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    val context = LocalContext.current
    val bitmapState = produceState<Bitmap?>(initialValue = null, url) {
        value = withContext(Dispatchers.IO) {
            BitmapCache.decodeSampledBitmap(context, url, 1280)
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x0F000000)),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = bitmapState.value
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
            )
        } else {
            CircularProgressIndicator(modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun PptPlacedState(
    result: PptGenerateResult,
    isDark: Boolean,
    onAddAnother: () -> Unit,
    onDone: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AiAddedToBoardBadge(isDark = isDark)
        Spacer(Modifier.height(12.dp))
        AiGradientTopCard(isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    result.topic.ifBlank { "Presentation" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = aiTitleColor(isDark)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Your deck or slide previews are on the whiteboard.",
                    fontSize = 12.5.sp,
                    color = aiSubColor(isDark),
                    lineHeight = 18.sp
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiPrimaryButton(
                text = "Add another",
                useSparkleLogo = true,
                modifier = Modifier.weight(1.2f),
                onClick = onAddAnother
            )
            AiSecondaryButton(text = "Done", isDark = isDark, modifier = Modifier.weight(0.8f), onClick = onDone)
        }
    }
}

@Composable
private fun PptStepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDark: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (isDark) Color(0xFF1E293B) else Color.White)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = aiTitleColor(isDark).copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    ).then(this)