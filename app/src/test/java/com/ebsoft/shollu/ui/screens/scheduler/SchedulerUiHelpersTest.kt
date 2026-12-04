package com.ebsoft.shollu.ui.screens.scheduler

import com.ebsoft.shollu.data.db.entity.DaysOfWeek
import com.ebsoft.shollu.data.db.entity.ReminderEntity
import com.ebsoft.shollu.data.db.entity.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Test

class SchedulerUiHelpersTest {

    private fun presetReminder(type: ReminderType, days: String) = ReminderEntity(
        id = 1L,
        title = "Preset",
        description = "",
        timeHour = 20,
        timeMinute = 0,
        reminderType = type,
        daysOfWeek = DaysOfWeek.fromString(days),
        isEnabled = true,
        isMaxVibration = true
    )

    @Test
    fun testSeninKamisPresetsDifferentiateMorningAndEveningDays() {
        val sahur = presetReminder(ReminderType.PRESET_SENIN_KAMIS, "1,4")
        val eveningBefore = presetReminder(ReminderType.PRESET_SENIN_KAMIS, "7,3")

        assertEquals("Senin & Kamis", reminderRecurrenceLabel(sahur))
        assertEquals("Minggu & Rabu", reminderRecurrenceLabel(eveningBefore))
    }

    @Test
    fun testOtherPresetsAndCustomRecurrenceLabelsMatchSchedule() {
        assertEquals("Setiap Jumat", reminderRecurrenceLabel(presetReminder(ReminderType.PRESET_ALKAHFI, "5")))
        assertEquals("Tgl 13–15 Hijriyah", reminderRecurrenceLabel(presetReminder(ReminderType.PRESET_AYYAMUL_BIDH, "1,2,3,4,5,6,7")))
        assertEquals("Setiap malam", reminderRecurrenceLabel(presetReminder(ReminderType.PRESET_TAHAJJUD, "1,2,3,4,5,6,7")))
        assertEquals("Setiap pagi", reminderRecurrenceLabel(presetReminder(ReminderType.PRESET_DHUHA, "1,2,3,4,5,6,7")))
        assertEquals("Sekali saja", reminderRecurrenceLabel(presetReminder(ReminderType.CUSTOM, "ONCE")))
        assertEquals("Setiap hari", reminderRecurrenceLabel(presetReminder(ReminderType.CUSTOM, "*")))
    }
}
