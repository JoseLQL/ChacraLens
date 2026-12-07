package com.chacralens.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import chacralens.shared.generated.resources.action_back
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import chacralens.shared.generated.resources.settings_farm_code_active
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Row
import com.chacralens.app.domain.model.FarmCode
import chacralens.shared.generated.resources.settings_farm_code_saved
import chacralens.shared.generated.resources.settings_farm_code_save
import chacralens.shared.generated.resources.settings_farm_code_invalid
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.settings_cloud
import chacralens.shared.generated.resources.settings_cloud_error
import chacralens.shared.generated.resources.settings_cloud_last_sync
import chacralens.shared.generated.resources.settings_cloud_not_configured
import chacralens.shared.generated.resources.settings_cloud_pending
import chacralens.shared.generated.resources.settings_farm
import chacralens.shared.generated.resources.settings_farm_code
import chacralens.shared.generated.resources.settings_farm_code_hint
import chacralens.shared.generated.resources.settings_reset
import chacralens.shared.generated.resources.settings_reset_done
import chacralens.shared.generated.resources.settings_reset_local_only
import chacralens.shared.generated.resources.settings_cloud_auto
import chacralens.shared.generated.resources.settings_title
import com.chacralens.app.core.ui.ChacraCard
import com.chacralens.app.core.ui.SectionLabel
import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.model.SyncState
import com.chacralens.app.platform.formatTimestamp
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Stateful entry point of the Settings screen. */
@Composable
fun SettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = koinViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
    val resetDone by viewModel.isResetDone.collectAsStateWithLifecycle()
    val cloudResetFailed by viewModel.isCloudResetFailed.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        syncState = syncState,
        pendingCount = pendingCount,
        resetDone = resetDone,
        cloudResetFailed = cloudResetFailed,
        onFarmCodeSaved = viewModel::onFarmCodeSaved,
        onReset = viewModel::onReset,
        onBack = onBack,
    )
}

/** Settings: farm code (links phone and desktop), cloud sync status and data reset. */
@Composable
fun SettingsScreen(
    settings: FarmSettings,
    syncState: SyncState,
    pendingCount: Int,
    resetDone: Boolean,
    cloudResetFailed: Boolean,
    onFarmCodeSaved: (String) -> Unit,
    onReset: () -> Unit,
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
            Text(stringResource(Res.string.settings_title), style = MaterialTheme.typography.titleLarge)
        }
        SettingsContent(settings, syncState, pendingCount, resetDone, cloudResetFailed, onFarmCodeSaved, onReset)
    }
}

@Composable
private fun SettingsContent(
    settings: FarmSettings,
    syncState: SyncState,
    pendingCount: Int,
    resetDone: Boolean,
    cloudResetFailed: Boolean,
    onFarmCodeSaved: (String) -> Unit,
    onReset: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel(stringResource(Res.string.settings_farm))
            ChacraCard { FarmCodeEditor(settings.farmCode, onFarmCodeSaved) }

            SectionLabel(stringResource(Res.string.settings_cloud))
            ChacraCard { CloudSection(syncState, pendingCount) }

            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(Res.string.settings_reset))
            }
            if (resetDone) {
                Text(
                    stringResource(if (cloudResetFailed) Res.string.settings_reset_local_only else Res.string.settings_reset_done),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (cloudResetFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CloudSection(syncState: SyncState, pendingCount: Int) {
    if (!syncState.isConfigured) {
        Text(
            stringResource(Res.string.settings_cloud_not_configured),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Text(stringResource(Res.string.settings_cloud_pending, pendingCount.toString()))
    syncState.lastSyncedAtMillis?.let {
        Text(
            stringResource(Res.string.settings_cloud_last_sync, formatTimestamp(it)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    syncState.lastError?.let {
        Text(
            stringResource(Res.string.settings_cloud_error, it),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
    Text(
        stringResource(Res.string.settings_cloud_auto),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The farm code is edited in a draft and only saved with the button, so a half-typed code never
 * syncs. After saving, the stored code comes back through [savedCode] and the button turns off.
 */
@Composable
private fun FarmCodeEditor(savedCode: String, onSave: (String) -> Unit) {
    var draft by remember(savedCode) { mutableStateOf(savedCode) }
    var justSaved by remember { mutableStateOf(false) }
    val code = FarmCode.normalize(draft)
    val valid = FarmCode.isValid(code)
    val changed = code != savedCode

    OutlinedTextField(
        value = draft,
        onValueChange = {
            draft = FarmCode.normalize(it)
            justSaved = false
        },
        label = { Text(stringResource(Res.string.settings_farm_code)) },
        isError = changed && !valid,
        supportingText = {
            Text(
                stringResource(
                    when {
                        changed && !valid -> Res.string.settings_farm_code_invalid
                        justSaved -> Res.string.settings_farm_code_saved
                        else -> Res.string.settings_farm_code_hint
                    },
                ),
            )
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    if (changed) {
        Button(
            onClick = {
                onSave(code)
                justSaved = true
            },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(Res.string.settings_farm_code_save))
        }
    } else {
        // Nothing to save: say so instead of showing a disabled button that looks broken.
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                stringResource(Res.string.settings_farm_code_active),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
