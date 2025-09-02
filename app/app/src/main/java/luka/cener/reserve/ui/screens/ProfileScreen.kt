package luka.cener.reserve.ui.screens

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import luka.cener.reserve.models.User
import luka.cener.reserve.ui.components.NavigationDrawerComponent
import luka.cener.reserve.ui.components.rememberDrawerController
import luka.cener.reserve.viewmodels.NavigationDrawerViewModel
import luka.cener.reserve.viewmodels.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController,
    currentRoute: String = "profile",
) {
    val profileViewModel: ProfileViewModel = viewModel()
    val drawerViewModel: NavigationDrawerViewModel = viewModel()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val openDrawer = rememberDrawerController(drawerState)

    val user by profileViewModel.user.collectAsState()
    val isLoading by profileViewModel.isLoading.collectAsState()
    val error by profileViewModel.error.collectAsState()
    val navigateTo by profileViewModel.navigateTo.collectAsState()
    val showDeleteDialog by profileViewModel.showDeleteDialog.collectAsState()
    val showEditDialog by profileViewModel.showEditDialog.collectAsState()

    val navTarget by drawerViewModel.navigateTo.collectAsState()

    LaunchedEffect(navTarget) {
        navTarget?.let {
            navController.navigate(it)
            drawerViewModel.resetNavigation()
        }
    }

    LaunchedEffect(navigateTo) {
        navigateTo?.let { route ->
            navController.navigate(route) {
                popUpTo(0) { inclusive = true }
            }
            profileViewModel.resetNavigation()
        }
    }

    error?.let { errorMessage ->
        LaunchedEffect(errorMessage) {
            profileViewModel.clearError()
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
            modifier = Modifier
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
                        text = "My Profile",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Spacer(modifier = Modifier.size(56.dp))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(40.dp))

                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDAFF00)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile Picture",
                            tint = Color.Black.copy(alpha = 0.8f),
                            modifier = Modifier.size(60.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    ProfileInfoItem(
                        label = "First Name:",
                        value = user.name
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ProfileInfoItem(
                        label = "Last Name:",
                        value = user.surname
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ProfileInfoItem(
                        label = "Mail:",
                        value = user.email
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    EditProfileText(
                        onClick = { profileViewModel.showEditDialog() }
                    )

                    Spacer(modifier = Modifier.height(60.dp))

                    Button(
                        onClick = { profileViewModel.showDeleteDialog() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFED0909)
                        ),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text(
                            text = "Delete Account",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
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

    if (showEditDialog) {
        EditProfileDialog(
            user = user,
            onDismiss = { profileViewModel.hideEditDialog() },
            onSave = { updatedUser, onError ->
                profileViewModel.updateUserProfile(updatedUser, onError)
            }
        )
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            onDismiss = { profileViewModel.hideDeleteDialog() },
            onConfirm = { profileViewModel.deleteAccount() }
        )
    }
}

@Composable
private fun ProfileInfoItem(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 16.sp,
            modifier = Modifier.width(125.dp)
        )

        Text(
            text = value,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EditProfileText(
    onClick: () -> Unit
){
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(0.dp)
    ){
        Text(
            text = "Edit Profile Information",
            color = Color(0xFFDAFF00),
            fontSize = 16.sp,
            textDecoration = TextDecoration.Underline
        )
    }
}

@Composable
private fun EditProfileDialog(
    user: User,
    onDismiss: () -> Unit,
    onSave: (User, (String) -> Unit) -> Unit
) {
    var firstName by remember { mutableStateOf(user.name) }
    var lastName by remember { mutableStateOf(user.surname) }
    var email by remember { mutableStateOf(user.email) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var serverError by remember { mutableStateOf<String?>(null) }

    fun isValidEmail(email: String): Boolean {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    val finalEmailError = emailError ?: serverError

    val isFormValid = firstName.isNotBlank() &&
            lastName.isNotBlank() &&
            email.isNotBlank() &&
            isValidEmail(email) &&
            serverError == null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = "Edit Profile",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text("First Name") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.DarkGray,
                        unfocusedTextColor = Color.DarkGray,
                        focusedBorderColor = Color.DarkGray,
                        unfocusedBorderColor = Color.DarkGray,
                        focusedLabelColor = Color.DarkGray,
                        unfocusedLabelColor = Color.DarkGray,
                        cursorColor = Color.DarkGray,
                        errorTextColor = Color.Red,
                        errorBorderColor = Color.Red
                    ),
                    isError = firstName.isBlank(),
                    supportingText = if (firstName.isBlank()) {
                        { Text("First name is required", color = MaterialTheme.colorScheme.error) }
                    } else null
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text("Last Name") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.DarkGray,
                        unfocusedTextColor = Color.DarkGray,
                        focusedBorderColor = Color.DarkGray,
                        unfocusedBorderColor = Color.DarkGray,
                        focusedLabelColor = Color.DarkGray,
                        unfocusedLabelColor = Color.DarkGray,
                        cursorColor = Color.DarkGray,
                        errorTextColor = Color.Red,
                        errorBorderColor = Color.Red
                    ),
                    isError = lastName.isBlank(),
                    supportingText = if (lastName.isBlank()) {
                        { Text("Last name is required", color = MaterialTheme.colorScheme.error) }
                    } else null
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        serverError = null
                        emailError = when {
                            it.isBlank() -> "Email is required"
                            !isValidEmail(it) -> "Invalid email format"
                            else -> null
                        }
                    },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.DarkGray,
                        unfocusedTextColor = Color.DarkGray,
                        focusedBorderColor = Color.DarkGray,
                        unfocusedBorderColor = Color.DarkGray,
                        focusedLabelColor = Color.DarkGray,
                        unfocusedLabelColor = Color.DarkGray,
                        cursorColor = Color.DarkGray,
                        errorTextColor = Color.Red,
                        errorBorderColor = Color.Red
                    ),
                    isError = finalEmailError != null,
                    supportingText = finalEmailError?.let { error ->
                        { Text(error, color = MaterialTheme.colorScheme.error) }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    serverError = null
                    onSave(
                        user.copy(
                            name = firstName,
                            surname = lastName,
                            email = email
                        )
                    ) { error ->
                        serverError = error
                    }
                },
                enabled = isFormValid
            ) {
                Text(text = "Save", color = Color.DarkGray)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = Color.DarkGray)
            }
        }
    )
}

@Composable
private fun DeleteAccountDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = "Delete Account",
                fontWeight = FontWeight.Bold,
                color = Color(0xFFED0909)
            )
        },
        text = {
            Text("Are you sure you want to delete your account? This action cannot be undone.")
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm
            ) {
                Text("Delete", color = Color(0xFFED0909))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = Color.DarkGray)
            }
        }
    )
}