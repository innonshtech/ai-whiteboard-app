package com.avitrisphare.whiteboard.presentation.virtuallab

import com.avitrisphare.whiteboard.data.virtuallab.VirtualLabRepository
import com.avitrisphare.whiteboard.domain.repository.NoteRepository
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabHostEvent
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabObservationRow
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabSubject
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VirtualLabBridgeAndCatalogTest {

    @Test
    fun `fallback catalog contains all five required launch labs`() {
        val labs = VirtualLabRepository.fallbackCatalog()
        val ids = labs.map { it.id }.toSet()
        assertEquals(
            setOf("pendulum", "titration", "onion_cell", "logic_gates", "ohms_law"),
            ids
        )
        labs.forEach { lab ->
            assertTrue("Lab ${lab.id} must have learning objectives", lab.learningObjectives.isNotEmpty())
            assertTrue("Lab ${lab.id} must have steps", lab.steps.isNotEmpty())
            assertTrue("Lab ${lab.id} must have observation columns", lab.observationColumns.isNotEmpty())
            assertTrue("Lab ${lab.id} must target bundled asset path", lab.assetPath.startsWith("labs/"))
            assertTrue("Lab ${lab.id} estimated load must be under 5000ms", lab.estimatedLoadMs < 5000)
            val html = java.io.File("src/main/assets/virtuallabs/${lab.assetPath}")
            assertTrue("Lab ${lab.id} is missing bundled HTML at ${html.path}", html.isFile)
        }
    }

    @Test
    fun `bridge parses lab_ready, state_changed, observation, and lab_error payloads`() {
        val ready = VirtualLabJsInterface.parseHostEvent(
            """{"type":"lab_ready","labId":"pendulum","title":"Simple Pendulum","version":"1.0","supportsTeacherMode":true}"""
        )
        assertTrue(ready is VirtualLabHostEvent.LabReady)
        assertEquals("pendulum", (ready as VirtualLabHostEvent.LabReady).labId)

        val stateChanged = VirtualLabJsInterface.parseHostEvent(
            """{"type":"state_changed","labId":"ohms_law","variables":{"voltage":"12.0","resistance":"100"},"measurements":{"currentMa":"120.0"}}"""
        )
        assertTrue(stateChanged is VirtualLabHostEvent.StateChanged)
        assertEquals("120.0", (stateChanged as VirtualLabHostEvent.StateChanged).measurements["currentMa"])

        val obs = VirtualLabJsInterface.parseHostEvent(
            """{"type":"observation","labId":"logic_gates","timestamp":1700000000000,"values":{"gate":"XOR","inputA":"1","inputB":"0","outputY":"1"},"summary":"XOR -> 1"}"""
        )
        assertTrue(obs is VirtualLabHostEvent.ObservationRecorded)
        val rec = obs as VirtualLabHostEvent.ObservationRecorded
        assertEquals("XOR", rec.values["gate"])
        assertEquals("1", rec.values["outputY"])

        val err = VirtualLabJsInterface.parseHostEvent(
            """{"type":"lab_error","labId":"titration","message":"Canvas failed"}"""
        )
        assertTrue(err is VirtualLabHostEvent.LabError)
        assertEquals("Canvas failed", (err as VirtualLabHostEvent.LabError).message)

        assertNull(VirtualLabJsInterface.parseHostEvent("not-json"))
        assertNull(VirtualLabJsInterface.parseHostEvent("""{"type":"unknown"}"""))
    }

    @Test
    fun `asset origin builds offline https URLs with optional teacherMode`() {
        assertEquals(
            "https://appassets.androidplatform.net/labs/pendulum/index.html",
            VirtualLabAssetOrigin.buildLabUrl("labs/pendulum/index.html", teacherMode = false)
        )
        assertEquals(
            "https://appassets.androidplatform.net/labs/pendulum/index.html?teacherMode=1",
            VirtualLabAssetOrigin.buildLabUrl("/labs/pendulum/index.html", teacherMode = true)
        )
    }

    @Test
    fun `csv export escapes commas and quotes and includes all observation columns`() {
        val repo = VirtualLabRepository(
            context = mockk(relaxed = true),
            noteRepository = mockk<NoteRepository>(relaxed = true)
        )
        val ohmsLab = VirtualLabRepository.fallbackCatalog().first { it.id == "ohms_law" }
        val rows = listOf(
            VirtualLabObservationRow(
                index = 1,
                timestampMs = 1700000000000L,
                values = mapOf(
                    "voltage" to "12.0",
                    "resistance" to "100",
                    "currentMa" to "120.0",
                    "powerMw" to "1440.0"
                ),
                summary = "12V test",
                note = "Linear, \"verified\""
            )
        )
        val csv = repo.buildCsvContent(ohmsLab, rows)
        assertTrue(csv.contains("Voltage V (V)"))
        assertTrue(csv.contains("120.0"))
        assertTrue(csv.contains("\"Linear, \"\"verified\"\"\""))

        val boardSummary = repo.formatObservationTableForBoard(ohmsLab, rows)
        assertNotNull(boardSummary)
        assertTrue(boardSummary.contains("12.0"))
        assertTrue(boardSummary.contains("Linear, \"verified\""))
    }

    @Test
    fun `subject mapping handles all four subjects`() {
        assertEquals(VirtualLabSubject.PHYSICS, VirtualLabSubject.fromRaw("Physics"))
        assertEquals(VirtualLabSubject.CHEMISTRY, VirtualLabSubject.fromRaw("Chemistry"))
        assertEquals(VirtualLabSubject.BIOLOGY, VirtualLabSubject.fromRaw("Biology"))
        assertEquals(VirtualLabSubject.COMPUTER_SCIENCE, VirtualLabSubject.fromRaw("Computer Science"))
        assertEquals(VirtualLabSubject.COMPUTER_SCIENCE, VirtualLabSubject.fromRaw("CS"))
    }
}
