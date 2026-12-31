package com.example.events

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.EventEntity
import com.example.data.EventRegistrationEntity
import com.example.data.UserEntity
import com.example.domain.ActivityStatus
import com.example.domain.LocalAppLanguage
import com.example.domain.tr
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun EventsContent(
    currentUser: UserEntity,
    isAdmin: Boolean,
    events: List<EventEntity>,
    registrations: List<EventRegistrationEntity>,
    onSaveEvent: (EventEntity) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onJoinEvent: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (isAdmin) {
            item {
                Button(
                    onClick = { showCreate = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(lang, "নতুন ইভেন্ট তৈরি করুন", "Create Event"))
                }
            }
        }
        if (events.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Event,
                    title = tr(lang, "কোনো আসন্ন ইভেন্ট নেই", "No upcoming events"),
                    subtitle = tr(
                        lang,
                        "অ্যাডমিনরা রক্তদান ক্যাম্প বা ইভেন্ট তৈরি করলে এখানে দেখা যাবে।",
                        "Upcoming community events and blood camps will appear here."
                    )
                )
            }
        } else {
            items(events, key = { it.id }) { ev ->
                val registered = registrations.any { it.eventId == ev.id && it.userId == currentUser.uid }
                val st = ActivityStatus.fromNameSafe(ev.status)
                RaktBondhuCard {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(ev.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                        val semantic = LocalSemanticColors.current
                        StatusPill(label = st.label(lang.isBangla), textColor = semantic.info, backgroundColor = semantic.infoBg)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(ev.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${ev.dateTime} • ${ev.location}", style = MaterialTheme.typography.labelSmall)
                    Text(tr(lang, "নিবন্ধিত অংশগ্রহণকারী: ${ev.participantCount}", "Registered: ${ev.participantCount}"), style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { onJoinEvent(ev.id) },
                            enabled = !registered,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(if (registered) tr(lang, "নিবন্ধিত", "Registered") else tr(lang, "নিবন্ধন করুন", "Register"))
                        }
                        if (isAdmin) {
                            IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = EmergencyRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var dateTime by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(tr(lang, "নতুন ইভেন্ট", "New Event")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(lang, "শিরোনাম *", "Title *")) }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(tr(lang, "বিবরণ", "Description")) }, maxLines = 3)
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(tr(lang, "স্থান *", "Location *")) }, singleLine = true)
                    OutlinedTextField(value = dateTime, onValueChange = { dateTime = it }, label = { Text(tr(lang, "তারিখ ও সময় *", "Date & Time *")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && location.isNotBlank() && dateTime.isNotBlank()) {
                        onSaveEvent(
                            EventEntity(
                                title = title.trim(),
                                description = desc.trim(),
                                location = location.trim(),
                                dateTime = dateTime.trim(),
                                organizer = currentUser.fullName,
                                createdByUid = currentUser.uid
                            )
                        )
                        showCreate = false
                    }
                }) { Text(tr(lang, "প্রকাশ", "Publish")) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}
