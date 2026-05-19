package com.pesaflow.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pesaflow.data.models.Transaction
import com.pesaflow.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class DashboardState(
    val mpesaBalance: Double = 0.0,
    val transactionCount: Int = 0,
    val recentTransactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = true,
    val isBalanceVisible: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    init { syncAndLoad() }

    private fun syncAndLoad() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.syncSmsFromInbox() }
        }
        viewModelScope.launch {
            repository.getTransactionCount().collect { v ->
                _state.update { it.copy(transactionCount = v, isLoading = false) }
            }
        }
        viewModelScope.launch {
            repository.getRecentTransactions(10).collect { v ->
                _state.update { it.copy(recentTransactions = v) }
            }
        }
        viewModelScope.launch {
            repository.getRecentTransactions(1).collect { list ->
                _state.update { it.copy(mpesaBalance = list.firstOrNull()?.balance ?: 0.0) }
            }
        }
    }

    fun toggleBalanceVisibility() {
        _state.update { it.copy(isBalanceVisible = !it.isBalanceVisible) }
    }
}
