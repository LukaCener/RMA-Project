package luka.cener.reserve.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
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
import luka.cener.reserve.viewmodels.NavigationDrawerViewModel
import luka.cener.reserve.viewmodels.SearchViewModel
import luka.cener.reserve.models.Club
import luka.cener.reserve.ui.components.NavigationDrawerComponent
import luka.cener.reserve.ui.components.rememberDrawerController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    navController: NavController,
    currentRoute: String = "search",
) {
    val searchViewModel: SearchViewModel = viewModel()
    val drawerViewModel: NavigationDrawerViewModel = viewModel()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val openDrawer = rememberDrawerController(drawerState)

    var searchQuery by remember { mutableStateOf("") }
    val filteredClubs by searchViewModel.filteredClubs.collectAsState()

    val navTarget by drawerViewModel.navigateTo.collectAsState()

    LaunchedEffect(navTarget) {
        navTarget?.let {
            navController.navigate(it)
            drawerViewModel.resetNavigation()
        }
    }

    LaunchedEffect(searchQuery) {
        searchViewModel.filterClubs(searchQuery)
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF6B6B6B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                IconButton(
                    onClick = openDrawer,
                    modifier = Modifier
                        .align(Alignment.TopStart)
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

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                ) {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                    ) {
                        TextField(
                            value = searchViewModel.selectedCity.value ?: "All cities",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                            },
                            modifier = Modifier
                                .padding(bottom = 3.dp)
                                .menuAnchor()
                                .fillMaxWidth(0.412f)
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
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "All cities",
                                        color = Color.DarkGray,
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                },
                                onClick = {
                                    searchViewModel.setCity("All cities")
                                    expanded = false
                                }
                            )
                            searchViewModel.uniqueCities.forEach { city ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            city,
                                            color = Color.DarkGray,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    },
                                    onClick = {
                                        searchViewModel.setCity(city)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp)),
                placeholder = { Text("Search", color = Color.DarkGray) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color.DarkGray
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                ),
                singleLine = true
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredClubs) { club ->
                    TennisClubCard(
                        club = club,
                        onLookForDates = {
                            navController.navigate("reservation/${club.id}")
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TennisClubCard(
    club: Club,
    onLookForDates: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(club.imageUrl ?: "")
                    .crossfade(true)
                    .build(),
                contentDescription = club.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f))
            )

            Button(
                onClick = onLookForDates,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Black.copy(alpha = 0.7f)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = "Make a reservation",
                    color = Color(0xFFDAFF00),
                    fontSize = 12.sp
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = club.name,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = club.address,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}