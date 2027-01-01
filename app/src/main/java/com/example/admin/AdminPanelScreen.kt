package com.example.admin

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalSemanticColors

private data class PendingConfirmAction(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val isDestructive: Boolean = true,
    val onConfirm: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    currentUser: UserEntity,
    users: List<UserEntity>,
    donors: List<BloodDonorEntity>,
    requests: List<BloodRequestEntity>,
    donationHistory: List<DonationHistoryEntity>,
    volunteers: List<VolunteerEntity>,
    activities: List<ActivityEntity>,
    events: List<EventEntity>,
    notices: List<NoticeEntity>,
    contributions: List<ContributionEntity>,
    appSettings: List<AppSettingEntity> = emptyList(),
    onBack: () -> Unit,
    onSetUserSuspended: (String, Boolean) -> Unit,
    onDeleteDonor: (String) -> Unit,
    onUpdateRequestStatus: (String, RequestStatus) -> Unit,
    onDeleteRequest: (String) -> Unit,
    onVerifyDonation: (String, Boolean) -> Unit,
    onUpdateVolunteerStatus: (String, VolunteerStatus) -> Unit,
    onAssignVolunteer: (String, String) -> Unit,
    onUpdateContributionStatus: (String, ContributionStatus) -> Unit,
    onSaveDonationNumbers: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onSaveNotice: (NoticeEntity) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onDeleteActivity: (String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onSendAnnouncement: (String, String, Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantic = LocalSemanticColors.current
    val isAuthorized = SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(currentUser.role), currentUser.uid)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showNewNoticeDialog by remember { mutableStateOf(false) }
    var confirmAction by remember { mutableStateOf<PendingConfirmAction?>(null) }

    val tabLabels = listOf(
        tr(lang, "সারসংক্ষেপ", "Overview"),
        tr(lang, "ব্যবহারকারী", "Users"),
        tr(lang, "রক্ত", "Blood"),
        tr(lang, "স্বেচ্ছাসেবক", "Team"),
        tr(lang, "অনুদান", "Finance"),
        tr(lang, "কনটেন্ট", "Content")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        tr(lang, "অ্যাডমিন কন্ট্রোল", "Admin Control"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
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

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp
            ) {
                tabLabels.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, maxLines = 1) }
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminOverviewTab(
                    users = users,
                    donors = donors,
                    requests = requests,
                    donationHistory = donationHistory,
                    volunteers = volunteers,
                    activities = activities,
                    events = events,
                    notices = notices,
                    contributions = contributions,
                    onJumpToTab = { selectedTab = it },
                    onOpenAnnouncement = { showAnnouncementDialog = true }
                )
                1 -> AdminUsersTab(
                    users = users,
                    onToggleSuspend = { u ->
                        val nextSuspend = !u.isSuspended
                        confirmAction = PendingConfirmAction(
                            title = if (nextSuspend) tr(lang, "ব্যবহারকারী স্থগিত করবেন?", "Suspend user?") else tr(lang, "ব্যবহারকারী সক্রিয় করবেন?", "Restore user?"),
                            message = "${u.fullName} (${u.phone})",
                            confirmLabel = if (nextSuspend) tr(lang, "স্থগিত", "Suspend") else tr(lang, "সক্রিয়", "Restore"),
                            isDestructive = nextSuspend,
                            onConfirm = { onSetUserSuspended(u.uid, nextSuspend) }
                        )
                    }
                )
                2 -> AdminBloodTab(
                    donors = donors,
                    requests = requests,
                    donationHistory = donationHistory,
                    onDeleteDonor = { d ->
                        confirmAction = PendingConfirmAction(
                            title = tr(lang, "দাতা মুছে ফেলবেন?", "Delete donor?"),
                            message = "${d.name} (${d.bloodGroup})",
                            confirmLabel = tr(lang, "মুছুন", "Delete"),
                            onConfirm = { onDeleteDonor(d.id) }
                        )
                    },
                    onUpdateRequestStatus = onUpdateRequestStatus,
                    onDeleteRequest = { r ->
                        confirmAction = PendingConfirmAction(
                            title = tr(lang, "অনুরোধ মুছে ফেলবেন?", "Delete blood request?"),
                            message = "${r.patientName} (${r.bloodGroup}) • ${r.hospitalName}",
                            confirmLabel = tr(lang, "মুছুন", "Delete"),
                            onConfirm = { onDeleteRequest(r.id) }
                        )
                    },
                    onVerifyDonation = onVerifyDonation
                )
                3 -> AdminVolunteersTab(
                    volunteers = volunteers,
                    onUpdateVolunteerStatus = onUpdateVolunteerStatus,
                    onAssignVolunteer = onAssignVolunteer
                )
                4 -> AdminFinanceTab(
                    contributions = contributions,
                    appSettings = appSettings,
                    onSaveDonationNumbers = onSaveDonationNumbers,
                    onUpdateStatus = onUpdateContributionStatus,
                    onConfirmReject = { c ->
                        confirmAction = PendingConfirmAction(
                            title = tr(lang, "অনুদান প্রত্যাখ্যান করবেন?", "Reject contribution?"),
                            message = "${c.contributorName} — ৳${"%.0f".format(c.amountBdt)} (Ref: ${c.paymentReference})",
                            confirmLabel = tr(lang, "প্রত্যাখ্যান", "Reject"),
                            onConfirm = { onUpdateContributionStatus(c.id, ContributionStatus.REJECTED) }
                        )
                    }
                )
                5 -> AdminContentTab(
                    notices = notices,
                    activities = activities,
                    events = events,
                    onOpenNewNotice = { showNewNoticeDialog = true },
                    onDeleteNotice = { n ->
                        confirmAction = PendingConfirmAction(
                            title = tr(lang, "নোটিশ মুছে ফেলবেন?", "Delete notice?"),
                            message = n.title,
                            confirmLabel = tr(lang, "মুছুন", "Delete"),
                            onConfirm = { onDeleteNotice(n.id) }
                        )
                    },
                    onDeleteActivity = { a ->
                        confirmAction = PendingConfirmAction(
                            title = tr(lang, "কার্যক্রম মুছে ফেলবেন?", "Delete activity?"),
                            message = a.title,
                            confirmLabel = tr(lang, "মুছুন", "Delete"),
                            onConfirm = { onDeleteActivity(a.id) }
                        )
                    },
                    onDeleteEvent = { e ->
                        confirmAction = PendingConfirmAction(
                            title = tr(lang, "ইভেন্ট মুছে ফেলবেন?", "Delete event?"),
                            message = e.title,
                            confirmLabel = tr(lang, "মুছুন", "Delete"),
                            onConfirm = { onDeleteEvent(e.id) }
                        )
                    }
                )
            }
        }
    }

    confirmAction?.let { action ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text(action.title) },
            text = { Text(action.message) },
            confirmButton = {
                Button(
                    onClick = {
                        action.onConfirm()
                        confirmAction = null
                    },
                    colors = if (action.isDestructive) ButtonDefaults.buttonColors(containerColor = semantic.danger) else ButtonDefaults.buttonColors()
                ) { Text(action.confirmLabel) }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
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

    if (showNewNoticeDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var important by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showNewNoticeDialog = false },
            title = { Text(tr(lang, "নতুন নোটিশ প্রকাশ", "Publish Notice")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(lang, "শিরোনাম *", "Title *")) }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(tr(lang, "বিবরণ *", "Body *")) }, maxLines = 4)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = important, onCheckedChange = { important = it })
                        Text(tr(lang, "গুরুত্বপূর্ণ নোটিশ", "Mark as important"))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.trim().length >= 2 && body.trim().length >= 4) {
                        onSaveNotice(
                            NoticeEntity(
                                title = title.trim(),
                                body = body.trim(),
                                category = if (important) NoticeCategory.EMERGENCY.name else NoticeCategory.GENERAL.name,
                                isImportant = important,
                                authorUid = currentUser.uid,
                                authorName = currentUser.fullName
                            )
                        )
                        showNewNoticeDialog = false
                    }
                }) { Text(tr(lang, "প্রকাশ", "Publish")) }
            },
            dismissButton = {
                TextButton(onClick = { showNewNoticeDialog = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}
