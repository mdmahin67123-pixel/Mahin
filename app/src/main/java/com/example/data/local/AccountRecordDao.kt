package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountRecordDao {

    @Transaction
    @Query("SELECT * FROM account_records ORDER BY updatedAt DESC")
    fun observeAllRecordsWithPhotos(): Flow<List<AccountRecordWithPhotos>>

    @Transaction
    @Query("SELECT * FROM account_records WHERE id = :recordId")
    fun observeRecordWithPhotos(recordId: Long): Flow<AccountRecordWithPhotos?>

    @Transaction
    @Query("SELECT * FROM account_records WHERE id = :recordId")
    suspend fun getRecordWithPhotos(recordId: Long): AccountRecordWithPhotos?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: AccountRecordEntity): Long

    @Update
    suspend fun updateRecord(record: AccountRecordEntity)

    @Query("UPDATE account_records SET status = :status, updatedAt = :updatedAt WHERE id = :recordId")
    suspend fun updateStatus(recordId: Long, status: String, updatedAt: Long)

    @Query("DELETE FROM account_records WHERE id = :recordId")
    suspend fun deleteRecordById(recordId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(photos: List<AccountPhotoEntity>)

    @Query("DELETE FROM account_photos WHERE recordId = :recordId")
    suspend fun deletePhotosForRecord(recordId: Long)

    @Query("DELETE FROM account_photos WHERE id = :photoId")
    suspend fun deletePhotoById(photoId: Long)

    @Transaction
    suspend fun saveRecordWithPhotos(
        record: AccountRecordEntity,
        photos: List<AccountPhotoEntity>
    ): Long {
        val targetId = if (record.id == 0L) {
            insertRecord(record)
        } else {
            updateRecord(record)
            deletePhotosForRecord(record.id)
            record.id
        }
        if (photos.isNotEmpty()) {
            insertPhotos(photos.map { it.copy(id = 0L, recordId = targetId) })
        }
        return targetId
    }
}
