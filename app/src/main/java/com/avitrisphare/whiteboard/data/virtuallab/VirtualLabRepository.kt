package com.avitrisphare.whiteboard.data.virtuallab

import android.content.Context
import androidx.compose.ui.geometry.Offset
import com.avitrisphare.whiteboard.data.local.toDto
import com.avitrisphare.whiteboard.domain.model.CanvasBackground
import com.avitrisphare.whiteboard.domain.model.Note
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import com.avitrisphare.whiteboard.domain.repository.NoteRepository
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabCatalogEntry
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabColumnSpec
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabObservationRow
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabPreset
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabSavedSession
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabSubject
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabVariableSpec
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private data class CatalogJsonRoot(
    val version: Int = 1,
    val labs: List<CatalogJsonEntry> = emptyList()
)

private data class CatalogJsonEntry(
    val id: String = "",
    val title: String = "",
    val subject: String = "",
    val description: String = "",
    val thumbnailKey: String = "",
    val assetPath: String = "",
    val estimatedLoadMs: Int = 500,
    val learningObjectives: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val observationColumns: List<CatalogJsonColumn> = emptyList(),
    val variables: List<CatalogJsonVariable> = emptyList(),
    val presets: List<CatalogJsonPreset> = emptyList()
)

private data class CatalogJsonColumn(
    val key: String = "",
    val label: String = "",
    val unit: String = ""
)

private data class CatalogJsonVariable(
    val key: String = "",
    val label: String = "",
    val unit: String = "",
    val min: Double? = null,
    val max: Double? = null,
    val step: Double? = null,
    val defaultValue: String = "",
    val options: List<String> = emptyList()
)

private data class CatalogJsonPreset(
    val id: String = "",
    val label: String = "",
    val description: String = "",
    val values: Map<String, Any> = emptyMap()
)

@Singleton
class VirtualLabRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val noteRepository: NoteRepository
) {
    private val gson = Gson()
    private val sessionsMutex = Mutex()
    private val sessionsFile by lazy {
        File(context.filesDir, "virtual_labs/saved_sessions.json")
    }

    private val _savedSessions = MutableStateFlow<List<VirtualLabSavedSession>>(emptyList())
    val savedSessions: Flow<List<VirtualLabSavedSession>> = _savedSessions.asStateFlow()

    @Volatile
    private var cachedCatalog: List<VirtualLabCatalogEntry>? = null

    suspend fun getCatalog(): List<VirtualLabCatalogEntry> {
        cachedCatalog?.let { return it }
        return withContext(Dispatchers.IO) {
            val loaded = runCatching {
                context.assets.open("virtuallabs/catalog.json").bufferedReader().use { reader ->
                    val root = gson.fromJson(reader.readText(), CatalogJsonRoot::class.java)
                    root?.labs.orEmpty().mapNotNull { it.toDomainOrNull() }
                }
            }.getOrNull().orEmpty()
            val resolved = loaded.ifEmpty { fallbackCatalog() }
            cachedCatalog = resolved
            resolved
        }
    }

    suspend fun getLabById(labId: String): VirtualLabCatalogEntry? {
        return getCatalog().firstOrNull { it.id == labId }
    }

    suspend fun loadSavedSessions(): List<VirtualLabSavedSession> = sessionsMutex.withLock {
        withContext(Dispatchers.IO) {
            val parsed = readSavedSessionsLocked()
            _savedSessions.value = parsed
            parsed
        }
    }

    suspend fun saveSessionToNotebook(
        lab: VirtualLabCatalogEntry,
        rows: List<VirtualLabObservationRow>,
        teacherModeUsed: Boolean,
        createWhiteboardNote: Boolean = true
    ): VirtualLabSavedSession = sessionsMutex.withLock {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            var linkedNoteId: String? = null

            if (createWhiteboardNote) {
                val noteId = UUID.randomUUID().toString()
                val formattedDate = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
                    .format(Date(now))
                val reportText = formatObservationTableForBoard(lab, rows, formattedDate)
                val headerStroke = Stroke(
                    points = listOf(Offset(120f, 100f)),
                    colorValue = 0xFF0F172A.toInt(),
                    strokeWidth = 24f,
                    strokeType = StrokeType.TEXT,
                    text = "${lab.title} — Lab Observation Table\n$formattedDate"
                )
                val tableStroke = Stroke(
                    points = listOf(Offset(120f, 200f)),
                    colorValue = 0xFF1E293B.toInt(),
                    strokeWidth = 18f,
                    strokeType = StrokeType.TEXT,
                    text = reportText
                )
                val note = Note(
                    id = noteId,
                    title = "Lab Report: ${lab.title}",
                    subtitle = "${lab.subject.displayName} · ${rows.size} observations",
                    createdAt = now,
                    updatedAt = now,
                    tags = listOf("Virtual Lab", lab.subject.displayName),
                    canvasBackground = CanvasBackground.GRID
                )
                noteRepository.insertNote(note)
                val strokesJson = gson.toJson(listOf(headerStroke.toDto(), tableStroke.toDto()))
                File(context.filesDir, "strokes_$noteId.json").writeText(strokesJson)
                linkedNoteId = noteId
            }

            val session = VirtualLabSavedSession(
                labId = lab.id,
                labTitle = lab.title,
                subject = lab.subject,
                savedAtMs = now,
                teacherModeUsed = teacherModeUsed,
                rows = rows,
                linkedNoteId = linkedNoteId
            )

            val existing = readSavedSessionsLocked()
            val updated = listOf(session) + existing.take(49)
            writeSavedSessionsLocked(updated)
            _savedSessions.value = updated
            session
        }
    }

    suspend fun deleteSavedSession(sessionId: String) = sessionsMutex.withLock {
        withContext(Dispatchers.IO) {
            val updated = readSavedSessionsLocked().filterNot { it.sessionId == sessionId }
            writeSavedSessionsLocked(updated)
            _savedSessions.value = updated
        }
    }

    suspend fun exportObservationsCsv(
        lab: VirtualLabCatalogEntry,
        rows: List<VirtualLabObservationRow>
    ): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "virtual_labs").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeId = lab.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(exportDir, "${safeId}_observations_$stamp.csv")
        file.writeText(buildCsvContent(lab, rows))
        file
    }

    fun formatObservationTableForBoard(
        lab: VirtualLabCatalogEntry,
        rows: List<VirtualLabObservationRow>,
        timestampLabel: String = ""
    ): String {
        val sb = StringBuilder()
        if (timestampLabel.isNotBlank()) {
            sb.appendLine("Recorded: $timestampLabel")
        }
        val headers = listOf("#") + lab.observationColumns.map { col ->
            if (col.unit.isNotBlank()) "${col.label} (${col.unit})" else col.label
        } + listOf("Notes")
        sb.appendLine(headers.joinToString("  |  "))
        sb.appendLine("-".repeat(headers.joinToString("  |  ").length.coerceIn(24, 96)))
        rows.forEachIndexed { idx, row ->
            val cols = listOf("${idx + 1}") + lab.observationColumns.map { col ->
                row.values[col.key]?.ifBlank { "—" } ?: "—"
            } + listOf(row.note.ifBlank { "—" })
            sb.appendLine(cols.joinToString("  |  "))
        }
        return sb.toString().trimEnd()
    }

    fun buildCsvContent(
        lab: VirtualLabCatalogEntry,
        rows: List<VirtualLabObservationRow>
    ): String {
        val sb = StringBuilder()
        val headers = listOf("Trial", "Timestamp") + lab.observationColumns.map { col ->
            if (col.unit.isNotBlank()) "${col.label} (${col.unit})" else col.label
        } + listOf("Summary", "Student Note")
        sb.appendLine(headers.joinToString(",") { escapeCsv(it) })
        val timeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        rows.forEachIndexed { idx, row ->
            val cells = buildList {
                add((idx + 1).toString())
                add(timeFmt.format(Date(row.timestampMs)))
                lab.observationColumns.forEach { col ->
                    add(row.values[col.key].orEmpty())
                }
                add(row.summary)
                add(row.note)
            }
            sb.appendLine(cells.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuotes) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun readSavedSessionsLocked(): List<VirtualLabSavedSession> {
        if (!sessionsFile.exists()) return emptyList()
        return runCatching {
            val type = object : TypeToken<List<VirtualLabSavedSession>>() {}.type
            gson.fromJson<List<VirtualLabSavedSession>>(sessionsFile.readText(), type) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun writeSavedSessionsLocked(sessions: List<VirtualLabSavedSession>) {
        sessionsFile.parentFile?.mkdirs()
        sessionsFile.writeText(gson.toJson(sessions))
    }

    private fun CatalogJsonEntry.toDomainOrNull(): VirtualLabCatalogEntry? {
        if (id.isBlank() || title.isBlank() || assetPath.isBlank()) return null
        return VirtualLabCatalogEntry(
            id = id,
            title = title,
            subject = VirtualLabSubject.fromRaw(subject),
            description = description,
            thumbnailKey = thumbnailKey.ifBlank { id },
            assetPath = assetPath,
            estimatedLoadMs = estimatedLoadMs.coerceAtLeast(100),
            learningObjectives = learningObjectives,
            steps = steps,
            observationColumns = observationColumns.map {
                VirtualLabColumnSpec(key = it.key, label = it.label, unit = it.unit)
            },
            variables = variables.map {
                VirtualLabVariableSpec(
                    key = it.key,
                    label = it.label,
                    unit = it.unit,
                    min = it.min,
                    max = it.max,
                    step = it.step,
                    defaultValue = it.defaultValue,
                    options = it.options
                )
            },
            presets = presets.map {
                VirtualLabPreset(
                    id = it.id,
                    label = it.label,
                    description = it.description,
                    values = it.values
                )
            }
        )
    }

    companion object {
        fun fallbackCatalog(): List<VirtualLabCatalogEntry> = listOf(
            VirtualLabCatalogEntry(
                id = "pendulum",
                title = "Simple Pendulum",
                subject = VirtualLabSubject.PHYSICS,
                description = "Explore how string length, bob mass, amplitude, and gravity affect oscillation period.",
                thumbnailKey = "pendulum",
                assetPath = "labs/pendulum/index.html",
                estimatedLoadMs = 350,
                learningObjectives = listOf(
                    "Verify that period T increases with the square root of length L.",
                    "Confirm that period is independent of bob mass for small angles.",
                    "Compare pendulum motion under different gravitational accelerations."
                ),
                steps = listOf(
                    "Set Length L to 1.00 m and Mass m to 1.0 kg.",
                    "Release the pendulum and wait for 2 full swings to settle the measured period.",
                    "Tap Record Observation to log L, m, g, and Period T.",
                    "Keep Length fixed and change Mass to 3.0 kg; record another observation to test mass independence.",
                    "Double the Length to 2.00 m and observe how Period changes."
                ),
                observationColumns = listOf(
                    VirtualLabColumnSpec("length", "Length", "m"),
                    VirtualLabColumnSpec("mass", "Mass", "kg"),
                    VirtualLabColumnSpec("angle", "Angle", "°"),
                    VirtualLabColumnSpec("gravity", "Gravity", "m/s²"),
                    VirtualLabColumnSpec("period", "Period T", "s")
                )
            ),
            VirtualLabCatalogEntry(
                id = "titration",
                title = "Acid-Base Titration",
                subject = VirtualLabSubject.CHEMISTRY,
                description = "Add NaOH titrant drop-by-drop into HCl, watch indicator color shifts, and track the pH curve.",
                thumbnailKey = "titration",
                assetPath = "labs/titration/index.html",
                estimatedLoadMs = 400,
                learningObjectives = listOf(
                    "Identify the equivalence point where moles of OH⁻ equal moles of H⁺.",
                    "Compare indicator color transitions across pH ranges.",
                    "Observe the sharp pH jump near the neutralization point."
                ),
                steps = listOf(
                    "Choose an indicator (Phenolphthalein is ideal for strong acid–strong base).",
                    "Add NaOH in 2–5 mL steps initially and record initial pH readings.",
                    "Slow down to +0.1 mL drops as pH rises above 3.0.",
                    "Record the exact volume where the indicator permanently changes color."
                ),
                observationColumns = listOf(
                    VirtualLabColumnSpec("acidConc", "HCl", "M"),
                    VirtualLabColumnSpec("baseConc", "NaOH", "M"),
                    VirtualLabColumnSpec("volumeAdded", "Vol Added", "mL"),
                    VirtualLabColumnSpec("pH", "pH", ""),
                    VirtualLabColumnSpec("indicator", "Indicator", ""),
                    VirtualLabColumnSpec("state", "State", "")
                )
            ),
            VirtualLabCatalogEntry(
                id = "onion_cell",
                title = "Onion Epidermal Cell",
                subject = VirtualLabSubject.BIOLOGY,
                description = "Inspect plant cell walls, cytoplasm, vacuoles, and stained nuclei under a virtual microscope.",
                thumbnailKey = "onion_cell",
                assetPath = "labs/onion-cell/index.html",
                estimatedLoadMs = 420,
                learningObjectives = listOf(
                    "Distinguish plant cell structures: cell wall, nucleus, cytoplasm, and central vacuole.",
                    "Understand how biological stains enhance organelle contrast.",
                    "Practice focusing at 40×, 100×, and 400× magnification."
                ),
                steps = listOf(
                    "Start at 40× magnification with Unstained slide and adjust Focus until cells sharpen.",
                    "Apply Iodine or Methylene Blue stain and observe how the nucleus becomes distinct.",
                    "Switch to 100× and 400× magnification and fine-tune Focus.",
                    "Pan the slide and record observations at each magnification and stain."
                ),
                observationColumns = listOf(
                    VirtualLabColumnSpec("magnification", "Mag", ""),
                    VirtualLabColumnSpec("stain", "Stain", ""),
                    VirtualLabColumnSpec("focus", "Focus", "%"),
                    VirtualLabColumnSpec("clarity", "Clarity", ""),
                    VirtualLabColumnSpec("visibleStructures", "Visible Structures", "")
                )
            ),
            VirtualLabCatalogEntry(
                id = "logic_gates",
                title = "Digital Logic Gates",
                subject = VirtualLabSubject.COMPUTER_SCIENCE,
                description = "Toggle binary inputs A & B across AND, OR, NOT, NAND, NOR, XOR, and XNOR gates with live truth tables.",
                thumbnailKey = "logic_gates",
                assetPath = "labs/logic-gates/index.html",
                estimatedLoadMs = 250,
                learningObjectives = listOf(
                    "Predict outputs for fundamental and universal digital logic gates.",
                    "Construct and verify complete truth tables by testing all input combinations.",
                    "Relate Boolean algebra expressions to live circuit states."
                ),
                steps = listOf(
                    "Select a gate (start with AND, then try XOR and NAND).",
                    "Toggle inputs A and B through (0,0), (0,1), (1,0), and (1,1).",
                    "Observe wire highlights, LED output, and the active truth-table row.",
                    "Record each input-output combination to build your lab table."
                ),
                observationColumns = listOf(
                    VirtualLabColumnSpec("gate", "Gate", ""),
                    VirtualLabColumnSpec("inputA", "Input A", ""),
                    VirtualLabColumnSpec("inputB", "Input B", ""),
                    VirtualLabColumnSpec("outputY", "Output Y", ""),
                    VirtualLabColumnSpec("expression", "Expression", "")
                )
            ),
            VirtualLabCatalogEntry(
                id = "ohms_law",
                title = "Ohm's Law Circuit",
                subject = VirtualLabSubject.PHYSICS,
                description = "Vary DC voltage and resistance to measure real-time current, power, and plot V–I linearity.",
                thumbnailKey = "ohms_law",
                assetPath = "labs/ohms-law/index.html",
                estimatedLoadMs = 300,
                learningObjectives = listOf(
                    "Verify the linear relationship V = I × R at constant resistance.",
                    "Observe inverse proportionality between current I and resistance R at fixed voltage.",
                    "Calculate electrical power P = V × I across circuit loads."
                ),
                steps = listOf(
                    "Keep Resistance fixed at 100 Ω and increase Voltage from 2 V to 12 V in steps.",
                    "Tap Record Observation at each voltage step to plot the V–I line.",
                    "Now fix Voltage at 12 V and vary Resistance from 50 Ω to 500 Ω.",
                    "Compare measured current and power across trials in the table."
                ),
                observationColumns = listOf(
                    VirtualLabColumnSpec("voltage", "Voltage V", "V"),
                    VirtualLabColumnSpec("resistance", "Resistance R", "Ω"),
                    VirtualLabColumnSpec("currentMa", "Current I", "mA"),
                    VirtualLabColumnSpec("powerMw", "Power P", "mW")
                )
            )
        )
    }
}
