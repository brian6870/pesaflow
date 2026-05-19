package com.pesaflow.presentation.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pesaflow.data.models.Transaction
import com.pesaflow.data.models.TransactionType
import com.pesaflow.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PersonSummary(
    val name: String, val phoneNumber: String, val totalReceived: Double,
    val totalSent: Double, val transactionCount: Int, val lastTransactionDate: Long?,
    val isBusiness: Boolean = false
)
data class CategoryGroup(val name: String, val transactions: List<Transaction>, val total: Double)

data class TransactionsState(
    val allTransactions: List<Transaction> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val personSummaries: List<PersonSummary> = emptyList(),
    val businessSummaries: List<PersonSummary> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val selectedPersonPhone: String? = null,
    val selectedPersonName: String? = null,
    val selectedCategory: String? = null,
    val categories: List<CategoryGroup> = emptyList(),
    val isLoading: Boolean = true
)

enum class SortOrder(val label: String) {
    NEWEST_FIRST("Newest First"), OLDEST_FIRST("Oldest First"),
    AMOUNT_HIGH("Amount: High to Low"), AMOUNT_LOW("Amount: Low to High")
}

@HiltViewModel
class TransactionsViewModel @Inject constructor(private val repository: TransactionRepository) : ViewModel() {
    private val _state = MutableStateFlow(TransactionsState())
    val state: StateFlow<TransactionsState> = _state.asStateFlow()
    private var searchJob: Job? = null

    init { loadTransactions() }

    private fun loadTransactions() {
        viewModelScope.launch {
            repository.getAllTransactions().collect { txns ->
                _state.update { c -> c.copy(allTransactions = txns, transactions = txns, isLoading = false) }
                buildPersonSummaries(txns)
                buildCategories(txns)
            }
        }
    }

    private fun buildPersonSummaries(txns: List<Transaction>) {
        val all = txns.groupBy { it.phoneNumber }.map { (ph, list) ->
            val recv = list.filter { it.transactionType == TransactionType.MONEY_RECEIVED.label || it.transactionType == TransactionType.DEPOSIT.label || it.transactionType == TransactionType.REVERSAL.label }.sumOf { it.amount }
            val sent = list.filter { it.transactionType == TransactionType.MONEY_SENT.label || it.transactionType == TransactionType.PAYBILL.label || it.transactionType == TransactionType.TILL.label || it.transactionType == TransactionType.AIRTIME.label || it.transactionType == TransactionType.WITHDRAWAL.label }.sumOf { it.amount }
            val biz = list.any { it.transactionType == TransactionType.PAYBILL.label || it.transactionType == TransactionType.TILL.label || !it.businessName.isNullOrBlank() }
            PersonSummary(list.maxByOrNull { it.name.length }?.name ?: list.first().name, ph, recv, sent, list.size, list.maxOfOrNull { it.date }, biz)
        }.sortedByDescending { it.lastTransactionDate }
        _state.update { c -> c.copy(personSummaries = all.filter { !it.isBusiness }, businessSummaries = all.filter { it.isBusiness }) }
    }

    private fun buildCategories(txns: List<Transaction>) {
        val cats = mutableListOf<CategoryGroup>()

        val bills = txns.filter { it.transactionType == TransactionType.PAYBILL.label || it.transactionType == TransactionType.TILL.label }
        if (bills.isNotEmpty()) cats.add(CategoryGroup("Bills & Utilities", bills, bills.sumOf { it.amount }))

        val airtime = txns.filter { it.transactionType == TransactionType.AIRTIME.label }
        if (airtime.isNotEmpty()) cats.add(CategoryGroup("Airtime", airtime, airtime.sumOf { it.amount }))

        val people = txns.filter { it.transactionType == TransactionType.MONEY_SENT.label || it.transactionType == TransactionType.MONEY_RECEIVED.label }
        if (people.isNotEmpty()) cats.add(CategoryGroup("People", people, people.sumOf { it.amount }))

        val loans = txns.filter { it.transactionType == TransactionType.FULIZA.label || it.name.uppercase().contains("FULIZA") }
        if (loans.isNotEmpty()) cats.add(CategoryGroup("Loans & Fuliza", loans, loans.sumOf { it.amount }))

        val investments = txns.filter {
            val n = it.name.uppercase()
            n == "ZIIDI" || n == "MALI" || n.contains("MMF") || n.contains("ZIIDI")
        }
        if (investments.isNotEmpty()) cats.add(CategoryGroup("Investments", investments, investments.sumOf { it.amount }))

        val withdrawals = txns.filter { it.transactionType == TransactionType.WITHDRAWAL.label }
        if (withdrawals.isNotEmpty()) cats.add(CategoryGroup("Withdrawals", withdrawals, withdrawals.sumOf { it.amount }))

        val deposits = txns.filter { it.transactionType == TransactionType.DEPOSIT.label }
        if (deposits.isNotEmpty()) cats.add(CategoryGroup("Deposits", deposits, deposits.sumOf { it.amount }))

        _state.update { c -> c.copy(categories = cats) }
    }

    fun onSearchQueryChanged(q: String) {
        _state.update { c -> c.copy(searchQuery = q, selectedPersonPhone = null, selectedPersonName = null) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(200)
            if (q.isBlank()) loadTransactions()
            else repository.searchTransactions(q).collect { r ->
                _state.update { c -> c.copy(transactions = r) }
                buildPersonSummaries(r); buildCategories(r)
            }
        }
    }

    fun onPersonSelected(ph: String, nm: String) {
        _state.update { c -> c.copy(selectedPersonPhone = ph, selectedPersonName = nm, searchQuery = "") }
        viewModelScope.launch { repository.getTransactionsByPhone(ph).collect { _state.update { c -> c.copy(transactions = it) } } }
    }

    fun onCategorySelected(nm: String) {
        val cat = _state.value.categories.find { it.name == nm }
        if (cat != null) _state.update { c -> c.copy(selectedCategory = nm, transactions = cat.transactions) }
    }

    fun clearPersonFilter() {
        _state.update { c -> c.copy(selectedPersonPhone = null, selectedPersonName = null, selectedCategory = null, transactions = c.allTransactions) }
        loadTransactions()
    }

    fun clearFilters() {
        _state.update { c -> c.copy(selectedPersonPhone = null, selectedPersonName = null, selectedCategory = null, searchQuery = "", transactions = c.allTransactions) }
        loadTransactions()
    }

    fun onSortOrderChanged(o: SortOrder) { _state.update { c -> c.copy(sortOrder = o) } }

    fun getFilteredTransactions() = when (_state.value.sortOrder) {
        SortOrder.NEWEST_FIRST -> _state.value.transactions.sortedByDescending { it.date }
        SortOrder.OLDEST_FIRST -> _state.value.transactions.sortedBy { it.date }
        SortOrder.AMOUNT_HIGH -> _state.value.transactions.sortedByDescending { it.amount }
        SortOrder.AMOUNT_LOW -> _state.value.transactions.sortedBy { it.amount }
    }
}
