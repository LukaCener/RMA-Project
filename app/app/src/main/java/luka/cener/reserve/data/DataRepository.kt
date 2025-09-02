package luka.cener.reserve.data

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import luka.cener.reserve.models.AppNotification
import luka.cener.reserve.models.Club
import luka.cener.reserve.models.Court
import luka.cener.reserve.models.InvitationStatus
import luka.cener.reserve.models.MatchInvitation
import luka.cener.reserve.models.NotificationType
import luka.cener.reserve.models.Reservation
import luka.cener.reserve.models.User
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import luka.cener.reserve.services.NotificationManagerService

class DataRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val context: Context? = null
) {
    private val notificationService by lazy {
        context?.let { NotificationManagerService(it) }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> {
        return try {
            auth.signInWithEmailAndPassword(email, password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signUp(email: String, password: String): Result<Unit> {
        return try {
            auth.createUserWithEmailAndPassword(email, password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createUserProfile(user: User): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid ?: throw Exception("User not authenticated")
            firestore.collection("Users").document(uid).set(user).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserProfile(uid: String): Result<User> {
        return try {
            val snapshot = firestore.collection("Users").document(uid).get().await()
            val user = snapshot.toObject(User::class.java) ?: User()
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        auth.signOut()
    }

    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    suspend fun getClubs(): List<Club> {
        return try {
            val snapshot = firestore.collection("Clubs").get().await()
            snapshot.documents.mapNotNull { document ->
                document.toObject(Club::class.java)?.copy(id = document.id, imageUrl = document.getString("imageUrl"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun updateUserProfile(user: User): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid ?: throw Exception("User not authenticated")
            firestore.collection("Users").document(uid).set(user).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun isEmailAlreadyUsed(email: String): Result<Boolean> {
        return try {
            val currentUserEmail = auth.currentUser?.email
            if (email == currentUserEmail) {
                return Result.success(false)
            }
            val signInMethods = auth.fetchSignInMethodsForEmail(email).await()
            val isUsedInAuth = signInMethods.signInMethods?.isNotEmpty() == true
            val firestoreQuery = firestore.collection("Users")
                .whereEqualTo("email", email)
                .get()
                .await()
            val isUsedInFirestore = !firestoreQuery.isEmpty
            Result.success(isUsedInAuth || isUsedInFirestore)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAuthEmail(newEmail: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not authenticated")
            currentUser.updateEmail(newEmail).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid ?: throw Exception("User not authenticated")
            firestore.collection("Users").document(uid).delete().await()
            auth.currentUser?.delete()?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getClub(clubId: String): Club? {
        return try {
            val document = firestore.collection("Clubs")
                .document(clubId)
                .get()
                .await()
            if (document.exists()) {
                document.toObject(Club::class.java)?.copy(id = document.id)
            } else {
                null
            }
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun getCourts(clubId: String): List<Court> {
        return try {
            val snapshot = firestore.collection("Clubs")
                .document(clubId)
                .collection("courts")
                .get()
                .await()
            snapshot.documents.mapNotNull { document ->
                document.toObject(Court::class.java)
            }
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun getReservationsForDate(clubId: String, date: String): List<Reservation> {
        return try {
            val snapshot = firestore.collection("Clubs")
                .document(clubId)
                .collection("reservations")
                .whereEqualTo("date", date)
                .get()
                .await()
            snapshot.documents.mapNotNull { document ->
                document.toObject(Reservation::class.java)
            }
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun getAnyReservationDate(clubId: String): String? {
        return try {
            val snapshot = firestore.collection("Clubs")
                .document(clubId)
                .collection("reservations")
                .limit(1)
                .get()
                .await()
            snapshot.documents.firstOrNull()?.getString("date")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateReservationDates(clubId: String, currentDate: String) {
        try {
            val clubDocument = firestore.collection("Clubs").document(clubId)
            val reservationsCollection = clubDocument.collection("reservations")
            val reservationDocuments = reservationsCollection.get().await()

            if (reservationDocuments.isEmpty) {
                createAvailableSlots(clubId, currentDate)
            } else {
                reservationDocuments.documents.forEach { document ->
                    reservationsCollection.document(document.id)
                        .update(
                            mapOf(
                                "date" to currentDate,
                                "status" to "available",
                                "userId" to "userId",
                                "userName" to "user name"
                            )
                        )
                        .await()
                }
            }
        } catch (e: Exception) {
            throw Exception("Failed to update reservation dates: ${e.message}")
        }
    }

    private suspend fun createAvailableSlots(clubId: String, date: String) {
        try {
            val courts = getCourts(clubId)
            val timeSlots = listOf(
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
            courts.forEach { court ->
                timeSlots.forEach { (startTime, endTime) ->
                    val reservation = Reservation(
                        courtId = court.id,
                        date = date,
                        startTime = startTime,
                        endTime = endTime,
                        status = "available",
                        userId = "userId",
                        userName = "user name"
                    )
                    firestore.collection("Clubs")
                        .document(clubId)
                        .collection("reservations")
                        .add(reservation)
                        .await()
                }
            }
        } catch (e: Exception) {
            throw Exception("Failed to create available slots: ${e.message}")
        }
    }

    suspend fun updateReservationStatus(
        clubId: String,
        courtId: String,
        startTime: String,
        status: String,
        userId: String?,
        userName: String?
    ) {
        try {
            val clubDocument = firestore.collection("Clubs").document(clubId)
            val reservationsCollection = clubDocument.collection("reservations")
            val query = reservationsCollection
                .whereEqualTo("courtId", courtId)
                .whereEqualTo("startTime", startTime)
                .get()
                .await()
            if (query.documents.isNotEmpty()) {
                val reservationDocument = query.documents.first()
                val updates = mutableMapOf<String, Any>("status" to status)
                if (userId != null) updates["userId"] = userId
                if (userName != null) updates["userName"] = userName
                reservationDocument.reference.update(updates).await()
            } else {
                throw Exception("Reservation not found for courtId: $courtId, startTime: $startTime")
            }
        } catch (e: Exception) {
            throw Exception("Failed to update reservation: ${e.message}")
        }
    }

    suspend fun cancelReservation(clubId: String, courtId: String, startTime: String) {
        try {
            updateReservationStatus(
                clubId = clubId,
                courtId = courtId,
                startTime = startTime,
                status = "available",
                userId = "userId",
                userName = "user name"
            )
        } catch (e: Exception) {
            throw e
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun checkAndResetAllClubsForNewDay(): Result<Unit> {
        return try {
            val currentDate = getCurrentDateString()
            val clubs = getClubs()

            // Check if any club needs reset (if one needs it, assume all do)
            val needsReset = clubs.any { club ->
                val anyReservationDate = getAnyReservationDate(club.id)
                anyReservationDate == null || anyReservationDate != currentDate
            }

            if (needsReset) {
                // Reset all clubs
                clubs.forEach { club ->
                    updateReservationDates(club.id, currentDate)
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun getCurrentDateString(): String {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }

    // NOTIFICATIONS
    suspend fun saveNotification(notification: AppNotification): Result<String> {
        return try {
            val docRef = firestore.collection("Notifications").add(notification).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserNotifications(userId: String): Result<List<AppNotification>> {
        return try {
            val snapshot = firestore.collection("Notifications")
                .whereEqualTo("recipientUserId", userId)
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .await()

            val notifications = snapshot.documents.mapNotNull { doc ->
                doc.toObject(AppNotification::class.java)?.copy(id = doc.id)
            }
            Result.success(notifications)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markNotificationAsRead(notificationId: String): Result<Unit> {
        return try {
            firestore.collection("Notifications")
                .document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearAllUserNotifications(userId: String): Result<Unit> {
        return try {
            val snapshot = firestore.collection("Notifications")
                .whereEqualTo("recipientUserId", userId)
                .get()
                .await()

            val batch = firestore.batch()
            snapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            batch.commit().await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // MATCH INVITATIONS
    suspend fun createMatchInvitation(invitation: MatchInvitation): Result<String> {
        return try {
            val docRef = firestore.collection("Invitations").add(invitation).await()

            // Create notification document for INVITEE (app notification only)
            val notification = AppNotification(
                recipientUserId = invitation.inviteeUserId,
                title = "Match Invitation",
                message = "${invitation.inviterName} invites you to a match at ${invitation.clubName}!",
                type = NotificationType.INVITATION,
                inviterUserId = invitation.inviterUserId,
                inviterName = invitation.inviterName,
                invitationId = docRef.id,
                clubId = invitation.clubId,
                clubName = invitation.clubName,
                courtId = invitation.courtId,
                matchTime = "${invitation.startTime} - ${invitation.endTime}"
            )

            saveNotification(notification)

            showLocalInvitationSentNotification(invitation.inviteeName, invitation.clubName)

            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun respondToInvitation(invitationId: String, response: InvitationStatus): Result<Unit> {
        return try {
            firestore.collection("Invitations")
                .document(invitationId)
                .update("status", response)
                .await()

            val invitationDoc = firestore.collection("Invitations")
                .document(invitationId)
                .get()
                .await()

            val invitation = invitationDoc.toObject(MatchInvitation::class.java)

            invitation?.let {
                val responseMessage = when (response) {
                    InvitationStatus.ACCEPTED -> "${it.inviteeName} accepted your match invitation!"
                    InvitationStatus.DECLINED -> "${it.inviteeName} declined your match invitation."
                    else -> ""
                }

                if (responseMessage.isNotEmpty()) {
                    val notification = AppNotification(
                        recipientUserId = it.inviterUserId,
                        title = "Invitation Response",
                        message = responseMessage,
                        type = NotificationType.INVITATION_RESPONSE,
                        invitationId = invitationId,
                        clubName = it.clubName,
                        matchTime = "${it.startTime} - ${it.endTime}"
                    )

                    saveNotification(notification)

                    if (response == InvitationStatus.ACCEPTED) {
                        showLocalInvitationAcceptanceNotification(it.inviterName)
                    } else if (response == InvitationStatus.DECLINED) {
                        showLocalInvitationDeclineNotification(it.inviterName)
                    }
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchUsers(query: String): Result<List<User>> {
        return try {
            val snapshot = firestore.collection("Users")
                .orderBy("name")
                .startAt(query)
                .endAt(query + "\uf8ff")
                .limit(10)
                .get()
                .await()

            val users = snapshot.documents.mapNotNull { doc ->
                doc.toObject(User::class.java)?.copy(uid = doc.id)
            }
            Result.success(users)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun showLocalInvitationSentNotification(inviteeName: String, clubName: String) {
        try {
            val notification = AppNotification(
                title = "Invitation Sent",
                message = "Invitation sent to $inviteeName for match at $clubName!",
                type = NotificationType.INVITATION
            )
            notificationService?.showNotification(notification)
        } catch (e: Exception) {
        }
    }

    fun showLocalInvitationAcceptanceNotification(inviterName: String) {
        try {
            val notification = AppNotification(
                title = "Accept Invitation",
                message = "You accepted your match invitation from $inviterName!",
                type = NotificationType.INVITATION_RESPONSE
            )
            notificationService?.showNotification(notification)
        } catch (e: Exception) {
        }
    }

    fun showLocalInvitationDeclineNotification(inviterName: String) {
        try {
            val notification = AppNotification(
                title = "Decline Invitation",
                message = "You declined your match invitation from $inviterName!",
                type = NotificationType.INVITATION_RESPONSE
            )
            notificationService?.showNotification(notification)
        } catch (e: Exception) {
        }
    }
}