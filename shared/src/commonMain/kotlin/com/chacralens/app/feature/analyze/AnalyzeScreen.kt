package com.chacralens.app.feature.analyze

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.action_ok
import chacralens.shared.generated.resources.analyze_choose_file
import chacralens.shared.generated.resources.analyze_error
import chacralens.shared.generated.resources.analyze_pick_gallery
import chacralens.shared.generated.resources.analyze_recent
import chacralens.shared.generated.resources.analyze_running
import chacralens.shared.generated.resources.analyze_subtitle
import chacralens.shared.generated.resources.analyze_take_photo
import chacralens.shared.generated.resources.analyze_title
import chacralens.shared.generated.resources.analyze_try_sample
import chacralens.shared.generated.resources.app_name
import chacralens.shared.generated.resources.tab_follow_up
import chacralens.shared.generated.resources.tab_settings
import com.chacralens.app.core.ui.AnalysisRow
import com.chacralens.app.core.ui.ChacraCard
import com.chacralens.app.core.ui.ChacraColors
import com.chacralens.app.core.ui.FollowUpCard
import com.chacralens.app.core.ui.SectionLabel
import com.chacralens.app.core.ui.displayName
import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.platform.ImagePicker
import com.chacralens.app.platform.rememberImagePicker
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Stateful entry point of the Analyze screen. */
@Composable
fun AnalyzeRoute(viewModel: AnalyzeViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val picker = rememberImagePicker { bytes -> viewModel.onEvent(AnalyzeEvent.ImageSelected(bytes)) }
    var followUpTarget by remember { mutableStateOf<String?>(null) }
    val followUpPicker = rememberImagePicker { bytes ->
        followUpTarget?.let { id -> viewModel.onEvent(AnalyzeEvent.FollowUpImageSelected(id, bytes)) }
    }
    AnalyzeScreen(
        state = state,
        picker = picker,
        onFollowUpPhoto = { id, fromCamera ->
            followUpTarget = id
            if (fromCamera) followUpPicker.takePhoto() else followUpPicker.pickImage()
        },
        onEvent = viewModel::onEvent,
    )
}

/** Analyze screen: photo sources, samples for judges and the latest analyses. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyzeScreen(
    state: AnalyzeUiState,
    picker: ImagePicker,
    onFollowUpPhoto: (followUpId: String, fromCamera: Boolean) -> Unit,
    onEvent: (AnalyzeEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppHeader(
                dueFollowUps = state.pendingFollowUps.count { it.followUp.dueAtMillis <= state.nowMillis },
                onFollowUps = { onEvent(AnalyzeEvent.FollowUpsOpened) },
                onSettings = { onEvent(AnalyzeEvent.SettingsOpened) },
            )

            ChacraCard {
                Text(stringResource(Res.string.analyze_title), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(Res.string.analyze_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (picker.supportsCamera) {
                    Button(
                        onClick = picker::takePhoto,
                        enabled = !state.isRunning,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(stringResource(Res.string.analyze_take_photo), modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(
                        onClick = picker::pickImage,
                        enabled = !state.isRunning,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(stringResource(Res.string.analyze_pick_gallery))
                    }
                } else {
                    Button(
                        onClick = picker::pickImage,
                        enabled = !state.isRunning,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(stringResource(Res.string.analyze_choose_file))
                    }
                }
            }

            when {
                state.isRunning -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                    Text(stringResource(Res.string.analyze_running))
                }
                state.errorMessage != null -> MessageBanner(
                    text = stringResource(Res.string.analyze_error, state.errorMessage),
                    onDismiss = { onEvent(AnalyzeEvent.MessageDismissed) },
                )
            }

            state.pendingFollowUps.filter { it.followUp.dueAtMillis <= state.nowMillis }.forEach { pending ->
                FollowUpCard(
                    pending = pending,
                    nowMillis = state.nowMillis,
                    supportsCamera = picker.supportsCamera,
                    enabled = !state.isRunning,
                    onPhoto = { fromCamera -> onFollowUpPhoto(pending.followUp.id, fromCamera) },
                )
            }

            SectionLabel(stringResource(Res.string.analyze_try_sample))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DiseaseLabel.entries.forEach { label ->
                    SuggestionChip(
                        onClick = { onEvent(AnalyzeEvent.SampleSelected(label)) },
                        enabled = !state.isRunning,
                        label = { Text(stringResource(label.displayName)) },
                    )
                }
            }

            if (state.recent.isNotEmpty()) {
                SectionLabel(stringResource(Res.string.analyze_recent))
                state.recent.forEach { analysis ->
                    AnalysisRow(analysis, onClick = { onEvent(AnalyzeEvent.RecentOpened(analysis.id)) })
                }
            }
        }
    }
}

@Composable
private fun MessageBanner(text: String, onDismiss: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ChacraColors.AlertContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = ChacraColors.AlertInk)
            Text(text, modifier = Modifier.weight(1f), color = ChacraColors.AlertInk)
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_ok)) }
        }
    }
}

/** App name, then the follow-up bell (red count = control photos due) and the settings gear. */
@Composable
private fun AppHeader(dueFollowUps: Int, onFollowUps: () -> Unit, onSettings: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onFollowUps) {
            BadgedBox(
                badge = {
                    if (dueFollowUps > 0) Badge { Text(dueFollowUps.toString()) }
                },
            ) {
                Icon(
                    Icons.Filled.Notifications,
                    contentDescription = stringResource(Res.string.tab_follow_up),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        IconButton(onClick = onSettings) {
            Icon(
                Icons.Filled.Settings,
                contentDescription = stringResource(Res.string.tab_settings),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
