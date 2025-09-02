package luka.cener.reserve.models

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

enum class NotificationType {
    REMINDER,
    INVITATION,
    INVITATION_RESPONSE
}

enum class InvitationStatus {
    PENDING,
    ACCEPTED,
    DECLINED
}

data class AppNotification(
    val id: String = "",
    val recipientUserId: String = "",
    val title: String = "",
    val message: String = "",
    val type: NotificationType = NotificationType.REMINDER,
    val read: Boolean = false,
    @ServerTimestamp
    val timestamp: Date? = null,

    val reservationId: String? = null,
    val clubName: String? = null,
    val courtName: String? = null,
    val reservationTime: String? = null,

    val inviterUserId: String? = null,
    val inviterName: String? = null,
    val invitationId: String? = null,
    val clubId: String? = null,
    val courtId: String? = null,
    val matchTime: String? = null,
    val status: InvitationStatus? = null
)