package com.chacralens.app.feature.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.action_back
import chacralens.shared.generated.resources.guide_disclaimer
import chacralens.shared.generated.resources.guide_source
import chacralens.shared.generated.resources.guide_subtitle
import chacralens.shared.generated.resources.guide_title
import chacralens.shared.generated.resources.result_prevention
import chacralens.shared.generated.resources.result_symptoms
import chacralens.shared.generated.resources.result_treatment
import com.chacralens.app.core.ui.ChacraCard
import com.chacralens.app.core.ui.ScreenTitle
import com.chacralens.app.core.ui.color
import com.chacralens.app.core.ui.content
import com.chacralens.app.core.ui.displayName
import com.chacralens.app.ml.DiseaseLabel
import org.jetbrains.compose.resources.stringResource

/** Classes shown in the guide (everything except "not a leaf"). */
private val GuideLabels = DiseaseLabel.entries.filter { it != DiseaseLabel.NOT_A_LEAF }

/** Disease guide: static catalog of the classes the model knows. */
@Composable
fun GuideScreen(onOpen: (DiseaseLabel) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScreenTitle(stringResource(Res.string.guide_title))
            Text(
                stringResource(Res.string.guide_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GuideLabels.forEach { label -> GuideItem(label, onClick = { onOpen(label) }) }
            Text(
                stringResource(Res.string.guide_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GuideItem(label: DiseaseLabel, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(width = 6.dp, height = 48.dp).clip(RoundedCornerShape(3.dp)).background(label.color))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(label.displayName), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(label.content.scientificName),
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(stringResource(label.content.summary), style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

/** Full card of one disease. */
@Composable
fun GuideDetailScreen(label: DiseaseLabel, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.action_back))
            }
            Text(stringResource(label.displayName), style = MaterialTheme.typography.titleLarge, color = label.color)
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ChacraCard(modifier = Modifier.widthIn(max = 720.dp)) {
                Text(
                    stringResource(label.content.scientificName),
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DetailBlock(stringResource(Res.string.result_symptoms), stringResource(label.content.symptoms))
                DetailBlock(stringResource(Res.string.result_treatment), stringResource(label.content.treatment))
                DetailBlock(stringResource(Res.string.result_prevention), stringResource(label.content.prevention))
                Text(
                    stringResource(Res.string.guide_source, stringResource(label.content.source)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DetailBlock(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
