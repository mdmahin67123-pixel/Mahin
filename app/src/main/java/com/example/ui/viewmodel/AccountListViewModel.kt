package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountRecordWithPhotos
import com.example.data.local.AccountStatus
import com.example.data.local.AccountType
import com.example.data.repository.AccountRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val isLoading: Boolean = true,
    val allCount: Int = 0,
    val pendingCount: Int = 0,
    val verifiedCount: Int = 0,
    val totalPhotoCount: Int = 0,
    val searchQuery: String = "",
    val selectedStatus: AccountStatus? = null,
    val selectedType: AccountType? = null,
    val records: List<AccountRecordWithPhotos> = emptyList()
)

class AccountListViewModel(
    private val repository: AccountRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedStatus = MutableStateFlow<AccountStatus?>(null)
    private val selectedType = MutableStateFlow<AccountType?>(null)

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeAllRecords(),
        searchQuery,
        selectedStatus,
        selectedType
    ) { allRecords, query, statusFilter, typeFilter ->
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val filtered = allRecords.filter { item ->
            val rec = item.record
            val matchesStatus = statusFilter == null || rec.status == statusFilter.name
            val matchesType = typeFilter == null || rec.accountType == typeFilter.name
            val matchesQuery = if (tokens.isEmpty()) {
                true
            } else {
                val searchableText = buildString {
                    append(rec.fullName).append(' ')
                    append(rec.nidNumber).append(' ')
                    append(rec.dateOfBirth).append(' ')
                    append(rec.fathersName).append(' ')
                    append(rec.mothersName).append(' ')
                    append(rec.spouseName).append(' ')
                    append(rec.occupation).append(' ')
                    append(rec.mobileNumber).append(' ')
                    append(rec.email).append(' ')
                    append(rec.presentAddress).append(' ')
                    append(rec.permanentAddress).append(' ')
                    append(AccountType.fromRaw(rec.accountType).label).append(' ')
                    append(rec.accountNumber).append(' ')
                    append(rec.nomineeName).append(' ')
                    append(rec.nomineeRelation).append(' ')
                    append(rec.nomineeNidOrPhone).append(' ')
                    append(rec.notes).append(' ')
                    append(AccountStatus.fromRaw(rec.status).label).append(' ')
                    item.photos.forEach { photo ->
                        append(photo.caption).append(' ')
                        append(com.example.data.local.PhotoCategory.fromRaw(photo.category).label).append(' ')
                    }
                }.lowercase()
                tokens.all { token -> searchableText.contains(token) }
            }
            matchesStatus && matchesType && matchesQuery
        }

        DashboardUiState(
            isLoading = false,
            allCount = allRecords.size,
            pendingCount = allRecords.count { it.record.status == AccountStatus.PENDING.name },
            verifiedCount = allRecords.count { it.record.status == AccountStatus.VERIFIED.name },
            totalPhotoCount = allRecords.sumOf { it.photos.size },
            searchQuery = query,
            selectedStatus = statusFilter,
            selectedType = typeFilter,
            records = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onStatusFilterSelected(status: AccountStatus?) {
        selectedStatus.value = if (selectedStatus.value == status) null else status
    }

    fun onTypeFilterSelected(type: AccountType?) {
        selectedType.value = if (selectedType.value == type) null else type
    }

    fun clearFilters() {
        searchQuery.value = ""
        selectedStatus.value = null
        selectedType.value = null
    }
}
