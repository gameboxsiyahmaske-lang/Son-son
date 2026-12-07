package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BarberCatalog
import com.example.data.model.ReminderOption
import com.example.data.model.ServiceItem
import com.example.data.remote.AppointmentModel
import com.example.data.remote.BarberBlockModel
import com.example.data.remote.RaksFirestoreRepository
import com.example.data.remote.RecentLoginRequiredException
import com.example.data.remote.ServiceModel
import com.example.data.remote.ShopReviewModel
import com.example.data.remote.ShopSettingsModel
import com.example.data.remote.StaffModel
import com.example.data.remote.UserProfileModel
import com.example.data.remote.UserRole
import com.example.reminder.ReminderScheduler
import com.example.util.DateTimeUtils
import com.example.util.DayOption
import com.example.util.WebAppUpdateChecker
import com.example.util.WebAppUpdateInfo
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppointmentsFilter(val label: String) {
    BOOKED("Dolu Randevular"),
    MINE("Benim Randevularım"),
    ALL("Tümü"),
    CANCELLED("İptal Edilenler")
}

data class BookingDraftState(
    val customerName: String = "",
    val customerPhone: String = "",
    val customerNote: String = "",
    val selectedService: ServiceItem = BarberCatalog.services.first(),
    val selectedStaffId: String? = null,
    val selectedDateIso: String = DateTimeUtils.todayIso(),
    val selectedTimeSlot: String? = null,
    val reminderOption: ReminderOption = ReminderOption.HOUR_1,
    val redeemLoyaltyReward: Boolean = false,
    val isSubmitting: Boolean = false
)

class RaksViewModel(
    private val repository: RaksFirestoreRepository,
    val currentUserId: String,
    private val userDisplayName: String,
    val currentUserEmail: String = "",
    private val appContext: Context
) : ViewModel() {

    val days: List<DayOption> = DateTimeUtils.upcomingDays(7)
    val isAdmin: Boolean
        get() = userRole.value == UserRole.ADMIN || repository.isCurrentUserAdmin(shopSettings.value)
    val isStaff: Boolean
        get() = userRole.value == UserRole.STAFF || userRole.value == UserRole.ADMIN

    private val _draft = MutableStateFlow(BookingDraftState(customerName = userDisplayName))
    val draft: StateFlow<BookingDraftState> = _draft.asStateFlow()

    private val _lastBookedAppointment = MutableStateFlow<Pair<AppointmentModel, ReminderOption>?>(null)
    val lastBookedAppointment: StateFlow<Pair<AppointmentModel, ReminderOption>?> =
        _lastBookedAppointment.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _appointmentsFilter = MutableStateFlow(AppointmentsFilter.BOOKED)
    val appointmentsFilter: StateFlow<AppointmentsFilter> = _appointmentsFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSubmittingReview = MutableStateFlow(false)
    val isSubmittingReview: StateFlow<Boolean> = _isSubmittingReview.asStateFlow()

    private val _webAppUpdateInfo = MutableStateFlow<WebAppUpdateInfo?>(null)
    val webAppUpdateInfo: StateFlow<WebAppUpdateInfo?> = _webAppUpdateInfo.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private val scheduledReviewNotificationIds = mutableSetOf<String>()
    private var profilePrefilled = false
    private var adminStaffChecked = false
    private var publicMirrorSynced = false
    private val prefs by lazy {
        appContext.getSharedPreferences("raks_prefs", Context.MODE_PRIVATE)
    }

    val staffState: StateFlow<UiState<List<StaffModel>>> = repository.observeStaff()
        .map<List<StaffModel>, UiState<List<StaffModel>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing staff", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Personel listesi alınamadı."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val appointmentsState: StateFlow<UiState<List<AppointmentModel>>> = repository.observeAppointments()
        .map<List<AppointmentModel>, UiState<List<AppointmentModel>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing appointments", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Randevular alınamadı."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val blocksState: StateFlow<List<BarberBlockModel>> = repository.observeBarberBlocks()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing blocks", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val userProfile: StateFlow<UserProfileModel?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user profile", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val shopSettings: StateFlow<ShopSettingsModel?> = repository.observeShopSettings()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing shop settings", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val remindersMap: StateFlow<Map<String, Int>> = repository.observeReminders()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap()
        )

    val reviewsState: StateFlow<UiState<List<ShopReviewModel>>> = repository.observeReviews()
        .map<List<ShopReviewModel>, UiState<List<ShopReviewModel>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing reviews", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Yorumlar alınamadı."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val servicesState: StateFlow<List<ServiceModel>> = repository.observeServices()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing services", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val allServices: StateFlow<List<ServiceItem>> = servicesState
        .map { list ->
            if (list.isEmpty()) BarberCatalog.services
            else list.map { it.toServiceItem() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), BarberCatalog.services)

    val activeServices: StateFlow<List<ServiceItem>> = allServices
        .map { list -> list.filter { it.active }.ifEmpty { list } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), BarberCatalog.services)

    val reviewsList: StateFlow<List<ShopReviewModel>> = reviewsState
        .map { (it as? UiState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val staffList: StateFlow<List<StaffModel>> = staffState
        .map { (it as? UiState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val activeStaff: StateFlow<List<StaffModel>> = staffList
        .map { list -> list.filter { it.active } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val userRole: StateFlow<UserRole> = combine(shopSettings, staffList) { settings, staff ->
        repository.determineUserRole(settings, staff)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UserRole.CUSTOMER)

    val currentStaffProfile: StateFlow<StaffModel?> = combine(userRole, staffList) { _, staff ->
        val email = currentUserEmail.trim().lowercase()
        if (email.isBlank()) null
        else staff.firstOrNull { it.email?.trim()?.lowercase() == email }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val allAppointments: StateFlow<List<AppointmentModel>> = appointmentsState
        .map { (it as? UiState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val bookedSlotsForSelection: StateFlow<Map<String, AppointmentModel>> =
        combine(_draft, allAppointments) { draftState, appointments ->
            val staffId = draftState.selectedStaffId ?: return@combine emptyMap()
            appointments
                .filter {
                    it.dateIso == draftState.selectedDateIso &&
                        it.staffId == staffId &&
                        it.status == AppointmentModel.STATUS_CONFIRMED
                }
                .associateBy { it.timeSlot }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val blockedSlotsForSelection: StateFlow<Map<String, BarberBlockModel>> =
        combine(_draft, blocksState) { draftState, blocks ->
            val staffId = draftState.selectedStaffId ?: return@combine emptyMap()
            blocks
                .filter { it.dateIso == draftState.selectedDateIso && it.staffId == staffId }
                .associateBy { it.timeSlot }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val dayOccupiedAppointments: StateFlow<List<AppointmentModel>> =
        combine(_draft, allAppointments) { draftState, appointments ->
            appointments
                .filter {
                    it.dateIso == draftState.selectedDateIso &&
                        it.status == AppointmentModel.STATUS_CONFIRMED
                }
                .sortedBy { it.timeSlot }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val filteredAppointments: StateFlow<List<AppointmentModel>> =
        combine(
            allAppointments,
            _appointmentsFilter,
            _searchQuery,
            userRole,
            currentStaffProfile
        ) { list, filter, query, role, staffProf ->
            val roleScoped = when (role) {
                UserRole.CUSTOMER -> list.filter { it.userId == currentUserId }
                UserRole.STAFF -> {
                    if (filter == AppointmentsFilter.ALL) list
                    else if (staffProf != null) {
                        list.filter { it.staffId == staffProf.id || it.userId == currentUserId }
                    } else {
                        list.filter { it.userId == currentUserId }
                    }
                }
                UserRole.ADMIN -> list
            }
            val byStatus = when (filter) {
                AppointmentsFilter.BOOKED ->
                    roleScoped.filter { it.status == AppointmentModel.STATUS_CONFIRMED }
                AppointmentsFilter.MINE ->
                    roleScoped.filter {
                        it.userId == currentUserId && it.bookingSource != AppointmentModel.SOURCE_MANUAL
                    }
                AppointmentsFilter.CANCELLED ->
                    roleScoped.filter { it.status == AppointmentModel.STATUS_CANCELLED }
                AppointmentsFilter.ALL -> roleScoped
            }
            val cleanQuery = query.trim().lowercase()
            if (cleanQuery.isEmpty()) {
                byStatus
            } else {
                byStatus.filter {
                    it.customerName.lowercase().contains(cleanQuery) ||
                        it.staffName.lowercase().contains(cleanQuery) ||
                        it.serviceName.lowercase().contains(cleanQuery)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureUserProfileInitialized(userDisplayName)
            repository.ensureDefaultStaffSeeded()
            repository.ensureDefaultServicesSeeded()
        }
        viewModelScope.launch {
            activeServices.collect { services ->
                if (services.isNotEmpty()) {
                    val currentSvc = _draft.value.selectedService
                    val updated = services.firstOrNull { it.id == currentSvc.id } ?: services.first()
                    if (updated != currentSvc) {
                        _draft.update { it.copy(selectedService = updated) }
                    }
                }
            }
        }
        viewModelScope.launch {
            activeStaff.collect { staff ->
                val currentId = _draft.value.selectedStaffId
                if (staff.isNotEmpty() && (currentId == null || staff.none { it.id == currentId })) {
                    val fav = userProfile.value?.favoriteStaffId
                    val target = staff.firstOrNull { it.id == fav } ?: staff.first()
                    _draft.update { it.copy(selectedStaffId = target.id) }
                }
            }
        }
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile != null && !profilePrefilled) {
                    profilePrefilled = true
                    _draft.update { cur ->
                        cur.copy(
                            customerName = profile.fullName.ifBlank { cur.customerName },
                            customerPhone = profile.phone.orEmpty(),
                            selectedStaffId = profile.favoriteStaffId ?: cur.selectedStaffId
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            combine(userRole, staffState) { role, state -> role to state }
                .collect { (role, state) ->
                    if (role == UserRole.ADMIN && !publicMirrorSynced) {
                        publicMirrorSynced = true
                        runCatching { repository.syncPublicShopMirror() }
                    }
                    if (!adminStaffChecked &&
                        role == UserRole.ADMIN &&
                        state is UiState.Success &&
                        currentUserEmail.isNotBlank() &&
                        !prefs.getBoolean("admin_staff_opt_out_$currentUserId", false)
                    ) {
                        adminStaffChecked = true
                        val cleanEmail = currentUserEmail.trim().lowercase()
                        if (state.data.none { it.email?.trim()?.lowercase() == cleanEmail }) {
                            repository.ensureAdminStaffRecordIfMissing(userDisplayName, currentUserEmail)
                        }
                    }
                }
        }
        viewModelScope.launch {
            allAppointments.collect { appts ->
                val now = System.currentTimeMillis()
                appts.filter {
                    it.userId == currentUserId &&
                        it.bookingSource != AppointmentModel.SOURCE_MANUAL &&
                        it.status == AppointmentModel.STATUS_CONFIRMED &&
                        (it.startEpochMillis + 30 * 60_000L) > now &&
                        it.id.isNotBlank() &&
                        it.id !in scheduledReviewNotificationIds
                }.forEach { appt ->
                    scheduledReviewNotificationIds.add(appt.id)
                    ReminderScheduler.schedulePostAppointmentReviewNotification(appContext, appt)
                }
            }
        }
    }

    fun updateCustomerName(value: String) {
        _draft.update { it.copy(customerName = value) }
    }

    fun updateCustomerPhone(value: String) {
        _draft.update { it.copy(customerPhone = value) }
    }

    fun updateCustomerNote(value: String) {
        _draft.update { it.copy(customerNote = value) }
    }

    fun selectService(service: ServiceItem) {
        _draft.update { it.copy(selectedService = service) }
    }

    fun selectStaff(staffId: String) {
        _draft.update { it.copy(selectedStaffId = staffId, selectedTimeSlot = null) }
    }

    fun selectDate(dateIso: String) {
        _draft.update { it.copy(selectedDateIso = dateIso, selectedTimeSlot = null) }
    }

    fun selectTimeSlot(slot: String) {
        _draft.update { it.copy(selectedTimeSlot = slot) }
    }

    fun selectReminderOption(option: ReminderOption) {
        _draft.update { it.copy(reminderOption = option) }
    }

    fun setRedeemLoyaltyReward(redeem: Boolean) {
        _draft.update { it.copy(redeemLoyaltyReward = redeem) }
    }

    fun toggleFavoriteStaff(staff: StaffModel) {
        val currentFav = userProfile.value?.favoriteStaffId
        val nextFav = if (currentFav == staff.id) null else staff.id
        viewModelScope.launch {
            repository.updateFavoriteStaff(nextFav).fold(
                onSuccess = {
                    _snackbarMessage.value = if (nextFav != null) {
                        "${staff.name} favori ustanız olarak kaydedildi."
                    } else {
                        "Favori usta tercihi kaldırıldı."
                    }
                },
                onFailure = {
                    _snackbarMessage.value = it.localizedMessage ?: "Favori güncellenemedi."
                }
            )
        }
    }

    fun setAppointmentsFilter(filter: AppointmentsFilter) {
        _appointmentsFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun saveUserProfileInfo() {
        val current = _draft.value
        viewModelScope.launch {
            repository.saveUserProfileInfo(current.customerName, current.customerPhone).fold(
                onSuccess = { _snackbarMessage.value = "Profil bilgileriniz kaydedildi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Bilgiler kaydedilemedi." }
            )
        }
    }

    fun addCurrentAdminAsStaff() {
        if (currentUserEmail.isBlank()) {
            _snackbarMessage.value = "Yönetici e-posta bilgisi bulunamadı."
            return
        }
        viewModelScope.launch {
            prefs.edit().putBoolean("admin_staff_opt_out_$currentUserId", false).apply()
            val existing = currentStaffProfile.value
            if (existing != null) {
                if (!existing.active) {
                    repository.toggleStaffActive(existing, staffList.value.size)
                }
                _snackbarMessage.value = "${existing.name} müşteri seçim listesinde aktif."
            } else {
                repository.ensureAdminStaffRecordIfMissing(userDisplayName, currentUserEmail).fold(
                    onSuccess = { _snackbarMessage.value = "Yönetici hesabınız berber kadrosuna eklendi." },
                    onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Kadrolama yapılamadı." }
                )
            }
        }
    }

    fun validateBookingStep(): Boolean {
        val settings = shopSettings.value
        if (settings != null && !settings.shopOpen) {
            _snackbarMessage.value = "Dükkan şu anda randevuya kapalı görünüyor."
            return false
        }
        val name = _draft.value.customerName.trim()
        if (name.isEmpty()) {
            _snackbarMessage.value = "Randevu almak için lütfen adınızı ve soyadınızı yazın."
            return false
        }
        if (name.split(Regex("\\s+")).size < 2) {
            _snackbarMessage.value = "Lütfen hem adınızı hem de soyadınızı yazın (ör. Ahmet Yılmaz)."
            return false
        }
        val selectedStaff = activeStaff.value.firstOrNull { it.id == _draft.value.selectedStaffId }
        if (selectedStaff == null) {
            _snackbarMessage.value = "Lütfen müsait bir personel seçin."
            return false
        }
        return true
    }

    fun confirmBooking(onSuccess: () -> Unit) {
        val current = _draft.value
        if (current.isSubmitting) return
        val settings = shopSettings.value
        if (settings != null && !settings.shopOpen) {
            _snackbarMessage.value = "Dükkan şu anda randevuya kapalı görünüyor."
            return
        }
        if (settings != null && !DateTimeUtils.isShopOpenOnDate(settings.workingDays, current.selectedDateIso)) {
            _snackbarMessage.value = "Dükkan seçilen günde (${settings.workingDays}) kapalı."
            return
        }
        val staff = staffList.value.firstOrNull { it.id == current.selectedStaffId }
        val timeSlot = current.selectedTimeSlot
        if (staff == null || timeSlot == null) {
            _snackbarMessage.value = "Lütfen gün, saat ve personel seçin."
            return
        }
        if (!staff.active) {
            _snackbarMessage.value = "${staff.name} şu anda izinli görünüyor."
            return
        }
        if (settings != null && !DateTimeUtils.isSlotWithinShopHours(settings.openTime, settings.closeTime, timeSlot)) {
            _snackbarMessage.value = "Seçilen saat dükkan çalışma saatleri dışında."
            return
        }
        if (!DateTimeUtils.isSlotWithinStaffSchedule(staff.workingHours, current.selectedDateIso, timeSlot)) {
            _snackbarMessage.value = "Seçilen saat ${staff.name} mesai saatleri dışında."
            return
        }

        val startMillis = DateTimeUtils.slotStartEpochMillis(current.selectedDateIso, timeSlot)

        val newAppointment = AppointmentModel(
            userId = currentUserId,
            customerName = current.customerName.trim(),
            serviceId = current.selectedService.id,
            serviceName = current.selectedService.name,
            priceTl = current.selectedService.priceTl.toLong().coerceAtLeast(0L),
            durationMinutes = current.selectedService.durationMinutes.toLong(),
            hairStyle = "—",
            beardStyle = "—",
            staffId = staff.id,
            staffName = staff.name,
            dateIso = current.selectedDateIso,
            timeSlot = timeSlot,
            startEpochMillis = startMillis,
            note = current.customerNote.trim().ifEmpty { null },
            status = AppointmentModel.STATUS_CONFIRMED
        )

        _draft.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val result = repository.bookAppointmentTransactional(
                appointment = newAppointment,
                phone = current.customerPhone,
                redeemLoyaltyReward = current.redeemLoyaltyReward
            )
            _draft.update { it.copy(isSubmitting = false) }
            result.fold(
                onSuccess = { saved ->
                    val reminderOpt = current.reminderOption
                    if (reminderOpt.minutesBefore != null) {
                        repository.setReminderConfig(saved.id, reminderOpt.minutesBefore)
                        ReminderScheduler.scheduleReminder(appContext, saved, reminderOpt.minutesBefore)
                    }
                    scheduledReviewNotificationIds.add(saved.id)
                    ReminderScheduler.schedulePostAppointmentReviewNotification(appContext, saved)
                    _lastBookedAppointment.value = saved to reminderOpt
                    _draft.update {
                        it.copy(
                            selectedTimeSlot = null,
                            customerNote = "",
                            redeemLoyaltyReward = false
                        )
                    }
                    onSuccess()
                },
                onFailure = { error ->
                    _snackbarMessage.value = error.localizedMessage ?: "Randevu kaydedilemedi."
                }
            )
        }
    }

    fun createManualAppointment(
        customerName: String,
        customerPhone: String,
        service: ServiceItem,
        staff: StaffModel,
        dateIso: String,
        timeSlot: String,
        note: String,
        markAsCompletedNow: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        val role = userRole.value
        if (role != UserRole.ADMIN && role != UserRole.STAFF) {
            _snackbarMessage.value = "Sadece yönetici ve personel manuel müşteri ekleyebilir."
            return
        }
        val myStaff = currentStaffProfile.value
        if (role == UserRole.STAFF && (myStaff == null || myStaff.id != staff.id)) {
            _snackbarMessage.value = "Personel sadece kendi adına müşteri ekleyebilir."
            return
        }
        val cleanName = customerName.trim()
        if (cleanName.length < 3) {
            _snackbarMessage.value = "Lütfen müşteri adını en az 3 karakter yazın."
            return
        }
        val targetStatus = if (markAsCompletedNow) {
            AppointmentModel.STATUS_COMPLETED
        } else {
            AppointmentModel.STATUS_CONFIRMED
        }
        val startMillis = DateTimeUtils.slotStartEpochMillis(dateIso, timeSlot)
        if (!markAsCompletedNow && startMillis <= System.currentTimeMillis() - 10 * 60_000L) {
            _snackbarMessage.value = "Geçmiş saatler için ileri randevu yerine 'Tıraş Tamamlandı' seçeneğini kullanın."
            return
        }

        val manualAppointment = AppointmentModel(
            userId = currentUserId,
            customerName = cleanName,
            customerPhone = customerPhone.trim().ifEmpty { null },
            serviceId = service.id,
            serviceName = service.name,
            priceTl = service.priceTl.toLong().coerceAtLeast(0L),
            durationMinutes = service.durationMinutes.toLong(),
            hairStyle = "—",
            beardStyle = "—",
            staffId = staff.id,
            staffName = staff.name,
            dateIso = dateIso,
            timeSlot = timeSlot,
            startEpochMillis = startMillis,
            note = note.trim().ifEmpty { null },
            bookingSource = AppointmentModel.SOURCE_MANUAL,
            createdByUid = currentUserId,
            status = targetStatus
        )

        viewModelScope.launch {
            repository.createManualAppointmentTransactional(manualAppointment).fold(
                onSuccess = { saved ->
                    _snackbarMessage.value = if (saved.status == AppointmentModel.STATUS_COMPLETED) {
                        "${saved.customerName} tıraş kaydı (${saved.staffName}) eklendi."
                    } else {
                        "${saved.customerName} için ${saved.timeSlot} randevusu (${saved.staffName}) oluşturuldu."
                    }
                    onSuccess()
                },
                onFailure = { error ->
                    _snackbarMessage.value = error.localizedMessage ?: "Müşteri kaydı eklenemedi."
                }
            )
        }
    }

    fun resetDraftForNewBooking() {
        val currentName = _draft.value.customerName
        val currentPhone = _draft.value.customerPhone
        val firstStaffId = activeStaff.value.firstOrNull()?.id
        val firstService = activeServices.value.firstOrNull() ?: BarberCatalog.services.first()
        _draft.value = BookingDraftState(
            customerName = currentName,
            customerPhone = currentPhone,
            selectedService = firstService,
            selectedStaffId = firstStaffId,
            selectedDateIso = DateTimeUtils.todayIso()
        )
    }

    fun rebookFrom(appointment: AppointmentModel, onReady: () -> Unit) {
        val service = activeServices.value.firstOrNull { it.id == appointment.serviceId }
            ?: activeServices.value.firstOrNull()
            ?: BarberCatalog.services.first()
        val matchingStaff = activeStaff.value.firstOrNull { it.id == appointment.staffId }
            ?: activeStaff.value.firstOrNull()
        _draft.update {
            it.copy(
                customerName = appointment.customerName,
                selectedService = service,
                selectedStaffId = matchingStaff?.id,
                selectedDateIso = DateTimeUtils.todayIso(),
                selectedTimeSlot = null,
                redeemLoyaltyReward = false
            )
        }
        onReady()
    }

    fun cancelAppointment(appointment: AppointmentModel) {
        viewModelScope.launch {
            repository.cancelAppointmentTransactional(appointment).fold(
                onSuccess = {
                    ReminderScheduler.cancelReminder(appContext, appointment.id)
                    ReminderScheduler.cancelPostAppointmentReviewNotification(appContext, appointment.id)
                    _snackbarMessage.value = "Randevu iptal edildi."
                },
                onFailure = { error ->
                    _snackbarMessage.value = error.localizedMessage ?: "İptal işlemi başarısız."
                }
            )
        }
    }

    fun updateAppointmentReminder(appointment: AppointmentModel, option: ReminderOption) {
        viewModelScope.launch {
            repository.setReminderConfig(appointment.id, option.minutesBefore)
            ReminderScheduler.scheduleReminder(appContext, appointment, option.minutesBefore)
            _snackbarMessage.value = if (option.minutesBefore != null) {
                "Hatırlatıcı ayarlandı: ${option.label}"
            } else {
                "Hatırlatıcı kapatıldı."
            }
        }
    }

    fun addStaff(
        name: String,
        role: String,
        workingHours: String,
        photoUri: Uri?,
        email: String? = null,
        isOwnerAdmin: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addStaff(name, role, workingHours, photoUri, email, isOwnerAdmin).fold(
                onSuccess = { _snackbarMessage.value = "Yeni personel başarıyla eklendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Personel eklenemedi." }
            )
        }
    }

    fun updateStaffWorkingHours(staff: StaffModel, workingHours: String) {
        viewModelScope.launch {
            repository.updateStaffWorkingHours(staff, workingHours).fold(
                onSuccess = { _snackbarMessage.value = "${staff.name} çalışma saatleri güncellendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Saatler güncellenemedi." }
            )
        }
    }

    fun updateStaffDetails(
        staff: StaffModel,
        name: String,
        role: String,
        workingHours: String,
        email: String?,
        isOwnerAdmin: Boolean
    ) {
        viewModelScope.launch {
            repository.updateStaffDetails(staff, name, role, workingHours, email, isOwnerAdmin).fold(
                onSuccess = { _snackbarMessage.value = "${staff.name} bilgileri güncellendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Güncelleme yapılamadı." }
            )
        }
    }

    fun updateStaffPhoto(staff: StaffModel, photoUri: Uri) {
        viewModelScope.launch {
            repository.updateStaffPhoto(staff, photoUri).fold(
                onSuccess = { _snackbarMessage.value = "Personel fotoğrafı güncellendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Fotoğraf güncellenemedi." }
            )
        }
    }

    fun toggleStaffActive(staff: StaffModel) {
        viewModelScope.launch {
            repository.toggleStaffActive(staff, staffList.value.size).fold(
                onSuccess = {
                    val stateText = if (!staff.active) "müsait" else "izinli"
                    _snackbarMessage.value = "${staff.name} $stateText olarak işaretlendi."
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Durum güncellenemedi." }
            )
        }
    }

    fun removeStaff(staff: StaffModel, alsoRemoveAdminAccess: Boolean = false) {
        viewModelScope.launch {
            repository.removeStaff(staff, staffList.value.size, alsoRemoveAdminAccess).fold(
                onSuccess = {
                    val myEmail = currentUserEmail.trim().lowercase()
                    if (myEmail.isNotBlank() && staff.email?.trim()?.lowercase() == myEmail) {
                        prefs.edit().putBoolean("admin_staff_opt_out_$currentUserId", true).apply()
                    }
                    _snackbarMessage.value = if (alsoRemoveAdminAccess && !staff.email.isNullOrBlank()) {
                        "${staff.name} kadrodan ve yöneticilikten çıkarıldı (Normal Kullanıcı)."
                    } else {
                        "Personel listeden çıkarıldı."
                    }
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Personel çıkarılamadı." }
            )
        }
    }

    fun promoteStaffToAdmin(staff: StaffModel) {
        viewModelScope.launch {
            repository.promoteStaffToAdmin(staff).fold(
                onSuccess = {
                    _snackbarMessage.value = "${staff.name} yönetici yetkisine yükseltildi."
                },
                onFailure = {
                    _snackbarMessage.value = it.localizedMessage ?: "Yönetici yapılamadı."
                }
            )
        }
    }

    fun demoteAdminToStaff(email: String, fallbackName: String = "") {
        viewModelScope.launch {
            val existingStaff = staffList.value.firstOrNull {
                it.email?.trim()?.lowercase() == email.trim().lowercase()
            }
            val openT = shopSettings.value?.openTime ?: "09:00"
            val closeT = shopSettings.value?.closeTime ?: "23:00"
            val daysLabel = shopSettings.value?.workingDays ?: "Her Gün"
            val defaultHours = "$daysLabel · $openT - $closeT"
            repository.demoteAdminToStaff(
                email = email,
                fallbackName = existingStaff?.name ?: fallbackName,
                workingHours = existingStaff?.workingHours ?: defaultHours
            ).fold(
                onSuccess = {
                    _snackbarMessage.value = "$email yönetici yetkisinden alınıp personele çevrildi."
                },
                onFailure = {
                    _snackbarMessage.value = it.localizedMessage ?: "Personele çevrilemedi."
                }
            )
        }
    }

    fun toggleBarberBreak(
        staff: StaffModel,
        dateIso: String,
        timeSlot: String,
        existingBlock: BarberBlockModel?
    ) {
        viewModelScope.launch {
            repository.toggleBarberBreakBlock(staff, dateIso, timeSlot, existingBlock).fold(
                onSuccess = {
                    _snackbarMessage.value = if (existingBlock != null) {
                        "$timeSlot saati tekrar randevuya açıldı."
                    } else {
                        "$timeSlot saati mola olarak kapatıldı."
                    }
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Saat güncellenemedi." }
            )
        }
    }

    fun blockStaffFullDay(staff: StaffModel, dateIso: String, reason: String = "Tam Gün İzinli") {
        viewModelScope.launch {
            repository.blockStaffFullDay(staff, dateIso, reason).fold(
                onSuccess = { _snackbarMessage.value = "${staff.name} için $dateIso günü izinli olarak kapatıldı." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Gün kapatılamadı." }
            )
        }
    }

    fun unblockStaffFullDay(staff: StaffModel, dateIso: String) {
        viewModelScope.launch {
            repository.unblockStaffFullDay(staff, dateIso).fold(
                onSuccess = { _snackbarMessage.value = "${staff.name} için $dateIso izin kaldırıldı, randevuya açıldı." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "İzin kaldırılamadı." }
            )
        }
    }

    fun addAdminEmail(email: String) {
        viewModelScope.launch {
            repository.addAdminEmail(email).fold(
                onSuccess = { _snackbarMessage.value = "$email yönetici olarak yetkilendirildi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Yönetici eklenemedi." }
            )
        }
    }

    fun removeAdminEmail(email: String, alsoRemoveFromStaff: Boolean = false) {
        viewModelScope.launch {
            repository.removeAdminEmail(email, alsoRemoveFromStaff).fold(
                onSuccess = {
                    _snackbarMessage.value = if (alsoRemoveFromStaff) {
                        "$email hem yöneticilikten hem personel kadrosundan çıkarıldı (Normal Kullanıcı)."
                    } else {
                        "$email yöneticilikten çıkarıldı."
                    }
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Yönetici çıkarılamadı." }
            )
        }
    }

    fun updateShopHoursAndAnnouncement(
        openTime: String,
        closeTime: String,
        workingDays: String,
        shopAddress: String,
        announcement: String,
        shopOpen: Boolean
    ) {
        viewModelScope.launch {
            repository.saveShopHoursAndAnnouncement(
                openTime = openTime,
                closeTime = closeTime,
                workingDays = workingDays,
                shopAddress = shopAddress,
                announcement = announcement,
                shopOpen = shopOpen
            ).fold(
                onSuccess = { _snackbarMessage.value = "Dükkan adresi, saatleri ve durumu güncellendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Ayarlar kaydedilemedi." }
            )
        }
    }

    fun updateShopSettings(announcement: String, shopOpen: Boolean) {
        val current = shopSettings.value
        updateShopHoursAndAnnouncement(
            openTime = current?.openTime ?: "09:00",
            closeTime = current?.closeTime ?: "23:00",
            workingDays = current?.workingDays ?: "Her Gün",
            shopAddress = current?.shopAddress ?: BarberCatalog.SHOP_ADDRESS,
            announcement = announcement,
            shopOpen = shopOpen
        )
    }

    fun updateDownloadLinks(
        downloadPageUrl: String,
        apkDownloadUrl: String,
        iosDownloadUrl: String,
        latestVersionCode: Long = 2L,
        latestVersionName: String = "1.1",
        updateNotes: String = ""
    ) {
        viewModelScope.launch {
            repository.saveDownloadLinks(
                downloadPageUrl = downloadPageUrl,
                apkDownloadUrl = apkDownloadUrl,
                iosDownloadUrl = iosDownloadUrl,
                latestVersionCode = latestVersionCode,
                latestVersionName = latestVersionName,
                updateNotes = updateNotes
            ).fold(
                onSuccess = { _snackbarMessage.value = "Uygulama sürüm, QR ve indirme linkleri kaydedildi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Linkler kaydedilemedi." }
            )
        }
    }

    fun updatePriceVisibility(showPrices: Boolean) {
        viewModelScope.launch {
            repository.savePriceVisibility(showPrices).fold(
                onSuccess = {
                    _snackbarMessage.value = if (showPrices) {
                        "Fiyatlar müşterilere görünür yapıldı."
                    } else {
                        "Fiyatlar müşterilerden gizlendi."
                    }
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Fiyat ayarı kaydedilemedi." }
            )
        }
    }

    fun updateLoyaltySettings(
        enabled: Boolean,
        pointsPerVisit: Long,
        targetPoints: Long,
        rewardTitle: String,
        rewardNote: String
    ) {
        viewModelScope.launch {
            repository.saveLoyaltySettings(
                enabled = enabled,
                pointsPerVisit = pointsPerVisit,
                targetPoints = targetPoints,
                rewardTitle = rewardTitle,
                rewardNote = rewardNote
            ).fold(
                onSuccess = {
                    _snackbarMessage.value = if (enabled) {
                        "Sadakat & puan ayarları kaydedildi ve aktif edildi."
                    } else {
                        "Sadakat / puan sistemi kapatıldı. Yeni randevularda puan sayılmayacak."
                    }
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Sadakat ayarları kaydedilemedi." }
            )
        }
    }

    fun addService(name: String, subtitle: String, durationMinutes: Int, priceTl: Int) {
        viewModelScope.launch {
            val nextOrder = (allServices.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
            repository.addService(name, subtitle, durationMinutes, priceTl, nextOrder).fold(
                onSuccess = { _snackbarMessage.value = "Yeni hizmet eklendi: $name" },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Hizmet eklenemedi." }
            )
        }
    }

    fun updateService(
        serviceId: String,
        name: String,
        subtitle: String,
        durationMinutes: Int,
        priceTl: Int,
        active: Boolean
    ) {
        viewModelScope.launch {
            repository.updateService(serviceId, name, subtitle, durationMinutes, priceTl, active).fold(
                onSuccess = { _snackbarMessage.value = "$name güncellendi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Hizmet güncellenemedi." }
            )
        }
    }

    fun deleteService(serviceId: String) {
        viewModelScope.launch {
            repository.deleteService(serviceId, allServices.value.size).fold(
                onSuccess = { _snackbarMessage.value = "Hizmet silindi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Hizmet silinemedi." }
            )
        }
    }

    fun updateAppointmentStatus(appointment: AppointmentModel, newStatus: String) {
        viewModelScope.launch {
            repository.updateAppointmentStatus(appointment, newStatus).fold(
                onSuccess = {
                    if (newStatus == AppointmentModel.STATUS_CANCELLED) {
                        ReminderScheduler.cancelReminder(appContext, appointment.id)
                        ReminderScheduler.cancelPostAppointmentReviewNotification(appContext, appointment.id)
                    }
                    _snackbarMessage.value = when (newStatus) {
                        AppointmentModel.STATUS_COMPLETED -> "${appointment.customerName} randevusu tamamlandı."
                        AppointmentModel.STATUS_NO_SHOW -> "${appointment.customerName} gelmedi olarak işaretlendi."
                        AppointmentModel.STATUS_CANCELLED -> "Randevu iptal edildi."
                        else -> "Randevu durumu güncellendi."
                    }
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Durum güncellenemedi." }
            )
        }
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun submitReview(
        authorName: String,
        rating: Int,
        comment: String,
        staffName: String?,
        serviceName: String?,
        redirectedToGoogle: Boolean,
        onSuccess: (ShopReviewModel) -> Unit = {}
    ) {
        if (_isSubmittingReview.value) return
        _isSubmittingReview.value = true
        viewModelScope.launch {
            val result = repository.submitReview(
                authorName = authorName,
                rating = rating,
                comment = comment,
                staffName = staffName,
                serviceName = serviceName,
                redirectedToGoogle = redirectedToGoogle
            )
            _isSubmittingReview.value = false
            result.fold(
                onSuccess = { saved ->
                    _snackbarMessage.value = "Yorumunuz kaydedildi."
                    onSuccess(saved)
                },
                onFailure = { error ->
                    _snackbarMessage.value = error.localizedMessage ?: "Yorum kaydedilemedi."
                }
            )
        }
    }

    fun deleteReview(review: ShopReviewModel) {
        viewModelScope.launch {
            repository.deleteReview(review, isAdminOverride = isAdmin).fold(
                onSuccess = { _snackbarMessage.value = "Yorum silindi." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Yorum silinemedi." }
            )
        }
    }

    fun hasCurrentUserReviewed(reviews: List<ShopReviewModel>): Boolean {
        return reviews.any { it.userId == currentUserId }
    }

    fun canManageReview(review: ShopReviewModel): Boolean {
        return isAdmin || review.userId == currentUserId
    }

    fun canManageStaff(staff: StaffModel): Boolean {
        return isAdmin
    }

    fun canEditStaffSchedule(staff: StaffModel): Boolean {
        if (isAdmin) return true
        val email = currentUserEmail.trim().lowercase()
        return email.isNotBlank() && staff.email?.trim()?.lowercase() == email
    }

    fun checkWebAppForUpdates(silent: Boolean = false) {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            val info = WebAppUpdateChecker.fetchLatestManifest(shopSettings.value?.downloadPageUrl)
            if (info.checkedSuccessfully) {
                _webAppUpdateInfo.value = info
                if (!silent) {
                    val installedCode = com.example.BuildConfig.VERSION_CODE.toLong()
                    _snackbarMessage.value = if (info.versionCode > installedCode) {
                        "Web App üzerinden yeni güncelleme bulundu: v${info.versionName}"
                    } else {
                        "Uygulamanız güncel (v${com.example.BuildConfig.VERSION_NAME})."
                    }
                }
            } else if (!silent) {
                _snackbarMessage.value = "Web App sürüm bilgisine şu an ulaşılamadı."
            }
            _isCheckingUpdate.value = false
        }
    }

    fun canCancelAppointment(appointment: AppointmentModel): Boolean {
        return isAdmin || appointment.userId == currentUserId
    }

    fun deleteCurrentAccount(
        forceAfterReauth: Boolean = false,
        onDeleted: () -> Unit,
        onRequiresRecentLogin: () -> Unit
    ) {
        if (_isDeletingAccount.value) return
        _isDeletingAccount.value = true
        viewModelScope.launch {
            val result = repository.deleteCurrentUserAccount(forceAfterReauth = forceAfterReauth)
            _isDeletingAccount.value = false
            result.fold(
                onSuccess = {
                    prefs.edit().remove("admin_staff_opt_out_$currentUserId").apply()
                    onDeleted()
                },
                onFailure = { error ->
                    if (error is RecentLoginRequiredException) {
                        onRequiresRecentLogin()
                    } else {
                        _snackbarMessage.value = error.localizedMessage
                            ?: "Hesap silinemedi. Lütfen tekrar deneyin."
                    }
                }
            )
        }
    }

    private companion object {
        const val TAG = "RaksViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
