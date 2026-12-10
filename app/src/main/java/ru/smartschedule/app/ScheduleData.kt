package ru.smartschedule.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

internal data class Lesson(val subject: String = "", val room: String = "")

internal data class SchedulePreset(
    val id: String,
    val name: String,
    val schedule: List<List<Lesson>>
)

internal data class ScheduleData(
    val baseSchedule: List<List<Lesson>>,
    val overrideWeekId: String,
    val overrides: Map<Int, Map<Int, Lesson?>>,
    val savedPresets: List<SchedulePreset>
)

/** One writer persists snapshots in order; pending snapshots are coalesced to the latest state. */
internal class ScheduleWriteQueue(
    scope: CoroutineScope,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val writer: suspend (ScheduleData) -> Unit,
    private val onError: (Exception) -> Unit = {}
) {
    private val pending = Channel<ScheduleData>(Channel.CONFLATED)

    init {
        scope.launch(dispatcher) {
            for (snapshot in pending) {
                try {
                    writer(snapshot)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    onError(error)
                }
            }
        }
    }

    fun submit(snapshot: ScheduleData) {
        check(pending.trySend(snapshot).isSuccess) { "Schedule writer is closed" }
    }
}

internal data class BellSlot(val start: Int, val end: Int) {
    val startText: String get() = minuteLabel(start)
    val endText: String get() = minuteLabel(end)
}

internal object Timetable {
    val dayShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
    val dayLong = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота")
    val slots = listOf(
        BellSlot(8 * 60, 8 * 60 + 40),
        BellSlot(8 * 60 + 50, 9 * 60 + 30),
        BellSlot(9 * 60 + 50, 10 * 60 + 30),
        BellSlot(10 * 60 + 40, 11 * 60 + 20),
        BellSlot(11 * 60 + 30, 12 * 60 + 10),
        BellSlot(12 * 60 + 20, 13 * 60),
        BellSlot(13 * 60 + 10, 13 * 60 + 50)
    )

    fun blankSchedule(): List<List<Lesson>> = List(6) { List(7) { Lesson() } }

    private val presetRows = listOf(
        listOf("Разговоры о важном" to "210", "Алгебра" to "313", "Физкультура" to "с/з", "Информатика" to "230", "Физика" to "Уточнить", "Труд" to "147/159", "Русский язык" to "210"),
        listOf("Английский язык" to "117", "Геометрия" to "313", "Труд" to "147/159", "Биология" to "105", "География" to "306", "Музыка" to "329", "История" to "210"),
        listOf("Вероятность и статистика" to "313", "Алгебра" to "313", "ИЗО" to "320", "Литература" to "210", "Физика" to "Уточнить", "" to "", "" to ""),
        listOf("Алгебра" to "313", "Геометрия" to "313", "Английский язык" to "117", "История" to "210", "Русский язык" to "210", "Физкультура" to "", "" to ""),
        listOf("Русский язык" to "210", "Русский язык" to "210", "Английский язык" to "117", "География" to "306", "История" to "210", "Литература" to "210", "" to ""),
        List(7) { "" to "" }
    )

    val builtInPresets = listOf(
        SchedulePreset(
            id = "preset-7e3a9c",
            name = "Готовый шаблон",
            schedule = presetRows.map { row -> row.map { Lesson(it.first, it.second) } }
        )
    )
}

internal object ScheduleCodec {
    private const val PREFS = "smart_schedule_native"
    private const val DATA_KEY = "schedule_json"

    fun currentWeekId(date: LocalDate = LocalDate.now()): String {
        val weekFields = WeekFields.ISO
        return "%04d-W%02d".format(
            Locale.US,
            date.get(weekFields.weekBasedYear()),
            date.get(weekFields.weekOfWeekBasedYear())
        )
    }

    fun emptyData(): ScheduleData = ScheduleData(
        baseSchedule = Timetable.blankSchedule(),
        overrideWeekId = currentWeekId(),
        overrides = emptyMap(),
        savedPresets = emptyList()
    )

    fun load(context: Context): ScheduleData {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(DATA_KEY, null)
            ?: return emptyData()
        val parsed = decode(JSONObject(raw), allowMissingFormat = true)
        val current = currentWeekId()
        return if (parsed.overrideWeekId == current) parsed
        else parsed.copy(overrideWeekId = current, overrides = emptyMap())
    }

    /** Called only by the serialized IO writer. commit() makes each queued write durable before the next. */
    fun save(context: Context, data: ScheduleData) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(DATA_KEY, encode(data))
            .commit()
        check(saved) { "Не удалось записать расписание в память устройства" }
    }

    fun clear(context: Context) {
        val cleared = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(DATA_KEY)
            .commit()
        check(cleared) { "Не удалось очистить повреждённое расписание" }
    }

    fun encode(data: ScheduleData): String = JSONObject()
        .put("format", "smart-school-schedule")
        .put("version", 1)
        .put("exportedAt", java.time.Instant.now().toString())
        .put("baseSchedule", scheduleToJson(data.baseSchedule))
        .put("weekOverrides", JSONObject()
            .put("weekId", data.overrideWeekId)
            .put("days", overridesToJson(data.overrides)))
        .put("savedPresets", JSONArray().apply {
            data.savedPresets.forEach { preset ->
                put(JSONObject()
                    .put("id", preset.id)
                    .put("name", preset.name)
                    .put("schedule", scheduleToJson(preset.schedule)))
            }
        })
        .toString(2)

    fun decodeBackup(json: String): ScheduleData = decode(JSONObject(json), allowMissingFormat = false)

    private fun decode(root: JSONObject, allowMissingFormat: Boolean): ScheduleData {
        if (!allowMissingFormat && root.optString("format") != "smart-school-schedule") {
            throw IllegalArgumentException("Это не файл резервной копии расписания")
        }
        val base = scheduleFromJson(root.optJSONObject("baseSchedule"))
        val currentWeek = currentWeekId()
        val overrideRoot = root.optJSONObject("weekOverrides") ?: JSONObject()
        val backupWeekId = overrideRoot.optString("weekId", "")
        val overrides = if (backupWeekId == currentWeek) {
            overridesFromJson(overrideRoot.optJSONObject("days"))
        } else emptyMap()

        val presets = mutableListOf<SchedulePreset>()
        val presetsJson = root.optJSONArray("savedPresets") ?: JSONArray()
        for (index in 0 until presetsJson.length()) {
            val item = presetsJson.optJSONObject(index) ?: continue
            val name = item.optString("name").trim().take(50)
            if (name.isNotEmpty()) {
                presets += SchedulePreset(
                    id = item.optString("id").ifBlank { "preset-${System.nanoTime()}-$index" },
                    name = name,
                    schedule = scheduleFromJson(item.optJSONObject("schedule"))
                )
            }
        }
        return ScheduleData(base, currentWeek, overrides, presets)
    }

    private fun scheduleToJson(schedule: List<List<Lesson>>): JSONObject = JSONObject().apply {
        for (day in 0..5) {
            put(day.toString(), JSONArray().apply {
                for (slot in 0..6) {
                    val lesson = schedule.getOrNull(day)?.getOrNull(slot) ?: Lesson()
                    put(JSONObject().put("subject", lesson.subject).put("room", lesson.room))
                }
            })
        }
    }

    private fun scheduleFromJson(source: JSONObject?): List<List<Lesson>> {
        if (source == null) return Timetable.blankSchedule()
        return (0..5).map { day ->
            val row = source.optJSONArray(day.toString()) ?: JSONArray()
            (0..6).map { index ->
                val item = row.optJSONObject(index)
                Lesson(
                    subject = item?.optString("subject", "")?.take(100) ?: "",
                    room = item?.optString("room", "")?.take(50) ?: ""
                )
            }
        }
    }

    private fun overridesToJson(overrides: Map<Int, Map<Int, Lesson?>>): JSONObject = JSONObject().apply {
        overrides.forEach { (day, slots) ->
            put(day.toString(), JSONObject().apply {
                slots.forEach { (slot, lesson) ->
                    put(slot.toString(), lesson?.let { JSONObject().put("subject", it.subject).put("room", it.room) } ?: JSONObject.NULL)
                }
            })
        }
    }

    private fun overridesFromJson(source: JSONObject?): Map<Int, Map<Int, Lesson?>> {
        if (source == null) return emptyMap()
        val result = mutableMapOf<Int, Map<Int, Lesson?>>()
        for (day in 0..5) {
            val dayObject = source.optJSONObject(day.toString()) ?: continue
            val slots = mutableMapOf<Int, Lesson?>()
            for (slot in 0..6) {
                val key = slot.toString()
                if (!dayObject.has(key)) continue
                val value = dayObject.opt(key)
                slots[slot] = if (value == null || value === JSONObject.NULL) null else {
                    val lesson = value as? JSONObject
                    lesson?.let { Lesson(it.optString("subject", "").take(100), it.optString("room", "").take(50)) }
                }
            }
            if (slots.isNotEmpty()) result[day] = slots
        }
        return result
    }
}

internal fun minuteLabel(value: Int): String = "%02d:%02d".format(Locale.US, value / 60, value % 60)
