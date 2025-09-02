package luka.cener.reserve.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import luka.cener.reserve.data.DataRepository
import luka.cener.reserve.models.AppNotification
import luka.cener.reserve.models.InvitationStatus
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import android.content.Context

class NotificationsViewModel(
    private val context: Context,
    private val dataRepository: DataRepository = DataRepository(context = context),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ViewModel() {

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedNotification = MutableStateFlow<AppNotification?>(null)
    val selectedNotification: StateFlow<AppNotification?> = _selectedNotification.asStateFlow()

    private val _showNotificationDialog = MutableStateFlow(false)
    val showNotificationDialog: StateFlow<Boolean> = _showNotificationDialog.asStateFlow()

    private var notificationListener: ListenerRegistration? = null

    init {
        loadNotifications()
        startListeningForNotifications()
    }

    private fun startListeningForNotifications() {
        val userId = dataRepository.getCurrentUserId() ?: return

        notificationListener = firestore.collection("Notifications")
            .whereEqualTo("recipientUserId", userId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener

                val notifications = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(AppNotification::class.java)?.copy(id = doc.id)
                } ?: emptyList()

                _notifications.value = notifications
            }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val userId = dataRepository.getCurrentUserId() ?: return@launch
                val result = dataRepository.getUserNotifications(userId)
                if (result.isSuccess) {
                    _notifications.value = result.getOrNull() ?: emptyList()
                }
            } catch (_: Exception) {
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onNotificationClick(notification: AppNotification) {
        _selectedNotification.value = notification
        _showNotificationDialog.value = true

        if (!notification.read) {
            viewModelScope.launch {
                dataRepository.markNotificationAsRead(notification.id)
            }
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            try {
                val userId = dataRepository.getCurrentUserId() ?: return@launch
                val result = dataRepository.clearAllUserNotifications(userId)
                if (result.isSuccess) {
                    _notifications.value = emptyList()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun dismissNotificationDialog() {
        _showNotificationDialog.value = false
        _selectedNotification.value = null
    }

    fun respondToInvitation(invitationId: String, response: InvitationStatus) {
        viewModelScope.launch {
            try {
                dataRepository.respondToInvitation(invitationId, response)
            } catch (_: Exception) {
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        notificationListener?.remove()
    }
}