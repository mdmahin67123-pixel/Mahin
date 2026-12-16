package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AccountStatus
import com.example.data.local.AccountType
import com.example.data.local.PhotoCategory
import com.example.ui.components.FullScreenPhotoViewerDialog
import com.example.ui.viewmodel.AddEditAccountViewModel
import com.example.ui.viewmodel.StagedPhoto
import java.io.File
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAccountScreen(
    viewModel: AddEditAccountViewModel,
    isEditing: Boolean,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeCategoryForPicker by remember { mutableStateOf<PhotoCategory?>(null) }
    var showSourceSheetForCategory by remember { mutableStateOf<PhotoCategory?>(null) }
    var previewPhoto by remember { mutableStateOf<StagedPhoto?>(null) }

    LaunchedEffect(state.savedRecordId) {
        state.savedRecordId?.let { savedId ->
            onSaved(savedId)
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val category = activeCategoryForPicker ?: PhotoCategory.SUPPORTING_DOC
        if (uri != null) {
            viewModel.importPhotoUri(uri, category)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val category = activeCategoryForPicker ?: PhotoCategory.SUPPORTING_DOC
        viewModel.onCameraCaptured(success, category)
    }

    val cameraPermissionDeniedText = stringResource(R.string.camera_permission_denied)
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = viewModel.prepareCameraCapture()
            takePictureLauncher.launch(uri)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(cameraPermissionDeniedText)
            }
        }
    }

    val launchCameraForCategory: (PhotoCategory) -> Unit = { category ->
        activeCategoryForPicker = category
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPermission) {
            val uri = viewModel.prepareCameraCapture()
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val launchGalleryForCategory: (PhotoCategory) -> Unit = { category ->
        activeCategoryForPicker = category
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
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
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = if (isEditing) "Edit Client Dossier" else "New Client Dossier",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    TextButton(
                        onClick = viewModel::saveRecord,
                        enabled = !state.isSaving && !state.isLoadingInitial,
                        modifier = Modifier.testTag("top_save_button")
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.isLoadingInitial) {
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

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // 1. Photo Upload Section
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "1. Upload Client & Document Photos",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Photos are saved safely inside this client's record",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (state.isImportingPhoto) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                }
                            }

                            // 3 Primary Photo Slots
                            val nidFront = state.photos.firstOrNull { it.category == PhotoCategory.NID_FRONT }
                            val nidBack = state.photos.firstOrNull { it.category == PhotoCategory.NID_BACK }
                            val clientPhoto = state.photos.firstOrNull { it.category == PhotoCategory.CLIENT_PHOTO }
                            val supportingDocs = state.photos.filter { it.category == PhotoCategory.SUPPORTING_DOC }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                PhotoSlotCard(
                                    label = "NID Front",
                                    icon = Icons.Filled.Badge,
                                    photo = nidFront,
                                    onAddClick = { showSourceSheetForCategory = PhotoCategory.NID_FRONT },
                                    onPreviewClick = { previewPhoto = it },
                                    onRemoveClick = { viewModel.removePhoto(it) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("slot_nid_front")
                                )
                                PhotoSlotCard(
                                    label = "NID Back",
                                    icon = Icons.Filled.Badge,
                                    photo = nidBack,
                                    onAddClick = { showSourceSheetForCategory = PhotoCategory.NID_BACK },
                                    onPreviewClick = { previewPhoto = it },
                                    onRemoveClick = { viewModel.removePhoto(it) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("slot_nid_back")
                                )
                                PhotoSlotCard(
                                    label = "Client Photo",
                                    icon = Icons.Filled.Person,
                                    photo = clientPhoto,
                                    onAddClick = { showSourceSheetForCategory = PhotoCategory.CLIENT_PHOTO },
                                    onPreviewClick = { previewPhoto = it },
                                    onRemoveClick = { viewModel.removePhoto(it) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("slot_client_photo")
                                )
                            }

                            // Supporting Document Photos
                            if (supportingDocs.isNotEmpty()) {
                                Text(
                                    text = "Supporting Documents (${supportingDocs.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    supportingDocs.forEach { doc ->
                                        Box(
                                            modifier = Modifier
                                                .size(92.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { previewPhoto = doc }
                                        ) {
                                            AsyncImage(
                                                model = File(doc.filePath),
                                                contentDescription = doc.caption,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            IconButton(
                                                onClick = { viewModel.removePhoto(doc) },
                                                modifier = Modifier.align(Alignment.TopEnd)
                                            ) {
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.65f),
                                                    shape = CircleShape,
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Close,
                                                            contentDescription = "Remove supporting document",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showSourceSheetForCategory = PhotoCategory.SUPPORTING_DOC },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_supporting_doc_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Supporting Doc (Bill, Form, Passport)")
                            }

                            // AI Extraction Card
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "Photo Auto-Fill",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "Preview detail extraction from uploaded photos",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = viewModel::scanUploadedPhotosWithAi,
                                        enabled = !state.isScanningAi && !state.isImportingPhoto,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("scan_photo_button")
                                    ) {
                                        if (state.isScanningAi) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Scanning Photo…")
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.action_scan_photo))
                                        }
                                    }

                                    // Notice required when Firebase AI Logic is not enabled
                                    val notice = state.aiNoticeMessage
                                    if (notice != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("ai_firebase_notice")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                modifier = Modifier.padding(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Info,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = notice,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Account Type & Status
                item {
                    FormSectionCard(title = "2. Account Category & Status") {
                        Text(
                            text = "Account Type",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            AccountType.entries.forEach { type ->
                                FilterChip(
                                    selected = state.accountType == type,
                                    onClick = { viewModel.updateField { it.copy(accountType = type) } },
                                    label = { Text(type.label) },
                                    modifier = Modifier.testTag("select_type_${type.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "Application Status",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AccountStatus.entries.forEach { statusOption ->
                                FilterChip(
                                    selected = state.status == statusOption,
                                    onClick = { viewModel.updateField { it.copy(status = statusOption) } },
                                    label = { Text(statusOption.label) },
                                    modifier = Modifier.testTag("select_status_${statusOption.name.lowercase()}")
                                )
                            }
                        }

                        FormTextField(
                            value = state.accountNumber,
                            onValueChange = { v -> viewModel.updateField { it.copy(accountNumber = v) } },
                            label = "Account / Tracking Number (Optional)",
                            keyboardType = KeyboardType.Text
                        )
                    }
                }

                // 3. Personal & Identity Details
                item {
                    FormSectionCard(title = "3. Client Identity Details") {
                        FormTextField(
                            value = state.fullName,
                            onValueChange = { v -> viewModel.updateField { it.copy(fullName = v) } },
                            label = "Full Name",
                            capitalization = KeyboardCapitalization.Words,
                            testTag = "input_full_name"
                        )
                        FormTextField(
                            value = state.nidNumber,
                            onValueChange = { v -> viewModel.updateField { it.copy(nidNumber = v) } },
                            label = "NID / Smart Card / Passport Number",
                            keyboardType = KeyboardType.Text,
                            testTag = "input_nid_number"
                        )
                        FormTextField(
                            value = state.dateOfBirth,
                            onValueChange = { v -> viewModel.updateField { it.copy(dateOfBirth = v) } },
                            label = "Date of Birth (e.g. 14 Mar 1994)",
                            testTag = "input_dob"
                        )
                        FormTextField(
                            value = state.fathersName,
                            onValueChange = { v -> viewModel.updateField { it.copy(fathersName = v) } },
                            label = "Father's Name",
                            capitalization = KeyboardCapitalization.Words
                        )
                        FormTextField(
                            value = state.mothersName,
                            onValueChange = { v -> viewModel.updateField { it.copy(mothersName = v) } },
                            label = "Mother's Name",
                            capitalization = KeyboardCapitalization.Words
                        )
                        FormTextField(
                            value = state.spouseName,
                            onValueChange = { v -> viewModel.updateField { it.copy(spouseName = v) } },
                            label = "Spouse Name (Optional)",
                            capitalization = KeyboardCapitalization.Words
                        )
                        FormTextField(
                            value = state.occupation,
                            onValueChange = { v -> viewModel.updateField { it.copy(occupation = v) } },
                            label = "Occupation / Business",
                            capitalization = KeyboardCapitalization.Words
                        )
                    }
                }

                // 4. Contact & Address
                item {
                    FormSectionCard(title = "4. Contact & Address") {
                        FormTextField(
                            value = state.mobileNumber,
                            onValueChange = { v -> viewModel.updateField { it.copy(mobileNumber = v) } },
                            label = "Mobile Number",
                            keyboardType = KeyboardType.Phone,
                            testTag = "input_mobile"
                        )
                        FormTextField(
                            value = state.email,
                            onValueChange = { v -> viewModel.updateField { it.copy(email = v) } },
                            label = "Email (Optional)",
                            keyboardType = KeyboardType.Email
                        )
                        FormTextField(
                            value = state.presentAddress,
                            onValueChange = { v -> viewModel.updateField { it.copy(presentAddress = v) } },
                            label = "Present Address",
                            singleLine = false,
                            capitalization = KeyboardCapitalization.Sentences,
                            testTag = "input_present_address"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Permanent Address",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    viewModel.updateField {
                                        it.copy(permanentAddress = it.presentAddress)
                                    }
                                }
                            ) {
                                Text("Same as Present")
                            }
                        }
                        FormTextField(
                            value = state.permanentAddress,
                            onValueChange = { v -> viewModel.updateField { it.copy(permanentAddress = v) } },
                            label = "Permanent Address",
                            singleLine = false,
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    }
                }

                // 5. Nominee & Notes
                item {
                    FormSectionCard(title = "5. Nominee & Agent Notes") {
                        FormTextField(
                            value = state.nomineeName,
                            onValueChange = { v -> viewModel.updateField { it.copy(nomineeName = v) } },
                            label = "Nominee Name",
                            capitalization = KeyboardCapitalization.Words
                        )
                        FormTextField(
                            value = state.nomineeRelation,
                            onValueChange = { v -> viewModel.updateField { it.copy(nomineeRelation = v) } },
                            label = "Relation with Applicant",
                            capitalization = KeyboardCapitalization.Words
                        )
                        FormTextField(
                            value = state.nomineeNidOrPhone,
                            onValueChange = { v -> viewModel.updateField { it.copy(nomineeNidOrPhone = v) } },
                            label = "Nominee NID or Mobile"
                        )
                        FormTextField(
                            value = state.notes,
                            onValueChange = { v -> viewModel.updateField { it.copy(notes = v) } },
                            label = "Agent Remarks / Branch Notes",
                            singleLine = false,
                            imeAction = ImeAction.Done,
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    }
                }

                // Bottom Save Button
                item {
                    Button(
                        onClick = viewModel::saveRecord,
                        enabled = !state.isSaving,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_record_button")
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saving Dossier…")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isEditing) "Update Client Dossier" else stringResource(R.string.action_save),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheet: Choose Camera or Gallery
    showSourceSheetForCategory?.let { category ->
        ModalBottomSheet(
            onDismissRequest = { showSourceSheetForCategory = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Add ${category.label}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.action_upload_photo)) },
                    supportingContent = { Text("Pick from phone gallery (no permission needed)") },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier
                        .clickable {
                            showSourceSheetForCategory = null
                            launchGalleryForCategory(category)
                        }
                        .testTag("source_gallery")
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.action_take_photo)) },
                    supportingContent = { Text("Capture document or photo using camera") },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier
                        .clickable {
                            showSourceSheetForCategory = null
                            launchCameraForCategory(category)
                        }
                        .testTag("source_camera")
                )
            }
        }
    }

    previewPhoto?.let { photo ->
        FullScreenPhotoViewerDialog(
            photoPath = photo.filePath,
            title = photo.category.label,
            onDismiss = { previewPhoto = null }
        )
    }
}

@Composable
private fun PhotoSlotCard(
    label: String,
    icon: ImageVector,
    photo: StagedPhoto?,
    onAddClick: () -> Unit,
    onPreviewClick: (StagedPhoto) -> Unit,
    onRemoveClick: (StagedPhoto) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (photo != null) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (photo != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .height(126.dp)
            .clickable {
                if (photo != null) onPreviewClick(photo) else onAddClick()
            }
    ) {
        if (photo != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = File(photo.filePath),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { onRemoveClick(photo) },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = CircleShape,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove $label",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AddAPhoto,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Add",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    testTag: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        maxLines = if (singleLine) 1 else 4,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = if (singleLine) imeAction else ImeAction.Default,
            capitalization = capitalization
        ),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    )
}
