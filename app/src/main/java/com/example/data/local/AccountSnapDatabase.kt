package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AccountRecordEntity::class, AccountPhotoEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AccountSnapDatabase : RoomDatabase() {
    abstract fun accountRecordDao(): AccountRecordDao

    companion object {
        @Volatile
        private var instance: AccountSnapDatabase? = null

        fun getInstance(context: Context): AccountSnapDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AccountSnapDatabase::class.java,
                    "account_snap_db"
                ).build().also { instance = it }
            }
        }
    }
}
