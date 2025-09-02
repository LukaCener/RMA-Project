package luka.cener.reserve.ui.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import luka.cener.reserve.viewmodels.ReservationViewModel
import luka.cener.reserve.viewmodels.ReservationStatus
import luka.cener.reserve.viewmodels.TimeSlot
import luka.cener.reserve.R
import luka.cener.reserve.data.DataRepository
import luka.cener.reserve.models.Court
import luka.cener.reserve.models.User


@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReservationScreen(
    navController: NavController,
    clubId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: ReservationViewModel = remember {
        ReservationViewModel(DataRepository(context = context))
    }
    val club by viewModel.club.collectAsState()
    val courts by viewModel.courts.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    val showConfirmationDialog by viewModel.showConfirmationDialog.collectAsState()
    val confirmationMessage by viewModel.confirmationMessage.collectAsState()
    val showErrorDialog by viewModel.showErrorDialog.collectAsState()
    val errorDialogMessage by viewModel.errorDialogMessage.collectAsState()

    val showInviteDialog by viewModel.showInviteDialog.collectAsState()
    val showUserSearchDialog by viewModel.showUserSearchDialog.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val pendingAction by viewModel.pendingAction.collectAsState()

    LaunchedEffect(clubId) {
        viewModel.loadClubData(clubId)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF6B6B6B))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            club?.let {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(it.imageUrl ?: "")
                        .crossfade(true)
                        .build(),
                    contentDescription = it.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
            )

            IconButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(17.dp)
                    .background(
                        Color.Black.copy(alpha = 0.75f),
                        CircleShape
                    )
                    .size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                club?.let {
                    Text(
                        text = it.name,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = it.city,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 16.sp
                    )
                }
            }
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
            error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = error!!,
                        color = Color(0xFFED0909),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.clearError() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                    ) {
                        Text("Retry", color = Color.Black)
                    }
                }
            }
            courts.isNotEmpty() -> {
                CourtReservationGrid(
                    courts = courts,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (showConfirmationDialog) {
        when (pendingAction) {
            "manage" -> {
                ReservationActionDialog(
                    message = confirmationMessage,
                    action = "manage",
                    onConfirm = { viewModel.cancelReservationAction() },
                    onCancel = { viewModel.cancelAction() },
                    onInvite = { viewModel.showInvitePlayer() }
                )
            }
            else -> {
                ReservationActionDialog(
                    message = confirmationMessage,
                    action = pendingAction,
                    onConfirm = { viewModel.confirmAction() },
                    onCancel = { viewModel.cancelAction() }
                )
            }
        }
    }

    if (showErrorDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissErrorDialog() },
            title = {
                Text(
                    text = "Error",
                    color = Color(0xFFED0909),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = errorDialogMessage,
                    color = Color.Black
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.dismissErrorDialog() }
                ) {
                    Text(
                        text = "OK",
                        color = Color(0xFF075BE3),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            containerColor = Color.White
        )
    }

    if (showInviteDialog) {
        InvitePlayerDialog(
            onDismiss = { viewModel.dismissInviteDialog() },
            onInvitePlayer = { viewModel.showUserSearch() }
        )
    }

    if (showUserSearchDialog) {
        UserSearchDialog(
            searchQuery = searchQuery,
            searchResults = searchResults,
            onDismiss = { viewModel.dismissUserSearch() },
            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
            onSearch = { viewModel.searchUsers() },
            onUserSelect = { user -> viewModel.inviteUser(user) }
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CourtReservationGrid(
    courts: List<Court>,
    viewModel: ReservationViewModel,
    modifier: Modifier = Modifier
) {
    val timeLabels = listOf(
        "8:00 - 9:30", "9:30 - 11:00", "11:00 - 12:30", "12:30 - 14:00",
        "14:00 - 15:30", "15:30 - 17:00", "17:00 - 18:30", "18:30 - 20:00", "20:00 - 21:30"
    )

    LazyColumn(
        modifier = modifier.padding(16.dp)
    ) {
        item {
            Row {
                Text(
                    text = "",
                    modifier = Modifier.width(100.dp),
                    color = Color.Transparent
                )

                courts.forEach { court ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = court.name,
                            textAlign = TextAlign.Center,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = court.courtType,
                            textAlign = TextAlign.Center,
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        items(timeLabels) { timeLabel ->
            val startTime = timeLabel.split(" - ")[0]

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timeLabel,
                    modifier = Modifier.width(100.dp),
                    color = Color.White,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )

                courts.forEach { court ->
                    val timeSlots = viewModel.getTimeSlotsForCourt(court.id)
                    val timeSlot = timeSlots.find { it.startTime == startTime }

                    TimeSlotCard(
                        timeSlot = timeSlot,
                        onSlotClick = { slot ->
                            viewModel.handleSlotClick(court.id, slot)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun TimeSlotCard(
    timeSlot: TimeSlot?,
    onSlotClick: (TimeSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, iconResId) = when (timeSlot?.status) {
        ReservationStatus.AVAILABLE -> Color(0xFF84E307) to R.drawable.available_icon
        ReservationStatus.UNAVAILABLE -> Color(0xFFED0909) to R.drawable.unavailable_icon
        ReservationStatus.RESERVED -> Color.Black.copy(alpha = 0.8f) to R.drawable.reserved_icon
        ReservationStatus.MY_RESERVATION -> Color(0xFF075BE3) to R.drawable.my_reservation_icon
        ReservationStatus.MY_PAST_RESERVATION -> Color(0xFF075BE3) to R.drawable.my_reservation_icon
        null -> Color.Gray.copy(alpha = 0.5f) to null
    }

    val isClickable = timeSlot?.status == ReservationStatus.AVAILABLE ||
            timeSlot?.status == ReservationStatus.MY_RESERVATION ||
            timeSlot?.status == ReservationStatus.MY_PAST_RESERVATION

    Box(
        modifier = modifier
            .padding(2.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .clickable(enabled = isClickable) {
                timeSlot?.let { onSlotClick(it) }
            }
            .border(
                width = 1.dp,
                color = Color.Gray.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        iconResId?.let { resId ->
            Image(
                painter = painterResource(id = resId),
                contentDescription = when (timeSlot?.status) {
                    ReservationStatus.AVAILABLE -> "Available - Click to reserve"
                    ReservationStatus.UNAVAILABLE -> "Unavailable"
                    ReservationStatus.RESERVED -> "Reserved by another user"
                    ReservationStatus.MY_RESERVATION -> "Your reservation - Click to cancel"
                    ReservationStatus.MY_PAST_RESERVATION -> "Your past reservation - No action available"
                    else -> null
                },
                modifier = Modifier.size(24.dp),
                colorFilter = when (timeSlot?.status) {
                    ReservationStatus.UNAVAILABLE -> ColorFilter.tint(Color.White)
                    ReservationStatus.RESERVED -> ColorFilter.tint(Color(0xFFDAFF00))
                    ReservationStatus.AVAILABLE -> ColorFilter.tint(Color.Black.copy(alpha = 0.8f))
                    ReservationStatus.MY_RESERVATION -> ColorFilter.tint(Color.White)
                    ReservationStatus.MY_PAST_RESERVATION -> ColorFilter.tint(Color.White.copy(alpha = 0.7f))
                    else -> null
                }
            )
        }
    }
}

@Composable
fun InvitePlayerDialog(
    onDismiss: () -> Unit,
    onInvitePlayer: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Invite Player",
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        },
        text = {
            Text(
                text = "Would you like to invite another player to join your match?",
                color = Color.Black
            )
        },
        confirmButton = {
            TextButton(onClick = onInvitePlayer) {
                Text(
                    text = "Find Player",
                    color = Color(0xFF075BE3),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        },
        containerColor = Color.White
    )
}

@Composable
fun UserSearchDialog(
    searchQuery: String,
    searchResults: List<User>,
    onDismiss: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onUserSelect: (User) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(500.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Find Player",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search by name...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onSearch,
                        modifier = Modifier
                            .background(Color(0xFF6B6B6B), CircleShape)
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color(0xFFDAFF00)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (searchResults.isEmpty() && searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No users found",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchResults) { user ->
                            UserSearchResultCard(
                                user = user,
                                onSelect = { onUserSelect(user) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun UserSearchResultCard(
    user: User,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFFDAFF00), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.Black.copy(alpha = 0.8f),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "${user.name} ${user.surname}".trim(),
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    fontSize = 16.sp
                )
                Text(
                    text = user.email,
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun ReservationActionDialog(
    message: String,
    action: String?, // "reserve", "cancel", "manage"
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onInvite: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Text(
                text = when (action) {
                    "reserve" -> "Confirm Reservation"
                    "cancel" -> "Cancel Reservation"
                    "manage" -> "Manage Reservation"
                    else -> "Confirm Action"
                },
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = message,
                color = Color.Black
            )
        },
        confirmButton = {
            if (action == "manage") {
                Column {
                    TextButton(
                        onClick = onConfirm
                    ) {
                        Text(
                            text = "Cancel Reservation",
                            color = Color(0xFFED0909),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (onInvite != null) {
                        TextButton(
                            onClick = onInvite
                        ) {
                            Text(
                                text = "Invite Player",
                                color = Color(0xFF075BE3),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                TextButton(onClick = onConfirm) {
                    Text(
                        text = when (action) {
                            "reserve" -> "Reserve"
                            "cancel" -> "Cancel"
                            else -> "Confirm"
                        },
                        color = Color(0xFF075BE3),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Dismiss", color = Color.Gray)
            }
        },
        containerColor = Color.White
    )
}