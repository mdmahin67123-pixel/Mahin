package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.local.AccountSnapDatabase
import com.example.data.local.PhotoStorageManager
import com.example.data.repository.AccountRepository
import com.example.data.repository.PlaceholderDocumentAiRepository
import com.example.ui.navigation.AccountSnapNavHost
import com.example.ui.theme.AccountSnapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AccountSnapDatabase.getInstance(applicationContext)
        val photoStorage = PhotoStorageManager(applicationContext)
        val repository = AccountRepository(database.accountRecordDao(), photoStorage)
        val aiRepository = PlaceholderDocumentAiRepository()

        setContent {
            AccountSnapTheme {
                AccountSnapNavHost(
                    repository = repository,
                    aiRepository = aiRepository
                )
            }
        }
    }
}
