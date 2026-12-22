package com.astrotarot

import com.astrotarot.billing.ProductUnavailableException
import com.astrotarot.billing.PurchasePendingException
import com.astrotarot.billing.StoreUnavailableException
import com.astrotarot.billing.purchaseMessage
import com.astrotarot.billing.restoreMessage
import com.astrotarot.daily.DailySkyScheduler
import com.astrotarot.data.BirthData
import com.astrotarot.data.ReminderTime
import com.astrotarot.data.natalChartFor
import com.astrotarot.engine.domain.model.CelestialBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class BirthChartAndReminderTest {

    @Test
    fun `an unknown birth time leaves out the Moon and nothing else`() {
        val known = BirthData(41.9, -87.6, 645380400000L, "America/Chicago", "Chicago")
        val full = natalChartFor(known).positions
        val partial = natalChartFor(known.copy(timeUnknown = true)).positions
        assertEquals(full.filterNot { it.planet == CelestialBody.MOON }, partial)
        assertEquals(full.size - 1, partial.size)
    }

    @Test
    fun `the reminder waits for the next time the clock shows its hour`() {
        val now = ZonedDateTime.of(2026, 12, 22, 9, 30, 0, 0, ZoneId.of("America/Denver"))
        val minute = 60_000L
        assertEquals(30 * minute, DailySkyScheduler.initialDelayMillis(ReminderTime(10, 0), now))
        assertEquals((23 * 60 + 30) * minute, DailySkyScheduler.initialDelayMillis(ReminderTime(9, 0), now))
        assertEquals(24 * 60 * minute, DailySkyScheduler.initialDelayMillis(ReminderTime(9, 30), now))
    }

    @Test
    fun `every purchase outcome but a cancellation is answered`() {
        assertNull(purchaseMessage(Result.success(false)))
        val answers = listOf(
            Result.success(true),
            Result.failure(PurchasePendingException()),
            Result.failure(StoreUnavailableException()),
            Result.failure(ProductUnavailableException()),
            Result.failure(IllegalStateException("code 6")),
        ).map { purchaseMessage(it) }
        answers.forEach { assertNotNull(it) }
        assertEquals(answers.size, answers.distinct().size)
    }

    @Test
    fun `restoring tells no purchase apart from no connection`() {
        assertNotEquals(
            restoreMessage(Result.success(false)),
            restoreMessage(Result.failure(StoreUnavailableException())),
        )
    }
}
