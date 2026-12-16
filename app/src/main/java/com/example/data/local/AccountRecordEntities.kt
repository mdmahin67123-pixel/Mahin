package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class AccountStatus(val label: String) {
    PENDING("Pending"),
    SUBMITTED("Submitted"),
    VERIFIED("Verified");

    companion object {
        fun fromRaw(raw: String): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AccountType(val label: String) {
    BANK("Bank Account"),
    BKASH("bKash / MFS"),
    NAGAD("Nagad / Rocket"),
    AGENT_BANKING("Agent Banking"),
    SIM("SIM Registration"),
    OTHER("Other Account");

    companion object {
        fun fromRaw(raw: String): AccountType =
            entries.firstOrNull { it.name == raw } ?: BANK
    }
}

enum class PhotoCategory(val label: String) {
    NID_FRONT("NID / ID Front"),
    NID_BACK("NID / ID Back"),
    CLIENT_PHOTO("Client Photo"),
    SUPPORTING_DOC("Supporting Doc");

    companion object {
        fun fromRaw(raw: String): PhotoCategory =
            entries.firstOrNull { it.name == raw } ?: SUPPORTING_DOC
    }
}

@Entity(tableName = "account_records")
data class AccountRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
    val accountType: String = AccountType.BANK.name,
    val accountNumber: String = "",
    val nomineeName: String = "",
    val nomineeRelation: String = "",
    val nomineeNidOrPhone: String = "",
    val notes: String = "",
    val status: String = AccountStatus.PENDING.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "account_photos",
    foreignKeys = [
        ForeignKey(
            entity = AccountRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["recordId"])]
)
data class AccountPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recordId: Long,
    val filePath: String,
    val category: String = PhotoCategory.SUPPORTING_DOC.name,
    val caption: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

data class AccountRecordWithPhotos(
    @Embedded val record: AccountRecordEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "recordId"
    )
    val photos: List<AccountPhotoEntity>
)
