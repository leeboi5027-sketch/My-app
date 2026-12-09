package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.data.ai.configureAppCheck
import com.example.data.health.HealthConnectStepManager
import com.example.data.local.SoloFitDatabase
import com.example.data.quest.QuestGenerator
import com.example.data.remote.FirestoreCloudRepository
import com.example.data.repository.SoloFitRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.components.AnimatedSystemBackdrop
import com.example.ui.components.FloatingAnimeRewardOverlay
import com.example.ui.components.LevelUpSystemDialog
import com.example.ui.components.RankBadge
import com.example.ui.screens.LifeGoalsScreen
import com.example.ui.screens.RivalsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatusScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WorkoutsScreen
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SoloFitTheme
import com.example.viewmodel.SoloFitViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

const val ROUTE_STATUS = "status"
const val ROUTE_TASKS = "tasks"
const val ROUTE_WORKOUTS = "workouts"
const val ROUTE_LIFE_GOALS = "life_goals"
const val ROUTE_RIVALS = "rivals"
const val ROUTE_SETTINGS = "settings"

private data class NavTab(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val appTabs = listOf(
    NavTab(ROUTE_STATUS, R.string.nav_status, Icons.Filled.Shield, Icons.Outlined.Shield),
    NavTab(ROUTE_TASKS, R.string.nav_tasks, Icons.Filled.Checklist, Icons.Outlined.Checklist),
    NavTab(ROUTE_WORKOUTS, R.string.nav_workouts, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    NavTab(ROUTE_LIFE_GOALS, R.string.nav_goals, Icons.Filled.Psychology, Icons.Outlined.Psychology),
    NavTab(ROUTE_RIVALS, R.string.nav_rivals, Icons.Filled.Group, Icons.Outlined.Group)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                    healthConnectManager = HealthConnectStepManager(app),
                    cloudRepo = cloudRepo,
                    currentUserId = currentUserId
                )
                SoloFitViewModel(
                    appContext = app,
                    repository = repo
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
    val incomingFriendRequests by viewModel.incomingFriendRequests.collectAsStateWithLifecycle()
    val groupsWithMembers by viewModel.groupsWithMembers.collectAsStateWithLifecycle()
    val competitionsWithStandings by viewModel.competitionsWithStandings.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_STATUS
    val soloColors = LocalSoloFitColors.current
    var pendingOpenHeroStudio by remember { mutableStateOf(false) }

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
        AnimatedSystemBackdrop()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val isSettingsScreen = currentRoute == ROUTE_SETTINGS

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail && !isSettingsScreen) {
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
                                        if (tab.route == ROUTE_RIVALS && incomingFriendRequests.isNotEmpty()) {
                                            BadgedBox(
                                                badge = {
                                                    Badge { Text("${incomingFriendRequests.size}") }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        }
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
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
                    if (useRail && !isSettingsScreen) {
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
                                        if (tab.route == ROUTE_RIVALS && incomingFriendRequests.isNotEmpty()) {
                                            BadgedBox(
                                                badge = {
                                                    Badge { Text("${incomingFriendRequests.size}") }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        }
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

                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        // Top App Bar with Top-Right Settings Gear Icon on all main tabs
                        if (!isSettingsScreen) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "SOLOFIT",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = soloColors.cyan
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    RankBadge(rank = QuestGenerator.rankForLevel(uiState.profile.level))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Lv.${uiState.profile.level}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        navController.navigate(ROUTE_SETTINGS) {
                                            launchSingleTop = true
                                        }
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianBg.copy(alpha = 0.65f))
                                        .border(1.dp, soloColors.cyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .testTag("open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Open Settings",
                                        tint = soloColors.cyan
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_STATUS,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            composable(ROUTE_STATUS) {
                                StatusScreen(
                                    uiState = uiState,
                                    openStudioOnEntry = pendingOpenHeroStudio,
                                    onConsumedOpenStudio = { pendingOpenHeroStudio = false },
                                    onAllocateStat = viewModel::allocateStatPoint,
                                    onUpdateHunterName = viewModel::updateHunterName,
                                    onSaveCharacterStyle = viewModel::updateCharacterAppearance,
                                    onSelectStarterHero = viewModel::selectStarterHero,
                                    onUnlockOrEquipWeapon = viewModel::unlockOrEquipWeapon,
                                    onUnlockOrEquipTitle = viewModel::unlockOrEquipTitle,
                                    onGoToTasks = { navigateToTab(ROUTE_TASKS) },
                                    onGoToWorkouts = { navigateToTab(ROUTE_WORKOUTS) },
                                    onGoToGoals = { navigateToTab(ROUTE_LIFE_GOALS) }
                                )
                            }
                            composable(ROUTE_TASKS) {
                                TasksScreen(
                                    uiState = uiState,
                                    onIncrementQuest = viewModel::incrementQuest,
                                    onUndoQuest = viewModel::undoQuest,
                                    onToggleSubTask = viewModel::toggleQuestSubTask,
                                    onAddSubTask = viewModel::addQuestSubTask,
                                    onCreateCustomQuest = viewModel::createCustomQuest,
                                    onUpdateCustomQuest = viewModel::updateCustomQuest,
                                    onDeleteCustomQuest = viewModel::deleteCustomQuest,
                                    onRerollQuests = viewModel::rerollQuests
                                )
                            }
                            composable(ROUTE_WORKOUTS) {
                                WorkoutsScreen(
                                    uiState = uiState,
                                    requiredHealthPermissions = viewModel.requiredHealthPermissions,
                                    onSyncHealthNow = { viewModel.syncHealthConnectSteps(silent = false) },
                                    onSelectDate = viewModel::selectWeekDay,
                                    onUpdateWeeklyGoal = viewModel::updateWeeklyGoalDays,
                                    onLogWorkout = viewModel::logWorkout,
                                    onDeleteWorkout = viewModel::deleteWorkout
                                )
                            }
                            composable(ROUTE_LIFE_GOALS) {
                                LifeGoalsScreen(
                                    uiState = uiState,
                                    onCreateLifeGoal = viewModel::createLifeGoal,
                                    onCheckInClean = viewModel::checkInLifeGoal,
                                    onUndoCheckIn = viewModel::undoLifeGoalCheckIn,
                                    onResistUrge = viewModel::resistUrge,
                                    onResetStreak = viewModel::resetLifeGoalStreak,
                                    onDeleteLifeGoal = viewModel::deleteLifeGoal
                                )
                            }
                            composable(ROUTE_RIVALS) {
                                RivalsScreen(
                                    uiState = uiState,
                                    currentUserId = viewModel.currentUserId,
                                    incomingRequests = incomingFriendRequests,
                                    groupsWithMembers = groupsWithMembers,
                                    competitionsWithStandings = competitionsWithStandings,
                                    observeDuelMessages = viewModel::observeDuelMessages,
                                    observeGroupMessages = viewModel::observeGroupMessages,
                                    onSendDuelMessage = viewModel::sendDuelMessage,
                                    onSendLeaderEmote = viewModel::sendLeaderEmote,
                                    onSendGroupMessage = viewModel::sendGroupMessage,
                                    onCopyTextFeedback = viewModel::showMessage,
                                    onAddRivalFromCode = viewModel::addRivalFromSyncCode,
                                    onAddManualRival = viewModel::addManualRival,
                                    onUpdateRivalStats = viewModel::updateRivalStats,
                                    onPinRival = viewModel::pinRival,
                                    onDeleteRival = viewModel::deleteRival,
                                    onRefreshLiveRivals = viewModel::refreshLiveRivals,
                                    onAcceptFriendRequest = viewModel::acceptFriendRequest,
                                    onDeclineFriendRequest = viewModel::declineFriendRequest,
                                    onCreateGroup = viewModel::createGroup,
                                    onJoinGroupByCode = viewModel::joinGroupByCode,
                                    onLeaveGroup = viewModel::leaveGroup,
                                    onCreateCompetition = viewModel::createCompetition,
                                    onJoinCompetitionByCode = viewModel::joinCompetitionByCode,
                                    onCompleteOrLeaveCompetition = viewModel::completeOrLeaveCompetition
                                )
                            }
                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    uiState = uiState,
                                    cloudSyncState = cloudSyncState,
                                    userEmail = userEmail,
                                    mySyncCode = mySyncCode,
                                    requiredHealthPermissions = viewModel.requiredHealthPermissions,
                                    onBack = { navController.popBackStack() },
                                    onUpdateHunterName = viewModel::updateHunterName,
                                    onOpenHeroStudio = {
                                        pendingOpenHeroStudio = true
                                        navController.popBackStack()
                                        navigateToTab(ROUTE_STATUS)
                                    },
                                    onChangeClass = viewModel::changeHunterClass,
                                    onSyncHealthNow = { viewModel.syncHealthConnectSteps(silent = false) },
                                    onOpenHealthConnectSettings = viewModel::openHealthConnectSettings,
                                    onOpenHealthConnectStore = viewModel::openHealthConnectStore,
                                    onToggleNotifications = viewModel::setNotificationsEnabled,
                                    onToggleAutoSync = viewModel::setAutoHealthSync,
                                    onSaveUpdateUrl = viewModel::setCustomUpdateUrl,
                                    onCopyCodeFeedback = {
                                        viewModel.refreshSyncCode()
                                        viewModel.showMessage("Friend Code copied! Share it with friends.")
                                    },
                                    onSignOut = onSignOut
                                )
                            }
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
