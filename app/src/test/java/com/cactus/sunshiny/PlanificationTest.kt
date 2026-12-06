package com.cactus.sunshiny

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.*

class PlanificationTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val sept = LocalTime.of(7, 0)
    private fun le(date: String, heure: String) =
        ZonedDateTime.of(LocalDate.parse(date), LocalTime.parse(heure), paris)

    @Test
    fun `avant 7h on programme aujourd hui`() =
        assertEquals(le("2026-10-17", "07:00"), prochainDeclenchement(le("2026-10-17", "06:30"), sept))

    @Test
    fun `apres 7h on programme demain`() =
        assertEquals(le("2026-10-18", "07:00"), prochainDeclenchement(le("2026-10-17", "08:00"), sept))
}
