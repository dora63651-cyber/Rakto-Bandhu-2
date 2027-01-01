package com.example.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
internal fun AdminOverviewTab(
    users: List<UserEntity>,
    donors: List<BloodDonorEntity>,
    requests: List<BloodRequestEntity>,
    donationHistory: List<DonationHistoryEntity>,
    volunteers: List<VolunteerEntity>,
    activities: List<ActivityEntity>,
    events: List<EventEntity>,
    notices: List<NoticeEntity>,
    contributions: List<ContributionEntity>,
    onJumpToTab: (Int) -> Unit,
    onOpenAnnouncement: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantic = LocalSemanticColors.current

    val pendingDonations = remember(donationHistory) { donationHistory.count { !it.isVerified } }
    val pendingVolunteers = remember(volunteers) { volunteers.count { it.status == VolunteerStatus.PENDING.name } }
    val pendingContributions = remember(contributions) { contributions.count { it.verificationStatus == ContributionStatus.PENDING.name } }
    val activeRequests = remember(requests) {
        requests.count {
            it.status != RequestStatus.COMPLETED.name && it.status != RequestStatus.CANCELLED.name
        }
    }
    val verifiedTotal = remember(contributions) {
        contributions.filter { it.verificationStatus == ContributionStatus.VERIFIED.name }.sumOf { it.amountBdt }
    }
    val pendingTotal = remember(contributions) {
        contributions.filter { it.verificationStatus == ContributionStatus.PENDING.name }.sumOf { it.amountBdt }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            RaktBondhuCard {
                Text(
                    tr(lang, "রিয়েল-টাইম সারাংশ", "Live Summary"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricMiniBox(tr(lang, "ব্যবহারকারী", "Users"), users.size.toString(), Modifier.weight(1f))
                    MetricMiniBox(tr(lang, "দাতা", "Donors"), donors.size.toString(), Modifier.weight(1f))
                    MetricMiniBox(tr(lang, "চলমান অনুরোধ", "Active Req."), activeRequests.toString(), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricMiniBox(tr(lang, "স্বেচ্ছাসেবক", "Volunteers"), volunteers.size.toString(), Modifier.weight(1f))
                    MetricMiniBox(tr(lang, "কার্যক্রম", "Activities"), (activities.size + events.size).toString(), Modifier.weight(1f))
                    MetricMiniBox(tr(lang, "নোটিশ", "Notices"), notices.size.toString(), Modifier.weight(1f))
                }
            }
        }

        item {
            SectionHeader(title = tr(lang, "যাচাইয়ের অপেক্ষায়", "Pending Actions"))
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PendingActionRow(
                    icon = Icons.Outlined.Verified,
                    title = tr(lang, "রক্তদান যাচাই", "Donation Verifications"),
                    count = pendingDonations,
                    accent = semantic.warning,
                    accentBg = semantic.warningBg,
                    onClick = { onJumpToTab(2) }
                )
                PendingActionRow(
                    icon = Icons.Outlined.Groups,
                    title = tr(lang, "স্বেচ্ছাসেবক অনুমোদন", "Volunteer Approvals"),
                    count = pendingVolunteers,
                    accent = semantic.info,
                    accentBg = semantic.infoBg,
                    onClick = { onJumpToTab(3) }
                )
                PendingActionRow(
                    icon = Icons.Outlined.Payments,
                    title = tr(lang, "অনুদান যাচাই", "Contribution Reviews"),
                    count = pendingContributions,
                    accent = semantic.success,
                    accentBg = semantic.successBg,
                    onClick = { onJumpToTab(4) }
                )
            }
        }

        item {
            RaktBondhuCard {
                Text(
                    tr(lang, "আর্থিক স্বচ্ছতা সারসংক্ষেপ", "Financial Snapshot"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FinanceMiniBox(
                        label = tr(lang, "যাচাইকৃত", "Verified"),
                        amount = "৳${"%.0f".format(verifiedTotal)}",
                        fg = semantic.success,
                        bg = semantic.successBg,
                        modifier = Modifier.weight(1f)
                    )
                    FinanceMiniBox(
                        label = tr(lang, "অপেক্ষমান", "Pending"),
                        amount = "৳${"%.0f".format(pendingTotal)}",
                        fg = semantic.warning,
                        bg = semantic.warningBg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Button(
                onClick = onOpenAnnouncement,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("admin_send_announcement_btn")
            ) {
                Icon(Icons.Outlined.Campaign, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(tr(lang, "সবার কাছে ঘোষণা পাঠান", "Broadcast Announcement"))
            }
        }
    }
}

@Composable
internal fun AdminUsersTab(
    users: List<UserEntity>,
    onToggleSuspend: (UserEntity) -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }

    val filtered = remember(users, query, filter) {
        users.filter { u ->
            val matchesFilter = when (filter) {
                "ACTIVE" -> !u.isSuspended
                "SUSPENDED" -> u.isSuspended
                "ADMIN" -> SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(u.role), u.uid)
                else -> true
            }
            val q = query.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                u.fullName.lowercase().contains(q) ||
                u.phone.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.bloodGroup.lowercase().contains(q) ||
                u.district.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text(tr(lang, "নাম, ফোন, ইমেইল বা গ্রুপ খুঁজুন", "Search name, phone, email, blood group")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_users_search")
            )
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "ALL" to tr(lang, "সব (${users.size})", "All (${users.size})"),
                    "ACTIVE" to tr(lang, "সক্রিয়", "Active"),
                    "SUSPENDED" to tr(lang, "স্থগিত", "Suspended"),
                    "ADMIN" to tr(lang, "অ্যাডমিন", "Admins")
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.PeopleOutline,
                    title = tr(lang, "কোনো ব্যবহারকারী পাওয়া যায়নি", "No matching users"),
                    subtitle = tr(lang, "সার্চ বা ফিল্টার পরিবর্তন করে আবার চেষ্টা করুন।", "Try adjusting your search or filter.")
                )
            }
        } else {
            items(filtered, key = { "adm_u_${it.uid}" }) { u ->
                val isOwner = SecurityConfig.isSuperAdmin(u.uid)
                val role = if (isOwner) UserRole.SUPER_ADMIN else UserRole.fromNameSafe(u.role)
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BloodGroupBadge(bloodGroup = u.bloodGroup.ifBlank { "?" }, size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${u.phone} • ${u.district.substringBefore(" (")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                u.uid,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("UID", u.uid))
                            Toast.makeText(context, tr(lang, "UID কপি হয়েছে", "UID copied"), Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = tr(lang, "UID কপি", "Copy UID"), modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                label = role.label(lang.isBangla),
                                textColor = if (role == UserRole.USER) semantic.success else semantic.info,
                                backgroundColor = if (role == UserRole.USER) semantic.successBg else semantic.infoBg
                            )
                            if (u.isSuspended) {
                                StatusPill(
                                    label = tr(lang, "স্থগিত", "Suspended"),
                                    textColor = semantic.danger,
                                    backgroundColor = semantic.dangerBg
                                )
                            }
                        }
                        if (!isOwner) {
                            OutlinedButton(
                                onClick = { onToggleSuspend(u) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    if (u.isSuspended) tr(lang, "সক্রিয় করুন", "Restore") else tr(lang, "স্থগিত করুন", "Suspend"),
                                    color = if (u.isSuspended) semantic.success else semantic.danger
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminBloodTab(
    donors: List<BloodDonorEntity>,
    requests: List<BloodRequestEntity>,
    donationHistory: List<DonationHistoryEntity>,
    onDeleteDonor: (BloodDonorEntity) -> Unit,
    onUpdateRequestStatus: (String, RequestStatus) -> Unit,
    onDeleteRequest: (BloodRequestEntity) -> Unit,
    onVerifyDonation: (String, Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantic = LocalSemanticColors.current
    var subTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text(tr(lang, "অনুরোধ (${requests.size})", "Requests (${requests.size})")) })
                FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text(tr(lang, "দাতা (${donors.size})", "Donors (${donors.size})")) })
                FilterChip(selected = subTab == 2, onClick = { subTab = 2 }, label = { Text(tr(lang, "যাচাই (${donationHistory.size})", "Verify (${donationHistory.size})")) })
            }
        }

        if (subTab != 2) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text(tr(lang, "নাম, গ্রুপ বা জেলা খুঁজুন", "Search name, group, or district")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        when (subTab) {
            0 -> {
                val filteredReq = requests.filter { r ->
                    val q = search.trim().lowercase()
                    q.isBlank() || r.patientName.lowercase().contains(q) || r.bloodGroup.lowercase().contains(q) || r.hospitalName.lowercase().contains(q) || r.district.lowercase().contains(q)
                }
                if (filteredReq.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Bloodtype,
                            title = tr(lang, "কোনো অনুরোধ নেই", "No blood requests"),
                            subtitle = tr(lang, "বর্তমানে কোনো রক্তের অনুরোধ পাওয়া যায়নি।", "No requests match this filter.")
                        )
                    }
                } else {
                    items(filteredReq, key = { "adm_r_${it.id}" }) { r ->
                        var menuExpanded by remember { mutableStateOf(false) }
                        val st = RequestStatus.fromNameSafe(r.status)
                        RaktBondhuCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BloodGroupBadge(bloodGroup = r.bloodGroup, size = 44.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.patientName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        "${r.hospitalName} • ${r.unitsFulfilled}/${r.unitsNeeded} ${tr(lang, "ব্যাগ", "units")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteRequest(r) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = tr(lang, "মুছুন", "Delete"), tint = semantic.danger)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                StatusPill(
                                    label = st.label(lang.isBangla),
                                    textColor = if (st == RequestStatus.COMPLETED) semantic.success else semantic.warning,
                                    backgroundColor = if (st == RequestStatus.COMPLETED) semantic.successBg else semantic.warningBg
                                )
                                Box {
                                    OutlinedButton(onClick = { menuExpanded = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(tr(lang, "অবস্থা বদলান", "Set Status"))
                                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                                    }
                                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                        RequestStatus.entries.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(option.label(lang.isBangla)) },
                                                onClick = {
                                                    onUpdateRequestStatus(r.id, option)
                                                    menuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                val filteredDon = donors.filter { d ->
                    val q = search.trim().lowercase()
                    q.isBlank() || d.name.lowercase().contains(q) || d.bloodGroup.lowercase().contains(q) || d.district.lowercase().contains(q) || d.upazila.lowercase().contains(q)
                }
                if (filteredDon.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.VolunteerActivism,
                            title = tr(lang, "কোনো দাতা নেই", "No donors found"),
                            subtitle = tr(lang, "বর্তমানে কোনো রক্তদাতা পাওয়া যায়নি।", "No donors match this filter.")
                        )
                    }
                } else {
                    items(filteredDon, key = { "adm_d_${it.id}" }) { d ->
                        val avail = DonorAvailability.fromNameSafe(d.availability)
                        RaktBondhuCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BloodGroupBadge(bloodGroup = d.bloodGroup, size = 44.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(d.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${d.district.substringBefore(" (")} • ${d.upazila}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusPill(
                                        label = avail.label(lang.isBangla),
                                        textColor = if (avail == DonorAvailability.AVAILABLE) semantic.success else semantic.neutral,
                                        backgroundColor = if (avail == DonorAvailability.AVAILABLE) semantic.successBg else semantic.neutralBg
                                    )
                                }
                                IconButton(onClick = { onDeleteDonor(d) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = tr(lang, "মুছুন", "Delete"), tint = semantic.danger)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (donationHistory.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Verified,
                            title = tr(lang, "কোনো রক্তদান রেকর্ড নেই", "No donation records"),
                            subtitle = tr(lang, "যাচাই করার মতো এখনো কোনো রেকর্ড নেই।", "Completed donations will appear here for verification.")
                        )
                    }
                } else {
                    items(donationHistory, key = { "adm_h_${it.id}" }) { h ->
                        RaktBondhuCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${h.donorName} (${h.bloodGroup})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${h.hospitalOrLocation} • ${h.donationDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusPill(
                                        label = if (h.isVerified) tr(lang, "যাচাইকৃত", "Verified") else tr(lang, "অপেক্ষমান", "Pending"),
                                        textColor = if (h.isVerified) semantic.success else semantic.warning,
                                        backgroundColor = if (h.isVerified) semantic.successBg else semantic.warningBg
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onVerifyDonation(h.id, !h.isVerified) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (h.isVerified) tr(lang, "বাতিল", "Unverify") else tr(lang, "যাচাই", "Verify"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminVolunteersTab(
    volunteers: List<VolunteerEntity>,
    onUpdateVolunteerStatus: (String, VolunteerStatus) -> Unit,
    onAssignVolunteer: (String, String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantic = LocalSemanticColors.current
    var filter by remember { mutableStateOf("ALL") }
    var assignTarget by remember { mutableStateOf<VolunteerEntity?>(null) }

    val filtered = volunteers.filter { filter == "ALL" || it.status == filter }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf(
                    "ALL" to tr(lang, "সব (${volunteers.size})", "All (${volunteers.size})"),
                    VolunteerStatus.PENDING.name to tr(lang, "অপেক্ষমান", "Pending"),
                    VolunteerStatus.APPROVED.name to tr(lang, "অনুমোদিত", "Approved"),
                    VolunteerStatus.SUSPENDED.name to tr(lang, "স্থগিত", "Suspended")
                ).forEach { (k, label) ->
                    FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(label) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Groups,
                    title = tr(lang, "কোনো স্বেচ্ছাসেবক নেই", "No volunteers here"),
                    subtitle = tr(lang, "এই ফিল্টারে কোনো স্বেচ্ছাসেবক পাওয়া যায়নি।", "No volunteer records match this filter.")
                )
            }
        } else {
            items(filtered, key = { "adm_v_${it.id}" }) { v ->
                val st = VolunteerStatus.fromNameSafe(v.status)
                val (fg, bg) = when (st) {
                    VolunteerStatus.APPROVED -> semantic.success to semantic.successBg
                    VolunteerStatus.PENDING -> semantic.warning to semantic.warningBg
                    VolunteerStatus.SUSPENDED -> semantic.danger to semantic.dangerBg
                }
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(v.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("${v.district.substringBefore(" (")} • ${v.skills}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (v.assignedActivities.isNotBlank()) {
                                Text(tr(lang, "দায়িত্ব: ${v.assignedActivities}", "Assigned: ${v.assignedActivities}"), style = MaterialTheme.typography.labelSmall, color = semantic.info)
                            }
                        }
                        StatusPill(label = st.label(lang.isBangla), textColor = fg, backgroundColor = bg)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onUpdateVolunteerStatus(v.id, VolunteerStatus.APPROVED) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(tr(lang, "অনুমোদন", "Approve"), maxLines = 1)
                        }
                        OutlinedButton(onClick = { assignTarget = v }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(tr(lang, "দায়িত্ব", "Assign"), maxLines = 1)
                        }
                        OutlinedButton(onClick = { onUpdateVolunteerStatus(v.id, VolunteerStatus.SUSPENDED) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(tr(lang, "স্থগিত", "Suspend"), color = semantic.danger, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    assignTarget?.let { target ->
        var task by remember(target.id) { mutableStateOf(target.assignedActivities) }
        AlertDialog(
            onDismissRequest = { assignTarget = null },
            title = { Text(tr(lang, "দায়িত্ব নির্ধারণ", "Assign Activity")) },
            text = {
                OutlinedTextField(
                    value = task,
                    onValueChange = { task = it },
                    label = { Text(tr(lang, "কার্যক্রম বা দায়িত্ব", "Activity / task")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (task.isNotBlank()) {
                        onAssignVolunteer(target.id, task.trim())
                        assignTarget = null
                    }
                }) { Text(tr(lang, "সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { assignTarget = null }) { Text(tr(lang, "বাতিল", "Cancel")) } }
        )
    }
}

@Composable
internal fun AdminFinanceTab(
    contributions: List<ContributionEntity>,
    appSettings: List<AppSettingEntity> = emptyList(),
    onSaveDonationNumbers: (
        bkashNumber: String,
        bkashType: String,
        nagadNumber: String,
        nagadType: String,
        rocketNumber: String,
        note: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateStatus: (String, ContributionStatus) -> Unit,
    onConfirmReject: (ContributionEntity) -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantic = LocalSemanticColors.current
    var filter by remember { mutableStateOf("ALL") }
    var showEditNumbersDialog by remember { mutableStateOf(false) }

    val settingsMap = remember(appSettings) { appSettings.associate { it.key to it.value } }
    val bkashNumber = settingsMap[SecurityConfig.KEY_DONATION_BKASH_NUMBER].orEmpty()
    val bkashType = settingsMap[SecurityConfig.KEY_DONATION_BKASH_TYPE].orEmpty().ifBlank { "Personal" }
    val nagadNumber = settingsMap[SecurityConfig.KEY_DONATION_NAGAD_NUMBER].orEmpty()
    val nagadType = settingsMap[SecurityConfig.KEY_DONATION_NAGAD_TYPE].orEmpty().ifBlank { "Personal" }
    val rocketNumber = settingsMap[SecurityConfig.KEY_DONATION_ROCKET_NUMBER].orEmpty()
    val donationNote = settingsMap[SecurityConfig.KEY_DONATION_NOTE].orEmpty()

    val verifiedTotal = remember(contributions) { contributions.filter { it.verificationStatus == ContributionStatus.VERIFIED.name }.sumOf { it.amountBdt } }
    val pendingTotal = remember(contributions) { contributions.filter { it.verificationStatus == ContributionStatus.PENDING.name }.sumOf { it.amountBdt } }
    val rejectedTotal = remember(contributions) { contributions.filter { it.verificationStatus == ContributionStatus.REJECTED.name }.sumOf { it.amountBdt } }

    val filtered = contributions.filter { filter == "ALL" || it.verificationStatus == filter }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            RaktBondhuCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr(lang, "বিকাশ / নগদ অনুদান নম্বর", "bKash / Nagad Numbers"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Icon(Icons.Outlined.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    if (bkashNumber.isNotBlank()) "${tr(lang, "বিকাশ", "bKash")} ($bkashType): $bkashNumber"
                    else tr(lang, "বিকাশ: যুক্ত করা হয়নি", "bKash: Not set"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    if (nagadNumber.isNotBlank()) "${tr(lang, "নগদ", "Nagad")} ($nagadType): $nagadNumber"
                    else tr(lang, "নগদ: যুক্ত করা হয়নি", "Nagad: Not set"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (rocketNumber.isNotBlank()) {
                    Text(
                        "${tr(lang, "রকেট", "Rocket")}: $rocketNumber",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { showEditNumbersDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_edit_donation_numbers_btn")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(lang, "অনুদান নম্বর যুক্ত / সম্পাদনা করুন", "Add / Edit Payment Numbers"))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FinanceMiniBox(tr(lang, "যাচাইকৃত", "Verified"), "৳${"%.0f".format(verifiedTotal)}", semantic.success, semantic.successBg, Modifier.weight(1f))
                FinanceMiniBox(tr(lang, "অপেক্ষমান", "Pending"), "৳${"%.0f".format(pendingTotal)}", semantic.warning, semantic.warningBg, Modifier.weight(1f))
                FinanceMiniBox(tr(lang, "প্রত্যাখ্যাত", "Rejected"), "৳${"%.0f".format(rejectedTotal)}", semantic.danger, semantic.dangerBg, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf(
                    "ALL" to tr(lang, "সব", "All"),
                    ContributionStatus.PENDING.name to tr(lang, "অপেক্ষমান", "Pending"),
                    ContributionStatus.VERIFIED.name to tr(lang, "যাচাইকৃত", "Verified"),
                    ContributionStatus.REJECTED.name to tr(lang, "প্রত্যাখ্যাত", "Rejected")
                ).forEach { (k, label) ->
                    FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(label) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Payments,
                    title = tr(lang, "কোনো অনুদান রেকর্ড নেই", "No contributions"),
                    subtitle = tr(lang, "এই ফিল্টারে কোনো অনুদানের তথ্য নেই।", "No contribution records match this filter.")
                )
            }
        } else {
            items(filtered, key = { "adm_c_${it.id}" }) { c ->
                val st = ContributionStatus.fromNameSafe(c.verificationStatus)
                val (fg, bg) = when (st) {
                    ContributionStatus.VERIFIED -> semantic.success to semantic.successBg
                    ContributionStatus.PENDING -> semantic.warning to semantic.warningBg
                    ContributionStatus.REJECTED -> semantic.danger to semantic.dangerBg
                }
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.contributorName} — ৳${"%.0f".format(c.amountBdt)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("Ref: ${c.paymentReference} • ${c.purpose}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(label = st.label(lang.isBangla), textColor = fg, backgroundColor = bg)
                    }
                    if (st == ContributionStatus.PENDING) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(onClick = { onUpdateStatus(c.id, ContributionStatus.VERIFIED) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text(tr(lang, "যাচাই করুন", "Verify"))
                            }
                            OutlinedButton(onClick = { onConfirmReject(c) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text(tr(lang, "প্রত্যাখ্যান", "Reject"), color = semantic.danger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditNumbersDialog) {
        var bkash by remember { mutableStateOf(bkashNumber) }
        var bkType by remember { mutableStateOf(bkashType) }
        var nagad by remember { mutableStateOf(nagadNumber) }
        var ngType by remember { mutableStateOf(nagadType) }
        var rocket by remember { mutableStateOf(rocketNumber) }
        var note by remember { mutableStateOf(donationNote) }
        val accountTypes = listOf("Personal", "Agent", "Merchant")

        AlertDialog(
            onDismissRequest = { showEditNumbersDialog = false },
            title = { Text(tr(lang, "অনুদান নম্বর সেটিংস", "Donation Payment Numbers")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bkash,
                        onValueChange = { bkash = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                        label = { Text(tr(lang, "বিকাশ নম্বর", "bKash number")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownPickerField(
                        label = tr(lang, "বিকাশ অ্যাকাউন্ট ধরন", "bKash account type"),
                        selectedValue = bkType,
                        options = accountTypes,
                        onOptionSelected = { bkType = it }
                    )
                    OutlinedTextField(
                        value = nagad,
                        onValueChange = { nagad = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                        label = { Text(tr(lang, "নগদ নম্বর", "Nagad number")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownPickerField(
                        label = tr(lang, "নগদ অ্যাকাউন্ট ধরন", "Nagad account type"),
                        selectedValue = ngType,
                        options = accountTypes,
                        onOptionSelected = { ngType = it }
                    )
                    OutlinedTextField(
                        value = rocket,
                        onValueChange = { rocket = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                        label = { Text(tr(lang, "রকেট নম্বর (ঐচ্ছিক)", "Rocket number (optional)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(200) },
                        label = { Text(tr(lang, "নির্দেশনা/নোট (ঐচ্ছিক)", "Note (optional)")) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveDonationNumbers(bkash, bkType, nagad, ngType, rocket, note)
                    showEditNumbersDialog = false
                }) {
                    Text(tr(lang, "সংরক্ষণ করুন", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNumbersDialog = false }) {
                    Text(tr(lang, "বাতিল", "Cancel"))
                }
            }
        )
    }
}

@Composable
internal fun AdminContentTab(
    notices: List<NoticeEntity>,
    activities: List<ActivityEntity>,
    events: List<EventEntity>,
    onOpenNewNotice: () -> Unit,
    onDeleteNotice: (NoticeEntity) -> Unit,
    onDeleteActivity: (ActivityEntity) -> Unit,
    onDeleteEvent: (EventEntity) -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantic = LocalSemanticColors.current
    var subTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text(tr(lang, "নোটিশ (${notices.size})", "Notices (${notices.size})")) })
                FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text(tr(lang, "কার্যক্রম (${activities.size})", "Activities (${activities.size})")) })
                FilterChip(selected = subTab == 2, onClick = { subTab = 2 }, label = { Text(tr(lang, "ইভেন্ট (${events.size})", "Events (${events.size})")) })
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Button(onClick = onOpenNewNotice, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(lang, "নতুন নোটিশ প্রকাশ করুন", "Publish Notice"))
                    }
                }
                items(notices, key = { "adm_n_${it.id}" }) { n ->
                    RaktBondhuCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onDeleteNotice(n) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = tr(lang, "মুছুন", "Delete"), tint = semantic.danger)
                            }
                        }
                    }
                }
            }
            1 -> {
                items(activities, key = { "adm_a_${it.id}" }) { a ->
                    RaktBondhuCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(a.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${a.location} • ${a.dateTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteActivity(a) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = tr(lang, "মুছুন", "Delete"), tint = semantic.danger)
                            }
                        }
                    }
                }
            }
            2 -> {
                items(events, key = { "adm_e_${it.id}" }) { e ->
                    RaktBondhuCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${e.location} • ${e.dateTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteEvent(e) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = tr(lang, "মুছুন", "Delete"), tint = semantic.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    count: Int,
    accent: Color,
    accentBg: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent)
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), modifier = Modifier.weight(1f))
            StatusPill(label = count.toString(), textColor = accent, backgroundColor = accentBg)
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FinanceMiniBox(label: String, amount: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = bg, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)) {
            Text(amount, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = fg, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
internal fun MetricMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
