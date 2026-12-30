package com.chjulian.journal.data.reminder

import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.ReminderSlot
import kotlinx.serialization.Serializable

@Serializable
data class ReminderSlotDto(
    val id: String,
    val label: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = false,
    val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
)

@Serializable
data class ReminderConfigDto(
    val slots: List<ReminderSlotDto> = emptyList(),
    val skipIfWrittenToday: Boolean = true,
)

fun ReminderConfig.toDto(): ReminderConfigDto = ReminderConfigDto(
    slots = slots.map { slot ->
        ReminderSlotDto(
            id = slot.id,
            label = slot.label,
            hour = slot.hour,
            minute = slot.minute,
            enabled = slot.enabled,
            daysOfWeek = slot.daysOfWeek.sorted(),
        )
    },
    skipIfWrittenToday = skipIfWrittenToday,
)

fun ReminderConfigDto.toDomain(): ReminderConfig {
    if (slots.isEmpty()) {
        return ReminderConfig(
            slots = ReminderConfig.defaultSlots(),
            skipIfWrittenToday = skipIfWrittenToday,
        )
    }
    return ReminderConfig(
        slots = slots.map { dto ->
            ReminderSlot(
                id = dto.id,
                label = dto.label,
                hour = dto.hour.coerceIn(0, 23),
                minute = dto.minute.coerceIn(0, 59),
                enabled = dto.enabled,
                daysOfWeek = dto.daysOfWeek.filter { it in 1..7 }.toSet(),
            )
        },
        skipIfWrittenToday = skipIfWrittenToday,
    )
}
