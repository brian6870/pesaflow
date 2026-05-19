package com.pesaflow.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pesaflow.data.models.ContactSummary
import com.pesaflow.data.models.Transaction
import com.pesaflow.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchState(
    val query: String = "",
    val transactions: List<Transaction> = emptyList(),
    val contacts: List<ContactSummary> = emptyList(),
    val isSearching: Boolean = false,
    val recentSearches: List<String> = emptyList()
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SearchState())
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChanged(query: String) {
        _state.update { it.copy(query = query) }

        if (query.isBlank()) {
            _state.update { it.copy(transactions = emptyList(), contacts = emptyList(), isSearching = false) }
            return
        }

        _state.update { it.copy(isSearching = true) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(250) // Debounce

            launch {
                repository.searchTransactions(query).collect { results ->
                    _state.update { it.copy(transactions = results) }
                }
            }

            launch {
                repository.searchContacts(query).collect { results ->
                    _state.update { it.copy(contacts = results, isSearching = false) }
                }
            }
        }
    }

    fun addToRecent(query: String) {
        if (query.isBlank()) return
        val current = _state.value.recentSearches.toMutableList()
        current.remove(query)
        current.add(0, query)
        if (current.size > 10) current.removeAt(current.lastIndex)
        _state.update { it.copy(recentSearches = current) }
    }

    fun clearRecent() {
        _state.update { it.copy(recentSearches = emptyList()) }
    }
}
