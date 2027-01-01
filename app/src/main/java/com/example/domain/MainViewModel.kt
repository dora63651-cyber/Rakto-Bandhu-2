package com.example.domain

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AppMessage(
    val text: String,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: RaktBondhuRepository,
    val currentUserId: String
) : ViewModel() {

    val language: StateFlow<AppLanguage> = repository.prefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.BANGLA)

    val darkMode: StateFlow<Boolean> = repository.prefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val notificationPrefs: StateFlow<NotificationPreferences> = repository.prefs.notificationPrefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NotificationPreferences())

    private val _profileLoaded = MutableStateFlow(false)
    val profileLoaded: StateFlow<Boolean> = _profileLoaded.asStateFlow()

    val currentUser: StateFlow<UserEntity?> = repository.observeUser(currentUserId)
        .onEach { _profileLoaded.value = true }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            _profileLoaded.value = true
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val isAdminFlow: Flow<Boolean> = currentUser
        .map { u -> SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(u?.role ?: "USER"), currentUserId) }
        .distinctUntilChanged()

    private fun <T> Flow<List<T>>.safeListState(): StateFlow<List<T>> =
        catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val users: StateFlow<List<UserEntity>> = isAdminFlow
        .flatMapLatest { repository.observeUsers(it) }
        .safeListState()

    val donors: StateFlow<List<BloodDonorEntity>> = repository.observeDonors().safeListState()
    val requests: StateFlow<List<BloodRequestEntity>> = repository.observeRequests().safeListState()

    val donationHistory: StateFlow<List<DonationHistoryEntity>> = isAdminFlow
        .flatMapLatest { repository.observeDonationHistory(currentUserId, it) }
        .safeListState()

    val volunteers: StateFlow<List<VolunteerEntity>> = isAdminFlow
        .flatMapLatest { repository.observeVolunteers(currentUserId, it) }
        .safeListState()

    val activities: StateFlow<List<ActivityEntity>> = repository.observeActivities().safeListState()
    val activityRegistrations: StateFlow<List<ActivityRegistrationEntity>> =
        repository.observeActivityRegistrations(currentUserId).safeListState()

    val events: StateFlow<List<EventEntity>> = repository.observeEvents().safeListState()
    val eventRegistrations: StateFlow<List<EventRegistrationEntity>> =
        repository.observeEventRegistrations(currentUserId).safeListState()

    val notices: StateFlow<List<NoticeEntity>> = repository.observeNotices().safeListState()

    val contributions: StateFlow<List<ContributionEntity>> = isAdminFlow
        .flatMapLatest { repository.observeContributions(currentUserId, it) }
        .safeListState()

    val notifications: StateFlow<List<NotificationEntity>> = isAdminFlow
        .flatMapLatest { repository.observeNotifications(currentUserId, it) }
        .safeListState()

    val adminLogs: StateFlow<List<AdminLogEntity>> = isAdminFlow
        .flatMapLatest { repository.observeAdminLogs(it) }
        .safeListState()

    val appSettings: StateFlow<List<AppSettingEntity>> = repository.observeAppSettings().safeListState()

    private val _message = MutableStateFlow<AppMessage?>(null)
    val message: StateFlow<AppMessage?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    private fun postSuccess(bn: String, en: String) {
        _message.value = AppMessage(tr(language.value, bn, en), isError = false)
    }

    private fun postError(bn: String, en: String) {
        _message.value = AppMessage(tr(language.value, bn, en), isError = true)
    }

    fun observeRequest(id: String): Flow<BloodRequestEntity?> =
        repository.observeRequest(id).catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(null)
        }

    fun observeResponses(requestId: String): Flow<List<DonorResponseEntity>> =
        repository.observeResponsesForRequest(requestId).catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }

    fun observeMessages(requestId: String): Flow<List<MessageEntity>> =
        repository.observeMessages(requestId).catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.BANGLA) AppLanguage.ENGLISH else AppLanguage.BANGLA
            repository.prefs.setLanguage(next)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.prefs.setDarkMode(enabled) }
    }

    fun updateNotificationPrefs(prefs: NotificationPreferences) {
        viewModelScope.launch {
            repository.prefs.updateNotificationPrefs(prefs)
            postSuccess("বিজ্ঞপ্তি পছন্দ সংরক্ষিত হয়েছে", "Notification preferences saved")
        }
    }

    fun saveUserProfile(user: UserEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveUserProfile(user)
                .onSuccess {
                    postSuccess("প্রোফাইল সফলভাবে সংরক্ষিত হয়েছে", "Profile saved to cloud")
                    onSuccess()
                }
                .onFailure {
                    postError("প্রোফাইল সংরক্ষণ করা যায়নি", it.localizedMessage ?: "Failed to save profile")
                }
        }
    }

    fun registerDonor(donor: BloodDonorEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.registerOrUpdateDonor(donor)
                .onSuccess {
                    postSuccess("রক্তদাতা হিসেবে নিবন্ধন সম্পন্ন হয়েছে", "Donor registration saved")
                    onSuccess()
                }
                .onFailure { postError("নিবন্ধন সংরক্ষণ করা যায়নি", it.localizedMessage ?: "Failed to save donor") }
        }
    }

    fun deleteDonor(donorId: String) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.deleteDonor(actor, donorId)
                .onSuccess { postSuccess("দাতার তথ্য মুছে ফেলা হয়েছে", "Donor removed") }
                .onFailure { postError("অনুমতি নেই", it.localizedMessage ?: "Action denied") }
        }
    }

    fun createBloodRequest(request: BloodRequestEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createBloodRequest(request)
                .onSuccess {
                    postSuccess("রক্তের অনুরোধ প্রকাশ করা হয়েছে", "Blood request published")
                    onSuccess()
                }
                .onFailure { postError("অনুরোধ প্রকাশ করা যায়নি", it.localizedMessage ?: "Failed to submit request") }
        }
    }

    fun updateRequestStatus(requestId: String, status: RequestStatus) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateRequestStatus(actor, requestId, status.name)
                .onSuccess { postSuccess("অনুরোধের অবস্থা হালনাগাদ হয়েছে", "Request status updated") }
                .onFailure { postError("অবস্থা পরিবর্তন করা যায়নি", it.localizedMessage ?: "Update failed") }
        }
    }

    fun deleteBloodRequest(requestId: String) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.deleteBloodRequest(actor, requestId)
                .onSuccess { postSuccess("রক্তের অনুরোধ মুছে ফেলা হয়েছে", "Blood request deleted") }
                .onFailure { postError("অনুমতি নেই", it.localizedMessage ?: "Action denied") }
        }
    }

    fun respondToRequest(response: DonorResponseEntity) {
        viewModelScope.launch {
            repository.respondToRequest(response)
                .onSuccess { postSuccess("আপনার সাড়া সংরক্ষিত হয়েছে", "Your response has been recorded") }
                .onFailure { postError("সাড়া সংরক্ষণ করা যায়নি", it.localizedMessage ?: "Failed to save response") }
        }
    }

    fun verifyDonation(historyId: String, verified: Boolean) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.verifyDonation(actor, historyId, verified)
                .onSuccess {
                    postSuccess(
                        if (verified) "রক্তদান যাচাইকৃত হিসেবে চিহ্নিত হয়েছে" else "যাচাই বাতিল হয়েছে",
                        if (verified) "Donation verified" else "Verification revoked"
                    )
                }
                .onFailure { postError("অনুমতি নেই", it.localizedMessage ?: "Permission denied") }
        }
    }

    fun sendMessage(requestId: String, text: String, isAnnouncement: Boolean = false) {
        val user = currentUser.value ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendMessage(
                MessageEntity(
                    requestId = requestId,
                    senderUid = user.uid,
                    senderName = user.fullName,
                    text = text.trim(),
                    isAnnouncement = isAnnouncement
                )
            )
        }
    }

    fun registerVolunteer(volunteer: VolunteerEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.registerVolunteer(volunteer)
                .onSuccess {
                    postSuccess("স্বেচ্ছাসেবক আবেদন জমা হয়েছে", "Volunteer registration submitted")
                    onSuccess()
                }
                .onFailure { postError("আবেদন জমা দেওয়া যায়নি", it.localizedMessage ?: "Failed to register volunteer") }
        }
    }

    fun updateVolunteerStatus(volunteerId: String, status: VolunteerStatus) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateVolunteerStatus(actor, volunteerId, status.name)
                .onSuccess { postSuccess("স্বেচ্ছাসেবকের অবস্থা হালনাগাদ হয়েছে", "Volunteer status updated") }
                .onFailure { postError("অনুমতি নেই", it.localizedMessage ?: "Permission denied") }
        }
    }

    fun assignVolunteer(volunteerId: String, assignment: String) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.assignVolunteerActivity(actor, volunteerId, assignment)
                .onSuccess { postSuccess("দায়িত্ব নির্ধারণ সম্পন্ন হয়েছে", "Volunteer assigned") }
                .onFailure { postError("অনুমতি নেই", it.localizedMessage ?: "Permission denied") }
        }
    }

    fun saveActivity(activity: ActivityEntity, onSuccess: () -> Unit = {}) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.saveActivity(actor, activity)
                .onSuccess {
                    postSuccess("কার্যক্রম সংরক্ষিত হয়েছে", "Activity saved")
                    onSuccess()
                }
                .onFailure { postError("অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Admin permission required") }
        }
    }

    fun deleteActivity(activityId: String) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.deleteActivity(actor, activityId)
                .onSuccess { postSuccess("কার্যক্রম মুছে ফেলা হয়েছে", "Activity deleted") }
                .onFailure { postError("অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Admin permission required") }
        }
    }

    fun joinActivity(activityId: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.registerForActivity(activityId, user)
                .onSuccess { added ->
                    if (added) postSuccess("কার্যক্রমে নিবন্ধন সম্পন্ন হয়েছে", "Registered for activity")
                    else postSuccess("আপনি ইতোমধ্যে নিবন্ধিত আছেন", "Already registered")
                }
                .onFailure { postError("নিবন্ধন করা যায়নি", it.localizedMessage ?: "Registration failed") }
        }
    }

    fun saveEvent(event: EventEntity, onSuccess: () -> Unit = {}) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.saveEvent(actor, event)
                .onSuccess {
                    postSuccess("ইভেন্ট সংরক্ষিত হয়েছে", "Event saved")
                    onSuccess()
                }
                .onFailure { postError("অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Admin permission required") }
        }
    }

    fun deleteEvent(eventId: String) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.deleteEvent(actor, eventId)
                .onSuccess { postSuccess("ইভেন্ট মুছে ফেলা হয়েছে", "Event deleted") }
                .onFailure { postError("অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Admin permission required") }
        }
    }

    fun joinEvent(eventId: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.registerForEvent(eventId, user)
                .onSuccess { added ->
                    if (added) postSuccess("ইভেন্টে নিবন্ধন সম্পন্ন হয়েছে", "Registered for event")
                    else postSuccess("আপনি ইতোমধ্যে নিবন্ধিত আছেন", "Already registered")
                }
                .onFailure { postError("নিবন্ধন করা যায়নি", it.localizedMessage ?: "Registration failed") }
        }
    }

    fun saveNotice(notice: NoticeEntity, onSuccess: () -> Unit = {}) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.saveNotice(actor, notice)
                .onSuccess {
                    postSuccess("নোটিশ প্রকাশিত হয়েছে", "Notice published")
                    onSuccess()
                }
                .onFailure { postError("অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Admin permission required") }
        }
    }

    fun deleteNotice(noticeId: String) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.deleteNotice(actor, noticeId)
                .onSuccess { postSuccess("নোটিশ মুছে ফেলা হয়েছে", "Notice deleted") }
                .onFailure { postError("অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Admin permission required") }
        }
    }

    fun submitContribution(contribution: ContributionEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.submitContribution(contribution)
                .onSuccess {
                    postSuccess("অনুদানের তথ্য জমা হয়েছে (যাচাইয়ের অপেক্ষায়)", "Contribution recorded (pending verification)")
                    onSuccess()
                }
                .onFailure { postError("তথ্য জমা দেওয়া যায়নি", it.localizedMessage ?: "Failed to record contribution") }
        }
    }

    fun updateContributionStatus(id: String, status: ContributionStatus) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateContributionStatus(actor, id, status.name)
                .onSuccess { postSuccess("অনুদানের অবস্থা হালনাগাদ হয়েছে", "Contribution status updated") }
                .onFailure { postError("অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Admin permission required") }
        }
    }

    fun sendAnnouncement(title: String, body: String, emergency: Boolean) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.sendAnnouncement(actor, title, body, emergency)
                .onSuccess { postSuccess("ঘোষণা পাঠানো হয়েছে", "Announcement published") }
                .onFailure { postError("অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Admin permission required") }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val unreadIds = notifications.value.filter { !it.isRead }.map { it.id }
        viewModelScope.launch { repository.markAllNotificationsRead(unreadIds) }
    }

    fun setUserRoleBySuperAdmin(targetUid: String, role: UserRole) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.setUserRoleBySuperAdmin(actor, targetUid, role)
                .onSuccess { postSuccess("ভূমিকা পরিবর্তন হয়েছে", "User role updated") }
                .onFailure { postError("সুপার অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Super Admin required") }
        }
    }

    fun setUserSuspended(targetUid: String, suspended: Boolean) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.setUserSuspended(actor, targetUid, suspended)
                .onSuccess {
                    postSuccess(
                        if (suspended) "ব্যবহারকারী স্থগিত করা হয়েছে" else "ব্যবহারকারী পুনরায় সক্রিয় করা হয়েছে",
                        if (suspended) "User suspended" else "User restored"
                    )
                }
                .onFailure { postError("অনুমতি নেই", it.localizedMessage ?: "Permission denied") }
        }
    }

    fun saveAppSetting(key: String, value: String) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.saveAppSetting(actor, key, value)
                .onSuccess { postSuccess("সেটিং সংরক্ষিত হয়েছে", "Setting saved") }
                .onFailure { postError("সুপার অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Super Admin required") }
        }
    }

    fun saveDonationPaymentSettings(
        bkashNumber: String,
        bkashType: String,
        nagadNumber: String,
        nagadType: String,
        rocketNumber: String,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.saveDonationPaymentSettings(
                actor = actor,
                bkashNumber = bkashNumber,
                bkashType = bkashType,
                nagadNumber = nagadNumber,
                nagadType = nagadType,
                rocketNumber = rocketNumber,
                note = note
            )
                .onSuccess {
                    postSuccess("অনুদানের নম্বর সংরক্ষিত হয়েছে", "Donation numbers saved")
                    onSuccess()
                }
                .onFailure {
                    postError("অ্যাডমিন অনুমতি প্রয়োজন", it.localizedMessage ?: "Admin permission required")
                }
        }
    }
}
