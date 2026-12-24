package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.background
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.AiBook
import com.avitrisphare.whiteboard.data.remote.AiChapter
import com.avitrisphare.whiteboard.data.remote.AiMedium
import com.avitrisphare.whiteboard.data.remote.AiStandard
import com.avitrisphare.whiteboard.data.remote.AiSubject
import com.avitrisphare.whiteboard.data.remote.AiTopic
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel

private enum class PickerStep { STANDARD, MEDIUM, SUBJECT, BOOK, CHAPTER, TOPIC }

/**
 * The shared cascading picker reused by Lesson Planner, Quiz Generator and Explain:
 * Standard -> Medium -> Subject -> Book -> Chapter -> Topic. The board itself is never
 * picked here; it is resolved server-side from the signed-in school.
 */
@Composable
fun AiTeacherPickerSheet(
    viewModel: CanvasViewModel,
    toolTitle: String,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onTopicPicked: (AiTopicSelection) -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableStateOf(PickerStep.STANDARD) }

    var standards by remember { mutableStateOf<List<AiStandard>?>(null) }
    var mediums by remember { mutableStateOf<List<AiMedium>?>(null) }
    var subjects by remember { mutableStateOf<List<AiSubject>?>(null) }
    var books by remember { mutableStateOf<List<AiBook>?>(null) }
    var chapters by remember { mutableStateOf<List<AiChapter>?>(null) }

    var selectedStandard by remember { mutableStateOf<AiStandard?>(null) }
    var selectedMedium by remember { mutableStateOf<AiMedium?>(null) }
    var selectedSubject by remember { mutableStateOf<AiSubject?>(null) }
    var selectedBook by remember { mutableStateOf<AiBook?>(null) }
    var selectedChapter by remember { mutableStateOf<AiChapter?>(null) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableStateOf(0) }

    suspend fun <T> fetch(call: suspend () -> ApiCall<List<T>>, onOk: (List<T>) -> Unit) {
        isLoading = true
        errorMessage = null
        when (val result = call()) {
            is ApiCall.Ok -> onOk(result.value)
            is ApiCall.Err -> errorMessage = result.message
        }
        isLoading = false
    }

    LaunchedEffect(step, selectedBook, retryNonce) {
        when (step) {
            PickerStep.STANDARD -> if (standards == null) fetch({ viewModel.aiTeacherStandards() }) { standards = it }
            PickerStep.MEDIUM -> if (mediums == null) fetch({ viewModel.aiTeacherMediums() }) { mediums = it }
            PickerStep.SUBJECT -> if (subjects == null) fetch({ viewModel.aiTeacherSubjects() }) { subjects = it }
            PickerStep.BOOK -> {
                val std = selectedStandard
                val med = selectedMedium
                val subj = selectedSubject
                if (books == null && std != null && med != null && subj != null) {
                    fetch({ viewModel.aiTeacherBooks(med.name, std.value, subj.name) }) { books = it }
                }
            }
            PickerStep.CHAPTER, PickerStep.TOPIC -> {
                val book = selectedBook
                if (chapters == null && book != null) {
                    fetch({ viewModel.aiTeacherTopicTree(book.id) }) { chapters = it }
                }
            }
        }
    }

    fun retry() {
        retryNonce++
    }

    fun goBack() {
        errorMessage = null
        when (step) {
            PickerStep.STANDARD -> onBack()
            PickerStep.MEDIUM -> step = PickerStep.STANDARD
            PickerStep.SUBJECT -> step = PickerStep.MEDIUM
            PickerStep.BOOK -> step = PickerStep.SUBJECT
            PickerStep.CHAPTER -> step = PickerStep.BOOK
            PickerStep.TOPIC -> step = PickerStep.CHAPTER
        }
    }

    val breadcrumb = remember(selectedStandard, selectedMedium, selectedSubject, selectedBook, selectedChapter) {
        listOfNotNull(
            selectedStandard?.let { "Class ${it.value}" },
            selectedMedium?.name,
            selectedSubject?.name,
            selectedBook?.title,
            selectedChapter?.name
        ).joinToString(" › ")
    }

    AiPanelSurface(isDark = isDark, modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            AiPanelHeader(
                title = toolTitle,
                subtitle = breadcrumb.ifBlank { stringResource(R.string.ai_choose_topic) },
                isDark = isDark,
                onBack = { goBack() },
                onClose = onDismiss
            )
            Spacer(Modifier.height(14.dp))
            Box(modifier = Modifier.heightIn(min = 160.dp, max = AiPanelMaxHeight)) {
                when {
                    isLoading -> AiLoadingState(isDark)
                    errorMessage != null -> AiErrorState(errorMessage.orEmpty(), isDark, onRetry = ::retry)
                    else -> when (step) {
                        PickerStep.STANDARD -> {
                            val classFmt = stringResource(R.string.ai_class_fmt)
                            AiPickerList(standards.orEmpty(), isDark, label = { String.format(classFmt, it.value) }) {
                                selectedStandard = it
                                step = PickerStep.MEDIUM
                            }
                        }
                        PickerStep.MEDIUM -> AiPickerList(mediums.orEmpty(), isDark, label = { it.name }) {
                            selectedMedium = it
                            step = PickerStep.SUBJECT
                        }
                        PickerStep.SUBJECT -> AiPickerList(subjects.orEmpty(), isDark, label = { it.name }) {
                            selectedSubject = it
                            books = null
                            step = PickerStep.BOOK
                        }
                        PickerStep.BOOK -> AiPickerList(books.orEmpty(), isDark, label = { it.title }) {
                            selectedBook = it
                            chapters = null
                            step = PickerStep.CHAPTER
                        }
                        PickerStep.CHAPTER -> {
                            val chFmt = stringResource(R.string.ai_chapter_fmt)
                            AiPickerList(chapters.orEmpty(), isDark, label = { String.format(chFmt, it.chapterNumber, it.name) }) {
                                selectedChapter = it
                                step = PickerStep.TOPIC
                            }
                        }
                        PickerStep.TOPIC -> AiPickerList(selectedChapter?.topics.orEmpty(), isDark, label = { it.name }) { topic ->
                            val std = selectedStandard
                            val med = selectedMedium
                            val subj = selectedSubject
                            val book = selectedBook
                            val chapter = selectedChapter
                            if (std != null && med != null && subj != null && book != null && chapter != null) {
                                onTopicPicked(
                                    AiTopicSelection(
                                        standardLabel = "Class ${std.value}",
                                        grade = std.value,
                                        mediumLabel = med.name,
                                        subjectLabel = subj.name,
                                        bookTitle = book.title,
                                        chapterName = chapter.name,
                                        topicId = topic.id,
                                        topicName = topic.name
                                    )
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
private fun <T> AiPickerList(items: List<T>, isDark: Boolean, label: (T) -> String, onPick: (T) -> Unit) {
    if (items.isEmpty()) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.ai_nothing_here), fontSize = 13.sp, color = aiSubColor(isDark))
        }
        return
    }
    LazyColumn {
        items(items) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPick(item) }
                    .padding(horizontal = 12.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    label(item),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = aiTitleColor(isDark),
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = aiSubColor(isDark), modifier = Modifier.size(18.dp))
            }
        }
    }
}
