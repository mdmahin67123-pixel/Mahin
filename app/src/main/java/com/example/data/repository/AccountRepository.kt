package com.example.data.repository

import android.net.Uri
import com.example.data.local.AccountPhotoEntity
import com.example.data.local.AccountRecordDao
import com.example.data.local.AccountRecordEntity
import com.example.data.local.AccountRecordWithPhotos
import com.example.data.local.AccountStatus
import com.example.data.local.PhotoStorageManager
import java.io.File
import kotlinx.coroutines.flow.Flow

class AccountRepository(
    private val dao: AccountRecordDao,
    private val photoStorage: PhotoStorageManager
) {
    fun observeAllRecords(): Flow<List<AccountRecordWithPhotos>> =
        dao.observeAllRecordsWithPhotos()

    fun observeRecord(recordId: Long): Flow<AccountRecordWithPhotos?> =
        dao.observeRecordWithPhotos(recordId)

    suspend fun getRecord(recordId: Long): AccountRecordWithPhotos? =
        dao.getRecordWithPhotos(recordId)

    fun createCameraCaptureTarget(): Pair<File, Uri> =
        photoStorage.createCameraCaptureFileAndUri()

    suspend fun importPhoto(uri: Uri): String? =
        photoStorage.importPhotoFromUri(uri)

    fun getShareablePhotoUri(filePath: String): Uri? =
        photoStorage.getShareableUri(filePath)

    suspend fun saveRecord(
        record: AccountRecordEntity,
        photos: List<AccountPhotoEntity>,
        removedFilePaths: List<String>
    ): Long {
        val now = System.currentTimeMillis()
        val stampedRecord = if (record.id == 0L) {
            record.copy(createdAt = now, updatedAt = now)
        } else {
            record.copy(updatedAt = now)
        }
        val savedId = dao.saveRecordWithPhotos(stampedRecord, photos)
        removedFilePaths.forEach { path ->
            photoStorage.deletePhotoFile(path)
        }
        return savedId
    }

    suspend fun updateStatus(recordId: Long, status: AccountStatus) {
        dao.updateStatus(recordId, status.name, System.currentTimeMillis())
    }

    suspend fun deleteRecord(recordWithPhotos: AccountRecordWithPhotos) {
        val pathsToDelete = recordWithPhotos.photos.map { it.filePath }
        dao.deleteRecordById(recordWithPhotos.record.id)
        pathsToDelete.forEach { path ->
            photoStorage.deletePhotoFile(path)
        }
    }
}
