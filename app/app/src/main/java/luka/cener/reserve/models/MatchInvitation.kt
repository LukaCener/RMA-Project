package luka.cener.reserve.models

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class MatchInvitation(
    val id: String = "",
    val reservationId: String = "",
    val inviterUserId: String = "",
    val inviterName: String = "",
    val inviteeUserId: String = "",
    val inviteeName: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val courtId: String = "",
    val courtName: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val status: InvitationStatus = InvitationStatus.PENDING,
    @ServerTimestamp
    val timestamp: Date? = null
)