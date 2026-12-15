package com.avitrisphare.whiteboard.presentation.virtuallab

import com.avitrisphare.whiteboard.data.virtuallab.LocalVirtualLabAnalytics
import com.avitrisphare.whiteboard.data.virtuallab.VirtualLabRepository
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabHostCommand
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabHostEvent
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabSavedSession
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabSubject
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VirtualLabViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: VirtualLabRepository
    private lateinit var analytics: LocalVirtualLabAnalytics
    private val catalog = VirtualLabRepository.fallbackCatalog()
    private val sessionsFlow = MutableStateFlow<List<VirtualLabSavedSession>>(emptyList())

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        analytics = LocalVirtualLabAnalytics()
        every { repository.savedSessions } returns sessionsFlow
        coEvery { repository.getCatalog() } returns catalog
        coEvery { repository.loadSavedSessions() } returns emptyList()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opening lab loads catalog entry, receives observations, toggles teacher mode, and saves`() = runTest {
        val vm = VirtualLabViewModel(repository, analytics)
        advanceUntilIdle()
        assertEquals(5, vm.catalog.value.size)

        val emittedCommands = mutableListOf<VirtualLabHostCommand>()
        val collectJob = launch {
            vm.commands.collect { emittedCommands.add(it) }
        }

        vm.openLab("pendulum", teacherMode = false, source = "test")
        advanceUntilIdle()
        assertEquals("pendulum", vm.uiState.value.activeLab?.id)
        assertTrue(vm.uiState.value.isLoading)

        vm.onHostEvent(VirtualLabHostEvent.LabReady("pendulum", "Simple Pendulum"))
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.isLabReady)

        vm.onHostEvent(
            VirtualLabHostEvent.ObservationRecorded(
                labId = "pendulum",
                timestampMs = 1234L,
                values = mapOf("length" to "1.00", "mass" to "1.0", "period" to "2.01"),
                summary = "L=1.00m -> T=2.01s"
            )
        )
        assertEquals(1, vm.uiState.value.observations.size)
        val rowId = vm.uiState.value.observations.first().id
        vm.updateObservationNote(rowId, "Verified T=2s")
        assertEquals("Verified T=2s", vm.uiState.value.observations.first().note)

        vm.setTeacherMode(true)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isTeacherMode)
        assertTrue(emittedCommands.any { it == VirtualLabHostCommand.SetTeacherMode(true) })

        val savedSession = VirtualLabSavedSession(
            labId = "pendulum",
            labTitle = "Simple Pendulum",
            subject = VirtualLabSubject.PHYSICS,
            teacherModeUsed = true,
            rows = vm.uiState.value.observations,
            linkedNoteId = "note-123"
        )
        coEvery {
            repository.saveSessionToNotebook(any(), any(), any(), any())
        } returns savedSession

        vm.saveObservationsToNotebook(createWhiteboardNote = true)
        advanceUntilIdle()
        assertEquals("note-123", vm.uiState.value.lastSavedNoteId)
        coVerify { repository.saveSessionToNotebook(any(), match { it.size == 1 }, true, true) }

        vm.closeActiveLab()
        assertNull(vm.uiState.value.activeLab)
        assertTrue(analytics.recentEvents().any { it.name == "virtual_lab_closed" })
        collectJob.cancel()
    }

    @Test
    fun `opening unknown lab reports error cleanly`() = runTest {
        val vm = VirtualLabViewModel(repository, analytics)
        advanceUntilIdle()

        vm.openLab("nonexistent_lab")
        advanceUntilIdle()
        assertNull(vm.uiState.value.activeLab)
        assertNotNull(vm.uiState.value.errorMessage)
    }
}
