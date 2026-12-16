package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.AccountPhotoEntity
import com.example.data.local.AccountRecordWithPhotos
import com.example.data.local.AccountStatus
import com.example.data.local.AccountType
import com.example.data.local.PhotoCategory
import com.example.ui.components.AccountTypeBadge
import com.example.ui.components.FullScreenPhotoViewerDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoDataStyle
import com.example.ui.viewmodel.AccountDetailViewModel
import com.example.ui.viewmodel.DetailUiState
import java.io.File
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    viewModel: AccountDetailViewModel,
    onBack: () -> Unit,
    onEditClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedPhoto by remember { mutableStateOf<AccountPhotoEntity?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(deleted) {
        if (deleted) {
            onBack()
        }
    }

    val loadedItem = (state as? DetailUiState.Loaded)?.data

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = loadedItem?.record?.fullName?.ifBlank { "Client Dossier" } ?: "Client Dossier",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (loadedItem != null) {
                        IconButton(
                            onClick = { shareRecordSummary(context, loadedItem) },
                            modifier = Modifier.testTag("share_record_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share client summary"
                            )
                        }
                        IconButton(
                            onClick = { onEditClick(loadedItem.record.id) },
                            modifier = Modifier.testTag("edit_record_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit client"
                            )
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_record_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete client",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        when (val current = state) {
            is DetailUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is DetailUiState.NotFound -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Client record not found.")
                }
            }
            is DetailUiState.Loaded -> {
                val item = current.data
                val rec = item.record
                val currentStatus = AccountStatus.fromRaw(rec.status)
                val accountType = AccountType.fromRaw(rec.accountType)

                val copyField: (String, String) -> Unit = { label, value ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
                    scope.launch {
                        snackbarHostState.showSnackbar("Copied $label")
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                    ) {
                        // Top Header Summary + Status Switcher
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        AccountTypeBadge(type = accountType)
                                        StatusBadge(status = currentStatus)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = rec.fullName.ifBlank { "Unnamed Client" },
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    if (rec.nidNumber.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "NID / ID: ${rec.nidNumber}",
                                            style = MonoDataStyle,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Account Opening Progress",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AccountStatus.entries.forEach { statusOption ->
                                            FilterChip(
                                                selected = currentStatus == statusOption,
                                                onClick = { viewModel.updateStatus(statusOption) },
                                                label = { Text(statusOption.label) },
                                                modifier = Modifier.testTag("detail_status_${statusOption.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Document Photos Gallery
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Document Photos (${item.photos.size})",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    TextButton(onClick = { onEditClick(rec.id) }) {
                                        Text("Manage Photos")
                                    }
                                }

                                if (item.photos.isEmpty()) {
                                    Card(
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Text(
                                            text = "No document photos attached yet. Tap Edit to upload NID or client photos.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                } else {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(vertical = 2.dp)
                                    ) {
                                        items(item.photos, key = { it.id }) { photo ->
                                            val catLabel = PhotoCategory.fromRaw(photo.category).label
                                            Card(
                                                shape = MaterialTheme.shapes.medium,
                                                border = BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                                ),
                                                modifier = Modifier
                                                    .width(176.dp)
                                                    .clickable { selectedPhoto = photo }
                                                    .testTag("detail_photo_${photo.id}")
                                            ) {
                                                Column {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(126.dp)
                                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                                    ) {
                                                        AsyncImage(
                                                            model = File(photo.filePath),
                                                            contentDescription = catLabel,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        Surface(
                                                            color = Color.Black.copy(alpha = 0.55f),
                                                            shape = RoundedCornerShape(8.dp),
                                                            modifier = Modifier
                                                                .align(Alignment.BottomEnd)
                                                                .padding(6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.ZoomIn,
                                                                contentDescription = "Zoom photo",
                                                                tint = Color.White,
                                                                modifier = Modifier
                                                                    .padding(4.dp)
                                                                    .size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = catLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Identity Details Card
                        item {
                            DetailSectionCard(
                                title = "Identity Details",
                                rows = listOfNotNull(
                                    DetailRow("Full Name", rec.fullName, copyable = true),
                                    DetailRow("NID / ID Number", rec.nidNumber, mono = true, copyable = true),
                                    DetailRow("Date of Birth", rec.dateOfBirth, mono = true, copyable = true),
                                    DetailRow("Father's Name", rec.fathersName, copyable = true),
                                    DetailRow("Mother's Name", rec.mothersName, copyable = true),
                                    DetailRow("Spouse Name", rec.spouseName),
                                    DetailRow("Occupation", rec.occupation)
                                ).filter { it.value.isNotBlank() },
                                onCopy = copyField
                            )
                        }

                        // Contact & Address Card
                        item {
                            DetailSectionCard(
                                title = "Contact & Address",
                                rows = listOf(
                                    DetailRow("Mobile Number", rec.mobileNumber, mono = true, copyable = true),
                                    DetailRow("Email", rec.email, copyable = true),
                                    DetailRow("Present Address", rec.presentAddress, copyable = true),
                                    DetailRow("Permanent Address", rec.permanentAddress, copyable = true)
                                ).filter { it.value.isNotBlank() },
                                onCopy = copyField
                            )
                        }

                        // Account & Nominee Card
                        item {
                            DetailSectionCard(
                                title = "Account & Nominee",
                                rows = listOf(
                                    DetailRow("Account Type", accountType.label),
                                    DetailRow("Account / Tracking No.", rec.accountNumber, mono = true, copyable = true),
                                    DetailRow("Nominee Name", rec.nomineeName, copyable = true),
                                    DetailRow("Nominee Relation", rec.nomineeRelation),
                                    DetailRow("Nominee NID / Mobile", rec.nomineeNidOrPhone, mono = true, copyable = true),
                                    DetailRow("Notes", rec.notes)
                                ).filter { it.value.isNotBlank() },
                                onCopy = copyField
                            )
                        }
                    }
                }

                selectedPhoto?.let { photo ->
                    val label = PhotoCategory.fromRaw(photo.category).label
                    FullScreenPhotoViewerDialog(
                        photoPath = photo.filePath,
                        title = label,
                        onDismiss = { selectedPhoto = null },
                        onShare = {
                            viewModel.getShareablePhotoUri(photo.filePath)?.let { uri ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/jpeg"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_TEXT, "${rec.fullName} — $label")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share $label"))
                            }
                        }
                    )
                }

                if (showDeleteConfirm) {
                    AlertDialog(
                        onDismissRequest = { showDeleteConfirm = false },
                        title = { Text("Delete Client Dossier?") },
                        text = {
                            Text("This will permanently remove ${rec.fullName.ifBlank { "this client" }} and all ${item.photos.size} attached document photos.")
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showDeleteConfirm = false
                                    viewModel.deleteRecord(item)
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Delete")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteConfirm = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }
}

private data class DetailRow(
    val label: String,
    val value: String,
    val mono: Boolean = false,
    val copyable: Boolean = false
)

@Composable
private fun DetailSectionCard(
    title: String,
    rows: List<DetailRow>,
    onCopy: (String, String) -> Unit
) {
    if (rows.isEmpty()) return

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))
            rows.forEachIndexed { index, row ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = row.value,
                            style = if (row.mono) MonoDataStyle else MaterialTheme.typography.bodyLarge
                        )
                    }
                    if (row.copyable) {
                        IconButton(
                            onClick = { onCopy(row.label, row.value) },
                            modifier = Modifier.testTag("copy_${row.label.lowercase().replace(" ", "_")}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy ${row.label}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (index < rows.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

private fun shareRecordSummary(context: Context, item: AccountRecordWithPhotos) {
    val rec = item.record
    val lines = buildList {
        add("Client Account Dossier (${AccountType.fromRaw(rec.accountType).label})")
        add("Status: ${AccountStatus.fromRaw(rec.status).label}")
        if (rec.fullName.isNotBlank()) add("Name: ${rec.fullName}")
        if (rec.nidNumber.isNotBlank()) add("NID / ID: ${rec.nidNumber}")
        if (rec.dateOfBirth.isNotBlank()) add("DOB: ${rec.dateOfBirth}")
        if (rec.fathersName.isNotBlank()) add("Father: ${rec.fathersName}")
        if (rec.mothersName.isNotBlank()) add("Mother: ${rec.mothersName}")
        if (rec.spouseName.isNotBlank()) add("Spouse: ${rec.spouseName}")
        if (rec.occupation.isNotBlank()) add("Occupation: ${rec.occupation}")
        if (rec.mobileNumber.isNotBlank()) add("Mobile: ${rec.mobileNumber}")
        if (rec.email.isNotBlank()) add("Email: ${rec.email}")
        if (rec.presentAddress.isNotBlank()) add("Present Address: ${rec.presentAddress}")
        if (rec.permanentAddress.isNotBlank()) add("Permanent Address: ${rec.permanentAddress}")
        if (rec.accountNumber.isNotBlank()) add("Account / Tracking No.: ${rec.accountNumber}")
        if (rec.nomineeName.isNotBlank()) add("Nominee: ${rec.nomineeName} (${rec.nomineeRelation})")
        if (rec.nomineeNidOrPhone.isNotBlank()) add("Nominee ID/Mobile: ${rec.nomineeNidOrPhone}")
        if (rec.notes.isNotBlank()) add("Notes: ${rec.notes}")
        add("Attached Photos: ${item.photos.size}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n"))
    }
    context.startActivity(Intent.createChooser(intent, "Share Client Summary"))
}
