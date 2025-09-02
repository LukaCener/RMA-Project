package luka.cener.reserve.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import luka.cener.reserve.models.Club
import luka.cener.reserve.ui.components.NavigationDrawerComponent
import luka.cener.reserve.ui.components.rememberDrawerController
import luka.cener.reserve.viewmodels.MapViewModel
import luka.cener.reserve.viewmodels.NavigationDrawerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    navController: NavController,
    currentRoute: String = "map",
) {
    val mapViewModel: MapViewModel = viewModel()
    val drawerViewModel: NavigationDrawerViewModel = viewModel()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val openDrawer = rememberDrawerController(drawerState)

    val cameraPositionState = mapViewModel.cameraPositionState
    val selectedCity by mapViewModel.selectedCity.collectAsState()
    val clubs by mapViewModel.clubs.collectAsState()
    val uniqueCities by mapViewModel.uniqueCities.collectAsState()
    val selectedClub by mapViewModel.selectedClub.collectAsState()
    val showClubDialog by mapViewModel.showClubDialog.collectAsState()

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
        Box(modifier = Modifier.fillMaxSize()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState
            ) {
                val relevantClubs = if (selectedCity == "All cities") clubs else
                    clubs.filter { it.city == selectedCity }

                relevantClubs.forEach { club ->
                    Marker(
                        state = MarkerState(position = LatLng(club.latitude, club.longitude)),
                        onClick = {
                            mapViewModel.onMarkerClick(club)
                            true
                        }
                    )
                }
            }

            Column {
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

                    CityDropdownSelector(
                        selectedCity = selectedCity,
                        uniqueCities = uniqueCities,
                        onCitySelected = { city -> mapViewModel.setCity(city) }
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Spacer(modifier = Modifier.size(56.dp))
                }
            }

            if (showClubDialog && selectedClub != null) {
                ClubPopup(
                    club = selectedClub!!,
                    onDismiss = { mapViewModel.hideClubDialog() },
                    onLookForDates = {
                        mapViewModel.hideClubDialog()
                        navController.navigate("reservation/${selectedClub!!.id}")
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityDropdownSelector(
    selectedCity: String,
    uniqueCities: List<String>,
    onCitySelected: (String) -> Unit
) {
    Box(
        contentAlignment = Alignment.Center
    ) {
        var expanded by remember { mutableStateOf(false) }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
        ) {
            TextField(
                value = selectedCity,
                onValueChange = {},
                readOnly = true,
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
                modifier = Modifier
                    .padding(bottom = 3.dp)
                    .menuAnchor()
                    .fillMaxWidth(0.5f)
                    .clip(RoundedCornerShape(28.dp)),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Color.DarkGray,
                    unfocusedTextColor = Color.DarkGray
                )
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(Color.White),
                shape = RoundedCornerShape(28.dp)
            ) {
                uniqueCities.forEach { city ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                city,
                                color = Color.DarkGray,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        },
                        onClick = {
                            onCitySelected(city)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClubPopup(
    club: Club,
    onDismiss: () -> Unit,
    onLookForDates: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .height(225.dp),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(club.imageUrl ?: "")
                        .crossfade(true)
                        .build(),
                    contentDescription = club.name,
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 12.dp)),
                    contentScale = ContentScale.Crop
                )

                Column(
                    modifier = Modifier
                        .weight(0.6f)
                        .fillMaxHeight()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = club.name,
                            color = Color.DarkGray,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = club.address,
                            color = Color.Gray,
                            fontSize = 14.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onLookForDates,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.DarkGray
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Make a reservation",
                            color = Color(0xFFDAFF00),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp)
            ) {
                Text(
                    text = "✕",
                    color = Color.Black,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}