package com.example.volunteers

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BangladeshLocations
import com.example.data.UserEntity
import com.example.data.VolunteerEntity
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun VolunteersContent(
    currentUser: UserEntity,
    isAdmin: Boolean,
    volunteers: List<VolunteerEntity>,
    onRegister: (VolunteerEntity) -> Unit,
    onUpdateStatus: (String, VolunteerStatus) -> Unit,
    onAssign: (String, String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var showForm by remember { mutableStateOf(false) }
    var assignTarget by remember { mutableStateOf<VolunteerEntity?>(null) }

    val myVolunteer = volunteers.firstOrNull { it.userId == currentUser.uid }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Button(
                onClick = { showForm = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("volunteer_register_btn")
            ) {
                Text(
                    if (myVolunteer == null) tr(lang, "স্বেচ্ছাসেবক হিসেবে আবেদন করুন", "Apply as a Volunteer")
                    else tr(lang, "আমার স্বেচ্ছাসেবক প্রোফাইল আপডেট করুন", "Update My Volunteer Profile"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        if (volunteers.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Groups,
                    title = tr(lang, "কোনো স্বেচ্ছাসেবক নিবন্ধিত নেই", "No volunteers registered yet"),
                    subtitle = tr(
                        lang,
                        "দক্ষতা ও এলাকা উল্লেখ করে স্বেচ্ছাসেবক হিসেবে যোগ দিন।",
                        "Join as a volunteer with your skills, interests, and location."
                    )
                )
            }
        } else {
            items(volunteers, key = { it.id }) { v ->
                val st = VolunteerStatus.fromNameSafe(v.status)
                val semantic = LocalSemanticColors.current
                val (fg, bg) = when (st) {
                    VolunteerStatus.APPROVED -> semantic.success to semantic.successBg
                    VolunteerStatus.PENDING -> semantic.warning to semantic.warningBg
                    VolunteerStatus.SUSPENDED -> semantic.danger to semantic.dangerBg
                }
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(v.fullName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${v.district.substringBefore(" (")} • ${v.upazila}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(label = st.label(lang.isBangla), textColor = fg, backgroundColor = bg)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(tr(lang, "দক্ষতা: ${v.skills}", "Skills: ${v.skills}"), style = MaterialTheme.typography.bodySmall)
                    if (v.assignedActivities.isNotBlank()) {
                        Text(tr(lang, "দায়িত্ব: ${v.assignedActivities}", "Assigned: ${v.assignedActivities}"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (isAdmin) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onUpdateStatus(v.id, VolunteerStatus.APPROVED) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text(tr(lang, "অনুমোদন", "Approve")) }
                            OutlinedButton(
                                onClick = { assignTarget = v },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text(tr(lang, "দায়িত্ব", "Assign")) }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        var skills by remember { mutableStateOf(myVolunteer?.skills.orEmpty()) }
        var interests by remember { mutableStateOf(myVolunteer?.interests.orEmpty()) }
        var district by remember { mutableStateOf(myVolunteer?.district?.ifBlank { currentUser.district } ?: currentUser.district.ifBlank { BangladeshLocations.districts.first() }) }
        var upazila by remember { mutableStateOf(myVolunteer?.upazila ?: currentUser.upazila) }
        var availability by remember { mutableStateOf(myVolunteer?.availability ?: DonorAvailability.AVAILABLE.name) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(tr(lang, "স্বেচ্ছাসেবক নিবন্ধন", "Volunteer Registration")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { Text(tr(lang, "দক্ষতা *", "Skills *")) }, singleLine = true)
                    OutlinedTextField(value = interests, onValueChange = { interests = it }, label = { Text(tr(lang, "আগ্রহের ক্ষেত্র", "Interests")) }, singleLine = true)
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
                    if (skills.isNotBlank()) {
                        onRegister(
                            VolunteerEntity(
                                userId = currentUser.uid,
                                fullName = currentUser.fullName,
                                phone = currentUser.phone,
                                district = district,
                                upazila = upazila,
                                skills = skills.trim(),
                                interests = interests.trim(),
                                availability = availability
                            )
                        )
                        showForm = false
                    }
                }) { Text(tr(lang, "জমা দিন", "Submit")) }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }

    assignTarget?.let { v ->
        var text by remember { mutableStateOf(v.assignedActivities) }
        AlertDialog(
            onDismissRequest = { assignTarget = null },
            title = { Text(tr(lang, "দায়িত্ব নির্ধারণ", "Assign Activity")) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(tr(lang, "কার্যক্রমের নাম / দায়িত্ব", "Activity / assignment")) }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onAssign(v.id, text.trim())
                    assignTarget = null
                }) { Text(tr(lang, "সংরক্ষণ", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { assignTarget = null }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}
