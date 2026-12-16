package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AccountPhotoEntity
import com.example.data.local.AccountRecordWithPhotos
import com.example.data.local.AccountStatus
import com.example.data.local.AccountType
import com.example.data.local.PhotoCategory
import com.example.ui.components.AccountTypeBadge
import com.example.ui.components.FullScreenPhotoViewerDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoDataStyle
import com.example.ui.viewmodel.AccountListViewModel
import com.example.ui.viewmodel.DashboardUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: AccountListViewModel,
    onAddClientClick: () -> Unit,
    onRecordClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var zoomedPhoto by remember { mutableStateOf<AccountPhotoEntity?>(null) }

    val isSearching = state.searchQuery.isNotBlank()

    val copyAllDetails: (AccountRecordWithPhotos) -> Unit = { item ->
        val summary = buildPlainSummary(item)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Client Details", summary))
        scope.launch {
            snackbarHostState.showSnackbar("Copied all details for ${item.record.fullName.ifBlank { "client" }}")
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.FolderShared,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.allCount} client dossiers • ${state.totalPhotoCount} photos",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClientClick,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.AddAPhoto,
                        contentDescription = null
                    )
                },
                text = { Text(stringResource(R.string.action_new_client)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_client_fab")
            )
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val useGrid = maxWidth >= 640.dp && !isSearching

            if (useGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 310.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        DashboardHeaderSection(
                            state = state,
                            isSearching = isSearching,
                            onAddClientClick = onAddClientClick,
                            onSearchChange = viewModel::onSearchQueryChange,
                            onStatusSelect = viewModel::onStatusFilterSelected,
                            onTypeSelect = viewModel::onTypeFilterSelected
                        )
                    }
                    if (state.records.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            DashboardEmptyState(
                                hasActiveFilters = isSearching ||
                                    state.selectedStatus != null ||
                                    state.selectedType != null,
                                onAddClientClick = onAddClientClick,
                                onClearFilters = viewModel::clearFilters
                            )
                        }
                    } else {
                        items(state.records, key = { it.record.id }) { item ->
                            ClientRecordCard(
                                item = item,
                                showAllDetails = false,
                                onClick = { onRecordClick(item.record.id) },
                                onPhotoClick = { zoomedPhoto = it },
                                onCopyAll = { copyAllDetails(item) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        DashboardHeaderSection(
                            state = state,
                            isSearching = isSearching,
                            onAddClientClick = onAddClientClick,
                            onSearchChange = viewModel::onSearchQueryChange,
                            onStatusSelect = viewModel::onStatusFilterSelected,
                            onTypeSelect = viewModel::onTypeFilterSelected
                        )
                    }
                    if (isSearching && state.records.isNotEmpty()) {
                        item {
                            Text(
                                text = "Showing full details & photos for ${state.records.size} match${if (state.records.size == 1) "" else "es"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (state.records.isEmpty()) {
                        item {
                            DashboardEmptyState(
                                hasActiveFilters = isSearching ||
                                    state.selectedStatus != null ||
                                    state.selectedType != null,
                                onAddClientClick = onAddClientClick,
                                onClearFilters = viewModel::clearFilters
                            )
                        }
                    } else {
                        items(state.records, key = { it.record.id }) { item ->
                            ClientRecordCard(
                                item = item,
                                showAllDetails = isSearching,
                                onClick = { onRecordClick(item.record.id) },
                                onPhotoClick = { zoomedPhoto = it },
                                onCopyAll = { copyAllDetails(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    zoomedPhoto?.let { photo ->
        FullScreenPhotoViewerDialog(
            photoPath = photo.filePath,
            title = PhotoCategory.fromRaw(photo.category).label,
            onDismiss = { zoomedPhoto = null }
        )
    }
}

@Composable
private fun DashboardHeaderSection(
    state: DashboardUiState,
    isSearching: Boolean,
    onAddClientClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onStatusSelect: (AccountStatus) -> Unit,
    onTypeSelect: (AccountType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Hide large hero banner while actively searching so full search results appear immediately
        if (!isSearching) {
            Card(
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vault_banner_1797414350394),
                        contentDescription = "Account Vault Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE6062B27),
                                        Color(0xBA0B3B36),
                                        Color(0x660B3B36)
                                    )
                                )
                            )
                    )
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp)
                    ) {
                        Column {
                            Text(
                                text = "Photo-First Account Records",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Store client NID, photos & complete account details together",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                HeroStatPill(label = "Pending", count = state.pendingCount)
                                HeroStatPill(label = "Verified", count = state.verifiedCount)
                            }
                            Button(
                                onClick = onAddClientClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF34D399),
                                    contentColor = Color(0xFF03231E)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("hero_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddAPhoto,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Upload & Add",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search name, NID, mobile, father, address, nominee…") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search clients"
                )
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear search"
                        )
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input")
        )

        // Filter Chips Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            AccountStatus.entries.forEach { status ->
                FilterChip(
                    selected = state.selectedStatus == status,
                    onClick = { onStatusSelect(status) },
                    label = { Text(status.label) },
                    modifier = Modifier.testTag("filter_status_${status.name.lowercase()}")
                )
            }
            AccountType.entries.forEach { type ->
                FilterChip(
                    selected = state.selectedType == type,
                    onClick = { onTypeSelect(type) },
                    label = { Text(type.label) },
                    modifier = Modifier.testTag("filter_type_${type.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun HeroStatPill(label: String, count: Int) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "$count",
                style = MonoDataStyle,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun ClientRecordCard(
    item: AccountRecordWithPhotos,
    showAllDetails: Boolean,
    onClick: () -> Unit,
    onPhotoClick: (AccountPhotoEntity) -> Unit,
    onCopyAll: () -> Unit
) {
    val rec = item.record
    val status = AccountStatus.fromRaw(rec.status)
    val type = AccountType.fromRaw(rec.accountType)
    val primaryPhoto = item.photos.firstOrNull { it.category == PhotoCategory.CLIENT_PHOTO.name }
        ?: item.photos.firstOrNull()

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (showAllDetails) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("client_card_${rec.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    if (primaryPhoto != null) {
                        AsyncImage(
                            model = File(primaryPhoto.filePath),
                            contentDescription = "${rec.fullName} photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = rec.fullName.ifBlank { "Unnamed Client" },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(status = status)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccountTypeBadge(type = type)
                        if (rec.mobileNumber.isNotBlank()) {
                            Text(
                                text = rec.mobileNumber,
                                style = MonoDataStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (showAllDetails) {
                // Full Details Expanded View for Search Results
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_full_details_${rec.id}")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        val allFields = listOf(
                            "Full Name" to rec.fullName,
                            "NID / ID" to rec.nidNumber,
                            "Date of Birth" to rec.dateOfBirth,
                            "Father's Name" to rec.fathersName,
                            "Mother's Name" to rec.mothersName,
                            "Spouse Name" to rec.spouseName,
                            "Occupation" to rec.occupation,
                            "Mobile" to rec.mobileNumber,
                            "Email" to rec.email,
                            "Present Address" to rec.presentAddress,
                            "Permanent Address" to rec.permanentAddress,
                            "Account Type" to type.label,
                            "Account / Tracking No." to rec.accountNumber,
                            "Nominee" to listOf(rec.nomineeName, rec.nomineeRelation)
                                .filter { it.isNotBlank() }
                                .joinToString(" • "),
                            "Nominee ID / Mobile" to rec.nomineeNidOrPhone,
                            "Notes" to rec.notes
                        ).filter { it.second.isNotBlank() }

                        allFields.forEachIndexed { index, (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$label:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(124.dp)
                                )
                                Text(
                                    text = value,
                                    style = if (label == "NID / ID" || label == "Mobile" || label == "Date of Birth" || label == "Account / Tracking No.") {
                                        MonoDataStyle
                                    } else {
                                        MaterialTheme.typography.bodySmall
                                    },
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (index < allFields.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                            }
                        }
                    }
                }

                // All Photos Gallery Strip inside Search Result (tappable to zoom)
                if (item.photos.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Attached Photos (${item.photos.size}) — tap to zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(item.photos, key = { it.id }) { photo ->
                            val label = PhotoCategory.fromRaw(photo.category).label
                            Column(
                                modifier = Modifier
                                    .width(88.dp)
                                    .clickable { onPhotoClick(photo) }
                            ) {
                                AsyncImage(
                                    model = File(photo.filePath),
                                    contentDescription = label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onCopyAll,
                        modifier = Modifier.testTag("search_copy_all_${rec.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy All Details")
                    }
                    TextButton(onClick = onClick) {
                        Icon(
                            imageVector = Icons.Filled.OpenInFull,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Dossier")
                    }
                }
            } else {
                // Compact Summary Card for Browsing
                if (rec.nidNumber.isNotBlank() || rec.presentAddress.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            if (rec.nidNumber.isNotBlank()) {
                                Text(
                                    text = "NID / ID: ${rec.nidNumber}",
                                    style = MonoDataStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (rec.presentAddress.isNotBlank()) {
                                Text(
                                    text = rec.presentAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (item.photos.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.photos.take(4).forEach { photo ->
                                AsyncImage(
                                    model = File(photo.filePath),
                                    contentDescription = photo.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                            }
                            if (item.photos.size > 4) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "+${item.photos.size - 4}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${item.photos.size} photo${if (item.photos.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "No photos yet",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = formatShortDate(rec.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardEmptyState(
    hasActiveFilters: Boolean,
    onAddClientClick: () -> Unit,
    onClearFilters: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (hasActiveFilters) Icons.Filled.Search else Icons.Filled.AddAPhoto,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (hasActiveFilters) "No Matching Records" else stringResource(R.string.empty_state_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (hasActiveFilters) {
                    "Try clearing your search or status/account filters."
                } else {
                    stringResource(R.string.empty_state_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            if (hasActiveFilters) {
                OutlinedButton(onClick = onClearFilters) {
                    Text("Clear Filters")
                }
            } else {
                Button(
                    onClick = onAddClientClick,
                    modifier = Modifier.testTag("empty_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddAPhoto,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Upload Photo & Add Client")
                }
            }
        }
    }
}

private fun buildPlainSummary(item: AccountRecordWithPhotos): String {
    val rec = item.record
    return buildList {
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
    }.joinToString("\n")
}

private fun formatShortDate(millis: Long): String {
    return try {
        SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(millis))
    } catch (_: Exception) {
        ""
    }
}
