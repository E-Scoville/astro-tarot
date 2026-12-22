package com.astrotarot

import com.astrotarot.ui.ALL_ZONES
import com.astrotarot.ui.DrawChoices
import com.astrotarot.ui.matchingZones
import com.astrotarot.ui.offsetLabel
import com.astrotarot.ui.zoneForPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TimeZonesTest {

    private fun zones(vararg ids: String) = ids.map { ZoneId.of(it) }
    private val june1990 = LocalDateTime.of(1990, 6, 14, 8, 20)

    @Test
    fun `an offset is worked out for the date it sits beside`() {
        val denver = ZoneId.of("America/Denver")
        assertEquals("UTC-06:00", denver.offsetLabel(june1990))
        assertEquals("UTC-07:00", denver.offsetLabel(june1990.withMonth(1)))
    }

    @Test
    fun `a country with one timezone settles it`() {
        assertEquals(ZoneId.of("Europe/Paris"), zoneForPlace(zones("Europe/Paris"), null))
        assertEquals(ZoneId.of("Europe/Berlin"), zoneForPlace(zones("Europe/Berlin", "Europe/Busingen"), june1990))
    }

    @Test
    fun `a country with several timezones is left for the reader to answer`() {
        assertNull(zoneForPlace(zones("America/New_York", "America/Denver"), june1990))
        assertNull(zoneForPlace(zones("America/New_York", "America/Denver"), null))
        assertNull(zoneForPlace(emptyList(), june1990))
    }

    @Test
    fun `every timezone offered is real, listed once, and can be found`() {
        ALL_ZONES.forEach { (id, _) -> ZoneId.of(id) }
        assertEquals(ALL_ZONES.size, ALL_ZONES.map { it.first }.distinct().size)
        assertTrue(matchingZones("kathmandu").any { it.first == "Asia/Kathmandu" })
        assertTrue(matchingZones("salt lake").any { it.first == "America/Denver" })
        assertTrue(matchingZones("argentina").any { it.first == "America/Argentina/Buenos_Aires" })
    }

    @Test
    fun `a chosen moment is read in its own timezone, and none means now`() {
        val choices = DrawChoices(moment = june1990, zoneId = "America/Denver")
        assertEquals(june1990.atZone(ZoneId.of("America/Denver")).toInstant().toEpochMilli(), choices.timestamp())
        assertEquals(42L, DrawChoices().timestamp(now = 42L))
    }
}
