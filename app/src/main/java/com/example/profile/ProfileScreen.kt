package com.example.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BangladeshLocations
import com.example.data.BloodRequestEntity
import com.example.data.UserEntity
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.formatBrandUserId
import com.example.utils.isValidPhone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    currentUser: UserEntity,
    myRequests: List<BloodRequestEntity> = emptyList(),
    darkMode: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSaveProfile: (UserEntity) -> Unit,
    onOpenRequestDetail: (String) -> Unit = {},
    onDeleteRequest: (String) -> Unit = {},
    onOpenAdminPanel: () -> Unit,
    onOpenSuperAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    val scroll = rememberScrollState()
    var showEditDialog by remember { mutableStateOf(false) }
    var deleteTargetRequest by remember { mutableStateOf<BloodRequestEntity?>(null) }
    val brandId = remember(currentUser.uid) { formatBrandUserId(currentUser.uid) }

    val role = UserRole.fromNameSafe(currentUser.role)
    val isAdmin = SecurityConfig.isAdminOrAbove(role, currentUser.uid)
    val isSuperAdmin = SecurityConfig.isSuperAdmin(currentUser.uid)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        tr(lang, "প্রোফাইল", "Profile"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                actions = {
                    LanguageToggleChip(onToggle = onToggleLanguage, modifier = Modifier.padding(end = 12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .padding(16.dp)
        ) {
            // Identity header card
            RaktBondhuCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        if (currentUser.photoUri.isNotBlank()) {
                            AsyncImage(
                                model = currentUser.photoUri,
                                contentDescription = currentUser.fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentUser.fullName, style = MaterialTheme.typography.titleLarge)
                        Text(currentUser.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                label = currentUser.bloodGroup,
                                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                backgroundColor = MaterialTheme.colorScheme.primaryContainer
                            )
                            StatusPill(
                                label = if (isSuperAdmin) UserRole.SUPER_ADMIN.label(lang.isBangla) else role.label(lang.isBangla),
                                textColor = if (isSuperAdmin || isAdmin) semantic.info else semantic.success,
                                backgroundColor = if (isSuperAdmin || isAdmin) semantic.infoBg else semantic.successBg
                            )
                        }
                    }
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_btn")) {
                        Icon(Icons.Outlined.Edit, contentDescription = tr(lang, "সম্পাদনা", "Edit"))
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            "${tr(lang, "এলাকা", "Location")}: ${currentUser.district.substringBefore(" (")} • ${currentUser.upazila}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (currentUser.address.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Home, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(
                                "${tr(lang, "ঠিকানা", "Address")}: ${currentUser.address}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (currentUser.email.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Email, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(
                                "${tr(lang, "ইমেইল", "Email")}: ${currentUser.email}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.VolunteerActivism, contentDescription = null, tint = semantic.success, modifier = Modifier.size(16.dp))
                        Text(
                            "${tr(lang, "রক্তদানের প্রস্তুতি", "Availability")}: ${DonorAvailability.fromNameSafe(currentUser.availability).label(lang.isBangla)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // My Blood Requests Section (owner can view & delete own requests)
            RaktBondhuCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Bloodtype, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        tr(lang, "আমার রক্তের অনুরোধ (${myRequests.size})", "My Blood Requests (${myRequests.size})"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (myRequests.isEmpty()) {
                    Text(
                        tr(
                            lang,
                            "আপনি এখনো কোনো রক্তের অনুরোধ করেননি।",
                            "You haven't posted any blood requests yet."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        myRequests.forEach { req ->
                            val st = RequestStatus.fromNameSafe(req.status)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenRequestDetail(req.id) }
                                    .testTag("profile_my_request_item")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                                ) {
                                    BloodGroupBadge(bloodGroup = req.bloodGroup, size = 42.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            req.patientName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1
                                        )
                                        Text(
                                            "${req.hospitalName} • ${req.unitsFulfilled}/${req.unitsNeeded} ${tr(lang, "ব্যাগ", "units")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        StatusPill(
                                            label = st.label(lang.isBangla),
                                            textColor = if (st == RequestStatus.COMPLETED) semantic.success else semantic.warning,
                                            backgroundColor = if (st == RequestStatus.COMPLETED) semantic.successBg else semantic.warningBg
                                        )
                                    }
                                    IconButton(
                                        onClick = { deleteTargetRequest = req },
                                        modifier = Modifier.testTag("profile_delete_request_btn")
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = tr(lang, "অনুরোধ মুছুন", "Delete request"),
                                            tint = semantic.danger
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Preferences Card
            RaktBondhuCard {
                Text(tr(lang, "অ্যাপ সেটিংস", "App Settings"), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr(lang, "ডার্ক মোড", "Dark mode"), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = darkMode, onCheckedChange = onToggleDarkMode)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr(lang, "ভাষা (বর্তমান: ${lang.label})", "Language (${lang.label})"), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onToggleLanguage) {
                        Text(tr(lang, "English করুন", "বাংলা করুন"))
                    }
                }
            }

            // Admin & Super Admin Access (Role-gated strictly by SecurityConfig)
            if (isAdmin) {
                RaktBondhuCard(onClick = onOpenAdminPanel, modifier = Modifier.testTag("open_admin_panel_card")) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = semantic.info)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr(lang, "অ্যাডমিন প্যানেল", "Admin Panel"), style = MaterialTheme.typography.titleMedium)
                            Text(
                                tr(lang, "ব্যবহারকারী, দাতা, অনুরোধ, অনুদান ও যাচাই ব্যবস্থাপনা", "Manage donors, requests, verifications, and notices"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                    }
                }
            }
            if (isSuperAdmin) {
                RaktBondhuCard(onClick = onOpenSuperAdminPanel, modifier = Modifier.testTag("open_super_admin_card")) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr(lang, "সুপার অ্যাডমিন কন্ট্রোল", "Super Admin Control"), style = MaterialTheme.typography.titleMedium)
                            Text(
                                tr(lang, "অ্যাডমিন ভূমিকা, সিস্টেম সেটিং ও অডিট লগ", "Roles, system settings, and audit logs"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                    }
                }
            }

            if (isSuperAdmin) {
                LocalModeNoticeBanner()
            }

            // Developer Contact Card (visible to all users)
            RaktBondhuCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(semantic.successBg)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = semantic.success,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            tr(lang, "ডেভেলপার তথ্য", "Developer"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "MEHEDI HASAN MUNNA",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "WhatsApp: 01821453399",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = semantic.success
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = {
                            val waIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://wa.me/8801821453399")
                            )
                            runCatching { context.startActivity(waIntent) }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        tr(lang, "WhatsApp খোলা যায়নি", "Could not open WhatsApp"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("developer_whatsapp_btn")
                    ) {
                        Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(lang, "WhatsApp করুন", "WhatsApp"))
                    }
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Developer WhatsApp", "01821453399"))
                            Toast.makeText(
                                context,
                                tr(lang, "নম্বর কপি হয়েছে!", "Number copied!"),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("developer_copy_btn")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = tr(lang, "কপি", "Copy"), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(lang, "কপি", "Copy"))
                    }
                }
            }

            // Branded short ID with one-tap copy (full UID visible only to Super Admin)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(tr(lang, "রক্তবন্ধু আইডি", "Rakto Bandhu ID"), style = MaterialTheme.typography.labelLarge)
                        Text(
                            brandId,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (isSuperAdmin) {
                            Text(
                                "Firebase UID: ${currentUser.uid}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clipText = if (isSuperAdmin) currentUser.uid else brandId
                            cb.setPrimaryClip(ClipData.newPlainText("Rakto Bandhu ID", clipText))
                            Toast.makeText(
                                context,
                                tr(lang, "আইডি কপি হয়েছে!", "ID copied!"),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.testTag("copy_uid_btn")
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = tr(lang, "আইডি কপি করুন", "Copy ID"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_btn")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(tr(lang, "লগআউট করুন", "Sign Out"))
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(currentUser.fullName) }
        var phone by remember { mutableStateOf(currentUser.phone) }
        var email by remember { mutableStateOf(currentUser.email) }
        var bloodGroup by remember { mutableStateOf(currentUser.bloodGroup) }
        var district by remember { mutableStateOf(currentUser.district.ifBlank { BangladeshLocations.districts.first() }) }
        var upazila by remember { mutableStateOf(currentUser.upazila) }
        var address by remember { mutableStateOf(currentUser.address) }
        var dob by remember { mutableStateOf(currentUser.dateOfBirth) }
        var availability by remember { mutableStateOf(currentUser.availability) }
        var photoUri by remember { mutableStateOf(currentUser.photoUri) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) photoUri = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(tr(lang, "প্রোফাইল হালনাগাদ", "Update Profile")) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    TextButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(lang, "ছবি পরিবর্তন করুন", "Choose profile photo"))
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(lang, "নাম *", "Full name *")) }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr(lang, "ফোন *", "Phone *")) }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(tr(lang, "ইমেইল", "Email")) }, singleLine = true)
                    DropdownPickerField(
                        label = tr(lang, "রক্তের গ্রুপ", "Blood group"),
                        selectedValue = bloodGroup,
                        options = BloodGroup.entries.map { it.code },
                        onOptionSelected = { bloodGroup = it }
                    )
                    DropdownPickerField(
                        label = tr(lang, "জেলা", "District"),
                        selectedValue = district,
                        options = BangladeshLocations.districts,
                        onOptionSelected = {
                            district = it
                            upazila = BangladeshLocations.upazilasFor(it).firstOrNull().orEmpty()
                        }
                    )
                    DropdownPickerField(
                        label = tr(lang, "উপজেলা", "Upazila"),
                        selectedValue = upazila,
                        options = BangladeshLocations.upazilasFor(district),
                        onOptionSelected = { upazila = it }
                    )
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(tr(lang, "ঠিকানা", "Address")) }, singleLine = true)
                    OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text(tr(lang, "জন্ম তারিখ", "Date of birth")) }, singleLine = true)
                    DropdownPickerField(
                        label = tr(lang, "প্রস্তুতি", "Availability"),
                        selectedValue = availability,
                        options = DonorAvailability.entries.map { it.name },
                        optionLabel = { DonorAvailability.fromNameSafe(it).label(lang.isBangla) },
                        onOptionSelected = { availability = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.trim().length >= 2 && isValidPhone(phone)) {
                        onSaveProfile(
                            currentUser.copy(
                                fullName = name.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                bloodGroup = bloodGroup,
                                district = district,
                                upazila = upazila,
                                address = address.trim(),
                                dateOfBirth = dob.trim(),
                                availability = availability,
                                photoUri = photoUri
                            )
                        )
                        showEditDialog = false
                    }
                }) { Text(tr(lang, "সংরক্ষণ", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }

    deleteTargetRequest?.let { req ->
        AlertDialog(
            onDismissRequest = { deleteTargetRequest = null },
            title = { Text(tr(lang, "অনুরোধটি মুছে ফেলবেন?", "Delete this blood request?")) },
            text = {
                Text(
                    tr(
                        lang,
                        "${req.patientName} (${req.bloodGroup}) • ${req.hospitalName} এর আবেদনটি স্থায়ীভাবে মুছে ফেলা হবে।",
                        "This request for ${req.patientName} (${req.bloodGroup}) at ${req.hospitalName} will be permanently removed."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRequest(req.id)
                        deleteTargetRequest = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.danger)
                ) {
                    Text(tr(lang, "মুছে ফেলুন", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetRequest = null }) {
                    Text(tr(lang, "বাতিল", "Cancel"))
                }
            }
        )
    }
}
