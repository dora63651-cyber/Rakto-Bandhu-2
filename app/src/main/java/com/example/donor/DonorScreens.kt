package com.example.donor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BangladeshLocations
import com.example.data.BloodDonorEntity
import com.example.data.UserEntity
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.isValidPhone
import com.example.utils.maskPhone
import com.example.utils.openDialer
import com.example.utils.openSms

@Composable
fun FindDonorsContent(
    donors: List<BloodDonorEntity>,
    onGoToRegister: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var selectedGroup by remember { mutableStateOf("") }
    var selectedDistrict by remember { mutableStateOf("") }
    var selectedUpazila by remember { mutableStateOf("") }
    var selectedAvailability by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var consentDonor by remember { mutableStateOf<BloodDonorEntity?>(null) }

    val filtered = remember(donors, selectedGroup, selectedDistrict, selectedUpazila, selectedAvailability, searchText) {
        donors.filter { d ->
            (selectedGroup.isBlank() || d.bloodGroup == selectedGroup) &&
                (selectedDistrict.isBlank() || d.district == selectedDistrict) &&
                (selectedUpazila.isBlank() || d.upazila == selectedUpazila) &&
                (selectedAvailability.isBlank() || d.availability == selectedAvailability) &&
                (searchText.isBlank() || d.name.contains(searchText, ignoreCase = true) || d.address.contains(searchText, ignoreCase = true))
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            RaktBondhuCard(contentPadding = PaddingValues(14.dp)) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = { Text(tr(lang, "নাম বা এলাকা লিখে খুঁজুন", "Search by name or area")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("donor_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownPickerField(
                        label = tr(lang, "গ্রুপ", "Group"),
                        selectedValue = selectedGroup,
                        options = BloodGroup.entries.map { it.code },
                        onOptionSelected = { selectedGroup = it },
                        includeAllOption = tr(lang, "সব গ্রুপ", "All groups"),
                        modifier = Modifier.weight(1f)
                    )
                    DropdownPickerField(
                        label = tr(lang, "অবস্থা", "Status"),
                        selectedValue = selectedAvailability,
                        options = DonorAvailability.entries.map { it.name },
                        optionLabel = { DonorAvailability.fromNameSafe(it).label(lang.isBangla) },
                        onOptionSelected = { selectedAvailability = it },
                        includeAllOption = tr(lang, "সব অবস্থা", "All"),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownPickerField(
                        label = tr(lang, "জেলা", "District"),
                        selectedValue = selectedDistrict,
                        options = BangladeshLocations.districts,
                        onOptionSelected = {
                            selectedDistrict = it
                            selectedUpazila = ""
                        },
                        includeAllOption = tr(lang, "সব জেলা", "All districts"),
                        modifier = Modifier.weight(1f)
                    )
                    DropdownPickerField(
                        label = tr(lang, "উপজেলা", "Upazila"),
                        selectedValue = selectedUpazila,
                        options = if (selectedDistrict.isNotBlank()) BangladeshLocations.upazilasFor(selectedDistrict) else emptyList(),
                        onOptionSelected = { selectedUpazila = it },
                        includeAllOption = tr(lang, "সব এলাকা", "All areas"),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.SearchOff,
                    title = tr(lang, "কোনো রক্তদাতা পাওয়া যায়নি", "No blood donors found"),
                    subtitle = tr(
                        lang,
                        "এখনো কোনো দাতা নিবন্ধিত হয়নি বা আপনার ফিল্টারের সাথে মিলছে না।",
                        "No donors are registered yet or none match your selected filters."
                    ),
                    actionLabel = tr(lang, "রক্তদাতা হিসেবে নিবন্ধন করুন", "Register as Donor"),
                    onAction = onGoToRegister,
                    actionTag = "donor_empty_register_btn"
                )
            }
        } else {
            items(filtered, key = { it.id }) { donor ->
                val avail = DonorAvailability.fromNameSafe(donor.availability)
                val semantic = LocalSemanticColors.current
                val (pillFg, pillBg) = when (avail) {
                    DonorAvailability.AVAILABLE -> semantic.success to semantic.successBg
                    DonorAvailability.TEMPORARILY_UNAVAILABLE -> semantic.warning to semantic.warningBg
                    DonorAvailability.NOT_AVAILABLE -> semantic.neutral to semantic.neutralBg
                }
                RaktBondhuCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BloodGroupBadge(bloodGroup = donor.bloodGroup, size = 52.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(donor.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${donor.district.substringBefore(" (")} • ${donor.upazila}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (donor.shareLastDonation && donor.lastDonationDate.isNotBlank()) {
                                Text(
                                    tr(lang, "শেষ রক্তদান: ${donor.lastDonationDate}", "Last donated: ${donor.lastDonationDate}"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(label = avail.label(lang.isBangla), textColor = pillFg, backgroundColor = pillBg)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (donor.contactConsent) {
                                tr(lang, "যোগাযোগ: ${donor.phone}", "Contact: ${donor.phone}")
                            } else {
                                tr(lang, "নম্বর গোপন রাখা হয়েছে (${maskPhone(donor.phone)})", "Contact protected (${maskPhone(donor.phone)})")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = { consentDonor = donor },
                            shape = RoundedCornerShape(12.dp),
                            enabled = donor.contactConsent,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("donor_contact_btn")
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(lang, "যোগাযোগ", "Contact"))
                        }
                    }
                }
            }
        }
    }

    consentDonor?.let { donor ->
        AlertDialog(
            onDismissRequest = { consentDonor = null },
            title = { Text(tr(lang, "রক্তদাতার সাথে যোগাযোগ", "Contact Blood Donor")) },
            text = {
                Text(
                    tr(
                        lang,
                        "${donor.name} (${donor.bloodGroup}) যোগাযোগের অনুমতি দিয়েছেন। শুধুমাত্র জরুরি রক্তদানের প্রয়োজনে কল বা SMS করুন।",
                        "${donor.name} (${donor.bloodGroup}) consented to share contact details. Use strictly for blood donation coordination."
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    openDialer(context, donor.phone)
                    consentDonor = null
                }) {
                    Text(tr(lang, "কল করুন", "Call"))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    openSms(context, donor.phone, "Rakto Bandhu: Urgent ${donor.bloodGroup} blood request.")
                    consentDonor = null
                }) {
                    Text(tr(lang, "SMS পাঠান", "Send SMS"))
                }
            }
        )
    }
}

@Composable
fun DonorRegistrationContent(
    currentUser: UserEntity,
    existingDonor: BloodDonorEntity?,
    onSaveDonor: (BloodDonorEntity) -> Unit
) {
    val lang = LocalAppLanguage.current
    val scroll = rememberScrollState()

    var name by remember(existingDonor) { mutableStateOf(existingDonor?.name ?: currentUser.fullName) }
    var bloodGroup by remember(existingDonor) { mutableStateOf(existingDonor?.bloodGroup ?: currentUser.bloodGroup) }
    var phone by remember(existingDonor) { mutableStateOf(existingDonor?.phone ?: currentUser.phone) }
    var district by remember(existingDonor) {
        mutableStateOf(existingDonor?.district?.takeIf { it.isNotBlank() } ?: currentUser.district.ifBlank { BangladeshLocations.districts.first() })
    }
    var upazila by remember(existingDonor) {
        mutableStateOf(existingDonor?.upazila ?: currentUser.upazila)
    }
    var address by remember(existingDonor) { mutableStateOf(existingDonor?.address ?: currentUser.address) }
    var lastDonationDate by remember(existingDonor) { mutableStateOf(existingDonor?.lastDonationDate.orEmpty()) }
    var availability by remember(existingDonor) { mutableStateOf(existingDonor?.availability ?: DonorAvailability.AVAILABLE.name) }
    var shareLastDonation by remember(existingDonor) { mutableStateOf(existingDonor?.shareLastDonation ?: true) }
    var contactConsent by remember(existingDonor) { mutableStateOf(existingDonor?.contactConsent ?: false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp)
    ) {
        RaktBondhuCard {
            Text(
                text = if (existingDonor == null) {
                    tr(lang, "রক্তদাতা হিসেবে নিবন্ধন", "Register as a Blood Donor")
                } else {
                    tr(lang, "দাতার তথ্য হালনাগাদ করুন", "Update Donor Registration")
                },
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text(tr(lang, "নাম *", "Full name *")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("donor_name_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            DropdownPickerField(
                label = tr(lang, "রক্তের গ্রুপ *", "Blood group *"),
                selectedValue = bloodGroup,
                options = BloodGroup.entries.map { it.code },
                onOptionSelected = { bloodGroup = it }
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; errorMsg = null },
                label = { Text(tr(lang, "মোবাইল নম্বর *", "Phone number *")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("donor_phone_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            DropdownPickerField(
                label = tr(lang, "জেলা *", "District *"),
                selectedValue = district,
                options = BangladeshLocations.districts,
                onOptionSelected = {
                    district = it
                    upazila = BangladeshLocations.upazilasFor(it).firstOrNull().orEmpty()
                }
            )
            Spacer(modifier = Modifier.height(10.dp))

            DropdownPickerField(
                label = tr(lang, "উপজেলা *", "Upazila *"),
                selectedValue = upazila,
                options = BangladeshLocations.upazilasFor(district),
                onOptionSelected = { upazila = it }
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(tr(lang, "ঠিকানা বা এলাকা", "Address / Area")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = lastDonationDate,
                onValueChange = { lastDonationDate = it },
                label = { Text(tr(lang, "শেষ রক্তদানের তারিখ (ঐচ্ছিক)", "Last donation date (optional)")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            DropdownPickerField(
                label = tr(lang, "প্রস্তুতি / অবস্থা *", "Availability *"),
                selectedValue = availability,
                options = DonorAvailability.entries.map { it.name },
                optionLabel = { DonorAvailability.fromNameSafe(it).label(lang.isBangla) },
                onOptionSelected = { availability = it }
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = shareLastDonation,
                    onCheckedChange = { shareLastDonation = it }
                )
                Text(
                    tr(lang, "শেষ রক্তদানের তারিখ প্রদর্শন করুন", "Show last donation date on card"),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = contactConsent,
                    onCheckedChange = { contactConsent = it }
                )
                Text(
                    tr(
                        lang,
                        "জরুরি প্রয়োজনে আমার মোবাইল নম্বর দেখানোর সম্মতি দিচ্ছি",
                        "I consent to share my contact number for urgent donation requests"
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    when {
                        name.trim().length < 2 ->
                            errorMsg = tr(lang, "দাতার নাম লিখুন", "Please enter donor name")
                        !isValidPhone(phone) ->
                            errorMsg = tr(lang, "সঠিক মোবাইল নম্বর দিন", "Please enter a valid phone number")
                        else -> onSaveDonor(
                            BloodDonorEntity(
                                userId = currentUser.uid,
                                name = name.trim(),
                                bloodGroup = bloodGroup,
                                phone = phone.trim(),
                                district = district,
                                upazila = upazila,
                                address = address.trim(),
                                lastDonationDate = lastDonationDate.trim(),
                                shareLastDonation = shareLastDonation,
                                contactConsent = contactConsent,
                                availability = availability
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_donor_button")
            ) {
                Text(
                    tr(lang, "দাতার তথ্য সংরক্ষণ করুন", "Save Donor Profile"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
