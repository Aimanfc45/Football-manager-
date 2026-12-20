package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import com.example.auth.signOutUser
import com.example.data.firebase.CareerRepository
import com.example.data.model.AppTab
import com.example.data.model.UiState
import com.example.ui.components.ErrorScreen
import com.example.ui.components.LoadingScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClubSelectScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MatchdayScreen
import com.example.ui.screens.SquadScreen
import com.example.ui.screens.TableScreen
import com.example.ui.screens.TacticsScreen
import com.example.ui.screens.TransfersScreen
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.DugoutElevated
import com.example.ui.theme.DugoutSurface
import com.example.ui.theme.FloodlightEmerald
import com.example.ui.theme.ObsidianPitch
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.TaktikTheme
import com.example.ui.viewmodel.CareerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TaktikTheme {
                TaktikAppRoot()
            }
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItem(AppTab.HOME, "Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    NavItem(AppTab.SQUAD, "Skuad", Icons.Rounded.Groups, Icons.Outlined.Groups),
    NavItem(AppTab.TACTICS, "Taktik", Icons.Rounded.GridView, Icons.Outlined.GridView),
    NavItem(AppTab.TRANSFERS, "Bursa", Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz),
    NavItem(AppTab.TABLE, "Klasemen", Icons.Rounded.Leaderboard, Icons.Outlined.Leaderboard)
)

@Composable
private fun TaktikAppRoot() {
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
        key(user.uid) {
            AuthenticatedGameShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedGameShell(
    currentUserId: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CareerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CareerViewModel(CareerRepository(db), currentUserId)
            }
        }
    )

    val careerState by viewModel.careerState.collectAsStateWithLifecycle()
    val squad by viewModel.squadState.collectAsStateWithLifecycle()
    val standings by viewModel.standingsState.collectAsStateWithLifecycle()
    val matches by viewModel.matchesState.collectAsStateWithLifecycle()
    val transfers by viewModel.transfersState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val liveMatch by viewModel.liveMatch.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    when (val state = careerState) {
        is UiState.Loading -> LoadingScreen("Menghubungkan ruang ganti klub...")
        is UiState.Error -> ErrorScreen(
            message = state.message,
            onRetry = { /* Snapshot listener retries on reconnect */ }
        )
        is UiState.Success -> {
            val career = state.data
            if (career == null) {
                ClubSelectScreen(
                    isBusy = isBusy,
                    defaultManagerName = userDisplayName,
                    onStartCareer = { club, name ->
                        viewModel.startNewCareer(club, name)
                    }
                )
            } else {
                val activeMatch = liveMatch
                if (activeMatch != null) {
                    MatchdayScreen(
                        state = activeMatch,
                        onSetSpeed = { viewModel.setMatchSpeed(it) },
                        onSkipToEnd = { viewModel.skipMatchToEnd(career) },
                        onChangeMentality = { viewModel.changeLiveMentality(it) },
                        onSubstitute = { outP, inP -> viewModel.makeSubstitution(outP, inP) },
                        onFinishClose = { viewModel.closeMatchScreen() }
                    )
                } else {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianPitch)
                    ) {
                        val useRail = maxWidth >= 600.dp
                        if (useRail) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                NavigationRail(containerColor = DugoutSurface) {
                                    navItems.forEach { item ->
                                        val isSelected = selectedTab == item.tab
                                        NavigationRailItem(
                                            selected = isSelected,
                                            onClick = { viewModel.selectTab(item.tab) },
                                            icon = {
                                                Icon(
                                                    if (isSelected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = { Text(item.label) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = OnEmerald,
                                                selectedTextColor = FloodlightEmerald,
                                                indicatorColor = FloodlightEmerald,
                                                unselectedIconColor = ChalkMuted,
                                                unselectedTextColor = ChalkMuted
                                            ),
                                            modifier = Modifier.testTag("nav_${item.tab.route}")
                                        )
                                    }
                                }
                                Scaffold(
                                    containerColor = ObsidianPitch,
                                    snackbarHost = {
                                        SnackbarHost(snackbarHostState) { data ->
                                            Snackbar(
                                                snackbarData = data,
                                                containerColor = DugoutElevated,
                                                contentColor = ChalkWhite
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { innerPadding ->
                                    Box(modifier = Modifier.padding(innerPadding)) {
                                        TabContent(
                                            tab = selectedTab,
                                            career = career,
                                            squad = squad,
                                            standings = standings,
                                            matches = matches,
                                            transfers = transfers,
                                            isBusy = isBusy,
                                            viewModel = viewModel,
                                            onSignOut = {
                                                signOutUser(credentialManager, scope)
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            Scaffold(
                                containerColor = ObsidianPitch,
                                contentWindowInsets = WindowInsets.statusBars,
                                snackbarHost = {
                                    SnackbarHost(snackbarHostState) { data ->
                                        Snackbar(
                                            snackbarData = data,
                                            containerColor = DugoutElevated,
                                            contentColor = ChalkWhite
                                        )
                                    }
                                },
                                bottomBar = {
                                    NavigationBar(
                                        containerColor = DugoutSurface,
                                        windowInsets = WindowInsets.navigationBars
                                    ) {
                                        navItems.forEach { item ->
                                            val isSelected = selectedTab == item.tab
                                            NavigationBarItem(
                                                selected = isSelected,
                                                onClick = { viewModel.selectTab(item.tab) },
                                                icon = {
                                                    Icon(
                                                        if (isSelected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = item.label
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = item.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = OnEmerald,
                                                    selectedTextColor = FloodlightEmerald,
                                                    indicatorColor = FloodlightEmerald,
                                                    unselectedIconColor = ChalkMuted,
                                                    unselectedTextColor = ChalkMuted
                                                ),
                                                modifier = Modifier.testTag("nav_${item.tab.route}")
                                            )
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Box(modifier = Modifier.padding(innerPadding)) {
                                    TabContent(
                                        tab = selectedTab,
                                        career = career,
                                        squad = squad,
                                        standings = standings,
                                        matches = matches,
                                        transfers = transfers,
                                        isBusy = isBusy,
                                        viewModel = viewModel,
                                        onSignOut = {
                                            signOutUser(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    tab: AppTab,
    career: com.example.data.model.Career,
    squad: List<com.example.data.model.SquadPlayer>,
    standings: List<com.example.data.model.Standing>,
    matches: List<com.example.data.model.MatchRecord>,
    transfers: List<com.example.data.model.TransferTarget>,
    isBusy: Boolean,
    viewModel: CareerViewModel,
    onSignOut: () -> Unit
) {
    when (tab) {
        AppTab.HOME -> HomeScreen(
            career = career,
            squad = squad,
            standings = standings,
            matches = matches,
            nextFixture = viewModel.getNextFixture(career),
            isBusy = isBusy,
            onPlayMatch = { viewModel.launchMatch(career) },
            onTrainTeam = { viewModel.trainTeam(career) },
            onNextSeason = { viewModel.startNextSeason(career) },
            onNavigateTab = { viewModel.selectTab(it) },
            onResetCareer = { viewModel.resetCareer() },
            onSignOut = onSignOut
        )
        AppTab.SQUAD -> SquadScreen(
            career = career,
            squad = squad,
            isBusy = isBusy,
            onSetCaptain = { viewModel.setCaptain(it) },
            onTrainPlayer = { viewModel.trainSinglePlayer(career, it) },
            onSellPlayer = { viewModel.sellPlayer(career, it) }
        )
        AppTab.TACTICS -> TacticsScreen(
            career = career,
            squad = squad,
            onUpdateTactics = { f, m, p, ps -> viewModel.updateTactics(f, m, p, ps) },
            onSwapPlayers = { a, b -> viewModel.swapSquadPlayers(a, b) }
        )
        AppTab.TRANSFERS -> TransfersScreen(
            career = career,
            squad = squad,
            targets = transfers,
            isBusy = isBusy,
            onBuyPlayer = { viewModel.buyTransferTarget(career, it) },
            onScoutRefresh = { viewModel.scoutNewTargets(career) }
        )
        AppTab.TABLE -> TableScreen(
            career = career,
            standings = standings,
            matches = matches,
            squad = squad
        )
    }
}
