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

/** Why an hour has the confidence it has, in the order the rules in [AutotuneAdvisor.advise] apply them. */
enum class ConfidenceWhy {
    /** Fewer than 5 days: nothing is reliable yet. */
    FEW_DAYS,
    /** Filled in from neighbouring hours on at least half the days. */
    MOSTLY_FILLED,
    /** Under 10 days, so it cannot reach high confidence. */
    UNDER_TEN_DAYS,
    /** Filled in from neighbouring hours on some days. */
    SOME_FILLED,
    /** Enough days and never filled in. */
    FULL;

    companion object {
        fun of(h: HourAdvice): ConfidenceWhy = when {
            h.daysUsed < 5 -> FEW_DAYS
            h.filledDays >= h.daysUsed / 2 -> MOSTLY_FILLED
            h.daysUsed < AutotuneAdvisor.HIGH_MIN_DAYS -> UNDER_TEN_DAYS
            h.filledDays > 0 -> SOME_FILLED
            else -> FULL
        }
    }
}

/**
 * What to show for sensitivity or carb ratio: the suggested value, or "keep" when there is too little evidence or when
 * the suggestion would read the same as the current value once rounded for the screen (so "13.6 to 13.6" never appears).
 */
data class ValueChoice(val text: String, val kept: Boolean, val sameWhenRounded: Boolean) {
    companion object {
        fun of(current: Double, tuned: Double, enoughEvidence: Boolean, format: (Double) -> String): ValueChoice {
            val same = format(current) == format(tuned)
            val kept = !enoughEvidence || same
            return ValueChoice(if (kept) format(current) else format(tuned), kept, enoughEvidence && same)
        }
    }
}
