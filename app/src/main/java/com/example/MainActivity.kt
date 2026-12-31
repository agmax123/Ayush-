package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.repository.ChatRepository
import com.example.data.repository.MarinersAiRepository
import com.example.firebase.configureAppCheck
import com.example.ui.MarinersViewModel
import com.example.ui.screens.FanChatScreen
import com.example.ui.screens.FixturesScreen
import com.example.ui.screens.LiveUpdatesScreen
import com.example.ui.screens.StandingsScreen
import com.example.ui.theme.ClubGold
import com.example.ui.theme.ClubGreen
import com.example.ui.theme.ClubMaroon
import com.example.ui.theme.MarinersHubTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class MarinersTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    LIVE(R.string.tab_live, Icons.Filled.LiveTv, Icons.Outlined.LiveTv, "nav_live"),
    FIXTURES(R.string.tab_fixtures, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_fixtures"),
    STANDINGS(R.string.tab_standings, Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard, "nav_standings"),
    CHAT(R.string.tab_chat, Icons.Filled.Forum, Icons.Outlined.Forum, "nav_chat")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Configure App Check with launch intent before rendering Compose UI or creating ViewModels.
        configureAppCheck(this, intent)

        setContent {
            MarinersHubTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val displayName = user.displayName ?: "MarinerFan"
        key(user.uid) {
            MarinersHubScaffold(
                currentUserId = user.uid,
                defaultDisplayName = displayName,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarinersHubScaffold(
    currentUserId: String,
    defaultDisplayName: String,
    onSignOut: () -> Unit
) {
    val viewModel: MarinersViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarinersViewModel(
                    chatRepository = ChatRepository(db, Firebase.auth),
                    aiRepository = MarinersAiRepository(),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    var selectedTab by rememberSaveable { mutableStateOf(MarinersTab.LIVE) }
    BackHandler(enabled = selectedTab != MarinersTab.LIVE) {
        selectedTab = MarinersTab.LIVE
    }

    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val selectedTopic by viewModel.selectedTopic.collectAsStateWithLifecycle()
    val competitionFilter by viewModel.competitionFilter.collectAsStateWithLifecycle()
    val timelineFilter by viewModel.timelineFilter.collectAsStateWithLifecycle()
    val fixturesSyncState by viewModel.fixturesSyncState.collectAsStateWithLifecycle()
    val allMatches by viewModel.allMatches.collectAsStateWithLifecycle()
    val standings by viewModel.standings.collectAsStateWithLifecycle()
    val sortColumn by viewModel.sortColumn.collectAsStateWithLifecycle()
    val sortAscending by viewModel.sortAscending.collectAsStateWithLifecycle()
    val standingsSyncState by viewModel.standingsSyncState.collectAsStateWithLifecycle()
    val supporterProfile by viewModel.supporterProfile.collectAsStateWithLifecycle()
    val fallbackHandle by viewModel.fallbackHandle.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val isSendingMessage by viewModel.isSendingMessage.collectAsStateWithLifecycle()
    val isPunditThinking by viewModel.isPunditThinking.collectAsStateWithLifecycle()
    val chatActionError by viewModel.chatActionError.collectAsStateWithLifecycle()

    val filteredMatches = remember(allMatches, competitionFilter, timelineFilter) {
        viewModel.filteredMatches()
    }
    val sortedStandings = remember(standings, sortColumn, sortAscending) {
        viewModel.sortedStandings()
    }
    val activeHandle = supporterProfile?.username?.takeIf { it.length >= 2 } ?: fallbackHandle

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF470101))
                                        .padding(2.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_mariners_emblem),
                                        contentDescription = "Mohun Bagan Super Giant emblem",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "MARINERS HUB",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "MOHUN BAGAN SUPER GIANT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ClubGold
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.sign_out),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(ClubMaroon, ClubGreen)))
                            .padding(vertical = 1.dp)
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        MarinersTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = ClubGold,
                                    indicatorColor = ClubMaroon,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .navigationBarsPadding()
                    ) {
                        MarinersTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = ClubGold,
                                    indicatorColor = ClubMaroon,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .let { if (useNavRail) it.navigationBarsPadding() else it }

                    when (selectedTab) {
                        MarinersTab.LIVE -> LiveUpdatesScreen(
                            liveState = liveState,
                            selectedTopic = selectedTopic,
                            onRefresh = viewModel::refreshLiveInfo,
                            modifier = contentModifier
                        )
                        MarinersTab.FIXTURES -> FixturesScreen(
                            matches = filteredMatches,
                            selectedCompetition = competitionFilter,
                            selectedTimeline = timelineFilter,
                            syncState = fixturesSyncState,
                            onSelectCompetition = viewModel::setCompetitionFilter,
                            onSelectTimeline = viewModel::setTimelineFilter,
                            onSyncLiveSchedule = viewModel::syncFixturesFromWeb,
                            modifier = contentModifier
                        )
                        MarinersTab.STANDINGS -> StandingsScreen(
                            rows = sortedStandings,
                            sortColumn = sortColumn,
                            sortAscending = sortAscending,
                            syncState = standingsSyncState,
                            onToggleSort = viewModel::toggleStandingsSort,
                            onSyncStandings = viewModel::syncStandingsFromWeb,
                            modifier = contentModifier
                        )
                        MarinersTab.CHAT -> FanChatScreen(
                            currentUserId = currentUserId,
                            activeHandle = activeHandle,
                            messagesState = chatMessagesState,
                            isSending = isSendingMessage,
                            isPunditThinking = isPunditThinking,
                            actionError = chatActionError,
                            onSaveHandle = viewModel::saveSupporterHandle,
                            onSendMessage = viewModel::sendChatMessage,
                            onReactWithChant = viewModel::reactToMessage,
                            onDeleteMessage = viewModel::deleteMessage,
                            onDismissError = viewModel::clearChatError,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
