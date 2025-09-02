package luka.cener.reserve.viewmodels

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import luka.cener.reserve.models.Club
import luka.cener.reserve.models.Court
import luka.cener.reserve.models.Reservation
import luka.cener.reserve.data.DataRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.Duration
import luka.cener.reserve.models.User
import luka.cener.reserve.models.MatchInvitation

enum class ReservationStatus {
    AVAILABLE,
    UNAVAILABLE,
    RESERVED,
    MY_RESERVATION,
    MY_PAST_RESERVATION
}

data class TimeSlot(
    val startTime: String,
    val endTime: String,
    val status: ReservationStatus,
    val reservation: Reservation? = null
)

@RequiresApi(Build.VERSION_CODES.O)
class ReservationViewModel(
    private val dataRepository: DataRepository

) : ViewModel() {
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()

    private val _club = MutableStateFlow<Club?>(null)
    val club: StateFlow<Club?> = _club.asStateFlow()

    private val _courts = MutableStateFlow<List<Court>>(emptyList())
    val courts: StateFlow<List<Court>> = _courts.asStateFlow()

    private val _reservations = MutableStateFlow<List<Reservation>>(emptyList())

    private val _currentDate = MutableStateFlow(LocalDate.now())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _showConfirmationDialog = MutableStateFlow(false)
    val showConfirmationDialog: StateFlow<Boolean> = _showConfirmationDialog.asStateFlow()

    private val _confirmationMessage = MutableStateFlow("")
    val confirmationMessage: StateFlow<String> = _confirmationMessage.asStateFlow()

    private val _showErrorDialog = MutableStateFlow(false)
    val showErrorDialog: StateFlow<Boolean> = _showErrorDialog.asStateFlow()

    private val _errorDialogMessage = MutableStateFlow("")
    val errorDialogMessage: StateFlow<String> = _errorDialogMessage.asStateFlow()

    private val _showInviteDialog = MutableStateFlow(false)
    val showInviteDialog: StateFlow<Boolean> = _showInviteDialog.asStateFlow()

    private val _showUserSearchDialog = MutableStateFlow(false)
    val showUserSearchDialog: StateFlow<Boolean> = _showUserSearchDialog.asStateFlow()

    private val _searchResults = MutableStateFlow<List<User>>(emptyList())
    val searchResults: StateFlow<List<User>> = _searchResults.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _pendingInvitation = MutableStateFlow<MatchInvitation?>(null)

    private var pendingCourtId: String? = null
    private var pendingCourtName: String? = null
    private var pendingStartTime: String? = null
    private var pendingEndTime: String? = null

    private val _pendingAction = MutableStateFlow<String?>(null)
    val pendingAction: StateFlow<String?> = _pendingAction.asStateFlow()

    private val timeSlots = listOf(
        "8:00" to "9:30",
        "9:30" to "11:00",
        "11:00" to "12:30",
        "12:30" to "14:00",
        "14:00" to "15:30",
        "15:30" to "17:00",
        "17:00" to "18:30",
        "18:30" to "20:00",
        "20:00" to "21:30"
    )

    private var registration: ListenerRegistration? = null

    init {
        startDailyResetScheduler()
        startTimeExpirationChecker()
    }

    private fun startDailyResetScheduler() {
        viewModelScope.launch {
            while (true) {
                val now = LocalDateTime.now()
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
                val minutesUntilMidnight = ChronoUnit.MINUTES.between(now, midnight)
                delay(minutesUntilMidnight * 60 * 1000L)
                val newDate = LocalDate.now()
                if (_currentDate.value != newDate) {
                    _currentDate.value = newDate
                    try {
                        dataRepository.checkAndResetAllClubsForNewDay()
                    } catch (e: Exception) {
                        _error.value = "Error resetting clubs for new day: ${e.message}"
                    }
                    _club.value?.id?.let { clubId ->
                        setupReservationsListener(clubId, getCurrentDateString())
                    }
                }
            }
        }
    }

    private fun startTimeExpirationChecker() {
        viewModelScope.launch {
            while (true) {
                _club.value?.id?.let { clubId ->
                    updateExpiredTimeSlots(clubId)
                }
                delay(5 * 60 * 1000L)
            }
        }
    }

    fun loadClubData(clubId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val clubData = dataRepository.getClub(clubId)
                _club.value = clubData
                val courtsData = dataRepository.getCourts(clubId)
                _courts.value = courtsData

                val currentDateString = getCurrentDateString()
                val anyReservationDate = dataRepository.getAnyReservationDate(clubId)
                if (anyReservationDate == null || anyReservationDate != currentDateString) {
                    dataRepository.updateReservationDates(clubId, currentDateString)
                }

                val reservationsData = dataRepository.getReservationsForDate(clubId, currentDateString)
                _reservations.value = reservationsData

                setupReservationsListener(clubId, currentDateString)

                updateExpiredTimeSlots(clubId)
            } catch (e: Exception) {
                _error.value = "Error loading club data: ${e.message}"
                _showErrorDialog.value = true
                _errorDialogMessage.value = "Error loading club data: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun setupReservationsListener(clubId: String, date: String) {
        registration?.remove()
        val query = firestore.collection("Clubs")
            .document(clubId)
            .collection("reservations")
            .whereEqualTo("date", date)
        registration = query.addSnapshotListener { snapshot, e ->
            if (e != null) {
                _error.value = "Error listening to reservations: ${e.message}"
                _showErrorDialog.value = true
                _errorDialogMessage.value = "Error listening to reservations: ${e.message}"
                return@addSnapshotListener
            }
            val reservationsList = snapshot?.documents?.mapNotNull { it.toObject(Reservation::class.java) } ?: emptyList()
            _reservations.value = reservationsList
        }
    }

    private suspend fun updateExpiredTimeSlots(clubId: String) {
        try {
            val currentTime = LocalTime.now()
            val todaysReservations = _reservations.value
            var hasUpdates = false

            todaysReservations.forEach { reservation ->
                val slotStartTime = LocalTime.parse(reservation.startTime, DateTimeFormatter.ofPattern("H:mm"))
                if (currentTime.isAfter(slotStartTime) && reservation.status == "available") {
                    dataRepository.updateReservationStatus(
                        clubId = clubId,
                        courtId = reservation.courtId,
                        startTime = reservation.startTime,
                        status = "unavailable",
                        userId = null,
                        userName = null
                    )
                    hasUpdates = true
                }
            }
        } catch (e: Exception) {
            _error.value = "Error updating expired time slots: ${e.message}"
            _showErrorDialog.value = true
            _errorDialogMessage.value = "Error updating expired time slots: ${e.message}"
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun getTimeSlotsForCourt(courtId: String): List<TimeSlot> {
        val courtReservations = _reservations.value.filter { it.courtId == courtId }
        val currentTime = LocalTime.now()
        val currentUserId = getCurrentUserId()

        return timeSlots.map { (startTime, endTime) ->
            val existingReservation = courtReservations.find {
                it.startTime == startTime && it.endTime == endTime
            }
            val slotStartTime = LocalTime.parse(startTime, DateTimeFormatter.ofPattern("H:mm"))
            val isTimeExpired = currentTime.isAfter(slotStartTime)

            val status = when {
                existingReservation?.userId == currentUserId &&
                        existingReservation.status == "reserved" &&
                        isTimeExpired -> ReservationStatus.MY_PAST_RESERVATION
                existingReservation?.userId == currentUserId &&
                        existingReservation.status == "reserved" -> ReservationStatus.MY_RESERVATION
                existingReservation?.status == "reserved" -> ReservationStatus.RESERVED
                isTimeExpired || existingReservation?.status == "unavailable" -> ReservationStatus.UNAVAILABLE
                else -> ReservationStatus.AVAILABLE
            }

            TimeSlot(
                startTime = startTime,
                endTime = endTime,
                status = status,
                reservation = existingReservation
            )
        }
    }

    private fun hasExistingReservation(): Boolean {
        val currentUserId = getCurrentUserId()
        return _reservations.value.any {
            it.userId == currentUserId && it.status == "reserved"
        }
    }

    private fun isReservationTimeExpired(startTime: String): Boolean {
        val currentTime = LocalTime.now()
        val slotStartTime = LocalTime.parse(startTime, DateTimeFormatter.ofPattern("H:mm"))
        return currentTime.isAfter(slotStartTime)
    }

    fun handleSlotClick(courtId: String, timeSlot: TimeSlot) {
        pendingCourtName = when(courtId) {
            "court1" -> "Court 1"
            "court2" -> "Court 2"
            "court3" -> "Court 3"
            else -> "Court"
        }

        when (timeSlot.status) {
            ReservationStatus.AVAILABLE -> {
                if (hasExistingReservation()) {
                    _errorDialogMessage.value = "You can only have one active reservation per day in this club."
                    _showErrorDialog.value = true
                } else {
                    pendingCourtId = courtId
                    pendingStartTime = timeSlot.startTime
                    pendingEndTime = timeSlot.endTime
                    _pendingAction.value = "reserve"
                    _confirmationMessage.value = "Do you want to reserve this time slot on ${pendingCourtName}?\n${timeSlot.startTime} - ${timeSlot.endTime}"
                    _showConfirmationDialog.value = true
                }
            }
            ReservationStatus.MY_RESERVATION -> {
                if (isReservationTimeExpired(timeSlot.startTime)) {
                    _errorDialogMessage.value = "This reservation has already passed."
                    _showErrorDialog.value = true
                } else {
                    pendingCourtId = courtId
                    pendingStartTime = timeSlot.startTime
                    pendingEndTime = timeSlot.endTime
                    _pendingAction.value = "manage"
                    _confirmationMessage.value = "What would you like to do with your reservation on ${pendingCourtName}?\n${timeSlot.startTime} - ${timeSlot.endTime}"
                    _showConfirmationDialog.value = true
                }
            }
            ReservationStatus.MY_PAST_RESERVATION -> {
                _errorDialogMessage.value = "This was your reservation. You cannot make any more reservations in this club today."
                _showErrorDialog.value = true
            }
            else -> {
            }
        }
    }

    private fun canCancelReservation(startTime: String): Boolean {
        val currentTime = LocalTime.now()
        val slotStartTime = LocalTime.parse(startTime, DateTimeFormatter.ofPattern("H:mm"))
        val timeDifference = Duration.between(currentTime, slotStartTime)

        return timeDifference.toHours() >= 2
    }

    fun confirmAction() {
        viewModelScope.launch {
            _isLoading.value = true
            _showConfirmationDialog.value = false

            try {
                val clubId = _club.value?.id ?: return@launch

                when (_pendingAction.value) {
                    "reserve" -> {
                        val actualUserId = getCurrentUserId()
                        val actualUserName = getCurrentUserName()
                        dataRepository.updateReservationStatus(
                            clubId = clubId,
                            courtId = pendingCourtId!!,
                            startTime = pendingStartTime!!,
                            status = "reserved",
                            userId = actualUserId,
                            userName = actualUserName
                        )
                    }
                    "cancel" -> {
                        dataRepository.cancelReservation(
                            clubId,
                            pendingCourtId!!,
                            pendingStartTime!!
                        )
                    }
                }
            } catch (e: Exception) {
                _errorDialogMessage.value = "Error processing reservation: ${e.message}"
                _showErrorDialog.value = true
            } finally {
                _isLoading.value = false
                clearPendingAction()
            }
        }
    }

    fun cancelAction() {
        _showConfirmationDialog.value = false
        clearPendingAction()
    }

    private fun clearPendingAction() {
        pendingCourtId = null
        pendingCourtName = null
        pendingStartTime = null
        pendingEndTime = null
        _pendingAction.value = null
    }

    fun dismissErrorDialog() {
        _showErrorDialog.value = false
        _errorDialogMessage.value = ""
    }

    fun clearError() {
        _error.value = null
    }

    private fun getCurrentDateString(): String {
        return _currentDate.value.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }

    private fun getCurrentUserId(): String {
        return dataRepository.getCurrentUserId() ?: "guest"
    }

    private suspend fun getCurrentUserName(): String {
        return try {
            val userId = dataRepository.getCurrentUserId()
            if (userId != null) {
                val userResult = dataRepository.getUserProfile(userId)
                if (userResult.isSuccess) {
                    val user = userResult.getOrNull()
                    "${user?.name ?: ""} ${user?.surname ?: ""}".trim()
                } else {
                    "Unknown User"
                }
            } else {
                "Guest"
            }
        } catch (_: Exception) {
            "Unknown User"
        }
    }

    override fun onCleared() {
        super.onCleared()
        registration?.remove()
        registration = null
    }

    @Deprecated("Use handleSlotClick instead")
    fun makeReservation(courtId: String, startTime: String, endTime: String, userId: String, userName: String) {
    }

    @Deprecated("Use handleSlotClick instead")
    fun cancelReservation(courtId: String, startTime: String, endTime: String) {
    }

    fun showInvitePlayer() {
        viewModelScope.launch {
            val clubData = _club.value
            val courtData = _courts.value.find { it.id == pendingCourtId }

            if (clubData != null && courtData != null && pendingStartTime != null && pendingEndTime != null) {
                val currentUserName = getCurrentUserName()

                val invitation = MatchInvitation(
                    reservationId = "",
                    inviterUserId = getCurrentUserId(),
                    inviterName = currentUserName,
                    clubId = clubData.id,
                    clubName = clubData.name,
                    courtId = courtData.id,
                    courtName = courtData.name,
                    date = getCurrentDateString(),
                    startTime = pendingStartTime!!,
                    endTime = pendingEndTime!!
                )
                _pendingInvitation.value = invitation
                _showInviteDialog.value = true
            }
            _showConfirmationDialog.value = false
        }
    }

    fun showUserSearch() {
        _showUserSearchDialog.value = true
        _searchQuery.value = ""
        _searchResults.value = emptyList()
    }

    fun dismissInviteDialog() {
        _showInviteDialog.value = false
        _pendingInvitation.value = null
        clearPendingAction()
    }

    fun dismissUserSearch() {
        _showUserSearchDialog.value = false
        _searchQuery.value = ""
        _searchResults.value = emptyList()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun searchUsers() {
        viewModelScope.launch {
            try {
                val result = dataRepository.searchUsers(_searchQuery.value)
                if (result.isSuccess) {
                    _searchResults.value = result.getOrNull() ?: emptyList()
                }
            } catch (_: Exception) {
                _searchResults.value = emptyList()
            }
        }
    }

    fun inviteUser(user: User) {
        viewModelScope.launch {
            try {
                _pendingInvitation.value?.let { invitation ->
                    val currentUserName = getCurrentUserName()

                    val completeInvitation = invitation.copy(
                        inviterName = currentUserName,
                        inviteeUserId = user.uid,
                        inviteeName = "${user.name} ${user.surname}".trim()
                    )

                    val result = dataRepository.createMatchInvitation(completeInvitation)

                    if (result.isSuccess) {
                        dismissUserSearch()
                        dismissInviteDialog()
                    }
                }
            } catch (e: Exception) {
                _errorDialogMessage.value = "Failed to send invitation: ${e.message}"
                _showErrorDialog.value = true
            }
        }
    }

    fun cancelReservationAction() {
        if (!canCancelReservation(pendingStartTime!!)) {
            _errorDialogMessage.value = "Cannot cancel reservation. Cancellations must be made at least 2 hours before the start time."
            _showErrorDialog.value = true
            _showConfirmationDialog.value = false
        } else {
            _pendingAction.value = "cancel"
            _confirmationMessage.value = "Do you want to cancel your reservation on ${pendingCourtName}?\n${pendingStartTime} - ${pendingEndTime}"
            _showConfirmationDialog.value = true
        }
    }
}