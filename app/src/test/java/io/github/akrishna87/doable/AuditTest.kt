package io.github.akrishna87.doable

import io.github.akrishna87.doable.model.Activity
import io.github.akrishna87.doable.model.ActivityKind
import io.github.akrishna87.doable.model.Attachment
import io.github.akrishna87.doable.model.Data
import io.github.akrishna87.doable.model.Karma
import io.github.akrishna87.doable.model.RepeatRule
import io.github.akrishna87.doable.model.Task
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** Bugs found in the December 2026 review, so they don't come back. */
class AuditTest {
    private val today = LocalDate.of(2026, 10, 12)

    @Test
    fun monthlyFromThe31stComesBackToThe31st() {
        var due = LocalDate.of(2026, 1, 31)
        var rule = RepeatRule.Monthly
        val dates = List(3) {
            rule = rule.pinnedTo(due)
            due = rule.next(due, due)!!
            due
        }
        assertEquals(listOf(LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31), LocalDate.of(2026, 4, 30)), dates)
        assertEquals(RepeatRule.Monthly, RepeatRule.Monthly.pinnedTo(LocalDate.of(2026, 1, 28)))
        assertEquals(RepeatRule.Weekly, RepeatRule.Weekly.pinnedTo(LocalDate.of(2026, 1, 31)))
    }

    @Test
    fun bringingBackAnOldTaskDoesNotCostToday() {
        fun at(d: LocalDate) = d.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val log = listOf(
            Activity(at(today.minusDays(1)), ActivityKind.COMPLETED, "old", "old", "inbox"),
            Activity(at(today), ActivityKind.COMPLETED, "new", "new", "inbox"),
            Activity(at(today) + 1, ActivityKind.UNCOMPLETED, "old", "old", "inbox"),
        )
        assertEquals(mapOf(today to 1), Karma.completionsByDay(Data(activity = log), ZoneOffset.UTC))
    }

    @Test
    fun attachmentsStayInTheirFolder() {
        fun read(file: String) = Attachment.fromJson(JSONObject().put("file", file).put("name", "x"))
        assertNotNull(read("attachments/1a2b3c4d-photo.jpg"))
        for (bad in listOf("doable.json", "../shared_prefs/reminders.xml", "attachments/../doable.json", "attachments/..", "/etc/hosts", "")) assertNull(bad, read(bad))
    }

    @Test
    fun repeatedIdsInABackupAreDropped() {
        val t = Task(id = "a", title = "One").toJson()
        val d = Data.fromJson(JSONObject().put("tasks", JSONArray(listOf(t, t))))
        assertEquals(1, d.tasks.size)
    }
}
