package ru.smartschedule.app

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScheduleDataTest {
    @Test
    fun firstLaunchScheduleIsBlank() {
        val schedule = Timetable.blankSchedule()

        assertEquals(6, schedule.size)
        assertTrue(schedule.all { row -> row.size == 7 && row.all { it.subject.isBlank() && it.room.isBlank() } })
    }

    @Test
    fun builtInPresetHasNeutralIdAndReadableLabel() {
        val preset = Timetable.builtInPresets.single()

        assertEquals("preset-7e3a9c", preset.id)
        assertEquals("Готовый шаблон", preset.name)
        assertNotEquals(preset.id, preset.name)
        assertFalse(preset.name.contains("2026"))
    }

    @Test
    fun isoWeekIdHandlesYearBoundary() {
        assertEquals("2020-W53", ScheduleCodec.currentWeekId(LocalDate.of(2020, 12, 31)))
        assertEquals("2021-W01", ScheduleCodec.currentWeekId(LocalDate.of(2021, 1, 4)))
    }

    @Test
    fun bellScheduleKeepsExpectedTimes() {
        assertEquals("08:00", Timetable.slots.first().startText)
        assertEquals("08:40", Timetable.slots.first().endText)
        assertEquals("13:10", Timetable.slots.last().startText)
        assertEquals("13:50", Timetable.slots.last().endText)
    }

    @Test
    fun writeQueueSerializesAndCoalescesPendingSnapshotsToLatest() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val firstStarted = CompletableDeferred<Unit>()
        val releaseFirst = CompletableDeferred<Unit>()
        val latestFinished = CompletableDeferred<Unit>()
        val written = mutableListOf<String>()
        val first = ScheduleCodec.emptyData().copy(overrideWeekId = "first")
        val skipped = first.copy(overrideWeekId = "skipped")
        val latest = first.copy(overrideWeekId = "latest")

        // Keep the first write blocked while newer snapshots arrive in the conflated queue.
        val queue = ScheduleWriteQueue(
            scope = scope,
            dispatcher = Dispatchers.Unconfined,
            writer = { snapshot ->
                written += snapshot.overrideWeekId
                if (snapshot == first) {
                    firstStarted.complete(Unit)
                    releaseFirst.await()
                }
                if (snapshot == latest) latestFinished.complete(Unit)
            }
        )
        queue.submit(first)
        firstStarted.await()
        queue.submit(skipped)
        queue.submit(latest)
        releaseFirst.complete(Unit)
        latestFinished.await()

        assertEquals(listOf("first", "latest"), written)
        scope.cancel()
    }
}
