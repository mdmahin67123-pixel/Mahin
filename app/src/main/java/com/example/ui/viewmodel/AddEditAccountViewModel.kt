package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountPhotoEntity
import com.example.data.local.AccountRecordEntity
import com.example.data.local.AccountStatus
import com.example.data.local.AccountType
import com.example.data.local.PhotoCategory
import com.example.data.repository.AccountRepository
import com.example.data.repository.DocumentAiRepository
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StagedPhoto(
    val localKey: String = UUID.randomUUID().toString(),
    val existingId: Long = 0L,
    val filePath: String,
    val category: PhotoCategory,
    val caption: String = ""
)

data class AddEditFormState(
    val recordId: Long = 0L,
    val isLoadingInitial: Boolean = false,
    val isImportingPhoto: Boolean = false,
    val isScanningAi: Boolean = false,
    val isSaving: Boolean = false,
    val aiNoticeMessage: String? = null,
    val errorMessage: String? = null,
    val savedRecordId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),

    val fullName: String = "",
    val nidNumber: String = "",
    val dateOfBirth: String = "",
    val fathersName: String = "",
    val mothersName: String = "",
    val spouseName: String = "",
    val occupation: String = "",
    val mobileNumber: String = "",
    val email: String = "",
    val presentAddress: String = "",
    val permanentAddress: String = "",
    val accountType: AccountType = AccountType.BANK,
    val accountNumber: String = "",
    val nomineeName: String = "",
    val nomineeRelation: String = "",
    val nomineeNidOrPhone: String = "",
    val notes: String = "",
    val status: AccountStatus = AccountStatus.PENDING,
    val photos: List<StagedPhoto> = emptyList()
)

class AddEditAccountViewModel(
    private val editingRecordId: Long?,
    private val repository: AccountRepository,
    private val aiRepository: DocumentAiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AddEditFormState(isLoadingInitial = editingRecordId != null && editingRecordId > 0L)
    )
    val uiState: StateFlow<AddEditFormState> = _uiState.asStateFlow()

    private val removedExistingPaths = mutableListOf<String>()
    private val newlyImportedPaths = mutableListOf<String>()
    private var pendingCameraFile: File? = null

    init {
        if (editingRecordId != null && editingRecordId > 0L) {
            loadExistingRecord(editingRecordId)
        }
    }

    private fun loadExistingRecord(recordId: Long) {
        viewModelScope.launch {
            val loaded = repository.getRecord(recordId)
            if (loaded != null) {
                val rec = loaded.record
                _uiState.update {
                    it.copy(
                        recordId = rec.id,
                        isLoadingInitial = false,
                        createdAt = rec.createdAt,
                        fullName = rec.fullName,
                        nidNumber = rec.nidNumber,
                        dateOfBirth = rec.dateOfBirth,
                        fathersName = rec.fathersName,
                        mothersName = rec.mothersName,
                        spouseName = rec.spouseName,
                        occupation = rec.occupation,
                        mobileNumber = rec.mobileNumber,
                        email = rec.email,
                        presentAddress = rec.presentAddress,
                        permanentAddress = rec.permanentAddress,
                        accountType = AccountType.fromRaw(rec.accountType),
                        accountNumber = rec.accountNumber,
                        nomineeName = rec.nomineeName,
                        nomineeRelation = rec.nomineeRelation,
                        nomineeNidOrPhone = rec.nomineeNidOrPhone,
                        notes = rec.notes,
                        status = AccountStatus.fromRaw(rec.status),
                        photos = loaded.photos.map { photo ->
                            StagedPhoto(
                                existingId = photo.id,
                                filePath = photo.filePath,
                                category = PhotoCategory.fromRaw(photo.category),
                                caption = photo.caption
                            )
                        }
                    )
                }
            } else {
                _uiState.update { it.copy(isLoadingInitial = false) }
            }
        }
    }

    fun prepareCameraCapture(): Uri {
        val (file, uri) = repository.createCameraCaptureTarget()
        pendingCameraFile = file
        return uri
    }

    fun onCameraCaptured(success: Boolean, targetCategory: PhotoCategory) {
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null && file.exists()) {
            importPhotoUri(Uri.fromFile(file), targetCategory)
        }
    }

    fun importPhotoUri(uri: Uri, category: PhotoCategory) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingPhoto = true, errorMessage = null) }
            val savedPath = repository.importPhoto(uri)
            if (savedPath != null) {
                newlyImportedPaths.add(savedPath)
                _uiState.update { state ->
                    val updatedPhotos = if (category != PhotoCategory.SUPPORTING_DOC) {
                        val existingSlot = state.photos.firstOrNull { it.category == category }
                        if (existingSlot != null) {
                            removedExistingPaths.add(existingSlot.filePath)
                            state.photos.filterNot { it.localKey == existingSlot.localKey } + StagedPhoto(
                                filePath = savedPath,
                                category = category,
                                caption = category.label
                            )
                        } else {
                            state.photos + StagedPhoto(
                                filePath = savedPath,
                                category = category,
                                caption = category.label
                            )
                        }
                    } else {
                        state.photos + StagedPhoto(
                            filePath = savedPath,
                            category = category,
                            caption = "Document ${state.photos.count { it.category == PhotoCategory.SUPPORTING_DOC } + 1}"
                        )
                    }
                    state.copy(isImportingPhoto = false, photos = updatedPhotos)
                }
            } else {
                _uiState.update {
                    it.copy(
                        isImportingPhoto = false,
                        errorMessage = "Could not load selected photo. Please try another image."
                    )
                }
            }
        }
    }

    fun removePhoto(photo: StagedPhoto) {
        removedExistingPaths.add(photo.filePath)
        _uiState.update { state ->
            state.copy(photos = state.photos.filterNot { it.localKey == photo.localKey })
        }
    }

    fun scanUploadedPhotosWithAi() {
        val currentPhotos = _uiState.value.photos
        if (currentPhotos.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Upload at least one photo first to scan details.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningAi = true, errorMessage = null) }
            try {
                val extracted = aiRepository.extractDetailsFromPhotos(currentPhotos.map { it.filePath })
                _uiState.update { state ->
                    state.copy(
                        isScanningAi = false,
                        aiNoticeMessage = extracted.noticeMessage,
                        fullName = state.fullName.ifBlank { extracted.fullName },
                        nidNumber = state.nidNumber.ifBlank { extracted.nidNumber },
                        dateOfBirth = state.dateOfBirth.ifBlank { extracted.dateOfBirth },
                        fathersName = state.fathersName.ifBlank { extracted.fathersName },
                        mothersName = state.mothersName.ifBlank { extracted.mothersName },
                        mobileNumber = state.mobileNumber.ifBlank { extracted.mobileNumber },
                        presentAddress = state.presentAddress.ifBlank { extracted.presentAddress },
                        permanentAddress = state.permanentAddress.ifBlank { extracted.permanentAddress },
                        accountType = if (state.recordId == 0L) extracted.suggestedAccountType else state.accountType
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScanningAi = false,
                        errorMessage = e.localizedMessage ?: "Failed to scan photo."
                    )
                }
            }
        }
    }

    fun updateField(transform: (AddEditFormState) -> AddEditFormState) {
        _uiState.update { state -> transform(state).copy(errorMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun saveRecord() {
        val state = _uiState.value
        if (state.fullName.isBlank() && state.photos.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "Please upload at least one photo or enter the client's name.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val resolvedName = state.fullName.trim().ifBlank { "Unnamed Client" }
            val entity = AccountRecordEntity(
                id = state.recordId,
                fullName = resolvedName,
                nidNumber = state.nidNumber.trim(),
                dateOfBirth = state.dateOfBirth.trim(),
                fathersName = state.fathersName.trim(),
                mothersName = state.mothersName.trim(),
                spouseName = state.spouseName.trim(),
                occupation = state.occupation.trim(),
                mobileNumber = state.mobileNumber.trim(),
                email = state.email.trim(),
                presentAddress = state.presentAddress.trim(),
                permanentAddress = state.permanentAddress.trim(),
                accountType = state.accountType.name,
                accountNumber = state.accountNumber.trim(),
                nomineeName = state.nomineeName.trim(),
                nomineeRelation = state.nomineeRelation.trim(),
                nomineeNidOrPhone = state.nomineeNidOrPhone.trim(),
                notes = state.notes.trim(),
                status = state.status.name,
                createdAt = state.createdAt
            )
            val photoEntities = state.photos.map { staged ->
                AccountPhotoEntity(
                    recordId = state.recordId,
                    filePath = staged.filePath,
                    category = staged.category.name,
                    caption = staged.caption.ifBlank { staged.category.label }
                )
            }
            val savedId = repository.saveRecord(entity, photoEntities, removedExistingPaths.toList())
            removedExistingPaths.clear()
            newlyImportedPaths.clear()
            _uiState.update { it.copy(isSaving = false, savedRecordId = savedId) }
        }
    }
}
