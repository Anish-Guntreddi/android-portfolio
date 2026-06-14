package dev.anish.knowflow.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.knowflow.data.backup.BackupScheduler
import dev.anish.knowflow.data.repo.NoteRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: NoteRepository,
    private val backupScheduler: BackupScheduler,
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
            backupScheduler.schedule()
        }
    }
}
