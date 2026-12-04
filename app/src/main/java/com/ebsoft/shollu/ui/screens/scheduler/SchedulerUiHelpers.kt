package com.ebsoft.shollu.ui.screens.scheduler

import com.ebsoft.shollu.data.db.entity.ReminderEntity
import com.ebsoft.shollu.data.db.entity.ReminderType

/**
 * Maps a [ReminderEntity] to its accurate Indonesian recurrence label, inspecting [ReminderEntity.daysOfWeek]
 * so both Monday/Thursday sahur (`1,4`) and Sunday/Wednesday evening prep (`7,3`) show accurate days.
 */
fun reminderRecurrenceLabel(reminder: ReminderEntity): String = when (reminder.reminderType) {
    ReminderType.PRESET_ALKAHFI -> "Setiap Jumat"
    ReminderType.PRESET_SENIN_KAMIS -> when (reminder.daysOfWeek.daysSet) {
        setOf(7, 3) -> "Minggu & Rabu"
        setOf(1, 4) -> "Senin & Kamis"
        else -> "Mingguan"
    }
    ReminderType.PRESET_AYYAMUL_BIDH -> "Tgl 13–15 Hijriyah"
    ReminderType.PRESET_TAHAJJUD -> "Setiap malam"
    ReminderType.PRESET_DHUHA -> "Setiap pagi"
    ReminderType.CUSTOM -> if (reminder.daysOfWeek.isOnce) "Sekali saja" else "Setiap hari"
}
