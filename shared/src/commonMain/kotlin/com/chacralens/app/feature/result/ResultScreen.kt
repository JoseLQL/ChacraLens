package com.chacralens.app.feature.result

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.action_back
import chacralens.shared.generated.resources.result_empty
import chacralens.shared.generated.resources.result_follow_up
import chacralens.shared.generated.resources.result_follow_up_hint
import chacralens.shared.generated.resources.result_follow_up_scheduled
import chacralens.shared.generated.resources.result_heatmap_hide
import chacralens.shared.generated.resources.result_heatmap_hint
import chacralens.shared.generated.resources.result_heatmap_loading
import chacralens.shared.generated.resources.result_heatmap_show
import chacralens.shared.generated.resources.result_inference_time
import chacralens.shared.generated.resources.result_not_a_leaf
import chacralens.shared.generated.resources.result_not_a_plant
import chacralens.shared.generated.resources.result_prevention
import chacralens.shared.generated.resources.result_probabilities
import chacralens.shared.generated.resources.result_save
import chacralens.shared.generated.resources.result_saved
import chacralens.shared.generated.resources.result_symptoms
import chacralens.shared.generated.resources.result_title
import chacralens.shared.generated.resources.result_treatment
import chacralens.shared.generated.resources.result_uncertain
import chacralens.shared.generated.resources.severity_healthy
import chacralens.shared.generated.resources.severity_high
import chacralens.shared.generated.resources.severity_moderate
import chacralens.shared.generated.resources.severity_unknown
import com.chacralens.app.core.ui.ChacraCard
import com.chacralens.app.core.ui.ChacraColors
import com.chacralens.app.core.ui.OutcomeCard
import com.chacralens.app.core.ui.SectionLabel
import com.chacralens.app.core.ui.color
import com.chacralens.app.core.ui.content
import com.chacralens.app.core.ui.displayName
import com.chacralens.app.core.ui.formatPercent
import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.usecase.FollowUpLink
import com.chacralens.app.domain.usecase.canFollowUp
import com.chacralens.app.ml.DecisionRules
import com.chacralens.app.ml.Heatmap
import com.chacralens.app.ml.Prediction
import com.chacralens.app.ml.Severity
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val WideLayoutBreakpoint = 840.dp

/** Stateful entry point of the Result screen. */
@Composable
fun ResultRoute(onBack: () -> Unit, viewModel: ResultViewModel = koinViewModel()) {
    val diagnosis by viewModel.diagnosis.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val heatmapState by viewModel.heatmapState.collectAsStateWithLifecycle()
    val followUpLink by viewModel.followUpLink.collectAsStateWithLifecycle()
    LaunchedEffect(diagnosis) { diagnosis?.let(viewModel::onDiagnosisShown) }
    ResultScreen(
        diagnosis = diagnosis,
        isSaving = isSaving,
        heatmapState = heatmapState,
        followUpLink = followUpLink,
        onSave = viewModel::onSave,
        onStartFollowUp = viewModel::onStartFollowUp,
        onToggleHeatmap = viewModel::onToggleHeatmap,
        onBack = onBack,
    )
}

/** Stateless Result screen: one column on phones, two on wide windows. */
@Composable
fun ResultScreen(
    diagnosis: Diagnosis?,
    isSaving: Boolean,
    heatmapState: HeatmapState,
    followUpLink: FollowUpLink,
    onSave: () -> Unit,
    onStartFollowUp: () -> Unit,
    onToggleHeatmap: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.action_back))
            }
            Text(stringResource(Res.string.result_title), style = MaterialTheme.typography.titleLarge)
        }
        if (diagnosis == null) {
            Text(stringResource(Res.string.result_empty), modifier = Modifier.padding(20.dp))
            return@Column
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= WideLayoutBreakpoint
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    // Readable width on tablets and landscape phones; the square photo never grows beyond 560 dp.
                    modifier = Modifier.widthIn(max = if (wide) 1100.dp else 560.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            LeafPhoto(diagnosis, heatmapState, onToggleHeatmap, modifier = Modifier.weight(1f))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                DiagnosisDetails(diagnosis, isSaving, followUpLink, onSave, onStartFollowUp)
                            }
                        }
                    } else {
                        LeafPhoto(diagnosis, heatmapState, onToggleHeatmap, modifier = Modifier.fillMaxWidth())
                        DiagnosisDetails(diagnosis, isSaving, followUpLink, onSave, onStartFollowUp)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

/** Square photo = exactly the centered crop the model saw, so the heatmap lines up with it. */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun LeafPhoto(
    diagnosis: Diagnosis,
    heatmapState: HeatmapState,
    onToggleHeatmap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageBytes = diagnosis.imageBytes
    val bitmap: ImageBitmap? = remember(imageBytes) { runCatching { imageBytes.decodeToImageBitmap() }.getOrNull() }
    val canExplain = !DecisionRules.isNotALeaf(diagnosis.prediction)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF9DB58E)),
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (heatmapState is HeatmapState.Shown) {
                HeatmapOverlay(heatmapState.heatmap, modifier = Modifier.fillMaxSize())
            }
            if (canExplain) {
                FilledTonalButton(
                    onClick = onToggleHeatmap,
                    enabled = heatmapState !is HeatmapState.Loading,
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                ) {
                    if (heatmapState is HeatmapState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(stringResource(Res.string.result_heatmap_loading), modifier = Modifier.padding(start = 8.dp))
                    } else {
                        val label = if (heatmapState is HeatmapState.Shown) {
                            Res.string.result_heatmap_hide
                        } else {
                            Res.string.result_heatmap_show
                        }
                        Text(stringResource(label))
                    }
                }
            }
        }
        if (heatmapState is HeatmapState.Shown) {
            Text(
                stringResource(Res.string.result_heatmap_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val HEATMAP_DISPLAY_SIZE = 28
private const val HEATMAP_MAX_ALPHA = 0.6f
private const val HEATMAP_MIN_VALUE = 0.08f
private val HeatLow = Color(0xFFFACC15)
private val HeatHigh = Color(0xFFDC2626)

@Composable
private fun HeatmapOverlay(heatmap: Heatmap, modifier: Modifier = Modifier) {
    val smooth = remember(heatmap) { heatmap.upsample(HEATMAP_DISPLAY_SIZE) }
    Canvas(modifier = modifier) {
        val cellWidth = size.width / smooth.gridSize
        val cellHeight = size.height / smooth.gridSize
        for (row in 0 until smooth.gridSize) {
            for (column in 0 until smooth.gridSize) {
                val value = smooth[row, column]
                if (value < HEATMAP_MIN_VALUE) continue
                drawRect(
                    color = lerp(HeatLow, HeatHigh, value).copy(alpha = value * HEATMAP_MAX_ALPHA),
                    topLeft = Offset(column * cellWidth, row * cellHeight),
                    size = Size(cellWidth + 1f, cellHeight + 1f),
                )
            }
        }
    }
}

@Composable
private fun DiagnosisDetails(
    diagnosis: Diagnosis,
    isSaving: Boolean,
    followUpLink: FollowUpLink,
    onSave: () -> Unit,
    onStartFollowUp: () -> Unit,
) {
    val prediction = diagnosis.prediction
    val label = prediction.label
    if (followUpLink is FollowUpLink.Outcome) {
        OutcomeCard(followUpLink.outcome)
    }
    ChacraCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(label.displayName),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = label.color,
                )
                Text(
                    stringResource(label.content.scientificName),
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!prediction.rejectedByColorCheck) {
                    Text(
                        formatPercent(prediction.confidence),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                SeverityChip(DecisionRules.severity(prediction))
            }
        }
        when {
            prediction.rejectedByColorCheck ->
                Notice(stringResource(Res.string.result_not_a_plant, formatPercent(prediction.plantCoverage)))
            DecisionRules.isNotALeaf(prediction) -> Notice(stringResource(Res.string.result_not_a_leaf))
            DecisionRules.isUncertain(prediction) -> Notice(stringResource(Res.string.result_uncertain))
        }
        // Model scores are meaningless for a photo that is not a plant, so they are hidden.
        if (!prediction.rejectedByColorCheck) {
            SectionLabel(stringResource(Res.string.result_probabilities))
            ProbabilityBars(prediction)
        }
        diagnosis.inferenceMillis?.let { millis ->
            Text(
                stringResource(Res.string.result_inference_time, millis.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (!DecisionRules.isNotALeaf(prediction)) {
        ChacraCard {
            InfoBlock(stringResource(Res.string.result_symptoms), stringResource(label.content.symptoms))
            InfoBlock(stringResource(Res.string.result_treatment), stringResource(label.content.treatment))
            InfoBlock(stringResource(Res.string.result_prevention), stringResource(label.content.prevention))
        }
    }
    val saved = diagnosis.savedId != null
    val scheduled = followUpLink !is FollowUpLink.None
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onSave,
            enabled = !saved && !isSaving && !DecisionRules.isNotALeaf(prediction),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(stringResource(if (saved) Res.string.result_saved else Res.string.result_save))
        }
        if (diagnosis.canFollowUp() || scheduled) {
            OutlinedButton(
                onClick = onStartFollowUp,
                enabled = !scheduled && !isSaving,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(stringResource(if (scheduled) Res.string.result_follow_up_scheduled else Res.string.result_follow_up))
            }
            if (!scheduled) {
                Text(
                    stringResource(Res.string.result_follow_up_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProbabilityBars(prediction: Prediction) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        prediction.probabilities.entries
            .sortedByDescending { it.value }
            .forEach { (label, probability) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(label.displayName),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        modifier = Modifier.width(120.dp),
                    )
                    LinearProgressIndicator(
                        progress = { probability },
                        color = label.color,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                    )
                    Text(
                        formatPercent(probability),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(48.dp).padding(start = 8.dp),
                    )
                }
            }
    }
}

@Composable
private fun SeverityChip(severity: Severity) {
    val (text, background, ink) = when (severity) {
        Severity.HIGH -> Triple(Res.string.severity_high, Color(0xFFFDE4E1), Color(0xFF9A1C1C))
        Severity.MODERATE -> Triple(Res.string.severity_moderate, Color(0xFFFFF4E5), Color(0xFF7A3E00))
        Severity.HEALTHY -> Triple(Res.string.severity_healthy, Color(0xFFDCF2E2), Color(0xFF14632F))
        Severity.UNKNOWN -> Triple(Res.string.severity_unknown, Color(0xFFECEAE2), Color(0xFF3F443C))
    }
    Surface(shape = RoundedCornerShape(50), color = background) {
        Text(
            stringResource(text),
            color = ink,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun Notice(text: String) {
    Surface(shape = RoundedCornerShape(12.dp), color = ChacraColors.AlertContainer, modifier = Modifier.fillMaxWidth()) {
        Text(text, color = ChacraColors.AlertInk, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun InfoBlock(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
