package app.bganalyzer.autotune

import app.bganalyzer.domain.Confidence
import org.junit.Assert.assertEquals
import org.junit.Test

class HourVerdictTest {
    private fun hour(current: Double, suggested: Double, c: Confidence, held: String? = null) = HourAdvice(0, current, suggested, suggested, held, c)

    @Test fun confidenceDecidesAChange() {
        assertEquals(HourVerdict.SUPPORTED, HourVerdict.of(hour(1.0, 1.2, Confidence.HIGH)))
        assertEquals(HourVerdict.CAUTION, HourVerdict.of(hour(1.0, 1.2, Confidence.MEDIUM)))
        assertEquals(HourVerdict.NOT_RECOMMENDED, HourVerdict.of(hour(1.0, 1.2, Confidence.LOW)))
    }

    @Test fun aHeldIncreaseIsNeverRecommendedAndKeepsTheCurrentRate() {
        val h = hour(1.02, 1.02, Confidence.HIGH, held = "lows")
        assertEquals(HourVerdict.NOT_RECOMMENDED, HourVerdict.of(h))
        assertEquals(1.02, HourVerdict.shownRate(h), 1e-9)
    }

    @Test fun lessThanAPumpStepIsNoChange() {
        val h = hour(0.46, 0.47, Confidence.LOW)
        assertEquals(HourVerdict.NO_CHANGE, HourVerdict.of(h))
        assertEquals(0.46, HourVerdict.shownRate(h), 1e-9)
    }
}
