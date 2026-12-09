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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.audio.SynthAudioEngine
import com.example.data.ai.AiMusicComposer
import com.example.data.ai.configureAppCheck
import com.example.data.health.HealthConnectStepManager
import com.example.data.local.SoloFitDatabase
import com.example.data.remote.FirestoreCloudRepository
import com.example.data.repository.SoloFitRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.components.AnimatedSystemBackdrop
import com.example.ui.components.FloatingAnimeRewardOverlay
import com.example.ui.components.LevelUpSystemDialog
import com.example.ui.screens.AiMusicScreen
import com.example.ui.screens.RivalsScreen
import com.example.ui.screens.StatusScreen
import com.example.ui.screens.WorkoutsScreen
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SoloFitTheme
import com.example.viewmodel.SoloFitViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

const val ROUTE_STATUS = "status"
const val ROUTE_WORKOUTS = "workouts"
const val ROUTE_AI_MUSIC = "ai_music"
const val ROUTE_RIVALS = "rivals"

private data class NavTab(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val appTabs = listOf(
    NavTab(ROUTE_STATUS, R.string.nav_status, Icons.Filled.Shield, Icons.Outlined.Shield),
    NavTab(ROUTE_WORKOUTS, R.string.nav_workouts, Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    NavTab(ROUTE_AI_MUSIC, R.string.nav_music, Icons.Filled.MusicNote, Icons.Outlined.MusicNote),
    NavTab(ROUTE_RIVALS, R.string.nav_rivals, Icons.Filled.Group, Icons.Outlined.Group)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before setContent / ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SoloFitTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val authFlow = remember { Firebase.auth.authStateFlow() }
                val currentUser by authFlow.collectAsStateWithLifecycle(
                    initialValue = Firebase.auth.currentUser
                )

                val user = currentUser
                if (user == null) {
                    AuthScreen()
                } else {
                    key(user.uid) {
                        SoloFitApp(
                            currentUserId = user.uid,
                            userEmail = user.email.orEmpty(),
                            onSignOut = {
                                scope.launch {
                                    signOutUser(context)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SoloFitApp(
    currentUserId: String,
    userEmail: String,
    onSignOut: () -> Unit
) {
    val viewModel: SoloFitViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = SoloFitDatabase.getInstance(app)
                val cloudRepo = FirestoreCloudRepository(app)
                val repo = SoloFitRepository(
                    context = app,
                    dao = db.soloFitDao(),
                    aiComposer = AiMusicComposer(),
                    healthConnectManager = HealthConnectStepManager(app),
                    cloudRepo = cloudRepo,
                    currentUserId = currentUserId
                )
                SoloFitViewModel(
                    repository = repo,
                    audioEngine = SynthAudioEngine()
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val levelUpEvent by viewModel.levelUpEvent.collectAsStateWithLifecycle()
    val systemMessage by viewModel.systemMessage.collectAsStateWithLifecycle()
    val floatingReward by viewModel.floatingReward.collectAsStateWithLifecycle()
    val mySyncCode by viewModel.mySyncCode.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_STATUS
    val soloColors = LocalSoloFitColors.current

    LaunchedEffect(systemMessage) {
        val msg = systemMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSystemMessage()
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Living anime mana particle backdrop
        AnimatedSystemBackdrop()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = SlateSurface.copy(alpha = 0.96f),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            appTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = stringResource(tab.labelResId)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = soloColors.cyan,
                                        selectedTextColor = soloColors.cyan,
                                        indicatorColor = soloColors.cyan.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = SlateSurface.copy(alpha = 0.96f),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            appTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = stringResource(tab.labelResId)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = soloColors.cyan,
                                        selectedTextColor = soloColors.cyan,
                                        indicatorColor = soloColors.cyan.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_STATUS,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    ) {
                        composable(ROUTE_STATUS) {
                            StatusScreen(
                                uiState = uiState,
                                cloudSyncState = cloudSyncState,
                                userEmail = userEmail,
                                requiredHealthPermissions = viewModel.requiredHealthPermissions,
                                onSyncSteps = { viewModel.syncHealthConnectSteps(silent = false) },
                                onOpenHealthConnectSettings = viewModel::openHealthConnectSettings,
                                onOpenHealthConnectStore = viewModel::openHealthConnectStore,
                                onIncrementQuest = viewModel::incrementQuest,
                                onRerollQuests = viewModel::rerollQuests,
                                onAllocateStat = viewModel::allocateStatPoint,
                                onUpdateHunterName = viewModel::updateHunterName,
                                onSaveCharacterStyle = viewModel::updateCharacterAppearance,
                                onSelectStarterHero = viewModel::selectStarterHero,
                                onUnlockOrEquipWeapon = viewModel::unlockOrEquipWeapon,
                                onUnlockOrEquipTitle = viewModel::unlockOrEquipTitle,
                                onGoToWorkouts = { navigateToTab(ROUTE_WORKOUTS) },
                                onSignOut = onSignOut
                            )
                        }
                        composable(ROUTE_WORKOUTS) {
                            WorkoutsScreen(
                                uiState = uiState,
                                onSelectDate = viewModel::selectWeekDay,
                                onUpdateWeeklyGoal = viewModel::updateWeeklyGoalDays,
                                onLogWorkout = viewModel::logWorkout,
                                onDeleteWorkout = viewModel::deleteWorkout
                            )
                        }
                        composable(ROUTE_AI_MUSIC) {
                            AiMusicScreen(
                                uiState = uiState,
                                onGenerateTrack = viewModel::generateAiMusic,
                                onTogglePlayback = viewModel::toggleTrackPlayback,
                                onStopPlayback = viewModel::stopPlayback,
                                onDeleteTrack = viewModel::deleteAiTrack
                            )
                        }
                        composable(ROUTE_RIVALS) {
                            RivalsScreen(
                                uiState = uiState,
                                mySyncCode = mySyncCode,
                                onCopyCodeFeedback = {
                                    viewModel.refreshSyncCode()
                                    viewModel.showMessage("Hunter Sync Code copied! Share it with your wife or friends.")
                                },
                                onAddRivalFromCode = viewModel::addRivalFromSyncCode,
                                onAddManualRival = viewModel::addManualRival,
                                onUpdateRivalStats = viewModel::updateRivalStats,
                                onPinRival = viewModel::pinRival,
                                onDeleteRival = viewModel::deleteRival,
                                onRefreshLiveRivals = viewModel::refreshLiveRivals
                            )
                        }
                    }
                }
            }
        }

        FloatingAnimeRewardOverlay(
            event = floatingReward,
            onFinished = viewModel::clearFloatingReward,
            modifier = Modifier.statusBarsPadding()
        )
    }

    levelUpEvent?.let { result ->
        LevelUpSystemDialog(
            levelUp = result,
            onDismiss = viewModel::dismissLevelUp
        )
    }
}
