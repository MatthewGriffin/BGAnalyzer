package app.bganalyzer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bganalyzer.R
import app.bganalyzer.autotune.AutotuneAdvisor
import app.bganalyzer.autotune.ConfidenceWhy
import app.bganalyzer.autotune.HourAdvice
import app.bganalyzer.autotune.HourVerdict
import app.bganalyzer.domain.Confidence
import app.bganalyzer.domain.GlucoseUnit
import app.bganalyzer.domain.format
import java.util.Locale

/** Each verdict has a colour, a symbol and a word, so it never depends on telling colours apart. */
@Composable
internal fun verdictColor(v: HourVerdict): Color = when (v) {
    HourVerdict.SUPPORTED -> confidenceColor(Confidence.HIGH)
    HourVerdict.CAUTION -> confidenceColor(Confidence.MEDIUM)
    HourVerdict.NOT_RECOMMENDED -> confidenceColor(Confidence.LOW)
    HourVerdict.NO_CHANGE -> MaterialTheme.colorScheme.outline
}

@Composable
private fun verdictLabel(v: HourVerdict): String = stringResource(
    when (v) {
        HourVerdict.SUPPORTED -> R.string.verdict_supported
        HourVerdict.CAUTION -> R.string.verdict_caution
        HourVerdict.NOT_RECOMMENDED -> R.string.verdict_not_recommended
        HourVerdict.NO_CHANGE -> R.string.verdict_no_change
    },
)

/** The filled label shown on every hour. */
@Composable
internal fun VerdictBadge(v: HourVerdict) {
    // the colours are light in the dark theme and dark in the light one, so the surface colour reads on both
    Text(
        verdictLabel(v), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(verdictColor(v)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** What each label means. */
@Composable
internal fun VerdictKey() {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            HourVerdict.SUPPORTED to R.string.verdict_supported_means,
            HourVerdict.CAUTION to R.string.verdict_caution_means,
            HourVerdict.NOT_RECOMMENDED to R.string.verdict_not_recommended_means,
        ).forEach { (v, meaning) ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                VerdictBadge(v)
                Text(stringResource(meaning), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun RowScope.VerdictTile(v: HourVerdict, count: Int) {
    val colour = verdictColor(v)
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(colour.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(count.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        VerdictBadge(v)
    }
}

/**
 * One hour: a thick coloured edge and tint, the badge, and the rate now and suggested. For a rate that is not recommended
 * the suggestion is shown plainly (not bold) so it does not read as something to type in.
 */
@Composable
internal fun HourRow(h: HourAdvice, lastRun: Double?, unit: GlucoseUnit) {
    val v = HourVerdict.of(h)
    val colour = verdictColor(v)
    val shown = HourVerdict.shownRate(h)
    val change = if (h.current > 0) (shown / h.current - 1) * 100 else 0.0
    fun rate(x: Double) = String.format(Locale.getDefault(), "%.2f", x)
    val rounded = AutotuneAdvisor.roundToPumpStep(h.suggested)
    val why = ConfidenceWhy.of(h)
    val whyText = when (why) {
        ConfidenceWhy.FEW_DAYS -> stringResource(R.string.why_few_days, h.daysUsed)
        ConfidenceWhy.MOSTLY_FILLED -> stringResource(R.string.why_mostly_filled, h.filledDays, h.daysUsed)
        ConfidenceWhy.UNDER_TEN_DAYS -> stringResource(R.string.why_under_ten, h.daysUsed, AutotuneAdvisor.HIGH_MIN_DAYS)
        ConfidenceWhy.SOME_FILLED -> stringResource(R.string.why_some_filled, h.filledDays, h.daysUsed)
        ConfidenceWhy.FULL -> stringResource(R.string.why_full, h.daysUsed)
    }
    val direction = when {
        change >= 10 -> stringResource(R.string.autotune_why_up)
        change <= -10 -> stringResource(R.string.autotune_why_down)
        else -> null
    }
    // Every row says why it has its label: first the verdict's reason, then anything else worth knowing
    val reason = when {
        h.heldReason != null -> stringResource(R.string.autotune_held, rate(AutotuneAdvisor.roundToPumpStep(h.tuned)), h.heldReason)
        v == HourVerdict.NO_CHANGE -> stringResource(R.string.why_no_change, whyText)
        v == HourVerdict.SUPPORTED -> listOfNotNull(direction, stringResource(R.string.why_supported, whyText.lowerFirst())).joinToString(" ")
        v == HourVerdict.CAUTION -> listOfNotNull(direction, stringResource(R.string.why_caution, whyText.lowerFirst())).joinToString(" ")
        else -> stringResource(R.string.why_not_recommended, whyText.lowerFirst())
    }
    val notes = listOfNotNull(
        reason,
        lastRun?.takeIf { kotlin.math.abs(it - rounded) >= 0.1 }?.let { stringResource(R.string.autotune_last_run_row, rate(it)) },
        if (h.limited && h.heldReason == null && v != HourVerdict.NO_CHANGE) stringResource(R.string.autotune_limited) else null,
        if (h.unsteady && h.swingMgdlPerHour != null) stringResource(R.string.autotune_unsteady, unit.format(h.swingMgdlPerHour), unit.label) else null,
    )
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(10.dp))
            .background(if (v == HourVerdict.NO_CHANGE) MaterialTheme.colorScheme.surfaceContainerHighest else colour.copy(alpha = 0.13f)),
    ) {
        Box(Modifier.width(8.dp).fillMaxHeight().background(colour))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(String.format(Locale.US, "%02d:00", h.hour), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                VerdictBadge(v)
            }
            Text(
                if (v == HourVerdict.NO_CHANGE || h.heldReason != null) stringResource(R.string.verdict_keep_rate, rate(h.current))
                else stringResource(R.string.verdict_rate_change, rate(h.current), rate(shown), String.format(Locale.getDefault(), "%+.0f%%", change)),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (v == HourVerdict.SUPPORTED || v == HourVerdict.CAUTION) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(notes.joinToString(" "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** For text that follows a colon. */
private fun String.lowerFirst() = replaceFirstChar { it.lowercase() }
