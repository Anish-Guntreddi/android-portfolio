package dev.anish.focusgrid.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.focusgrid.data.repo.PlannerRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: PlannerRepository,
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }
}
