package com.chacralens.app.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.analyze_choose_file
import chacralens.shared.generated.resources.analyze_take_photo
import chacralens.shared.generated.resources.follow_up_due_in
import chacralens.shared.generated.resources.follow_up_due_today
import com.chacralens.app.domain.model.DAY_MILLIS
import com.chacralens.app.domain.model.PendingFollowUp
import org.jetbrains.compose.resources.stringResource

/** A pending treatment follow-up with its countdown and the photo button. */
@Composable
fun FollowUpCard(
    pending: PendingFollowUp,
    nowMillis: Long,
    supportsCamera: Boolean,
    enabled: Boolean,
    onPhoto: (fromCamera: Boolean) -> Unit,
) {
    val baseline = pending.baseline
    val daysLeft = ((pending.followUp.dueAtMillis - nowMillis + DAY_MILLIS - 1) / DAY_MILLIS).coerceAtLeast(0)
    Surface(shape = RoundedCornerShape(14.dp), color = FollowUpContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnalysisThumbnail(baseline.id, size = 48.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (daysLeft == 0L) {
                        stringResource(Res.string.follow_up_due_today)
                    } else {
                        stringResource(Res.string.follow_up_due_in, daysLeft.toString())
                    },
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${stringResource(baseline.prediction.label.displayName)} " +
                        formatPercent(baseline.prediction.confidence),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { onPhoto(supportsCamera) }, enabled = enabled) {
                Text(
                    stringResource(
                        if (supportsCamera) Res.string.analyze_take_photo else Res.string.analyze_choose_file,
                    ),
                )
            }
        }
    }
}

private val FollowUpContainer = Color(0xFFEEF3FB)
