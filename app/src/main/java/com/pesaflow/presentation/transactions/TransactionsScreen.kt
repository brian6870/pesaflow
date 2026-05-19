package com.pesaflow.presentation.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pesaflow.data.models.TransactionType
import com.pesaflow.presentation.theme.*
import com.pesaflow.utils.CurrencyFormatter
import com.pesaflow.utils.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    onNavigateToTransactionDetail: (Long) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var showSortMenu by remember { mutableStateOf(false) }
    val filtered = viewModel.getFilteredTransactions()
    val viewingDetail = state.selectedPersonName != null || state.selectedCategory != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    when {
                        state.selectedPersonName != null -> Text(state.selectedPersonName!!, fontWeight = FontWeight.Bold)
                        state.selectedCategory != null -> Text(state.selectedCategory!!, fontWeight = FontWeight.Bold)
                        else -> Text("Transactions", fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    if (viewingDetail) IconButton(onClick = { viewModel.clearPersonFilter() }) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (!viewingDetail) IconButton(onClick = onNavigateToSearch) { Icon(Icons.Filled.Search, contentDescription = "Search") }
                    IconButton(onClick = { showSortMenu = true }) { Icon(Icons.Outlined.Sort, contentDescription = "Sort") }
                    IconButton(onClick = onNavigateToSettings) { Icon(Icons.Outlined.Settings, contentDescription = "Settings") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (!viewingDetail) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    placeholder = { Text("Search by name or phone...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "") },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty())
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) { Icon(Icons.Outlined.Clear, contentDescription = "") }
                    },
                    singleLine = true, shape = RoundedCornerShape(12.dp)
                )
            }

            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!viewingDetail) {
                    if (state.categories.isNotEmpty() && state.searchQuery.isBlank()) {
                        item { Text("Categories", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.categories) { cat ->
                                    val icon = when {
                                        cat.name.contains("Bill") -> Icons.Outlined.Receipt
                                        cat.name.contains("Airtime") -> Icons.Outlined.PhoneAndroid
                                        cat.name.contains("People") -> Icons.Outlined.Person
                                        cat.name.contains("Withdrawal") -> Icons.Outlined.AccountBalance
                                        cat.name.contains("Loan") -> Icons.Outlined.Money
                                        cat.name.contains("Investment") -> Icons.Outlined.TrendingUp
                                        cat.name.contains("Deposit") -> Icons.Outlined.Savings
                                        else -> Icons.Outlined.Category
                                    }
                                    Card(
                                        Modifier.clickable { viewModel.onCategorySelected(cat.name) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(icon, contentDescription = "", modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.height(4.dp))
                                            Text(cat.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                            Text("${cat.transactions.size} | ${CurrencyFormatter.formatCompact(cat.total)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                        item { Divider(Modifier.padding(vertical = 4.dp)) }
                    }

                    if (state.businessSummaries.isNotEmpty() && state.searchQuery.isBlank()) {
                        item { Text("Businesses", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                        items(state.businessSummaries) { biz -> PersonSummaryCard(biz) { viewModel.onPersonSelected(biz.phoneNumber, biz.name) } }
                        item { Divider(Modifier.padding(vertical = 4.dp)) }
                    }

                    if (state.personSummaries.isNotEmpty()) {
                        item { Text(if (state.searchQuery.isNotBlank()) "Results" else "People", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                        if (state.searchQuery.isNotBlank()) items(state.businessSummaries) { biz -> PersonSummaryCard(biz) { viewModel.onPersonSelected(biz.phoneNumber, biz.name) } }
                        items(state.personSummaries) { p -> PersonSummaryCard(p) { viewModel.onPersonSelected(p.phoneNumber, p.name) } }
                    }
                }

                if (viewingDetail && state.selectedPersonName != null) {
                    val person = (state.personSummaries + state.businessSummaries).find { it.phoneNumber == state.selectedPersonPhone }
                    if (person != null) {
                        item {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(person.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(10.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Received", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(CurrencyFormatter.formatCompact(person.totalReceived), fontWeight = FontWeight.Bold, color = IncomeGreen, style = MaterialTheme.typography.titleMedium)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Sent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(CurrencyFormatter.formatCompact(person.totalSent), fontWeight = FontWeight.Bold, color = ExpenseRed, style = MaterialTheme.typography.titleMedium)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(person.transactionCount.toString(), fontWeight = FontWeight.Bold, color = ChartBlue, style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Text("${filtered.size} transactions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }

                if (state.isLoading) {
                    item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { LinearProgressIndicator() } }
                } else if (filtered.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Outlined.Inbox, contentDescription = "", modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                Text("No transactions", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    items(filtered) { tx -> TxCard(tx) { onNavigateToTransactionDetail(tx.id) } }
                }
            }
        }
    }

    if (showSortMenu) {
        AlertDialog(onDismissRequest = { showSortMenu = false }, title = { Text("Sort By") }, text = {
            Column {
                SortOrder.entries.forEach { order ->
                    Row(Modifier.fillMaxWidth().clickable { viewModel.onSortOrderChanged(order); showSortMenu = false }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = state.sortOrder == order, onClick = { viewModel.onSortOrderChanged(order); showSortMenu = false })
                        Spacer(Modifier.width(8.dp))
                        Text(order.label)
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { showSortMenu = false }) { Text("Cancel") } })
    }
}

@Composable
private fun PersonSummaryCard(person: PersonSummary, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (person.isBusiness) Icons.Outlined.Store else Icons.Outlined.Person,
                contentDescription = "",
                modifier = Modifier.size(32.dp),
                tint = if (person.isBusiness) AmberAccent else ChartBlue
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(person.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("${person.transactionCount} transactions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("+${CurrencyFormatter.formatCompact(person.totalReceived)}", color = IncomeGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                Text("-${CurrencyFormatter.formatCompact(person.totalSent)}", color = ExpenseRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = "", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TxCard(tx: com.pesaflow.data.models.Transaction, onClick: () -> Unit) {
    val incoming = tx.transactionType == "received" || tx.transactionType == "deposit"
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (incoming) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                contentDescription = "",
                tint = if (incoming) IncomeGreen else ExpenseRed,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(tx.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Row {
                    Text(TransactionType.fromLabel(tx.transactionType).displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(" | ", style = MaterialTheme.typography.labelSmall)
                    Text(DateUtils.getRelativeDisplay(tx.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                (if (incoming) "+" else "-") + CurrencyFormatter.formatAmount(tx.amount),
                fontWeight = FontWeight.Bold,
                color = if (incoming) IncomeGreen else ExpenseRed,
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}
