package com.example.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    currentUser: UserEntity,
    users: List<UserEntity>,
    donors: List<BloodDonorEntity>,
    requests: List<BloodRequestEntity>,
    donationHistory: List<DonationHistoryEntity>,
    volunteers: List<VolunteerEntity>,
    contributions: List<ContributionEntity>,
    onBack: () -> Unit,
    onDeleteDonor: (String) -> Unit,
    onUpdateRequestStatus: (String, RequestStatus) -> Unit,
    onVerifyDonation: (String, Boolean) -> Unit,
    onUpdateVolunteerStatus: (String, VolunteerStatus) -> Unit,
    onUpdateContributionStatus: (String, ContributionStatus) -> Unit,
    onSendAnnouncement: (String, String, Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isAuthorized = SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(currentUser.role), currentUser.uid)

    var showAnnouncementDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "অ্যাডমিন প্যানেল", "Admin Panel")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAuthorized) {
                        IconButton(onClick = { showAnnouncementDialog = true }) {
                            Icon(Icons.Outlined.Campaign, contentDescription = tr(lang, "ঘোষণা", "Announce"))
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (!isAuthorized) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Outlined.Lock,
                    title = tr(lang, "অ্যাডমিন অনুমতি নেই", "Admin Access Restricted"),
                    subtitle = tr(
                        lang,
                        "এই প্যানেলটি শুধুমাত্র অনুমোদিত অ্যাডমিন এবং সুপার অ্যাডমিনের জন্য সংরক্ষিত।",
                        "This panel is restricted to authorized Admins and the Super Admin."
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
            // Live Aggregate Metrics (0 when empty — never mocked)
            item {
                RaktBondhuCard {
                    Text(tr(lang, "রিয়েল-টাইম রিপোর্ট", "Live Summary Report"), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricMiniBox(tr(lang, "ব্যবহারকারী", "Users"), users.size.toString(), Modifier.weight(1f))
                        MetricMiniBox(tr(lang, "দাতা", "Donors"), donors.size.toString(), Modifier.weight(1f))
                        MetricMiniBox(tr(lang, "অনুরোধ", "Requests"), requests.size.toString(), Modifier.weight(1f))
                        MetricMiniBox(tr(lang, "স্বেচ্ছাসেবক", "Volunteers"), volunteers.size.toString(), Modifier.weight(1f))
                    }
                }
            }

            // Donation verification queue
            item { SectionHeader(title = tr(lang, "রক্তদান যাচাই (${donationHistory.size})", "Donation Verification (${donationHistory.size})")) }
            if (donationHistory.isEmpty()) {
                item { Text(tr(lang, "কোনো রক্তদানের রেকর্ড নেই।", "No donation records to review."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(donationHistory, key = { "hist_${it.id}" }) { h ->
                    RaktBondhuCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${h.donorName} (${h.bloodGroup})", style = MaterialTheme.typography.titleSmall)
                                Text("${h.hospitalOrLocation} • ${h.donationDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onVerifyDonation(h.id, !h.isVerified) }) {
                                Text(if (h.isVerified) tr(lang, "বাতিল", "Unverify") else tr(lang, "যাচাই", "Verify"))
                            }
                        }
                    }
                }
            }

            // Volunteers approval queue
            item { SectionHeader(title = tr(lang, "স্বেচ্ছাসেবক অনুমোদন (${volunteers.size})", "Volunteer Review (${volunteers.size})")) }
            items(volunteers, key = { "vol_${it.id}" }) { v ->
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(v.fullName, style = MaterialTheme.typography.titleSmall)
                            Text("${v.skills} • ${VolunteerStatus.fromNameSafe(v.status).label(lang.isBangla)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row {
                            TextButton(onClick = { onUpdateVolunteerStatus(v.id, VolunteerStatus.APPROVED) }) {
                                Text(tr(lang, "অনুমোদন", "Approve"))
                            }
                            TextButton(onClick = { onUpdateVolunteerStatus(v.id, VolunteerStatus.SUSPENDED) }) {
                                Text(tr(lang, "স্থগিত", "Suspend"), color = EmergencyRed)
                            }
                        }
                    }
                }
            }

            // Contribution verification
            item { SectionHeader(title = tr(lang, "অনুদান যাচাই (${contributions.size})", "Contribution Review (${contributions.size})")) }
            items(contributions, key = { "con_${it.id}" }) { c ->
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.contributorName} — ৳${"%.0f".format(c.amountBdt)}", style = MaterialTheme.typography.titleSmall)
                            Text("Ref: ${c.paymentReference} • ${c.purpose}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (c.verificationStatus == ContributionStatus.PENDING.name) {
                            TextButton(onClick = { onUpdateContributionStatus(c.id, ContributionStatus.VERIFIED) }) {
                                Text(tr(lang, "যাচাই", "Verify"))
                            }
                        } else {
                            val semantic = LocalSemanticColors.current
                            StatusPill(
                                label = ContributionStatus.fromNameSafe(c.verificationStatus).label(lang.isBangla),
                                textColor = semantic.success,
                                backgroundColor = semantic.successBg
                            )
                        }
                    }
                }
            }

            // Donor review
            item { SectionHeader(title = tr(lang, "দাতা ব্যবস্থাপনা (${donors.size})", "Donor Management (${donors.size})")) }
            items(donors, key = { "don_${it.id}" }) { d ->
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${d.name} (${d.bloodGroup})", style = MaterialTheme.typography.titleSmall)
                            Text("${d.district.substringBefore(" (")} • ${d.upazila}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDeleteDonor(d.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = EmergencyRed)
                        }
                    }
                }
            }

            // Blood request review
            item { SectionHeader(title = tr(lang, "অনুরোধ ব্যবস্থাপনা (${requests.size})", "Blood Requests (${requests.size})")) }
            items(requests, key = { "req_${it.id}" }) { r ->
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${r.patientName} (${r.bloodGroup})", style = MaterialTheme.typography.titleSmall)
                            Text(RequestStatus.fromNameSafe(r.status).label(lang.isBangla), style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { onUpdateRequestStatus(r.id, RequestStatus.COMPLETED) }) {
                            Text(tr(lang, "সম্পন্ন", "Complete"))
                        }
                    }
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var emergency by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text(tr(lang, "ঘোষণা পাঠান", "Send Announcement")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(lang, "শিরোনাম *", "Title *")) }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(tr(lang, "বার্তা *", "Message *")) }, maxLines = 3)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = emergency, onCheckedChange = { emergency = it })
                        Text(tr(lang, "জরুরি ঘোষণা", "Emergency alert"))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onSendAnnouncement(title.trim(), body.trim(), emergency)
                        showAnnouncementDialog = false
                    }
                }) { Text(tr(lang, "পাঠান", "Send")) }
            },
            dismissButton = {
                TextButton(onClick = { showAnnouncementDialog = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}

@Composable
private fun MetricMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 8.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
