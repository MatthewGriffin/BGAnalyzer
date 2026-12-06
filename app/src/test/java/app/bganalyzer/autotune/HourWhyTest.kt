package app.bganalyzer.autotune

import app.bganalyzer.domain.Confidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HourWhyTest {
    private fun hour(days: Int, filled: Int) = HourAdvice(0, 1.0, 1.2, 1.2, null, Confidence.MEDIUM, daysUsed = days, filledDays = filled)

    @Test fun reasonsFollowTheConfidenceRules() {
        assertEquals(ConfidenceWhy.FEW_DAYS, ConfidenceWhy.of(hour(4, 0)))
        assertEquals(ConfidenceWhy.MOSTLY_FILLED, ConfidenceWhy.of(hour(12, 6)))
        assertEquals(ConfidenceWhy.UNDER_TEN_DAYS, ConfidenceWhy.of(hour(8, 1)))
        assertEquals(ConfidenceWhy.SOME_FILLED, ConfidenceWhy.of(hour(13, 2)))
        assertEquals(ConfidenceWhy.FULL, ConfidenceWhy.of(hour(13, 0)))
    }

    private val one = { v: Double -> String.format(java.util.Locale.US, "%.1f", v) }

    @Test fun valuesThatRoundTheSameAreKept() {
        val c = ValueChoice.of(13.6, 13.63, true, one)
        assertTrue(c.kept); assertTrue(c.sameWhenRounded); assertEquals("13.6", c.text)
    }

    @Test fun thinEvidenceKeepsTheCurrentValue() {
        val c = ValueChoice.of(13.6, 15.0, false, one)
        assertTrue(c.kept); assertFalse(c.sameWhenRounded); assertEquals("13.6", c.text)
    }

    @Test fun aRealChangeIsShown() {
        val c = ValueChoice.of(13.6, 15.04, true, one)
        assertFalse(c.kept); assertEquals("15.0", c.text)
    }
}
