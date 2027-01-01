package com.example.requests

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.formatDateTime
import com.example.utils.isValidPhone
import com.example.utils.openDialer
import com.example.utils.openSms

@Composable
fun BloodRequestsListContent(
    requests: List<BloodRequestEntity>,
    onOpenRequestDetail: (String) -> Unit,
    onCreateRequest: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var filterStatus by remember { mutableStateOf("") }

    val filtered = remember(requests, filterStatus) {
        if (filterStatus.isBlank()) requests else requests.filter { it.status == filterStatus }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            DropdownPickerField(
                label = tr(lang, "অবস্থা অনুযায়ী ফিল্টার", "Filter by status"),
                selectedValue = filterStatus,
                options = RequestStatus.entries.map { it.name },
                optionLabel = { RequestStatus.fromNameSafe(it).label(lang.isBangla) },
                onOptionSelected = { filterStatus = it },
                includeAllOption = tr(lang, "সব অনুরোধ", "All requests")
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Bloodtype,
                    title = tr(lang, "কোনো রক্তের অনুরোধ নেই", "No blood requests yet"),
                    subtitle = tr(
                        lang,
                        "জরুরি প্রয়োজনে নতুন রক্তের অনুরোধ তৈরি করুন।",
                        "Create a new blood request when a patient needs blood."
                    ),
                    actionLabel = tr(lang, "নতুন অনুরোধ করুন", "Create Blood Request"),
                    onAction = onCreateRequest,
                    actionTag = "requests_empty_create_btn"
                )
            }
        } else {
            items(filtered, key = { it.id }) { req ->
                val status = RequestStatus.fromNameSafe(req.status)
                val priority = EmergencyPriority.fromNameSafe(req.emergencyPriority)
                val semantic = LocalSemanticColors.current
                val (pColor, pBg) = when (priority) {
                    EmergencyPriority.CRITICAL -> semantic.danger to semantic.dangerBg
                    EmergencyPriority.HIGH -> semantic.warning to semantic.warningBg
                    EmergencyPriority.NORMAL -> semantic.info to semantic.infoBg
                }
                RaktBondhuCard(
                    onClick = { onOpenRequestDetail(req.id) },
                    modifier = Modifier.testTag("blood_request_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BloodGroupBadge(bloodGroup = req.bloodGroup, size = 50.dp)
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
                        StatusPill(label = priority.label(lang.isBangla), textColor = pColor, backgroundColor = pBg)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            tr(
                                lang,
                                "${req.unitsFulfilled}/${req.unitsNeeded} ব্যাগ সম্পন্ন • ${req.requiredDateTime}",
                                "${req.unitsFulfilled}/${req.unitsNeeded} units • ${req.requiredDateTime}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StatusPill(
                            label = status.label(lang.isBangla),
                            textColor = if (status == RequestStatus.COMPLETED) semantic.success else MaterialTheme.colorScheme.onPrimaryContainer,
                            backgroundColor = if (status == RequestStatus.COMPLETED) semantic.successBg else MaterialTheme.colorScheme.primaryContainer
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBloodRequestScreen(
    currentUser: UserEntity,
    onBack: () -> Unit,
    onSubmit: (BloodRequestEntity) -> Unit
) {
    val lang = LocalAppLanguage.current
    val scroll = rememberScrollState()

    var patientName by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf(BloodGroup.O_POS.code) }
    var hospitalName by remember { mutableStateOf("") }
    var hospitalAddress by remember { mutableStateOf("") }
    var district by remember { mutableStateOf(currentUser.district.ifBlank { BangladeshLocations.districts.first() }) }
    var upazila by remember { mutableStateOf(currentUser.upazila.ifBlank { BangladeshLocations.upazilasFor(district).firstOrNull().orEmpty() }) }
    var unitsText by remember { mutableStateOf("1") }
    var requiredDateTime by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf(currentUser.phone) }
    var priority by remember { mutableStateOf(EmergencyPriority.HIGH.name) }
    var details by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "নতুন রক্তের অনুরোধ", "New Blood Request")) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("create_request_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .padding(16.dp)
        ) {
            RaktBondhuCard {
                OutlinedTextField(
                    value = patientName,
                    onValueChange = { patientName = it; errorMsg = null },
                    label = { Text(tr(lang, "রোগীর নাম *", "Patient name *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("req_patient_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownPickerField(
                        label = tr(lang, "প্রয়োজনীয় গ্রুপ *", "Blood group *"),
                        selectedValue = bloodGroup,
                        options = BloodGroup.entries.map { it.code },
                        onOptionSelected = { bloodGroup = it },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitsText,
                        onValueChange = { unitsText = it.filter { c -> c.isDigit() } },
                        label = { Text(tr(lang, "ব্যাগ সংখ্যা *", "Units *")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = hospitalName,
                    onValueChange = { hospitalName = it; errorMsg = null },
                    label = { Text(tr(lang, "হাসপাতালের নাম *", "Hospital name *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("req_hospital_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = hospitalAddress,
                    onValueChange = { hospitalAddress = it },
                    label = { Text(tr(lang, "হাসপাতালের ঠিকানা *", "Hospital address *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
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
                    value = requiredDateTime,
                    onValueChange = { requiredDateTime = it; errorMsg = null },
                    label = { Text(tr(lang, "প্রয়োজনের তারিখ ও সময় *", "Required date & time *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = contactNumber,
                    onValueChange = { contactNumber = it; errorMsg = null },
                    label = { Text(tr(lang, "যোগাযোগের নম্বর *", "Contact number *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("req_contact_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                DropdownPickerField(
                    label = tr(lang, "জরুরিত্বের মাত্রা *", "Emergency priority *"),
                    selectedValue = priority,
                    options = EmergencyPriority.entries.map { it.name },
                    optionLabel = { EmergencyPriority.fromNameSafe(it).label(lang.isBangla) },
                    onOptionSelected = { priority = it }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(tr(lang, "অতিরিক্ত বিবরণ", "Additional details")) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        val units = unitsText.toIntOrNull() ?: 0
                        when {
                            patientName.isBlank() -> errorMsg = tr(lang, "রোগীর নাম লিখুন", "Enter patient name")
                            hospitalName.isBlank() -> errorMsg = tr(lang, "হাসপাতালের নাম লিখুন", "Enter hospital name")
                            units !in 1..20 -> errorMsg = tr(lang, "১ থেকে ২০ এর মধ্যে ব্যাগ সংখ্যা দিন", "Units must be between 1 and 20")
                            requiredDateTime.isBlank() -> errorMsg = tr(lang, "প্রয়োজনের তারিখ ও সময় লিখুন", "Enter required date and time")
                            !isValidPhone(contactNumber) -> errorMsg = tr(lang, "সঠিক যোগাযোগের নম্বর দিন", "Enter valid contact number")
                            else -> onSubmit(
                                BloodRequestEntity(
                                    requesterId = currentUser.uid,
                                    requesterName = currentUser.fullName,
                                    patientName = patientName.trim(),
                                    bloodGroup = bloodGroup,
                                    hospitalName = hospitalName.trim(),
                                    hospitalAddress = hospitalAddress.trim().ifBlank { district },
                                    district = district,
                                    upazila = upazila,
                                    unitsNeeded = units,
                                    requiredDateTime = requiredDateTime.trim(),
                                    contactNumber = contactNumber.trim(),
                                    emergencyPriority = priority,
                                    details = details.trim(),
                                    status = RequestStatus.SEARCHING.name
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_blood_request_btn")
                ) {
                    Text(
                        tr(lang, "রক্তের অনুরোধ প্রকাশ করুন", "Publish Blood Request"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestDetailScreen(
    request: BloodRequestEntity?,
    responses: List<DonorResponseEntity>,
    messages: List<MessageEntity>,
    currentUser: UserEntity,
    onBack: () -> Unit,
    onRespond: (DonorResponseEntity) -> Unit,
    onUpdateStatus: (RequestStatus) -> Unit,
    onDeleteRequest: () -> Unit = {},
    onSendMessage: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var shareContact by remember { mutableStateOf(true) }
    var msgText by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "অনুরোধের বিবরণ", "Request Details")) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("request_detail_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (request == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Outlined.Bloodtype,
                    title = tr(lang, "অনুরোধ পাওয়া যায়নি", "Request not found"),
                    subtitle = tr(lang, "অনুরোধটি মুছে ফেলা হয়ে থাকতে পারে।", "This request may have been removed.")
                )
            }
            return@Scaffold
        }

        val status = RequestStatus.fromNameSafe(request.status)
        val isOwner = request.requesterId == currentUser.uid
        val isAdmin = SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(currentUser.role), currentUser.uid)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            item {
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BloodGroupBadge(bloodGroup = request.bloodGroup, size = 56.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(request.patientName, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${request.hospitalName} • ${request.hospitalAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(tr(lang, "জেলা/এলাকা: ${request.district} • ${request.upazila}", "Location: ${request.district} • ${request.upazila}"), style = MaterialTheme.typography.bodyMedium)
                    Text(tr(lang, "প্রয়োজন: ${request.unitsFulfilled}/${request.unitsNeeded} ব্যাগ", "Units fulfilled: ${request.unitsFulfilled}/${request.unitsNeeded}"), style = MaterialTheme.typography.bodyMedium)
                    Text(tr(lang, "সময়: ${request.requiredDateTime}", "Needed by: ${request.requiredDateTime}"), style = MaterialTheme.typography.bodyMedium)
                    Text(tr(lang, "যোগাযোগ: ${request.contactNumber}", "Contact: ${request.contactNumber}"), style = MaterialTheme.typography.bodyMedium)
                    if (request.details.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(request.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { openDialer(context, request.contactNumber) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(lang, "কল করুন", "Call"))
                        }
                        FilledTonalButton(
                            onClick = { openSms(context, request.contactNumber, "Rakto Bandhu: Regarding ${request.bloodGroup} for ${request.patientName}") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(lang, "SMS", "SMS"))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val semantic = LocalSemanticColors.current
                    StatusPill(
                        label = status.label(lang.isBangla),
                        textColor = if (status == RequestStatus.COMPLETED) semantic.success else MaterialTheme.colorScheme.onPrimaryContainer,
                        backgroundColor = if (status == RequestStatus.COMPLETED) semantic.successBg else MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }

            // Donor Response Actions — requester CANNOT accept/respond to their own request
            if (!status.isTerminal() && !isOwner) {
                item {
                    RaktBondhuCard {
                        Text(tr(lang, "রক্তদাতা হিসেবে সাড়া দিন", "Respond as a Donor"), style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = shareContact, onCheckedChange = { shareContact = it })
                            Text(
                                tr(lang, "অনুরোধকারীর সাথে আমার নম্বর শেয়ার করুন", "Share my phone number with requester"),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onRespond(
                                        DonorResponseEntity(
                                            requestId = request.id,
                                            donorUserId = currentUser.uid,
                                            donorName = currentUser.fullName,
                                            donorBloodGroup = currentUser.bloodGroup,
                                            donorPhone = currentUser.phone,
                                            contactShared = shareContact,
                                            responseStatus = DonorResponseStatus.ACCEPTED.name
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("respond_accept_btn")
                            ) {
                                Text(tr(lang, "সম্মত", "Accept"))
                            }
                            OutlinedButton(
                                onClick = {
                                    onRespond(
                                        DonorResponseEntity(
                                            requestId = request.id,
                                            donorUserId = currentUser.uid,
                                            donorName = currentUser.fullName,
                                            donorBloodGroup = currentUser.bloodGroup,
                                            donorPhone = currentUser.phone,
                                            contactShared = false,
                                            responseStatus = DonorResponseStatus.DECLINED.name
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("respond_decline_btn")
                            ) {
                                Text(tr(lang, "অসম্মত", "Decline"))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = {
                                onRespond(
                                    DonorResponseEntity(
                                        requestId = request.id,
                                        donorUserId = currentUser.uid,
                                        donorName = currentUser.fullName,
                                        donorBloodGroup = currentUser.bloodGroup,
                                        donorPhone = currentUser.phone,
                                        contactShared = shareContact,
                                        responseStatus = DonorResponseStatus.DONATION_CONFIRMED.name
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("confirm_donation_btn")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(lang, "রক্তদান সম্পন্ন নিশ্চিত করুন", "Confirm Donation Completed"))
                        }
                    }
                }
            }

            if (!status.isTerminal() && isOwner) {
                item {
                    RaktBondhuCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = LocalSemanticColors.current.info)
                            Text(
                                tr(
                                    lang,
                                    "এটি আপনার নিজের রক্তের অনুরোধ। আপনি নিজে এটি গ্রহণ করতে পারবেন না — অন্য দাতারা এখানে সাড়া দেবেন।",
                                    "This is your own blood request. You cannot accept it yourself — other donors can respond here."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isOwner || isAdmin) {
                item {
                    RaktBondhuCard {
                        Text(tr(lang, "অনুরোধ ব্যবস্থাপনা", "Manage Request"), style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onUpdateStatus(RequestStatus.COMPLETED) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(tr(lang, "সম্পন্ন", "Complete"))
                            }
                            OutlinedButton(
                                onClick = { onUpdateStatus(RequestStatus.CANCELLED) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(tr(lang, "বাতিল", "Cancel"))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("delete_own_request_btn")
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = LocalSemanticColors.current.danger)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                tr(lang, "অনুরোধটি মুছে ফেলুন", "Delete Request"),
                                color = LocalSemanticColors.current.danger
                            )
                        }
                    }
                }
            }

            // Donor responses list
            item {
                SectionHeader(title = tr(lang, "দাতাদের সাড়া (${responses.size})", "Donor Responses (${responses.size})"))
            }
            if (responses.isEmpty()) {
                item {
                    Text(
                        tr(lang, "এখনো কোনো দাতা সাড়া দেননি।", "No donor responses yet."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(responses, key = { it.id }) { resp ->
                    RaktBondhuCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BloodGroupBadge(bloodGroup = resp.donorBloodGroup, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(resp.donorName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (resp.contactShared) resp.donorPhone else tr(lang, "নম্বর গোপন", "Contact hidden"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val semantic = LocalSemanticColors.current
                            StatusPill(
                                label = DonorResponseStatus.fromNameSafe(resp.responseStatus).label(lang.isBangla),
                                textColor = semantic.success,
                                backgroundColor = semantic.successBg
                            )
                        }
                    }
                }
            }

            // Secure request-scoped messaging
            item {
                SectionHeader(title = tr(lang, "সমন্বয় বার্তা", "Coordination Messages"))
            }
            items(messages, key = { it.id }) { m ->
                RaktBondhuCard(contentPadding = PaddingValues(12.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(m.senderName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(formatDateTime(m.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(m.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = msgText,
                        onValueChange = { msgText = it },
                        placeholder = { Text(tr(lang, "বার্তা লিখুন...", "Write a message...")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (msgText.isNotBlank()) {
                                onSendMessage(msgText)
                                msgText = ""
                            }
                        },
                        modifier = Modifier.testTag("send_request_message_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && request != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr(lang, "অনুরোধটি মুছে ফেলবেন?", "Delete this blood request?")) },
            text = {
                Text(
                    tr(
                        lang,
                        "${request.patientName} (${request.bloodGroup}) এর অনুরোধটি স্থায়ীভাবে মুছে ফেলা হবে।",
                        "This request for ${request.patientName} (${request.bloodGroup}) will be permanently deleted."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteRequest()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalSemanticColors.current.danger)
                ) {
                    Text(tr(lang, "মুছে ফেলুন", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(tr(lang, "বাতিল", "Cancel"))
                }
            }
        )
    }
}

@Composable
fun DonationHistoryContent(history: List<DonationHistoryEntity>) {
    val lang = LocalAppLanguage.current
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (history.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.History,
                    title = tr(lang, "কোনো রক্তদানের ইতিহাস নেই", "No donation history yet"),
                    subtitle = tr(
                        lang,
                        "রক্তদান সম্পন্ন হলে তা এখানে সংরক্ষিত হবে। শুধুমাত্র অ্যাডমিন যাচাই করলে 'যাচাইকৃত' দেখাবে।",
                        "Completed donations appear here. Only admin-verified records are marked Verified."
                    )
                )
            }
        } else {
            items(history, key = { it.id }) { item ->
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BloodGroupBadge(bloodGroup = item.bloodGroup, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.hospitalOrLocation, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.donorName} • ${item.donationDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val semantic = LocalSemanticColors.current
                        StatusPill(
                            label = if (item.isVerified) tr(lang, "যাচাইকৃত", "Verified") else tr(lang, "অপেক্ষমান", "Pending"),
                            textColor = if (item.isVerified) semantic.success else semantic.warning,
                            backgroundColor = if (item.isVerified) semantic.successBg else semantic.warningBg,
                            icon = if (item.isVerified) Icons.Outlined.Verified else Icons.Outlined.Schedule
                        )
                    }
                }
            }
        }
    }
}
