package com.example.superadmin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminLogEntity
import com.example.data.AppSettingEntity
import com.example.data.UserEntity
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.formatDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminScreen(
    currentUser: UserEntity,
    users: List<UserEntity>,
    adminLogs: List<AdminLogEntity>,
    appSettings: List<AppSettingEntity>,
    onBack: () -> Unit,
    onSetUserRole: (String, UserRole) -> Unit,
    onSetUserSuspended: (String, Boolean) -> Unit,
    onSaveSetting: (String, String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isSuperAdmin = SecurityConfig.isSuperAdmin(currentUser.uid)

    var showSettingDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "সুপার অ্যাডমিন প্যানেল", "Super Admin Control")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (!isSuperAdmin) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Outlined.Lock,
                    title = tr(lang, "শুধুমাত্র সুপার অ্যাডমিনের জন্য", "Super Admin Only"),
                    subtitle = tr(
                        lang,
                        "এই অংশটি স্থায়ী সুপার অ্যাডমিন UID (${SecurityConfig.SUPER_ADMIN_UID}) দ্বারা সুরক্ষিত।",
                        "This section is strictly protected by permanent Super Admin UID (${SecurityConfig.SUPER_ADMIN_UID})."
                    )
                )
            }
            return@Scaffold
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            item {
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(tr(lang, "স্থায়ী সুপার অ্যাডমিন UID", "Permanent Super Admin UID"), style = MaterialTheme.typography.labelLarge)
                            Text(SecurityConfig.SUPER_ADMIN_UID, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item { SectionHeader(title = tr(lang, "ব্যবহারকারী ও ভূমিকা (${users.size})", "Users & Admin Roles (${users.size})")) }
            items(users, key = { it.uid }) { u ->
                val isPermanentOwner = SecurityConfig.isSuperAdmin(u.uid)
                val role = UserRole.fromNameSafe(u.role)
                RaktBondhuCard {
                    Text(u.fullName, style = MaterialTheme.typography.titleMedium)
                    Text("${u.phone} • ${role.label(lang.isBangla)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!isPermanentOwner) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val nextRole = if (role == UserRole.ADMIN) UserRole.USER else UserRole.ADMIN
                                    onSetUserRole(u.uid, nextRole)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(if (role == UserRole.ADMIN) tr(lang, "অ্যাডমিন বাতিল", "Revoke Admin") else tr(lang, "অ্যাডমিন করুন", "Make Admin"))
                            }
                            OutlinedButton(
                                onClick = { onSetUserSuspended(u.uid, !u.isSuspended) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(if (u.isSuspended) tr(lang, "সক্রিয়", "Restore") else tr(lang, "স্থগিত", "Suspend"))
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = tr(lang, "অ্যাপ্লিকেশন সেটিংস", "App Settings"),
                    actionLabel = tr(lang, "নতুন", "Add"),
                    onAction = { showSettingDialog = true }
                )
            }
            items(appSettings, key = { it.key }) { s ->
                RaktBondhuCard(contentPadding = PaddingValues(12.dp)) {
                    Text(s.key, style = MaterialTheme.typography.labelLarge)
                    Text(s.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            item { SectionHeader(title = tr(lang, "প্রশাসনিক অডিট লগ (${adminLogs.size})", "Admin Audit Logs (${adminLogs.size})")) }
            if (adminLogs.isEmpty()) {
                item { Text(tr(lang, "কোনো লগ রেকর্ড নেই।", "No administrative logs yet."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(adminLogs, key = { it.id }) { log ->
                    RaktBondhuCard(contentPadding = PaddingValues(12.dp)) {
                        Text("${log.action} • ${log.targetType}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Text("${log.actorName}: ${log.details}", style = MaterialTheme.typography.bodySmall)
                        Text(formatDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showSettingDialog) {
        var key by remember { mutableStateOf("") }
        var value by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSettingDialog = false },
            title = { Text(tr(lang, "সেটিং সংরক্ষণ", "Save App Setting")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Key") }, singleLine = true)
                    OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Value") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (key.isNotBlank() && value.isNotBlank()) {
                        onSaveSetting(key.trim(), value.trim())
                        showSettingDialog = false
                    }
                }) { Text(tr(lang, "সংরক্ষণ", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showSettingDialog = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}
