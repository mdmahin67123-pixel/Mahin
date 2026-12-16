package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountRecordWithPhotos
import com.example.data.local.AccountStatus
import com.example.data.repository.AccountRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Loaded(val data: AccountRecordWithPhotos) : DetailUiState
    data object NotFound : DetailUiState
}

class AccountDetailViewModel(
    private val recordId: Long,
    private val repository: AccountRepository
) : ViewModel() {

    val uiState: StateFlow<DetailUiState> = repository.observeRecord(recordId)
        .map { item ->
            if (item == null) DetailUiState.NotFound else DetailUiState.Loaded(item)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DetailUiState.Loading
        )

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    fun updateStatus(status: AccountStatus) {
        viewModelScope.launch {
            repository.updateStatus(recordId, status)
        }
    }

    fun deleteRecord(recordWithPhotos: AccountRecordWithPhotos) {
        viewModelScope.launch {
            repository.deleteRecord(recordWithPhotos)
            _deleted.value = true
        }
    }

    fun getShareablePhotoUri(filePath: String) = repository.getShareablePhotoUri(filePath)
}
