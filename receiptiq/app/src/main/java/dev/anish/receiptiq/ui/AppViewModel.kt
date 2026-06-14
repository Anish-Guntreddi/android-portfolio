package dev.anish.receiptiq.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.receiptiq.data.repo.ExpenseRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: ExpenseRepository,
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }
}
