package com.example.musaproject.ui.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import com.example.musaproject.data.local.CategoryEntity
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.musaproject.R
import com.example.musaproject.data.local.TransactionType
import com.example.musaproject.data.local.TransactionWithCategory
import com.example.musaproject.ui.AppViewModelProvider
import com.example.musaproject.ui.components.EmptyState
import com.example.musaproject.ui.components.MaxContentWidth
import com.example.musaproject.ui.components.MonthSwitcher
import com.example.musaproject.ui.theme.incomeColor
import com.example.musaproject.util.displayName
import com.example.musaproject.util.formatMoney
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    onAddClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    viewModel: TransactionsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val result = snackbarHostState.showSnackbar(
                message = context.getString(message.text),
                actionLabel = if (message.canUndo) context.getString(R.string.undo) else null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
        }
    }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, stringResource(R.string.transaction_add))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxSize(),
                contentPadding = PaddingValues(bottom = 88.dp),
            ) {
                item {
                    MonthSwitcher(
                        month = state.month,
                        onPrevious = viewModel::previousMonth,
                        onNext = viewModel::nextMonth,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                item {
                    SummaryCard(
                        incomeCents = state.incomeCents,
                        expenseCents = state.expenseCents,
                        balanceCents = state.balanceCents,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                item {
                    FilterBar(
                        query = query,
                        onQueryChange = viewModel::onQueryChange,
                        categories = categories,
                        selectedId = categoryFilter,
                        onSelect = viewModel::onCategoryFilterChange,
                    )
                }
                when {
                    state.isLoading -> item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    state.items.isEmpty() -> item {
                        EmptyState(
                            text = stringResource(
                                if (state.isFiltered) R.string.transactions_no_results else R.string.transactions_empty,
                            ),
                            modifier = Modifier.padding(top = 32.dp),
                        )
                    }
                    else -> items(state.items, key = { it.transaction.id }) { item ->
                        TransactionRow(
                            item = item,
                            onClick = { onEditClick(item.transaction.id) },
                            onDelete = { viewModel.delete(item) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    categories: List<CategoryEntity>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, stringResource(R.string.search_clear))
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = selectedId == null,
                    onClick = { onSelect(null) },
                    label = { Text(stringResource(R.string.filter_all)) },
                )
            }
            items(categories, key = { it.id }) { category ->
                FilterChip(
                    selected = selectedId == category.id,
                    onClick = { onSelect(if (selectedId == category.id) null else category.id) },
                    label = { Text(category.name) },
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    incomeCents: Long,
    expenseCents: Long,
    balanceCents: Long,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text(
                    stringResource(R.string.summary_balance),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    formatMoney(balanceCents),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SummaryValue(stringResource(R.string.summary_income), formatMoney(incomeCents))
                SummaryValue(stringResource(R.string.summary_expenses), formatMoney(expenseCents))
            }
        }
    }
}

@Composable
private fun SummaryValue(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun TransactionRow(
    item: TransactionWithCategory,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val tx = item.transaction
    val isIncome = tx.type == TransactionType.INCOME
    val sign = if (isIncome) "+" else "−"
    val date = LocalDate.ofEpochDay(tx.date).displayName()

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(item.categoryName) },
        supportingContent = { Text(if (tx.note.isBlank()) date else "$date • ${tx.note}") },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$sign${formatMoney(tx.amountCents)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isIncome) incomeColor() else MaterialTheme.colorScheme.error,
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, stringResource(R.string.transaction_delete_cd, item.categoryName))
                }
            }
        },
    )
}
