package com.chacralens.app.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.outcome_improving
import chacralens.shared.generated.resources.outcome_stable
import chacralens.shared.generated.resources.outcome_title
import chacralens.shared.generated.resources.outcome_worsening
import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.TreatmentOutcome
import com.chacralens.app.domain.model.Verdict
import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.platform.formatTimestamp
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/** Before/after comparison of a treated plant. */
@Composable
fun OutcomeCard(outcome: TreatmentOutcome, modifier: Modifier = Modifier) {
    ChacraCard(modifier = modifier) {
        SectionLabel(stringResource(Res.string.outcome_title))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutcomeSide(outcome.before, outcome.disease, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            OutcomeSide(outcome.after, outcome.disease, modifier = Modifier.weight(1f))
        }
        val points = abs(outcome.delta * 100).roundToInt().toString()
        val (text, background, ink) = when (outcome.verdict) {
            Verdict.IMPROVING -> Triple(stringResource(Res.string.outcome_improving, points), Color(0xFFDCF2E2), Color(0xFF14632F))
            Verdict.STABLE -> Triple(stringResource(Res.string.outcome_stable), Color(0xFFECEAE2), Color(0xFF3F443C))
            Verdict.WORSENING -> Triple(stringResource(Res.string.outcome_worsening, points), Color(0xFFFDE4E1), Color(0xFF9A1C1C))
        }
        Surface(shape = RoundedCornerShape(10.dp), color = background, modifier = Modifier.fillMaxWidth()) {
            Text(text, color = ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun OutcomeSide(analysis: Analysis, disease: DiseaseLabel, modifier: Modifier = Modifier) {
    val probability = analysis.prediction.probabilities[disease] ?: 0f
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AnalysisThumbnail(analysis.id, size = 120.dp)
        Text(
            formatTimestamp(analysis.createdAtMillis),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "${stringResource(disease.displayName)} ${formatPercent(probability)}",
            fontWeight = FontWeight.Bold,
            color = disease.color,
        )
    }
}
