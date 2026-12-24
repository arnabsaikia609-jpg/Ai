package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.TournamentRepository
import com.example.data.UiState
import com.example.data.signOutUser
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateTournamentScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.ManageRoomScreen
import com.example.ui.screens.MyRoomsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TournamentDetailScreen
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TriArenaTheme
import com.example.viewmodel.ArenaViewModel
import com.example.viewmodel.TournamentDetailViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val ARENA = "arena"
    const val MY_ROOMS = "my_rooms"
    const val LEADERBOARD = "leaderboard"
    const val PROFILE = "profile"
    const val CREATE = "create_tournament"
    const val DETAIL = "tournament_detail/{tournamentId}"
    const val MANAGE_ROOM = "manage_room/{tournamentId}"

    fun detail(id: String) = "tournament_detail/$id"
    fun manageRoom(id: String) = "manage_room/$id"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val mainTabs = listOf(
    NavTab(Routes.ARENA, "Arena", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    NavTab(Routes.MY_ROOMS, "Rooms", Icons.Filled.Key, Icons.Outlined.Key),
    NavTab(Routes.LEADERBOARD, "Ranks", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    NavTab(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TriArenaTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Player"
        key(uid) {
            TriArenaAppShell(
                currentUserId = uid,
                fallbackDisplayName = displayName,
            )
        }
    }
}

@Composable
private fun TriArenaAppShell(
    currentUserId: String,
    fallbackDisplayName: String,
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val arenaViewModel: ArenaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                ArenaViewModel(
                    repository = TournamentRepository(db),
                    currentUserId = currentUserId,
                    fallbackDisplayName = fallbackDisplayName,
                )
            }
        },
    )

    val tournamentsState by arenaViewModel.publicTournaments.collectAsStateWithLifecycle()
    val joinedState by arenaViewModel.joinedTournaments.collectAsStateWithLifecycle()
    val hostedState by arenaViewModel.hostedTournaments.collectAsStateWithLifecycle()
    val profileState by arenaViewModel.userProfile.collectAsStateWithLifecycle()
    val leaderboardState by arenaViewModel.leaderboard.collectAsStateWithLifecycle()
    val selectedGame by arenaViewModel.selectedGameFilter.collectAsStateWithLifecycle()
    val selectedStatus by arenaViewModel.selectedStatusFilter.collectAsStateWithLifecycle()
    val isAdmin by arenaViewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by arenaViewModel.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(arenaViewModel) {
        arenaViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomChrome = mainTabs.any { it.route == currentRoute }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showBottomChrome && !useRail) {
                    NavigationBar(containerColor = ObsidianSurface) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.ARENA) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AmberGold,
                                    selectedTextColor = AmberGold,
                                    indicatorColor = AmberGoldContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == Routes.ARENA || currentRoute == Routes.MY_ROOMS) {
                    FloatingActionButton(
                        onClick = { navController.navigate(Routes.CREATE) },
                        containerColor = AmberGold,
                        contentColor = ObsidianBg,
                        modifier = Modifier.testTag("fab_create_tournament"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Host tournament")
                    }
                }
            },
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                if (showBottomChrome && useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.ARENA) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.ARENA,
                    ) {
                        composable(Routes.ARENA) {
                            ArenaScreen(
                                tournamentsState = tournamentsState,
                                currentUserId = currentUserId,
                                isAdmin = isAdmin,
                                isBusy = isBusy,
                                selectedGame = selectedGame,
                                selectedStatus = selectedStatus,
                                onSelectGame = arenaViewModel::selectGameFilter,
                                onSelectStatus = arenaViewModel::selectStatusFilter,
                                onOpenTournament = { id -> navController.navigate(Routes.detail(id)) },
                                onCreateTournament = { navController.navigate(Routes.CREATE) },
                                onSeedStarters = arenaViewModel::seedStarterTournaments,
                            )
                        }

                        composable(Routes.MY_ROOMS) {
                            MyRoomsScreen(
                                joinedState = joinedState,
                                hostedState = hostedState,
                                onOpenTournament = { id -> navController.navigate(Routes.detail(id)) },
                                onManageRoom = { id -> navController.navigate(Routes.manageRoom(id)) },
                                onBrowseArena = {
                                    navController.navigate(Routes.ARENA) {
                                        popUpTo(Routes.ARENA) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                },
                                onHostTournament = { navController.navigate(Routes.CREATE) },
                            )
                        }

                        composable(Routes.LEADERBOARD) {
                            LeaderboardScreen(
                                leaderboardState = leaderboardState,
                                currentUserId = currentUserId,
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                profileState = profileState,
                                fallbackName = fallbackDisplayName,
                                isAdmin = isAdmin,
                                isBusy = isBusy,
                                onSaveProfile = arenaViewModel::updateProfile,
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                },
                            )
                        }

                        composable(Routes.CREATE) {
                            CreateTournamentScreen(
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onCreate = { game, title, map, mode, rules, maxSlots, entry, prize, startMs, roomId, roomPass, region, notes ->
                                    arenaViewModel.createTournament(
                                        game = game,
                                        title = title,
                                        mapName = map,
                                        mode = mode,
                                        rules = rules,
                                        maxSlots = maxSlots,
                                        entryCoins = entry,
                                        prizeCoins = prize,
                                        startTimeEpochMs = startMs,
                                        initialRoomId = roomId,
                                        initialRoomPassword = roomPass,
                                        initialServerRegion = region,
                                        initialHostNotes = notes,
                                        onCreated = { newId ->
                                            navController.navigate(Routes.detail(newId)) {
                                                popUpTo(Routes.CREATE) { inclusive = true }
                                            }
                                        },
                                    )
                                },
                            )
                        }

                        composable(
                            route = Routes.DETAIL,
                            arguments = listOf(navArgument("tournamentId") { type = NavType.StringType }),
                        ) { entry ->
                            val tournamentId = entry.arguments?.getString("tournamentId").orEmpty()
                            val detailVm: TournamentDetailViewModel = viewModel(
                                key = "${currentUserId}_detail_$tournamentId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                        TournamentDetailViewModel(
                                            repository = TournamentRepository(db),
                                            tournamentId = tournamentId,
                                            currentUserId = currentUserId,
                                            isAdminInitial = isAdmin,
                                        )
                                    }
                                },
                            )
                            val detailTournament by detailVm.tournamentState.collectAsStateWithLifecycle()
                            val myReg by detailVm.myRegistration.collectAsStateWithLifecycle()
                            val hostRegs by detailVm.hostRegistrations.collectAsStateWithLifecycle()
                            val vaultState by detailVm.vaultAccessState.collectAsStateWithLifecycle()
                            val detailIsAdmin by detailVm.isAdmin.collectAsStateWithLifecycle()
                            val detailBusy by detailVm.isBusy.collectAsStateWithLifecycle()

                            LaunchedEffect(detailVm) {
                                detailVm.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
                            }

                            TournamentDetailScreen(
                                tournamentState = detailTournament,
                                myRegistration = myReg,
                                hostRegistrations = hostRegs,
                                vaultState = vaultState,
                                userProfile = (profileState as? UiState.Success)?.data,
                                currentUserId = currentUserId,
                                isAdmin = detailIsAdmin || isAdmin,
                                isBusy = detailBusy,
                                onBack = { navController.popBackStack() },
                                onOpenManageRoom = { navController.navigate(Routes.manageRoom(tournamentId)) },
                                onJoin = detailVm::joinTournament,
                                onLeave = detailVm::leaveTournament,
                                onUpdateStatus = detailVm::updateStatus,
                                onDelete = { detailVm.deleteTournament { navController.popBackStack() } },
                                onCopyMessage = detailVm::emitMessage,
                            )
                        }

                        composable(
                            route = Routes.MANAGE_ROOM,
                            arguments = listOf(navArgument("tournamentId") { type = NavType.StringType }),
                        ) { entry ->
                            val tournamentId = entry.arguments?.getString("tournamentId").orEmpty()
                            val detailVm: TournamentDetailViewModel = viewModel(
                                key = "${currentUserId}_manage_$tournamentId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                        TournamentDetailViewModel(
                                            repository = TournamentRepository(db),
                                            tournamentId = tournamentId,
                                            currentUserId = currentUserId,
                                            isAdminInitial = isAdmin,
                                        )
                                    }
                                },
                            )
                            val detailTournament by detailVm.tournamentState.collectAsStateWithLifecycle()
                            val vaultState by detailVm.vaultAccessState.collectAsStateWithLifecycle()
                            val detailBusy by detailVm.isBusy.collectAsStateWithLifecycle()

                            LaunchedEffect(detailVm) {
                                detailVm.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
                            }

                            ManageRoomScreen(
                                tournament = (detailTournament as? UiState.Success)?.data,
                                vaultState = vaultState,
                                isBusy = detailBusy,
                                onBack = { navController.popBackStack() },
                                onSave = { roomId, pass, region, notes, released ->
                                    detailVm.saveRoomCredentials(
                                        roomId = roomId,
                                        roomPassword = pass,
                                        serverRegion = region,
                                        hostNotes = notes,
                                        released = released,
                                        onSaved = { navController.popBackStack() },
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
