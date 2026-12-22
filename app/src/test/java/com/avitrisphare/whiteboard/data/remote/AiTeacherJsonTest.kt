package com.avitrisphare.whiteboard.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiTeacherJsonTest {

    @Test
    fun `parseLessonPlan parses all 6 sections including homework and expectedLearningOutcomes`() {
        val json = """
            {
              "generationId": "gen-1",
              "topicId": "topic-1",
              "learningObjectives": ["Understand chlorophyll", "Explain light reaction"],
              "teachingFlow": [
                { "stepTitle": "Warm-up", "durationMinutes": 10, "description": "Ask prior questions" },
                { "stepTitle": "Explanation", "durationMinutes": 30, "description": "Show leaf diagram" }
              ],
              "classroomActivities": ["Leaf starch test"],
              "homework": ["Draw labeled chloroplast diagram"],
              "assignmentIdeas": ["3-question exit ticket"],
              "expectedLearningOutcomes": ["Students write the photosynthesis equation"]
            }
        """.trimIndent()

        val result = parseLessonPlan(json)
        assertTrue(result is ApiCall.Ok)
        val plan = (result as ApiCall.Ok).value
        assertEquals(2, plan.learningObjectives.size)
        assertEquals(2, plan.teachingFlow.size)
        assertEquals(40, plan.teachingFlow.sumOf { it.durationMinutes })
        assertEquals(listOf("Draw labeled chloroplast diagram"), plan.homework)
        assertEquals(listOf("Students write the photosynthesis equation"), plan.expectedLearningOutcomes)
    }

    @Test
    fun `parseRegeneratedLessonPlanSection updates only the requested section`() {
        val existing = AiLessonPlan(
            generationId = "gen-1",
            topicId = "topic-1",
            learningObjectives = listOf("Old objective"),
            teachingFlow = listOf(AiTeachingStep("Intro", 10, "Desc")),
            classroomActivities = listOf("Old activity"),
            homework = listOf("Old homework"),
            assignmentIdeas = listOf("Old assessment"),
            expectedLearningOutcomes = listOf("Old outcome"),
            createdAt = null
        )

        val sectionJson = """{"homework": ["New homework task"]}"""
        val result = parseRegeneratedLessonPlanSection(sectionJson, "homework", existing)
        assertTrue(result is ApiCall.Ok)
        val updated = (result as ApiCall.Ok).value
        assertEquals(listOf("New homework task"), updated.homework)
        assertEquals(listOf("Old objective"), updated.learningObjectives)
        assertEquals(listOf("Old activity"), updated.classroomActivities)
    }
}
