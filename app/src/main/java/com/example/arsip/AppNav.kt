@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.arsip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.arsip.ui.auth.AuthScreen
import com.example.arsip.ui.auth.AuthViewModel
import com.example.arsip.ui.books.*
import com.example.arsip.ui.discover.DiscoverScreen
import com.example.arsip.ui.home.HomeScreen
import com.example.arsip.ui.map.MapPickerScreen
import com.example.arsip.ui.profile.ProfileScreen
import com.example.arsip.ui.profile.ProfileViewModel
import com.example.arsip.ui.theme.*

@Composable
fun AppNav() {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = "auth") {

        composable("auth") {
            val vm: AuthViewModel = hiltViewModel()

            AuthScreen(
                onAuthed = {
                    nav.navigate("main") {
                        popUpTo("auth") { inclusive = true }
                        launchSingleTop = true
                    }
                },
                vm = vm
            )
        }

        composable("main") { entry ->
            var tab by rememberSaveable { mutableStateOf(0) }
            val profileVm: ProfileViewModel = hiltViewModel()

            LaunchedEffect(key1 = entry.savedStateHandle) {
                if (tab == 3) {
                    val lat = entry.savedStateHandle.get<Double>("picked_lat")
                    val lng = entry.savedStateHandle.get<Double>("picked_lng")
                    val addr = entry.savedStateHandle.get<String>("picked_address")

                    if (lat != null && lng != null) {
                        profileVm.onLatLngSelected(lat, lng)
                        if (!addr.isNullOrBlank()) {
                            profileVm.tmpAddr = addr
                        }
                        entry.savedStateHandle.remove<Double>("picked_lat")
                        entry.savedStateHandle.remove<Double>("picked_lng")
                        entry.savedStateHandle.remove<String>("picked_address")
                    }
                }
            }

            Scaffold(
                containerColor = BgCanvas,
                contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = RoundedCornerShape(24.dp),
                                spotColor = BrandPrimary.copy(alpha = 0.14f)
                            ),
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        NavigationBar(
                            containerColor = SurfaceWhite,
                            tonalElevation = 0.dp
                        ) {
                            val navItemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandPrimary,
                                selectedTextColor = BrandPrimary,
                                indicatorColor = BrandPrimarySoft,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )

                            NavigationBarItem(
                                selected = tab == 0,
                                onClick = { tab = 0 },
                                label = {
                                    Text(
                                        "Home",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (tab == 0) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                icon = {
                                    Icon(
                                        if (tab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                                        contentDescription = "Home"
                                    )
                                },
                                colors = navItemColors
                            )
                            NavigationBarItem(
                                selected = tab == 1,
                                onClick = { tab = 1 },
                                label = {
                                    Text(
                                        "Buku Saya",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (tab == 1) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                icon = {
                                    Icon(
                                        if (tab == 1) Icons.Filled.LibraryBooks else Icons.Outlined.LibraryBooks,
                                        contentDescription = "Buku Saya"
                                    )
                                },
                                colors = navItemColors
                            )
                            NavigationBarItem(
                                selected = tab == 2,
                                onClick = { tab = 2 },
                                label = {
                                    Text(
                                        "Jelajah",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (tab == 2) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                icon = {
                                    Icon(
                                        if (tab == 2) Icons.Filled.Explore else Icons.Outlined.Explore,
                                        contentDescription = "Jelajah"
                                    )
                                },
                                colors = navItemColors
                            )
                            NavigationBarItem(
                                selected = tab == 3,
                                onClick = { tab = 3 },
                                label = {
                                    Text(
                                        "Profil",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (tab == 3) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                icon = {
                                    Icon(
                                        if (tab == 3) Icons.Filled.Person else Icons.Outlined.Person,
                                        contentDescription = "Profil"
                                    )
                                },
                                colors = navItemColors
                            )
                        }
                    }
                }
            ) { pv ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(pv)
                ) {
                    when (tab) {
                        0 -> HomeScreen(
                            onClickBook = { bookId ->
                                nav.navigate("detail/$bookId")
                            },
                            onAddBook = {
                                nav.navigate("add") { launchSingleTop = true }
                            }
                        )
                        1 -> MyBooksScreen(
                            onClickBook = { bookId ->
                                nav.navigate("detail/$bookId")
                            },
                            onAddBook = {
                                nav.navigate("add") { launchSingleTop = true }
                            }
                        )
                        2 -> DiscoverScreen(
                            onClickBook = { bookId ->
                                nav.navigate("detail/$bookId")
                            }
                        )
                        3 -> ProfileScreen(
                            navController = nav,
                            onLoggedOut = {
                                nav.navigate("auth") { popUpTo(0) }
                            },
                            onPickMap = {
                                nav.navigate("pickLocation")
                            },
                            vm = profileVm
                        )
                    }
                }
            }
        }

        composable("add") { entry ->
            val vm: AddBookViewModel = hiltViewModel()

            LaunchedEffect(entry.savedStateHandle) {
                val lat = entry.savedStateHandle.get<Double>("picked_lat")
                val lng = entry.savedStateHandle.get<Double>("picked_lng")
                val addr = entry.savedStateHandle.get<String>("picked_address")

                if (lat != null && lng != null) vm.setManualLatLng(lat, lng)
                if (!addr.isNullOrBlank()) vm.setManualAddress(addr)

                entry.savedStateHandle.remove<Double>("picked_lat")
                entry.savedStateHandle.remove<Double>("picked_lng")
                entry.savedStateHandle.remove<String>("picked_address")
            }

            AddBookScreen(
                onDone = { nav.popBackStack() },
                onPickMap = { nav.navigate("pickLocation") },
                vm = vm
            )
        }

        composable("detail/{bookId}") { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId") ?: ""
            BookDetailScreen(navController = nav, bookId = bookId)
        }

        composable("edit/{bookId}") { entry ->
            val vm: EditBookViewModel = hiltViewModel()

            LaunchedEffect(entry.savedStateHandle) {
                val newLat = entry.savedStateHandle.get<Double>("picked_lat")
                val newLng = entry.savedStateHandle.get<Double>("picked_lng")
                val newAddr = entry.savedStateHandle.get<String>("picked_address")

                if (newLat != null && newLng != null && newAddr != null) {
                    vm.onAddressUpdate(newAddr, newLat, newLng)

                    entry.savedStateHandle.remove<Double>("picked_lat")
                    entry.savedStateHandle.remove<Double>("picked_lng")
                    entry.savedStateHandle.remove<String>("picked_address")
                }
            }

            EditBookScreen(
                navController = nav,
                onPickMap = { nav.navigate("pickLocation") },
                vm = vm
            )
        }

        composable("pickLocation") {
            MapPickerScreen(nav = nav)
        }
    }
}
