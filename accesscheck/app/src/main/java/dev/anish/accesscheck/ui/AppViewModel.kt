package dev.anish.accesscheck.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.accesscheck.data.repo.AuditRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: AuditRepository,
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }
}
