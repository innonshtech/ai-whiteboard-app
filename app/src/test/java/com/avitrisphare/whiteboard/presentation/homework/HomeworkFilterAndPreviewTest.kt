package com.avitrisphare.whiteboard.presentation.homework

import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.PanelHomeworkAttachment
import com.avitrisphare.whiteboard.data.remote.PanelHomeworkItem
import com.avitrisphare.whiteboard.data.remote.parseHomeworkList
import com.avitrisphare.whiteboard.data.remote.parseHomeworkSubmissions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeworkFilterAndPreviewTest {

    @Test
    fun `parseHomeworkList parses attachments and counts from backend response`() {
        val json = """
            {
              "data": [
                {
                  "id": "hw-1",
                  "classroomId": "cls-10a",
                  "classroomName": "10-A",
                  "subject": "History",
                  "title": "Mughal Architecture",
                  "description": "Read chapter 4",
                  "dueDate": "2026-12-25T12:00:00.000Z",
                  "status": "ACTIVE",
                  "totalStudents": 30,
                  "submittedCount": 12,
                  "pendingReviewCount": 5,
                  "attachments": [
                    { "url": "https://cdn.example/notes.pdf", "name": "notes.pdf", "mimeType": "application/pdf", "size": "120 KB" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = parseHomeworkList(json)
        assertTrue(result is ApiCall.Ok)
        val items = (result as ApiCall.Ok).value
        assertEquals(1, items.size)
        assertEquals("Mughal Architecture", items[0].title)
        assertEquals(1, items[0].attachments.size)
        assertEquals("notes.pdf", items[0].attachments[0].name)
    }

    @Test
    fun `filterHomeworkForPanel keeps only matching classroom, subject, and non-draft homework`() {
        val items = listOf(
            PanelHomeworkItem("1", "cls-10a", "10-A", "History", "Match", "", "", "ACTIVE", 30, 5, 2, emptyList()),
            PanelHomeworkItem("2", "cls-10a", "10-A", "Science", "Wrong Subject", "", "", "ACTIVE", 30, 5, 2, emptyList()),
            PanelHomeworkItem("3", "cls-10b", "10-B", "History", "Wrong Class", "", "", "ACTIVE", 30, 5, 2, emptyList()),
            PanelHomeworkItem("4", "cls-10a", "10-A", "History", "Draft Item", "", "", "DRAFT", 30, 0, 0, emptyList())
        )

        val filtered = filterHomeworkForPanel(items, "cls-10a", "10-A", "History")
        assertEquals(listOf("1"), filtered.map { it.id })
    }

    @Test
    fun `filterHomeworkForPanel matches any of teacher assigned subjects and ignores Class placeholder`() {
        val items = listOf(
            PanelHomeworkItem("1", "cls-10a", "10-A", "Math", "Algebra", "", "", "ACTIVE", 30, 5, 2, emptyList()),
            PanelHomeworkItem("2", "cls-10a", "10-A", "Physical Education", "Track", "", "", "ACTIVE", 30, 5, 2, emptyList()),
            PanelHomeworkItem("3", "cls-10a", "10-A", "Science", "Other", "", "", "ACTIVE", 30, 5, 2, emptyList())
        )

        val multiSubject = filterHomeworkForPanel(
            items = items,
            classroomId = "cls-10a",
            classroomName = "10-A",
            subject = "Physical Education",
            allowedSubjects = listOf("Physical Education", "Math")
        )
        assertEquals(listOf("1", "2"), multiSubject.map { it.id })

        val placeholderSubject = filterHomeworkForPanel(
            items = items,
            classroomId = "cls-10a",
            classroomName = "10-A",
            subject = "Class"
        )
        assertEquals(listOf("1", "2", "3"), placeholderSubject.map { it.id })
    }

    @Test
    fun `detectAttachmentKind classifies image, pdf, text, docx, and unsupported`() {
        assertEquals(AttachmentKind.IMAGE, detectAttachmentKind(PanelHomeworkAttachment("https://x/a.png", "a.png", "image/png", "")))
        assertEquals(AttachmentKind.PDF, detectAttachmentKind(PanelHomeworkAttachment("https://x/a.pdf", "a.pdf", "application/pdf", "")))
        assertEquals(AttachmentKind.TEXT, detectAttachmentKind(PanelHomeworkAttachment("https://x/a.txt", "a.txt", "text/plain", "")))
        assertEquals(AttachmentKind.DOCX, detectAttachmentKind(PanelHomeworkAttachment("https://x/a.docx", "a.docx", "", "")))
        assertEquals(AttachmentKind.UNSUPPORTED, detectAttachmentKind(PanelHomeworkAttachment("https://x/a.zip", "a.zip", "application/zip", "")))
    }

    @Test
    fun `parseHomeworkSubmissions parses submitted and pending students with note fallback`() {
        val json = """
            {
              "data": {
                "id": "hw-1",
                "submissions": [
                  {
                    "id": "sub-1",
                    "studentId": "stu-1",
                    "studentName": "Aarav Sharma",
                    "rollNumber": "01",
                    "submittedAt": "2026-12-24T10:00:00.000Z",
                    "status": "SUBMITTED",
                    "textResponse": "Done Q1 to Q5",
                    "attachments": [
                      { "url": "https://cdn.example/ans.pdf", "name": "ans.pdf", "mimeType": "application/pdf", "size": "200 KB" }
                    ]
                  },
                  {
                    "id": "pending-stu-2",
                    "studentId": "stu-2",
                    "studentName": "Diya Patel",
                    "rollNumber": "02",
                    "submittedAt": null,
                    "status": "PENDING",
                    "textResponse": null,
                    "attachments": []
                  }
                ]
              }
            }
        """.trimIndent()

        val result = parseHomeworkSubmissions(json)
        assertTrue(result is ApiCall.Ok)
        val list = (result as ApiCall.Ok).value
        assertEquals(2, list.size)
        assertEquals("Aarav Sharma", list[0].studentName)
        assertEquals("Done Q1 to Q5", list[0].studentNote)
        assertEquals(1, list[0].attachments.size)
        assertTrue(isSubmissionSubmitted(list[0].status))
        assertFalse(isSubmissionSubmitted(list[1].status))
    }
}
