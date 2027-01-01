package com.example.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.activities.ActivitiesHubScreen
import com.example.admin.AdminPanelScreen
import com.example.blood.BloodScreen
import com.example.domain.*
import com.example.home.HomeScreen
import com.example.notifications.NotificationsScreen
import com.example.profile.ProfileScreen
import com.example.requests.CreateBloodRequestScreen
import com.example.requests.RequestDetailScreen
import com.example.superadmin.SuperAdminScreen

object Routes {
    const val HOME = "home"
    const val BLOOD = "blood"
    const val BLOOD_TAB = "blood/{tab}"
    const val ACTIVITIES = "activities"
    const val ACTIVITIES_TAB = "activities/{tab}"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
    const val CREATE_REQUEST = "create_request"
    const val REQUEST_DETAIL = "request_detail/{requestId}"
    const val ADMIN_PANEL = "admin_panel"
    const val SUPER_ADMIN_PANEL = "super_admin_panel"

    fun bloodWithTab(tab: Int) = "blood/$tab"
    fun activitiesWithTab(tab: Int) = "activities/$tab"
    fun requestDetail(id: String) = "request_detail/$id"
}

private data class BottomNavItem(
    val route: String,
    val basePrefix: String,
    val bn: String,
    val en: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val bottomNavItems = listOf(
    BottomNavItem(Routes.HOME, "home", "হোম", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavItem(Routes.BLOOD, "blood", "রক্ত", "Blood", Icons.Filled.Bloodtype, Icons.Outlined.Bloodtype, "nav_blood"),
    BottomNavItem(Routes.ACTIVITIES, "activities", "কার্যক্রম", "Activities", Icons.Filled.VolunteerActivism, Icons.Outlined.VolunteerActivism, "nav_activities"),
    BottomNavItem(Routes.NOTIFICATIONS, "notifications", "বিজ্ঞপ্তি", "Alerts", Icons.Filled.Notifications, Icons.Outlined.Notifications, "nav_notifications"),
    BottomNavItem(Routes.PROFILE, "profile", "প্রোফাইল", "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun RaktBondhuMainShell(
    viewModel: MainViewModel,
    currentUser: com.example.data.UserEntity,
    snackbarHostState: SnackbarHostState,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val lang = LocalAppLanguage.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route.orEmpty()

    val users by viewModel.users.collectAsStateWithLifecycle()
    val donors by viewModel.donors.collectAsStateWithLifecycle()
    val requests by viewModel.requests.collectAsStateWithLifecycle()
    val donationHistory by viewModel.donationHistory.collectAsStateWithLifecycle()
    val volunteers by viewModel.volunteers.collectAsStateWithLifecycle()
    val activities by viewModel.activities.collectAsStateWithLifecycle()
    val activityRegs by viewModel.activityRegistrations.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val eventRegs by viewModel.eventRegistrations.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val contributions by viewModel.contributions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val notifPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()
    val adminLogs by viewModel.adminLogs.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }

    val showBottomBar = currentRoute in setOf(
        Routes.HOME, Routes.BLOOD, Routes.BLOOD_TAB,
        Routes.ACTIVITIES, Routes.ACTIVITIES_TAB,
        Routes.NOTIFICATIONS, Routes.PROFILE
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    bottomNavItems.forEach { item ->
                        val selected = currentRoute == item.route || currentRoute.startsWith("${item.basePrefix}/")
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (item.basePrefix == "notifications" && unreadCount > 0) {
                                    BadgedBox(badge = { Badge { Text(unreadCount.toString()) } }) {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = tr(lang, item.bn, item.en)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = tr(lang, item.bn, item.en)
                                    )
                                }
                            },
                            label = { Text(tr(lang, item.bn, item.en), maxLines = 1) },
                            modifier = Modifier.testTag(item.tag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    currentUser = currentUser,
                    donors = donors,
                    requests = requests,
                    activities = activities,
                    events = events,
                    notices = notices,
                    volunteers = volunteers,
                    appSettings = appSettings,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onOpenEmergencyRequest = { navController.navigate(Routes.CREATE_REQUEST) },
                    onOpenFindDonors = { navController.navigate(Routes.bloodWithTab(0)) },
                    onOpenBecomeDonor = { navController.navigate(Routes.bloodWithTab(2)) },
                    onOpenActivities = { navController.navigate(Routes.activitiesWithTab(0)) },
                    onOpenVolunteers = { navController.navigate(Routes.activitiesWithTab(1)) },
                    onOpenEvents = { navController.navigate(Routes.activitiesWithTab(2)) },
                    onOpenNotices = { navController.navigate(Routes.activitiesWithTab(3)) },
                    onOpenContributions = { navController.navigate(Routes.activitiesWithTab(4)) },
                    onOpenRequestDetail = { id -> navController.navigate(Routes.requestDetail(id)) }
                )
            }
            composable(Routes.BLOOD) {
                BloodScreen(
                    initialTab = 0,
                    currentUser = currentUser,
                    donors = donors,
                    requests = requests,
                    donationHistory = donationHistory,
                    onRegisterDonor = { viewModel.registerDonor(it) },
                    onOpenCreateRequest = { navController.navigate(Routes.CREATE_REQUEST) },
                    onOpenRequestDetail = { id -> navController.navigate(Routes.requestDetail(id)) }
                )
            }
            composable(
                route = Routes.BLOOD_TAB,
                arguments = listOf(navArgument("tab") { type = NavType.IntType })
            ) { backStack ->
                BloodScreen(
                    initialTab = backStack.arguments?.getInt("tab") ?: 0,
                    currentUser = currentUser,
                    donors = donors,
                    requests = requests,
                    donationHistory = donationHistory,
                    onRegisterDonor = { viewModel.registerDonor(it) },
                    onOpenCreateRequest = { navController.navigate(Routes.CREATE_REQUEST) },
                    onOpenRequestDetail = { id -> navController.navigate(Routes.requestDetail(id)) }
                )
            }
            composable(Routes.ACTIVITIES) {
                ActivitiesHubScreen(
                    initialTab = 0,
                    currentUser = currentUser,
                    activities = activities,
                    activityRegistrations = activityRegs,
                    volunteers = volunteers,
                    events = events,
                    eventRegistrations = eventRegs,
                    notices = notices,
                    contributions = contributions,
                    appSettings = appSettings,
                    onSaveActivity = { viewModel.saveActivity(it) },
                    onDeleteActivity = viewModel::deleteActivity,
                    onJoinActivity = viewModel::joinActivity,
                    onRegisterVolunteer = { viewModel.registerVolunteer(it) },
                    onUpdateVolunteerStatus = viewModel::updateVolunteerStatus,
                    onAssignVolunteer = viewModel::assignVolunteer,
                    onSaveEvent = { viewModel.saveEvent(it) },
                    onDeleteEvent = viewModel::deleteEvent,
                    onJoinEvent = viewModel::joinEvent,
                    onSaveNotice = { viewModel.saveNotice(it) },
                    onDeleteNotice = viewModel::deleteNotice,
                    onSubmitContribution = { viewModel.submitContribution(it) },
                    onUpdateContributionStatus = viewModel::updateContributionStatus
                )
            }
            composable(
                route = Routes.ACTIVITIES_TAB,
                arguments = listOf(navArgument("tab") { type = NavType.IntType })
            ) { backStack ->
                ActivitiesHubScreen(
                    initialTab = backStack.arguments?.getInt("tab") ?: 0,
                    currentUser = currentUser,
                    activities = activities,
                    activityRegistrations = activityRegs,
                    volunteers = volunteers,
                    events = events,
                    eventRegistrations = eventRegs,
                    notices = notices,
                    contributions = contributions,
                    appSettings = appSettings,
                    onSaveActivity = { viewModel.saveActivity(it) },
                    onDeleteActivity = viewModel::deleteActivity,
                    onJoinActivity = viewModel::joinActivity,
                    onRegisterVolunteer = { viewModel.registerVolunteer(it) },
                    onUpdateVolunteerStatus = viewModel::updateVolunteerStatus,
                    onAssignVolunteer = viewModel::assignVolunteer,
                    onSaveEvent = { viewModel.saveEvent(it) },
                    onDeleteEvent = viewModel::deleteEvent,
                    onJoinEvent = viewModel::joinEvent,
                    onSaveNotice = { viewModel.saveNotice(it) },
                    onDeleteNotice = viewModel::deleteNotice,
                    onSubmitContribution = { viewModel.submitContribution(it) },
                    onUpdateContributionStatus = viewModel::updateContributionStatus
                )
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    notifications = notifications,
                    prefs = notifPrefs,
                    onMarkRead = viewModel::markNotificationRead,
                    onMarkAllRead = viewModel::markAllNotificationsRead,
                    onUpdatePrefs = viewModel::updateNotificationPrefs
                )
            }
            composable(Routes.PROFILE) {
                val myRequests = remember(requests, currentUser.uid) {
                    requests.filter { it.requesterId == currentUser.uid }
                }
                ProfileScreen(
                    currentUser = currentUser,
                    myRequests = myRequests,
                    darkMode = darkMode,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onToggleDarkMode = viewModel::setDarkMode,
                    onSaveProfile = { viewModel.saveUserProfile(it) },
                    onOpenRequestDetail = { id -> navController.navigate(Routes.requestDetail(id)) },
                    onDeleteRequest = viewModel::deleteBloodRequest,
                    onOpenAdminPanel = { navController.navigate(Routes.ADMIN_PANEL) },
                    onOpenSuperAdminPanel = { navController.navigate(Routes.SUPER_ADMIN_PANEL) },
                    onSignOut = onSignOut
                )
            }
            composable(Routes.CREATE_REQUEST) {
                CreateBloodRequestScreen(
                    currentUser = currentUser,
                    onBack = { navController.popBackStack() },
                    onSubmit = { req ->
                        viewModel.createBloodRequest(req) {
                            navController.popBackStack()
                        }
                    }
                )
            }
            composable(
                route = Routes.REQUEST_DETAIL,
                arguments = listOf(navArgument("requestId") { type = NavType.StringType })
            ) { backStack ->
                val requestId = backStack.arguments?.getString("requestId").orEmpty()
                val req by viewModel.observeRequest(requestId).collectAsStateWithLifecycle(initialValue = null)
                val responses by viewModel.observeResponses(requestId).collectAsStateWithLifecycle(initialValue = emptyList())
                val messages by viewModel.observeMessages(requestId).collectAsStateWithLifecycle(initialValue = emptyList())
                RequestDetailScreen(
                    request = req,
                    responses = responses,
                    messages = messages,
                    currentUser = currentUser,
                    onBack = { navController.popBackStack() },
                    onRespond = viewModel::respondToRequest,
                    onUpdateStatus = { st -> viewModel.updateRequestStatus(requestId, st) },
                    onDeleteRequest = {
                        viewModel.deleteBloodRequest(requestId)
                        navController.popBackStack()
                    },
                    onSendMessage = { txt -> viewModel.sendMessage(requestId, txt) }
                )
            }
            composable(Routes.ADMIN_PANEL) {
                AdminPanelScreen(
                    currentUser = currentUser,
                    users = users,
                    donors = donors,
                    requests = requests,
                    donationHistory = donationHistory,
                    volunteers = volunteers,
                    activities = activities,
                    events = events,
                    notices = notices,
                    contributions = contributions,
                    appSettings = appSettings,
                    onBack = { navController.popBackStack() },
                    onSetUserSuspended = viewModel::setUserSuspended,
                    onDeleteDonor = viewModel::deleteDonor,
                    onUpdateRequestStatus = viewModel::updateRequestStatus,
                    onDeleteRequest = viewModel::deleteBloodRequest,
                    onVerifyDonation = viewModel::verifyDonation,
                    onUpdateVolunteerStatus = viewModel::updateVolunteerStatus,
                    onAssignVolunteer = viewModel::assignVolunteer,
                    onUpdateContributionStatus = viewModel::updateContributionStatus,
                    onSaveDonationNumbers = { bk, bkT, ng, ngT, rk, note ->
                        viewModel.saveDonationPaymentSettings(bk, bkT, ng, ngT, rk, note)
                    },
                    onSaveNotice = { n -> viewModel.saveNotice(n) },
                    onDeleteNotice = viewModel::deleteNotice,
                    onDeleteActivity = viewModel::deleteActivity,
                    onDeleteEvent = viewModel::deleteEvent,
                    onSendAnnouncement = viewModel::sendAnnouncement
                )
            }
            composable(Routes.SUPER_ADMIN_PANEL) {
                SuperAdminScreen(
                    currentUser = currentUser,
                    users = users,
                    adminLogs = adminLogs,
                    appSettings = appSettings,
                    onBack = { navController.popBackStack() },
                    onSetUserRole = viewModel::setUserRoleBySuperAdmin,
                    onSetUserSuspended = viewModel::setUserSuspended,
                    onSaveSetting = viewModel::saveAppSetting
                )
            }
        }
    }
}
