package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.*
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.openUrl

@Composable
fun HomeScreen(
    currentUser: UserEntity,
    donors: List<BloodDonorEntity>,
    requests: List<BloodRequestEntity>,
    activities: List<ActivityEntity>,
    events: List<EventEntity>,
    notices: List<NoticeEntity>,
    volunteers: List<VolunteerEntity>,
    appSettings: List<AppSettingEntity> = emptyList(),
    onToggleLanguage: () -> Unit,
    onOpenEmergencyRequest: () -> Unit,
    onOpenFindDonors: () -> Unit,
    onOpenBecomeDonor: () -> Unit,
    onOpenActivities: () -> Unit,
    onOpenVolunteers: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenNotices: () -> Unit,
    onOpenContributions: () -> Unit,
    onOpenRequestDetail: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val settingsMap = appSettings.associate { it.key to it.value }
    val latestVersionCode = settingsMap[SecurityConfig.KEY_LATEST_VERSION_CODE]?.toIntOrNull() ?: 0
    val updateUrl = settingsMap[SecurityConfig.KEY_UPDATE_URL].orEmpty()
    val updateMessage = settingsMap[SecurityConfig.KEY_UPDATE_MESSAGE].orEmpty()
    val showUpdateBanner = latestVersionCode > BuildConfig.VERSION_CODE &&
        (updateUrl.startsWith("https://") || updateUrl.startsWith("http://"))

    val activeRequests = requests.filter {
        val st = RequestStatus.fromNameSafe(it.status)
        !st.isTerminal()
    }
    val emergencyRequests = activeRequests.filter { it.emergencyPriority == "CRITICAL" || it.emergencyPriority == "HIGH" }
    val availableDonorsCount = donors.count { it.availability == DonorAvailability.AVAILABLE.name }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Brand Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(CrimsonLogo, CrimsonDeep))
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            RaktBondhuLogo(size = 46.dp)
                            Column {
                                Text(
                                    text = tr(lang, "রক্তবন্ধু", "Rakto Bandhu"),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr(
                                        lang,
                                        "স্বাগতম, ${currentUser.fullName}",
                                        "Welcome, ${currentUser.fullName}"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        LanguageToggleChip(onToggle = onToggleLanguage)
                    }

                    // Real database counters (starts at 0 — no fake stats)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HeroStatPill(
                            value = availableDonorsCount.toString(),
                            label = tr(lang, "উপলব্ধ দাতা", "Available Donors"),
                            modifier = Modifier.weight(1f)
                        )
                        HeroStatPill(
                            value = activeRequests.size.toString(),
                            label = tr(lang, "সক্রিয় অনুরোধ", "Active Requests"),
                            modifier = Modifier.weight(1f)
                        )
                        HeroStatPill(
                            value = volunteers.count { it.status == "APPROVED" }.toString(),
                            label = tr(lang, "স্বেচ্ছাসেবক", "Volunteers"),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (showUpdateBanner) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = semantic.infoBg,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = semantic.info,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(lang, "নতুন আপডেট এসেছে!", "New Update Available!"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = updateMessage.ifBlank {
                                    tr(lang, "সর্বশেষ ফিচার পেতে অ্যাপটি আপডেট করুন।", "Update Rakto Bandhu for the latest improvements.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { openUrl(context, updateUrl) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(tr(lang, "আপডেট", "Update"))
                        }
                    }
                }
            }
        }

        // Emergency CTA Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenEmergencyRequest)
                    .testTag("home_emergency_request_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Emergency,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(lang, "জরুরি রক্তের অনুরোধ করুন", "Request Emergency Blood"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = tr(
                                lang,
                                "রোগীর তথ্য ও হাসপাতাল উল্লেখ করে দ্রুত রক্ত খুঁজুন",
                                "Post patient and hospital details to alert donors"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Primary Quick Actions Grid (2 columns)
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                SectionHeader(title = tr(lang, "দ্রুত সেবা", "Quick Actions"))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        title = tr(lang, "রক্তদাতা খুঁজুন", "Find Donors"),
                        subtitle = tr(lang, "গ্রুপ ও জেলায় সার্চ", "Search by group & area"),
                        icon = Icons.Outlined.Search,
                        accent = CrimsonPrimary,
                        onClick = onOpenFindDonors,
                        tag = "quick_find_donors",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = tr(lang, "রক্তদাতা হোন", "Become a Donor"),
                        subtitle = tr(lang, "নিজেকে নিবন্ধন করুন", "Register as donor"),
                        icon = Icons.Outlined.FavoriteBorder,
                        accent = AvailableGreen,
                        onClick = onOpenBecomeDonor,
                        tag = "quick_become_donor",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        title = tr(lang, "মানবিক কার্যক্রম", "Activities"),
                        subtitle = tr(lang, "${activities.size}টি কার্যক্রম", "${activities.size} listed"),
                        icon = Icons.Outlined.VolunteerActivism,
                        accent = InfoBlue,
                        onClick = onOpenActivities,
                        tag = "quick_activities",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = tr(lang, "স্বেচ্ছাসেবক", "Volunteers"),
                        subtitle = tr(lang, "দলে যোগ দিন", "Join the team"),
                        icon = Icons.Outlined.Groups,
                        accent = PendingAmber,
                        onClick = onOpenVolunteers,
                        tag = "quick_volunteers",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        title = tr(lang, "ইভেন্ট", "Events"),
                        subtitle = tr(lang, "${events.size}টি ইভেন্ট", "${events.size} events"),
                        icon = Icons.Outlined.Event,
                        accent = CrimsonDeep,
                        onClick = onOpenEvents,
                        tag = "quick_events",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = tr(lang, "অনুদান ও স্বচ্ছতা", "Contributions"),
                        subtitle = tr(lang, "আর্থিক স্বচ্ছতা", "Financial transparency"),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accent = AvailableGreen,
                        onClick = onOpenContributions,
                        tag = "quick_contributions",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Emergency Blood Requests Section
        item {
            SectionHeader(
                title = tr(lang, "জরুরি রক্তের অনুরোধ", "Emergency Blood Requests"),
                actionLabel = tr(lang, "সব দেখুন", "View all"),
                onAction = onOpenFindDonors,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (emergencyRequests.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Bloodtype,
                    title = tr(lang, "কোনো সক্রিয় জরুরি অনুরোধ নেই", "No active emergency requests"),
                    subtitle = tr(
                        lang,
                        "নতুন রক্তের অনুরোধ প্রকাশ করলে তা এখানে তাৎক্ষণিক দেখা যাবে।",
                        "New blood requests will appear here immediately when posted."
                    ),
                    actionLabel = tr(lang, "অনুরোধ পোস্ট করুন", "Post Request"),
                    onAction = onOpenEmergencyRequest,
                    actionTag = "home_post_request_empty",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(emergencyRequests.take(3), key = { it.id }) { req ->
                RaktBondhuCard(
                    onClick = { onOpenRequestDetail(req.id) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BloodGroupBadge(bloodGroup = req.bloodGroup)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.patientName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${req.hospitalName} • ${req.district.substringBefore(" (")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val semantic = LocalSemanticColors.current
                        StatusPill(
                            label = EmergencyPriority.fromNameSafe(req.emergencyPriority).label(lang.isBangla),
                            textColor = semantic.danger,
                            backgroundColor = semantic.dangerBg
                        )
                    }
                }
            }
        }

        // Important Notices Preview
        item {
            SectionHeader(
                title = tr(lang, "গুরুত্বপূর্ণ নোটিশ", "Important Notices"),
                actionLabel = tr(lang, "সব দেখুন", "View all"),
                onAction = onOpenNotices,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        if (notices.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Campaign,
                    title = tr(lang, "কোনো নোটিশ প্রকাশিত হয়নি", "No notices published yet"),
                    subtitle = tr(
                        lang,
                        "অ্যাডমিনরা গুরুত্বপূর্ণ ঘোষণা প্রকাশ করলে এখানে দেখা যাবে।",
                        "Official announcements published by admins will show here."
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(notices.take(2), key = { it.id }) { notice ->
                RaktBondhuCard(
                    onClick = onOpenNotices,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (notice.isImportant) Icons.Outlined.PriorityHigh else Icons.Outlined.Campaign,
                            contentDescription = null,
                            tint = if (notice.isImportant) EmergencyRed else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = notice.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = notice.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhite.copy(alpha = 0.16f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = PureWhite,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.12f))
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
