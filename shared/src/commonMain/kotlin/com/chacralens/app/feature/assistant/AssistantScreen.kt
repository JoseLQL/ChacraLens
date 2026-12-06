package com.chacralens.app.feature.assistant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.assistant_context
import chacralens.shared.generated.resources.assistant_hint
import chacralens.shared.generated.resources.assistant_intro
import chacralens.shared.generated.resources.assistant_lang
import chacralens.shared.generated.resources.assistant_send
import chacralens.shared.generated.resources.assistant_source
import chacralens.shared.generated.resources.assistant_suggestions
import chacralens.shared.generated.resources.assistant_title
import com.chacralens.app.core.ui.ChacraColors
import com.chacralens.app.core.ui.ScreenTitle
import com.chacralens.app.core.ui.SectionLabel
import com.chacralens.app.core.ui.displayName
import com.chacralens.app.domain.model.AssistantEntry
import com.chacralens.app.domain.model.ChatMessage
import com.chacralens.app.ml.DiseaseLabel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Stateful entry point of the offline assistant. */
@Composable
fun AssistantRoute(viewModel: AssistantViewModel = koinViewModel()) {
    val language = stringResource(Res.string.assistant_lang)
    LaunchedEffect(language) { viewModel.onLanguage(language) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AssistantScreen(
        state = state,
        onAsk = viewModel::onAsk,
        onSuggestion = viewModel::onSuggestion,
        onOpenGuide = viewModel::onOpenGuide,
    )
}

/** Chat that answers only from curated, bundled content (no internet, no generated text). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantScreen(
    state: AssistantUiState,
    onAsk: (String) -> Unit,
    onSuggestion: (AssistantEntry) -> Unit,
    onOpenGuide: (DiseaseLabel) -> Unit,
) {
    val scroll = rememberScrollState()
    var input by remember { mutableStateOf("") }
    LaunchedEffect(state.messages.size) { scroll.animateScrollTo(scroll.maxValue) }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ScreenTitle(stringResource(Res.string.assistant_title))
            Text(
                stringResource(Res.string.assistant_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.context?.let { label ->
                Text(
                    stringResource(Res.string.assistant_context, stringResource(label.displayName)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            state.messages.forEach { message -> MessageBubble(message, onOpenGuide) }
            if (state.suggestions.isNotEmpty()) {
                SectionLabel(stringResource(Res.string.assistant_suggestions))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.suggestions.forEach { entry ->
                        SuggestionChip(onClick = { onSuggestion(entry) }, label = { Text(entry.question) })
                    }
                }
            }
        }
        Row(
            // Stays above the keyboard on Android (edge-to-edge).
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().imePadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(stringResource(Res.string.assistant_hint)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    onAsk(input)
                    input = ""
                },
                enabled = input.isNotBlank(),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(Res.string.assistant_send))
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, onOpenGuide: (DiseaseLabel) -> Unit) {
    val isUser = message is ChatMessage.User
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            shadowElevation = if (isUser) 0.dp else 1.dp,
            modifier = Modifier.widthIn(max = 560.dp),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                when (message) {
                    is ChatMessage.User -> Text(message.text, color = MaterialTheme.colorScheme.onPrimary)
                    is ChatMessage.Assistant -> {
                        Text(message.text, color = ChacraColors.Ink)
                        message.source?.let { source ->
                            Text(
                                stringResource(Res.string.assistant_source, source),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        message.label?.let { label ->
                            TextButton(onClick = { onOpenGuide(label) }) {
                                Text("${stringResource(label.displayName)} ›")
                            }
                        }
                    }
                }
            }
        }
    }
}
