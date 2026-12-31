package com.example.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NotificationEntity
import com.example.data.NotificationPreferences
import com.example.domain.LocalAppLanguage
import com.example.domain.NotificationType
import com.example.domain.tr
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.formatDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<NotificationEntity>,
    prefs: NotificationPreferences,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onUpdatePrefs: (NotificationPreferences) -> Unit
) {
    val lang = LocalAppLanguage.current
    var showPrefs by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        tr(lang, "বিজ্ঞপ্তি", "Notifications"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                actions = {
                    if (notifications.any { !it.isRead }) {
                        IconButton(onClick = onMarkAllRead, modifier = Modifier.testTag("mark_all_read_btn")) {
                            Icon(Icons.Outlined.DoneAll, contentDescription = tr(lang, "সব পড়া হয়েছে", "Mark all read"))
                        }
                    }
                    IconButton(onClick = { showPrefs = true }, modifier = Modifier.testTag("notif_prefs_btn")) {
                        Icon(Icons.Outlined.Tune, contentDescription = tr(lang, "পছন্দসমূহ", "Preferences"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            item {
                val semantic = LocalSemanticColors.current
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = semantic.infoBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            lang,
                            "রিয়েল-টাইম ক্লাউড ইন-অ্যাপ বিজ্ঞপ্তি সক্রিয়। দূরবর্তী পুশ বিজ্ঞপ্তির (FCM) জন্য Firebase Console থেকে Messaging চালু করতে হবে।",
                            "Live cloud in-app notifications are active. Remote FCM push delivery requires enabling Messaging in Firebase Console."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (notifications.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.NotificationsNone,
                        title = tr(lang, "কোনো বিজ্ঞপ্তি নেই", "No notifications yet"),
                        subtitle = tr(
                            lang,
                            "নতুন রক্তের অনুরোধ, দাতার সাড়া, জরুরি ঘোষণা ও ইভেন্টের আপডেট এখানে দেখা যাবে।",
                            "Blood requests, donor responses, announcements, and event updates appear here."
                        )
                    )
                }
            } else {
                items(notifications, key = { it.id }) { n ->
                    val type = NotificationType.fromNameSafe(n.type)
                    val isEmergency = type == NotificationType.EMERGENCY
                    RaktBondhuCard(
                        onClick = { if (!n.isRead) onMarkRead(n.id) },
                        modifier = Modifier.clickable { if (!n.isRead) onMarkRead(n.id) }
                    ) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = if (isEmergency) Icons.Outlined.WarningAmber else Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = if (isEmergency) EmergencyRed else MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = n.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (n.isRead) FontWeight.Medium else FontWeight.Bold
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!n.isRead) {
                                        StatusPill(
                                            label = tr(lang, "নতুন", "New"),
                                            textColor = MaterialTheme.colorScheme.primary,
                                            backgroundColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${type.label(lang.isBangla)} • ${formatDateTime(n.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrefs) {
        var draft by remember(prefs) { mutableStateOf(prefs) }
        AlertDialog(
            onDismissRequest = { showPrefs = false },
            title = { Text(tr(lang, "বিজ্ঞপ্তি পছন্দসমূহ", "Notification Preferences")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PrefToggleRow(tr(lang, "নতুন রক্তের অনুরোধ", "New blood requests"), draft.bloodRequests) { draft = draft.copy(bloodRequests = it) }
                    PrefToggleRow(tr(lang, "দাতার সাড়া", "Donor acceptance"), draft.donorResponses) { draft = draft.copy(donorResponses = it) }
                    PrefToggleRow(tr(lang, "অনুরোধের অবস্থা পরিবর্তন", "Request status changes"), draft.statusChanges) { draft = draft.copy(statusChanges = it) }
                    PrefToggleRow(tr(lang, "জরুরি ঘোষণা", "Emergency announcements"), draft.emergencyAlerts) { draft = draft.copy(emergencyAlerts = it) }
                    PrefToggleRow(tr(lang, "নতুন নোটিশ", "New notices"), draft.notices) { draft = draft.copy(notices = it) }
                    PrefToggleRow(tr(lang, "আসন্ন ইভেন্ট", "Upcoming events"), draft.events) { draft = draft.copy(events = it) }
                    PrefToggleRow(tr(lang, "স্বেচ্ছাসেবক দায়িত্ব", "Volunteer assignments"), draft.volunteerAssignments) { draft = draft.copy(volunteerAssignments = it) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdatePrefs(draft)
                    showPrefs = false
                }) { Text(tr(lang, "সংরক্ষণ", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showPrefs = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}

@Composable
private fun PrefToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
