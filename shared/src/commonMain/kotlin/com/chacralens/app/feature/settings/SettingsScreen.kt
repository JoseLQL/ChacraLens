package com.chacralens.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
import chacralens.shared.generated.resources.settings_model
import chacralens.shared.generated.resources.settings_model_classes
import chacralens.shared.generated.resources.settings_model_offline
import chacralens.shared.generated.resources.settings_model_version
import chacralens.shared.generated.resources.settings_reset
import chacralens.shared.generated.resources.settings_reset_done
import chacralens.shared.generated.resources.settings_cloud_auto
import chacralens.shared.generated.resources.settings_title
import chacralens.shared.generated.resources.settings_yes
import com.chacralens.app.core.ui.ChacraCard
import com.chacralens.app.core.ui.ScreenTitle
import com.chacralens.app.core.ui.SectionLabel
import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.model.SyncState
import com.chacralens.app.ml.ModelSpec
import com.chacralens.app.platform.formatTimestamp
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val MODEL_VERSION = "v2 · YOLOv8n-cls"

/** Stateful entry point of the Settings screen. */
@Composable
fun SettingsRoute(viewModel: SettingsViewModel = koinViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
    val resetDone by viewModel.isResetDone.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        syncState = syncState,
        pendingCount = pendingCount,
        resetDone = resetDone,
        onFarmCodeChanged = viewModel::onFarmCodeChanged,
        onReset = viewModel::onReset,
    )
}

/** Settings: farm code (links phone and desktop), cloud sync, model info and data reset. */
@Composable
fun SettingsScreen(
    settings: FarmSettings,
    syncState: SyncState,
    pendingCount: Int,
    resetDone: Boolean,
    onFarmCodeChanged: (String) -> Unit,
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
            ScreenTitle(stringResource(Res.string.settings_title))

            SectionLabel(stringResource(Res.string.settings_farm))
            ChacraCard {
                OutlinedTextField(
                    value = settings.farmCode,
                    onValueChange = onFarmCodeChanged,
                    label = { Text(stringResource(Res.string.settings_farm_code)) },
                    supportingText = { Text(stringResource(Res.string.settings_farm_code_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionLabel(stringResource(Res.string.settings_cloud))
            ChacraCard { CloudSection(syncState, pendingCount) }

            SectionLabel(stringResource(Res.string.settings_model))
            ChacraCard {
                SettingRow(stringResource(Res.string.settings_model_version), MODEL_VERSION)
                HorizontalDivider()
                SettingRow(stringResource(Res.string.settings_model_classes), ModelSpec.CLASS_COUNT.toString())
                HorizontalDivider()
                SettingRow(stringResource(Res.string.settings_model_offline), stringResource(Res.string.settings_yes))
            }

            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(Res.string.settings_reset))
            }
            if (resetDone) {
                Text(
                    stringResource(Res.string.settings_reset_done),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun SettingRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
