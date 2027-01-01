package com.example.activities

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ActivityEntity
import com.example.data.ActivityRegistrationEntity
import com.example.data.UserEntity
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.volunteers.VolunteersContent
import com.example.events.EventsContent
import com.example.notices.NoticesContent
import com.example.contributions.ContributionsContent
import com.example.data.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivitiesHubScreen(
    initialTab: Int = 0,
    currentUser: UserEntity,
    activities: List<ActivityEntity>,
    activityRegistrations: List<ActivityRegistrationEntity>,
    volunteers: List<VolunteerEntity>,
    events: List<EventEntity>,
    eventRegistrations: List<EventRegistrationEntity>,
    notices: List<NoticeEntity>,
    contributions: List<ContributionEntity>,
    appSettings: List<AppSettingEntity> = emptyList(),
    onSaveActivity: (ActivityEntity) -> Unit,
    onDeleteActivity: (String) -> Unit,
    onJoinActivity: (String) -> Unit,
    onRegisterVolunteer: (VolunteerEntity) -> Unit,
    onUpdateVolunteerStatus: (String, VolunteerStatus) -> Unit,
    onAssignVolunteer: (String, String) -> Unit,
    onSaveEvent: (EventEntity) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onJoinEvent: (String) -> Unit,
    onSaveNotice: (NoticeEntity) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onSubmitContribution: (ContributionEntity) -> Unit,
    onUpdateContributionStatus: (String, ContributionStatus) -> Unit
) {
    val lang = LocalAppLanguage.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val isAdmin = SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(currentUser.role), currentUser.uid)

    val tabs = listOf(
        tr(lang, "কার্যক্রম", "Activities"),
        tr(lang, "স্বেচ্ছাসেবক", "Volunteers"),
        tr(lang, "ইভেন্ট", "Events"),
        tr(lang, "নোটিশ", "Notices"),
        tr(lang, "অনুদান", "Funds")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        tr(lang, "মানবিক কার্যক্রম", "Humanitarian Hub"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, maxLines = 1) },
                        modifier = Modifier.testTag("activities_tab_$index")
                    )
                }
            }

            when (selectedTab) {
                0 -> ActivitiesListTab(
                    currentUser = currentUser,
                    isAdmin = isAdmin,
                    activities = activities,
                    registrations = activityRegistrations,
                    onSaveActivity = onSaveActivity,
                    onDeleteActivity = onDeleteActivity,
                    onJoinActivity = onJoinActivity
                )
                1 -> VolunteersContent(
                    currentUser = currentUser,
                    isAdmin = isAdmin,
                    volunteers = volunteers,
                    onRegister = onRegisterVolunteer,
                    onUpdateStatus = onUpdateVolunteerStatus,
                    onAssign = onAssignVolunteer
                )
                2 -> EventsContent(
                    currentUser = currentUser,
                    isAdmin = isAdmin,
                    events = events,
                    registrations = eventRegistrations,
                    onSaveEvent = onSaveEvent,
                    onDeleteEvent = onDeleteEvent,
                    onJoinEvent = onJoinEvent
                )
                3 -> NoticesContent(
                    currentUser = currentUser,
                    isAdmin = isAdmin,
                    notices = notices,
                    onSaveNotice = onSaveNotice,
                    onDeleteNotice = onDeleteNotice
                )
                else -> ContributionsContent(
                    currentUser = currentUser,
                    isAdmin = isAdmin,
                    contributions = contributions,
                    appSettings = appSettings,
                    onSubmit = onSubmitContribution,
                    onUpdateStatus = onUpdateContributionStatus
                )
            }
        }
    }
}

@Composable
private fun ActivitiesListTab(
    currentUser: UserEntity,
    isAdmin: Boolean,
    activities: List<ActivityEntity>,
    registrations: List<ActivityRegistrationEntity>,
    onSaveActivity: (ActivityEntity) -> Unit,
    onDeleteActivity: (String) -> Unit,
    onJoinActivity: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var filterCategory by remember { mutableStateOf("") }

    val filtered = remember(activities, filterCategory) {
        if (filterCategory.isBlank()) activities else activities.filter { it.category == filterCategory }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DropdownPickerField(
                    label = tr(lang, "বিভাগ", "Category"),
                    selectedValue = filterCategory,
                    options = ActivityCategory.entries.map { it.name },
                    optionLabel = { ActivityCategory.fromNameSafe(it).label(lang.isBangla) },
                    onOptionSelected = { filterCategory = it },
                    includeAllOption = tr(lang, "সব কার্যক্রম", "All categories"),
                    modifier = Modifier.weight(1f)
                )
                if (isAdmin) {
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 52.dp).testTag("create_activity_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.VolunteerActivism,
                    title = tr(lang, "কোনো মানবিক কার্যক্রম নেই", "No activities listed yet"),
                    subtitle = tr(
                        lang,
                        "রক্তদান ক্যাম্পেইন, খাদ্য বিতরণ, শীতবস্ত্র বিতরণ বা ত্রাণ কার্যক্রম যুক্ত হলে এখানে দেখা যাবে।",
                        "Blood campaigns, food drives, relief efforts, and awareness programs will appear here."
                    ),
                    actionLabel = if (isAdmin) tr(lang, "কার্যক্রম যুক্ত করুন", "Add Activity") else null,
                    onAction = if (isAdmin) ({ showCreateDialog = true }) else null
                )
            }
        } else {
            items(filtered, key = { it.id }) { act ->
                val registered = registrations.any { it.activityId == act.id && it.userId == currentUser.uid }
                val cat = ActivityCategory.fromNameSafe(act.category)
                val status = ActivityStatus.fromNameSafe(act.status)
                RaktBondhuCard {
                    if (act.imageUri.isNotBlank()) {
                        AsyncImage(
                            model = act.imageUri,
                            contentDescription = act.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    val semantic = LocalSemanticColors.current
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        StatusPill(label = cat.label(lang.isBangla), textColor = semantic.info, backgroundColor = semantic.infoBg)
                        StatusPill(label = status.label(lang.isBangla), textColor = semantic.success, backgroundColor = semantic.successBg)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(act.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(act.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${act.location} • ${act.dateTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(tr(lang, "আয়োজক: ${act.organizer} • অংশগ্রহণকারী: ${act.participantCount}", "Organizer: ${act.organizer} • Participants: ${act.participantCount}"), style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { onJoinActivity(act.id) },
                            enabled = !registered,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(if (registered) tr(lang, "নিবন্ধিত", "Registered") else tr(lang, "অংশ নিন", "Register"))
                        }
                        if (isAdmin) {
                            IconButton(onClick = { onDeleteActivity(act.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = EmergencyRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateActivityDialog(
            currentUser = currentUser,
            onDismiss = { showCreateDialog = false },
            onSave = {
                onSaveActivity(it)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateActivityDialog(
    currentUser: UserEntity,
    onDismiss: () -> Unit,
    onSave: (ActivityEntity) -> Unit
) {
    val lang = LocalAppLanguage.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ActivityCategory.BLOOD_CAMPAIGN.name) }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf("") }
    var organizer by remember { mutableStateOf(currentUser.fullName) }
    var imageUri by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "নতুন কার্যক্রম যুক্ত করুন", "Add Humanitarian Activity")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(lang, "শিরোনাম *", "Title *")) }, singleLine = true)
                DropdownPickerField(
                    label = tr(lang, "বিভাগ", "Category"),
                    selectedValue = category,
                    options = ActivityCategory.entries.map { it.name },
                    optionLabel = { ActivityCategory.fromNameSafe(it).label(lang.isBangla) },
                    onOptionSelected = { category = it }
                )
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(tr(lang, "বিবরণ *", "Description *")) }, maxLines = 3)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(tr(lang, "স্থান *", "Location *")) }, singleLine = true)
                OutlinedTextField(value = dateTime, onValueChange = { dateTime = it }, label = { Text(tr(lang, "তারিখ ও সময় *", "Date & Time *")) }, singleLine = true)
                OutlinedTextField(value = organizer, onValueChange = { organizer = it }, label = { Text(tr(lang, "আয়োজক", "Organizer")) }, singleLine = true)
                TextButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Outlined.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (imageUri.isBlank()) tr(lang, "ছবি নির্বাচন করুন (ঐচ্ছিক)", "Pick image (optional)") else tr(lang, "ছবি নির্বাচিত হয়েছে", "Image selected"))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && location.isNotBlank()) {
                        onSave(
                            ActivityEntity(
                                title = title.trim(),
                                category = category,
                                description = description.trim(),
                                imageUri = imageUri,
                                location = location.trim(),
                                dateTime = dateTime.trim().ifBlank { "TBD" },
                                organizer = organizer.trim().ifBlank { currentUser.fullName },
                                createdByUid = currentUser.uid
                            )
                        )
                    }
                }
            ) {
                Text(tr(lang, "সংরক্ষণ", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "বাতিল", "Cancel")) }
        }
    )
}
