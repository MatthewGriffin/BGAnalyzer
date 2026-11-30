package app.bganalyzer.autotune

import app.bganalyzer.domain.Confidence

/** What to make of one hour's result, so it can be read at a glance. */
enum class HourVerdict {
    /** A change backed by high confidence. */
    SUPPORTED,
    /** A change with only medium confidence: look closely before using it. */
    CAUTION,
    /** A change with low confidence, or an increase held back because glucose went low. */
    NOT_RECOMMENDED,
    /** The pump rate stays as it is. */
    NO_CHANGE;

    companion object {
        fun of(h: HourAdvice): HourVerdict = when {
            h.heldReason != null -> NOT_RECOMMENDED
            // less than one pump step apart is not a change anyone can make
            kotlin.math.abs(AutotuneAdvisor.roundToPumpStep(h.suggested) - h.current) < AutotuneAdvisor.PUMP_STEP - 1e-9 -> NO_CHANGE
            h.confidence == Confidence.HIGH -> SUPPORTED
            h.confidence == Confidence.MEDIUM -> CAUTION
            else -> NOT_RECOMMENDED
        }

        /** The rate to show as the suggestion: the current one when nothing changes or an increase is held. */
        fun shownRate(h: HourAdvice): Double =
            if (h.heldReason != null || of(h) == NO_CHANGE) h.current else AutotuneAdvisor.roundToPumpStep(h.suggested)
    }
}
