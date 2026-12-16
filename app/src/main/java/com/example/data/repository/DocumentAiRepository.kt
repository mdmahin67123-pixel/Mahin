package com.example.data.repository

import com.example.data.local.AccountType
import kotlinx.coroutines.delay

data class ExtractedAccountDetails(
    val fullName: String,
    val nidNumber: String,
    val dateOfBirth: String,
    val fathersName: String,
    val mothersName: String,
    val mobileNumber: String,
    val presentAddress: String,
    val permanentAddress: String,
    val suggestedAccountType: AccountType,
    val isPlaceholder: Boolean,
    val noticeMessage: String
)

interface DocumentAiRepository {
    suspend fun extractDetailsFromPhotos(photoPaths: List<String>): ExtractedAccountDetails
}

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Returns clearly labeled sample details so the user can see the photo-to-form workflow
 * and edit or enter real client details freely.
 */
class PlaceholderDocumentAiRepository : DocumentAiRepository {
    override suspend fun extractDetailsFromPhotos(photoPaths: List<String>): ExtractedAccountDetails {
        delay(650L)
        val photoCount = photoPaths.size.coerceAtLeast(1)
        return ExtractedAccountDetails(
            fullName = "Sample: Md. Tariqul Islam",
            nidNumber = "1994 2610 4829 10",
            dateOfBirth = "14 Mar 1994",
            fathersName = "Sample: Abdul Karim",
            mothersName = "Sample: Rokeya Begum",
            mobileNumber = "01711-000000",
            presentAddress = "Sample: House 12, Road 4, Mirpur 10, Dhaka",
            permanentAddress = "Sample: Village Rampur, Cumilla",
            suggestedAccountType = AccountType.BANK,
            isPlaceholder = true,
            noticeMessage = "Sample extraction from $photoCount photo(s). Live AI photo scanning requires enabling Firebase AI Logic — review or replace these sample values."
        )
    }
}
