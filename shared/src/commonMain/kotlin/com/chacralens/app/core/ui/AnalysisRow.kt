package com.chacralens.app.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.history_uncertain
import chacralens.shared.generated.resources.sync_failed
import chacralens.shared.generated.resources.sync_local
import chacralens.shared.generated.resources.sync_pending
import chacralens.shared.generated.resources.sync_synced
import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.SyncStatus
import com.chacralens.app.domain.usecase.LoadAnalysisImageUseCase
import com.chacralens.app.ml.DecisionRules
import com.chacralens.app.platform.formatTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** One saved analysis: color accent, thumbnail, class, confidence, date and sync state. */
@Composable
fun AnalysisRow(analysis: Analysis, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val prediction = analysis.prediction
    val label = prediction.label
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(label.color))
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnalysisThumbnail(analysis.id, size = 64.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(label.displayName),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(formatPercent(prediction.confidence), color = label.color, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        formatTimestamp(analysis.createdAtMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SyncBadge(analysis.syncStatus)
                        if (DecisionRules.isUncertain(prediction)) UncertainTag()
                    }
                }
            }
        }
    }
}

/** Sync state label with a status dot (text, never color alone). */
@Composable
fun SyncBadge(status: SyncStatus) {
    val (text, color) = when (status) {
        SyncStatus.LOCAL_ONLY -> Res.string.sync_local to Color(0xFF4E554B)
        SyncStatus.PENDING -> Res.string.sync_pending to Color(0xFF7A5200)
        SyncStatus.SYNCED -> Res.string.sync_synced to Color(0xFF14632F)
        SyncStatus.FAILED -> Res.string.sync_failed to Color(0xFF9A1C1C)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(stringResource(text), style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun UncertainTag() {
    Surface(shape = RoundedCornerShape(50), color = Color(0xFFFFF4E5)) {
        Text(
            stringResource(Res.string.history_uncertain),
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF7A3E00),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** Photo of a saved analysis, decoded off the main thread. */
@OptIn(ExperimentalResourceApi::class)
@Composable
fun AnalysisThumbnail(
    id: String,
    size: Dp,
    loadImage: LoadAnalysisImageUseCase = koinInject(),
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, id) {
        value = withContext(Dispatchers.Default) {
            loadImage(id)?.let { bytes -> runCatching { bytes.decodeToImageBitmap() }.getOrNull() }
        }
    }
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(8.dp)).background(Color(0xFFC9D9C2)),
    ) {
        bitmap?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}
