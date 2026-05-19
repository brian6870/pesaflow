package com.pesaflow.presentation.settings

import android.app.Activity
import android.content.Context
import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pesaflow.data.preferences.AppPreferences
import com.pesaflow.data.repository.TransactionRepository
import com.opencsv.CSVWriter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class SettingsState(
    val darkMode: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinCode: String = "",
    val currency: String = "KES",
    val isExporting: Boolean = false,
    val exportMessage: String? = null,
    val transactionCount: Int = 0
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: TransactionRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        _state.update {
            it.copy(
                darkMode = preferences.isDarkMode,
                pinEnabled = preferences.isPinEnabled,
                pinCode = preferences.pinCode,
                currency = preferences.currency
            )
        }
        viewModelScope.launch {
            repository.getTransactionCount().collect { count ->
                _state.update { it.copy(transactionCount = count) }
            }
        }
    }

    fun toggleDarkMode() {
        val newValue = !_state.value.darkMode
        preferences.isDarkMode = newValue
        _state.update { it.copy(darkMode = newValue) }
        // Force activity recreate to apply theme
        
    }

    fun togglePinLock() {
        val newValue = !_state.value.pinEnabled
        preferences.isPinEnabled = newValue
        _state.update { it.copy(pinEnabled = newValue) }
        if (!newValue) {
            preferences.pinCode = ""
            _state.update { it.copy(pinCode = "") }
        }
    }

    fun setPinCode(pin: String) {
        preferences.pinCode = pin
        _state.update { it.copy(pinCode = pin) }
    }

    fun syncNow() {
        viewModelScope.launch {
            val count = repository.syncSmsFromInbox()
            _state.update { it.copy(exportMessage = "Synced $count new transactions") }
        }
    }

    fun exportCsv() {
        viewModelScope.launch {
            _state.update { it.copy(isExporting = true, exportMessage = null) }
            try {
                val transactions = withContext(Dispatchers.IO) {
                    val list = mutableListOf<com.pesaflow.data.models.Transaction>()
                    repository.getAllTransactions().collect { list.addAll(it); return@collect }
                    list
                }

                val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT)
                val fileName = "PesaFlow_Export_${dateFormat.format(Date())}.csv"
                val dir = context.getExternalFilesDir(null)
                val file = File(dir, fileName)

                CSVWriter(FileWriter(file)).use { writer ->
                    writer.writeNext(arrayOf("Code", "Name", "Phone", "Amount", "Type", "Date", "Balance", "Business", "Paybill/Till"))
                    transactions.forEach { tx ->
                        writer.writeNext(arrayOf(
                            tx.transactionCode, tx.name, tx.phoneNumber,
                            tx.amount.toString(), tx.transactionType,
                            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).format(Date(tx.date)),
                            tx.balance?.toString() ?: "", tx.businessName ?: "", tx.paybillTill ?: ""
                        ))
                    }
                }

                _state.update { it.copy(isExporting = false, exportMessage = "Exported to $fileName") }
            } catch (e: Exception) {
                _state.update { it.copy(isExporting = false, exportMessage = "Export failed: ${e.message}") }
            }
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAllData()
            _state.update { it.copy(transactionCount = 0, exportMessage = "All data deleted.") }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(exportMessage = null) }
    }
}
