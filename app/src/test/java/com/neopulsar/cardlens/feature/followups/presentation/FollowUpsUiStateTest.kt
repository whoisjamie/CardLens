package com.neopulsar.cardlens.feature.followups.presentation

import com.neopulsar.cardlens.core.domain.FollowUp
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowUpsUiStateTest {
    private val tomorrow = LocalDate.now().plusDays(1)
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val laterToday = (System.currentTimeMillis() + tomorrow) / 2

    @Test
    fun `reminder later today appears only in due today`() {
        val reminder = reminder("today", laterToday)
        val state = FollowUpsUiState(followUps = listOf(reminder))

        assertEquals(listOf(reminder), state.dueToday)
        assertTrue(state.upcoming.isEmpty())
    }

    @Test
    fun `last millisecond today is included in due today`() {
        val reminder = reminder("last-millisecond", tomorrow - 1)
        val state = FollowUpsUiState(followUps = listOf(reminder))

        assertEquals(listOf(reminder), state.dueToday)
        assertTrue(state.upcoming.isEmpty())
    }

    @Test
    fun `midnight tomorrow belongs to upcoming`() {
        val reminder = reminder("tomorrow", tomorrow)
        val state = FollowUpsUiState(followUps = listOf(reminder))

        assertTrue(state.dueToday.isEmpty())
        assertEquals(listOf(reminder), state.upcoming)
    }

    @Test
    fun `all rendered sections have disjoint keys`() {
        val reminders = listOf(
            reminder("overdue", 0),
            reminder("today", laterToday),
            reminder("tomorrow", tomorrow),
            reminder("completed", tomorrow - 1).copy(completed = true),
        )
        val state = FollowUpsUiState(followUps = reminders)
        val renderedIds = (state.dueToday + state.upcoming + state.completed).map { it.id }

        assertEquals(reminders.map { it.id }.toSet(), renderedIds.toSet())
        assertEquals(renderedIds.size, renderedIds.distinct().size)
        assertEquals(listOf(reminders.last()), state.completed)
    }

    private fun reminder(id: String, dueAt: Long) = FollowUp(
        id = id,
        contactId = "contact",
        title = "Release regression test",
        dueAt = dueAt,
    )
}
