package com.example.blood

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.*
import com.example.donor.DonorRegistrationContent
import com.example.donor.FindDonorsContent
import com.example.requests.BloodRequestsListContent
import com.example.requests.DonationHistoryContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodScreen(
    initialTab: Int = 0,
    currentUser: UserEntity,
    donors: List<BloodDonorEntity>,
    requests: List<BloodRequestEntity>,
    donationHistory: List<DonationHistoryEntity>,
    onRegisterDonor: (BloodDonorEntity) -> Unit,
    onOpenCreateRequest: () -> Unit,
    onOpenRequestDetail: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    val tabs = listOf(
        tr(lang, "দাতা খুঁজুন", "Find Donors"),
        tr(lang, "অনুরোধ", "Requests"),
        tr(lang, "নিবন্ধন", "Register"),
        tr(lang, "ইতিহাস", "History")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        tr(lang, "রক্তদান সেবা", "Blood Donation"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                ExtendedFloatingActionButton(
                    onClick = onOpenCreateRequest,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text(tr(lang, "রক্তের অনুরোধ", "New Request")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_new_blood_request")
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("blood_tab_$index")
                    )
                }
            }

            when (selectedTab) {
                0 -> FindDonorsContent(
                    donors = donors,
                    onGoToRegister = { selectedTab = 2 }
                )
                1 -> BloodRequestsListContent(
                    requests = requests,
                    onOpenRequestDetail = onOpenRequestDetail,
                    onCreateRequest = onOpenCreateRequest
                )
                2 -> DonorRegistrationContent(
                    currentUser = currentUser,
                    existingDonor = donors.firstOrNull { it.userId == currentUser.uid },
                    onSaveDonor = { donor ->
                        onRegisterDonor(donor)
                        selectedTab = 0
                    }
                )
                else -> DonationHistoryContent(
                    history = donationHistory.filter {
                        it.donorUserId == currentUser.uid ||
                            SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(currentUser.role), currentUser.uid)
                    }
                )
            }
        }
    }
}
