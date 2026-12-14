package com.example.musaproject.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.musaproject.R
import com.example.musaproject.ui.AppViewModelProvider
import com.example.musaproject.ui.components.EmptyState
import com.example.musaproject.ui.components.MaxContentWidth
import com.example.musaproject.ui.components.MonthSwitcher
import com.example.musaproject.util.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(viewModel: StatsViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.stats_title)) }) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = MaxContentWidth).fillMaxSize()) {
                MonthSwitcher(
                    month = state.month,
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                if (state.expensesByCategory.isEmpty()) {
                    EmptyState(stringResource(R.string.stats_empty))
                } else {
                    Text(
                        text = stringResource(R.string.stats_expenses_by_category),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    LazyColumn(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(state.expensesByCategory, key = { it.name }) { row ->
                            CategoryBar(row, state.totalCents)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBar(row: CategoryTotal, total: Long) {
    val budget = row.budgetCents
    val fraction = when {
        budget != null && budget > 0 -> (row.cents.toFloat() / budget).coerceAtMost(1f)
        total > 0 -> row.cents.toFloat() / total
        else -> 0f
    }
    val percent = if (total > 0) (row.cents * 100 / total).toInt() else 0
    val barColor = if (row.overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(row.name, style = MaterialTheme.typography.bodyLarge)
            Text("${formatMoney(row.cents)} ($percent%)", style = MaterialTheme.typography.bodyMedium)
        }
        LinearProgressIndicator(progress = { fraction }, color = barColor, modifier = Modifier.fillMaxWidth())
        if (budget != null) {
            Text(
                text = if (row.overBudget) {
                    stringResource(R.string.budget_exceeded, formatMoney(row.cents - budget))
                } else {
                    stringResource(R.string.budget_remaining, formatMoney(budget - row.cents), formatMoney(budget))
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (row.overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
