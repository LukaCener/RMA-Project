package luka.cener.reserve.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import luka.cener.reserve.R

data class DrawerItem(
    val iconRes: Int? = null,
    val icon: ImageVector? = null,
    val label: String,
    val route: String? = null,
    val onClick: (() -> Unit)? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationDrawerComponent(
    drawerState: DrawerState = rememberDrawerState(DrawerValue.Closed),
    currentRoute: String = "",
    onNavigate: (String) -> Unit = {},
    onLogout: (() -> Unit)? = null,
    userName: String = "",
    userSurname: String = "",
    userEmail: String = "",
    content: @Composable (DrawerState) -> Unit
) {
    val scope = rememberCoroutineScope()

    val drawerItems = listOf(
        DrawerItem(
            iconRes = R.drawable.map,
            label = "Map",
            route = "map"
        ),
        DrawerItem(
            iconRes = R.drawable.search,
            label = "Search",
            route = "search"
        ),
        DrawerItem(
            iconRes = R.drawable.profile,
            label = "My Profile",
            route = "profile"
        ),
        DrawerItem(
            iconRes = R.drawable.notification,
            label = "My Notifications",
            route = "notifications"
        )
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            DrawerContent(
                items = drawerItems,
                currentRoute = currentRoute,
                userName = userName,
                userSurname = userSurname,
                userEmail = userEmail,
                onItemClick = { item ->
                    scope.launch {
                        drawerState.close()
                        item.route?.let { route ->
                            onNavigate(route)
                        }
                        item.onClick?.invoke()
                    }
                },
                onLogout = {
                    scope.launch {
                        drawerState.close()
                    }
                    onLogout?.invoke()
                }
            )
        }
    ) {
        content(drawerState)
    }
}

@Composable
private fun DrawerContent(
    items: List<DrawerItem>,
    currentRoute: String,
    userName: String,
    userSurname: String,
    userEmail: String,
    onItemClick: (DrawerItem) -> Unit,
    onLogout: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.width(280.dp),
        drawerContainerColor = Color(0xFFF5F5F5)
    ) {
        Column(
            modifier = Modifier.fillMaxHeight()
        ) {
            DrawerHeader(userName = userName, userSurname = userSurname, userEmail = userEmail)

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(items) { item ->
                    CustomDrawerItem(
                        item = item,
                        isSelected = currentRoute == item.route,
                        onClick = { onItemClick(item) }
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                thickness = 1.5.dp,
                color = Color(0xFF6B6B6B)
            )

            CustomDrawerItem(
                item = DrawerItem(
                    iconRes = R.drawable.logout,
                    label = "Log out"
                ),
                isSelected = false,
                onClick = { onLogout() },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 210.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Color(0xFF4A4A4A),
                        shape = RoundedCornerShape(topEnd = 32.dp)
                    )
            )
        }
    }
}

@Composable
private fun DrawerHeader(userName: String, userSurname: String, userEmail: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color(0xFF4A4A4A),
                shape = RoundedCornerShape(bottomEnd = 32.dp)
            )
            .padding(24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile Picture",
                    tint = Color.Gray,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "$userName $userSurname",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = userEmail,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun CustomDrawerItem(
    item: DrawerItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        color = if (isSelected) Color(0xFF6B6B6B) else Color.Transparent,
        shape = RoundedCornerShape(24.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item.iconRes?.let { iconRes ->
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = item.label,
                    tint = if (isSelected) Color(0xFFDAFF00) else Color(0xFF6B6B6B),
                    modifier = Modifier.size(20.dp)
                )
            } ?: item.icon?.let { icon ->
                Icon(
                    imageVector = icon,
                    contentDescription = item.label,
                    tint = if (isSelected) Color.White else Color(0xFF6B6B6B),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = item.label,
                color = if (isSelected) Color(0xFFDAFF00) else Color(0xFF6B6B6B),
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
            )
        }
    }
}

@Composable
fun rememberDrawerController(drawerState: DrawerState): () -> Unit {
    val scope = rememberCoroutineScope()
    return remember {
        {
            scope.launch {
                drawerState.open()
            }
        }
    }
}