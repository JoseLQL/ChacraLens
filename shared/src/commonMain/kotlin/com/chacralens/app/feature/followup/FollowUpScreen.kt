package com.chacralens.app.feature.followup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.action_back
import chacralens.shared.generated.resources.analyze_running
import chacralens.shared.generated.resources.follow_up_empty
import chacralens.shared.generated.resources.follow_up_intro
import chacralens.shared.generated.resources.follow_up_pending
import chacralens.shared.generated.resources.follow_up_results
import chacralens.shared.generated.resources.follow_up_title
import com.chacralens.app.core.ui.ChacraCard
import com.chacralens.app.core.ui.FollowUpCard
import com.chacralens.app.core.ui.OutcomeCard
import com.chacralens.app.core.ui.SectionLabel
import com.chacralens.app.domain.model.PendingFollowUp
import com.chacralens.app.domain.model.TreatmentOutcome
import com.chacralens.app.platform.rememberImagePicker
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Stateful entry point of the Follow-up tab. */
@Composable
fun FollowUpRoute(onBack: () -> Unit, viewModel: FollowUpViewModel = koinViewModel()) {
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val outcomes by viewModel.outcomes.collectAsStateWithLifecycle()
    val isRunning by viewModel.isRunning.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    var target by remember { mutableStateOf<String?>(null) }
    val picker = rememberImagePicker { bytes -> target?.let { viewModel.onPhoto(it, bytes) } }
    FollowUpScreen(
        pending = pending,
        outcomes = outcomes,
        nowMillis = viewModel.nowMillis(),
        isRunning = isRunning,
        errorMessage = errorMessage,
        supportsCamera = picker.supportsCamera,
        onPhoto = { id, fromCamera ->
            target = id
            if (fromCamera) picker.takePhoto() else picker.pickImage()
        },
        onOpenOutcome = viewModel::onOpenOutcome,
        onBack = onBack,
    )
}

/** Follow-up tab: explanation, pending control photos and before/after results. */
@Composable
fun FollowUpScreen(
    pending: List<PendingFollowUp>?,
    outcomes: List<TreatmentOutcome>,
    nowMillis: Long,
    isRunning: Boolean,
    errorMessage: String?,
    supportsCamera: Boolean,
    onPhoto: (followUpId: String, fromCamera: Boolean) -> Unit,
    onOpenOutcome: (TreatmentOutcome) -> Unit,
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
            Text(stringResource(Res.string.follow_up_title), style = MaterialTheme.typography.titleLarge)
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(Res.string.follow_up_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isRunning) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                        Text(stringResource(Res.string.analyze_running))
                    }
                }
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                val pendingList = pending.orEmpty()
                if (pending != null && pendingList.isEmpty() && outcomes.isEmpty()) {
                    ChacraCard {
                        Text(
                            stringResource(Res.string.follow_up_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (pendingList.isNotEmpty()) {
                    SectionLabel(stringResource(Res.string.follow_up_pending))
                    pendingList.forEach { item ->
                        FollowUpCard(
                            pending = item,
                            nowMillis = nowMillis,
                            supportsCamera = supportsCamera,
                            enabled = !isRunning,
                            onPhoto = { fromCamera -> onPhoto(item.followUp.id, fromCamera) },
                        )
                    }
                }
                if (outcomes.isNotEmpty()) {
                    SectionLabel(stringResource(Res.string.follow_up_results))
                    outcomes.forEach { outcome ->
                        OutcomeCard(outcome, modifier = Modifier.clickable { onOpenOutcome(outcome) })
                    }
                }
            }
        }
    }
}
