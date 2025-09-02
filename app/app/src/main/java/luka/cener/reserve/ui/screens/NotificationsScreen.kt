package luka.cener.reserve.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import luka.cener.reserve.viewmodels.NotificationsViewModel
import luka.cener.reserve.viewmodels.NavigationDrawerViewModel
import luka.cener.reserve.ui.components.NavigationDrawerComponent
import luka.cener.reserve.ui.components.rememberDrawerController
import luka.cener.reserve.models.AppNotification
import luka.cener.reserve.models.NotificationType
import luka.cener.reserve.models.InvitationStatus
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    navController: NavController,
    currentRoute: String = "notifications",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notificationsViewModel: NotificationsViewModel = viewModel { NotificationsViewModel(context) }
    val drawerViewModel: NavigationDrawerViewModel = viewModel()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val openDrawer = rememberDrawerController(drawerState)

    val notifications by notificationsViewModel.notifications.collectAsState()
    val isLoading by notificationsViewModel.isLoading.collectAsState()
    val showNotificationDialog by notificationsViewModel.showNotificationDialog.collectAsState()
    val selectedNotification by notificationsViewModel.selectedNotification.collectAsState()

    val navTarget by drawerViewModel.navigateTo.collectAsState()

    LaunchedEffect(navTarget) {
        navTarget?.let {
            navController.navigate(it)
            drawerViewModel.resetNavigation()
        }
    }

    NavigationDrawerComponent(
        drawerState = drawerState,
        currentRoute = currentRoute,
        userName = drawerViewModel.userName,
        userSurname = drawerViewModel.userSurname,
        userEmail = drawerViewModel.userEmail,
        onNavigate = { route -> drawerViewModel.navigateTo(route) },
        onLogout = { drawerViewModel.onLogoutClick() }
    ) { drawerState ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF6B6B6B))
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = openDrawer,
                        modifier = Modifier
                            .padding(1.dp)
                            .size(56.dp)
                            .clip(CircleShape),
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.DarkGray)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Menu",
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Text(
                        text = "My Notifications",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    if (notifications.isNotEmpty()) {
                        TextButton(
                            onClick = { notificationsViewModel.clearAllNotifications() },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Text(
                                text = "Clear",
                                color = Color(0xFFDAFF00),
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(56.dp))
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
                    notifications.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No notifications yet",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(notifications) { notification ->
                                NotificationCard(
                                    notification = notification,
                                    onClick = { notificationsViewModel.onNotificationClick(notification) }
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }
    }

    if (showNotificationDialog && selectedNotification != null) {
        NotificationDetailDialog(
            notification = selectedNotification!!,
            onDismiss = { notificationsViewModel.dismissNotificationDialog() },
            onInvitationResponse = { response ->
                selectedNotification!!.invitationId?.let { invitationId ->
                    notificationsViewModel.respondToInvitation(
                        invitationId,
                        response
                    )
                }
                notificationsViewModel.dismissNotificationDialog()
            }
        )
    }
}

@Composable
fun NotificationCard(
    notification: AppNotification,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (notification.read) {
        Color(0xFF5A5A5A)
    } else {
        Color(0xFF7A7A7A)
    }

    val textColor = if (notification.read) {
        Color.White.copy(alpha = 0.7f)
    } else {
        Color.White
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile Picture",
                    tint = Color.Gray,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notification.title,
                    color = textColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = notification.message,
                    color = textColor.copy(alpha = 0.8f),
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                notification.timestamp?.let { timestamp ->
                    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                    Text(
                        text = timeFormat.format(timestamp),
                        color = textColor.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }

                if (!notification.read) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFFDAFF00), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationDetailDialog(
    notification: AppNotification,
    onDismiss: () -> Unit,
    onInvitationResponse: (InvitationStatus) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = notification.title,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        },
        text = {
            Column {
                Text(
                    text = notification.message,
                    color = Color.Black
                )

                when (notification.type) {
                    NotificationType.REMINDER -> {
                        notification.clubName?.let { clubName ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Club: $clubName",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                        notification.reservationTime?.let { time ->
                            Text(
                                text = "Time: $time",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }
                    NotificationType.INVITATION -> {
                        notification.clubName?.let { clubName ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Club: $clubName",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                        notification.matchTime?.let { time ->
                            Text(
                                text = "Match Time: $time",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }
                    else -> { /* Handle other types */ }
                }
            }
        },
        confirmButton = {
            if (notification.type == NotificationType.INVITATION) {
                Row {
                    TextButton(
                        onClick = { onInvitationResponse(InvitationStatus.DECLINED) }
                    ) {
                        Text("Decline", color = Color(0xFFED0909))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = { onInvitationResponse(InvitationStatus.ACCEPTED) }
                    ) {
                        Text("Accept", color = Color(0xFF075BE3), fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("OK", color = Color(0xFF075BE3))
                }
            }
        },
        dismissButton = if (notification.type == NotificationType.INVITATION) {
            {
                TextButton(onClick = onDismiss) {
                    Text("Later", color = Color.Gray)
                }
            }
        } else null
    )
}