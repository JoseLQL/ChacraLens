package com.chacralens.app.feature.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.history_empty
import chacralens.shared.generated.resources.history_filter_all
import chacralens.shared.generated.resources.history_no_match
import chacralens.shared.generated.resources.history_title
import com.chacralens.app.core.ui.AnalysisRow
import com.chacralens.app.core.ui.ChacraCard
import com.chacralens.app.core.ui.ScreenTitle
import com.chacralens.app.core.ui.color
import com.chacralens.app.core.ui.displayName
import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.TreatmentOutcome
import com.chacralens.app.ml.DiseaseLabel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val TwoColumnBreakpoint = 840.dp

/** Stateful entry point of the History screen. */
@Composable
fun HistoryRoute(viewModel: HistoryViewModel = koinViewModel()) {
    val analyses by viewModel.analyses.collectAsStateWithLifecycle()
    val outcomes by viewModel.outcomes.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    HistoryScreen(
        analyses = analyses,
        outcomes = outcomes,
        filter = filter,
        onFilter = viewModel::onFilter,
        onOpen = viewModel::onOpen,
    )
}

/** History: filter chips by disease and every saved analysis (comparisons live in the Follow-up tab). */
@Composable
fun HistoryScreen(
    analyses: List<Analysis>?,
    outcomes: List<TreatmentOutcome>,
    filter: DiseaseLabel?,
    onFilter: (DiseaseLabel?) -> Unit,
    onOpen: (String) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= TwoColumnBreakpoint) 2 else 1
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ScreenTitle(stringResource(Res.string.history_title))
                when {
                    analyses == null -> Unit
                    analyses.isEmpty() -> ChacraCard {
                        Text(
                            stringResource(Res.string.history_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        FilterRow(analyses, filter, onFilter)
                        val visible = analyses.filter { filter == null || it.prediction.label == filter }
                        if (visible.isEmpty()) {
                            Text(stringResource(Res.string.history_no_match), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Grid(visible, columns) { analysis -> AnalysisRow(analysis, onClick = { onOpen(analysis.id) }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(analyses: List<Analysis>, selected: DiseaseLabel?, onFilter: (DiseaseLabel?) -> Unit) {
    val counts = analyses.groupingBy { it.prediction.label }.eachCount().entries.sortedByDescending { it.value }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Chip(
            text = "${stringResource(Res.string.history_filter_all)} (${analyses.size})",
            color = MaterialTheme.colorScheme.primary,
            selected = selected == null,
            onClick = { onFilter(null) },
        )
        counts.forEach { (label, count) ->
            Chip(
                text = "${stringResource(label.displayName)} ($count)",
                color = label.color,
                selected = selected == label,
                onClick = { onFilter(if (selected == label) null else label) },
            )
        }
    }
}

@Composable
private fun Chip(text: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
        colors = FilterChipDefaults.filterChipColors(
            labelColor = color,
            selectedContainerColor = color,
            selectedLabelColor = Color.White,
        ),
    )
}

/** Lays [items] out in [columns] equal columns (1 on phones, 2 on wide windows). */
@Composable
private fun <T> Grid(items: List<T>, columns: Int, content: @Composable (T) -> Unit) {
    items.chunked(columns).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { item ->
                Column(modifier = Modifier.weight(1f)) { content(item) }
            }
            repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
        }
    }
}
