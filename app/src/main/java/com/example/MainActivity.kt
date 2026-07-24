package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.*
import com.example.notification.NotificationHelper
import com.example.repository.FirebaseRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.components.HeaderBar
import com.example.ui.components.NotificationsSheet
import com.example.ui.home.HomeView
import com.example.ui.matches.MyMatchesView
import com.example.ui.modals.*
import com.example.ui.profile.ProfileView
import com.example.ui.settings.NotificationSettingsScreen
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.DmsEsportsTheme
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.GoldWinner
import com.example.ui.theme.TealPrimary
import com.example.ui.wallet.WalletView
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {

    private val repository by lazy { FirebaseRepository() }
    private val notificationHelper by lazy { NotificationHelper(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var systemDark = isSystemInDarkTheme()
            var isDarkTheme by remember { mutableStateOf(systemDark) }

            DmsEsportsTheme(darkTheme = isDarkTheme) {
                MainAppContent(
                    repository = repository,
                    notificationHelper = notificationHelper,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { isDarkTheme = !isDarkTheme }
                )
            }
        }
    }
}

@Composable
fun MainAppContent(
    repository: FirebaseRepository,
    notificationHelper: NotificationHelper,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current

    val currentUser by repository.currentUser.collectAsStateWithLifecycle()
    val playerData by repository.playerData.collectAsStateWithLifecycle()
    val leaderboard by repository.leaderboard.collectAsStateWithLifecycle()
    val tournaments by repository.tournaments.collectAsStateWithLifecycle()
    val notifications by repository.notifications.collectAsStateWithLifecycle()
    val appSettings by repository.appSettings.collectAsStateWithLifecycle()
    val depositRequests by repository.depositRequests.collectAsStateWithLifecycle()
    val withdrawRequests by repository.withdrawRequests.collectAsStateWithLifecycle()
    val isAdminConnected by repository.isAdminPanelConnected.collectAsStateWithLifecycle()

    var clearedNotificationIds by remember { mutableStateOf(setOf<String>()) }
    val visibleNotifications = remember(notifications, clearedNotificationIds) {
        notifications.filter { it.id !in clearedNotificationIds }
    }

    var activeTab by remember { mutableStateOf(0) } // 0 = Home, 1 = Matches, 2 = Wallet, 3 = Profile
    var showingNotificationSettingsScreen by remember { mutableStateOf(false) }

    // Modals state
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showLeaderboardModal by remember { mutableStateOf(false) }
    var selectedPlayerForModal by remember { mutableStateOf<PlayerData?>(null) }
    var selectedTournamentForResults by remember { mutableStateOf<Tournament?>(null) }
    var showAddCashModal by remember { mutableStateOf(false) }
    var showWithdrawModal by remember { mutableStateOf(false) }
    var tournamentToConfirmJoin by remember { mutableStateOf<Tournament?>(null) }

    // Snackbar / Toast message state
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showToast(title: String, message: String) {
        Toast.makeText(context, "$title: $message", Toast.LENGTH_SHORT).show()
    }

    // Effect for triggering notification chimes/push when new notifications arrive from Admin Panel
    var previousNotificationCount by remember { mutableStateOf(0) }
    LaunchedEffect(notifications) {
        if (notifications.size > previousNotificationCount && previousNotificationCount > 0) {
            val latest = notifications.firstOrNull()
            if (latest != null && (latest.targetUid == null || latest.targetUid == currentUser?.uid || latest.targetUid == "all")) {
                notificationHelper.sendSystemNotification(latest.title, latest.message)
            }
        }
        previousNotificationCount = notifications.size
    }

    if (currentUser == null) {
        AuthScreen(
            onAuthSuccess = {
                showToast("Welcome", "Logged in to DMS E-Sports successfully!")
            },
            onShowToast = ::showToast
        )
    } else {
        Scaffold(
            topBar = {
                if (!showingNotificationSettingsScreen) {
                    HeaderBar(
                        playerData = playerData,
                        isAdminConnected = isAdminConnected,
                        unreadNotificationCount = visibleNotifications.size,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        onOpenNotifications = { showNotificationsSheet = true },
                        onNavigateToWallet = { activeTab = 2 },
                        onNavigateToProfile = { activeTab = 3 }
                    )
                }
            },
            bottomBar = {
                if (!showingNotificationSettingsScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        NavigationBarItem(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                            label = { Text("Home", fontWeight = FontWeight.Bold) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            icon = { Icon(Icons.Default.SportsEsports, contentDescription = "Matches") },
                            label = { Text("Matches", fontWeight = FontWeight.Bold) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Wallet") },
                            label = { Text("Wallet", fontWeight = FontWeight.Bold) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 3,
                            onClick = { activeTab = 3 },
                            icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                            label = { Text("Profile", fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showingNotificationSettingsScreen) {
                    NotificationSettingsScreen(
                        playerData = playerData,
                        isAdminConnected = isAdminConnected,
                        onUpdateSettings = { newSettings ->
                            repository.updateNotificationSettings(newSettings)
                            showToast("Saved", "Notification settings synced with Admin Panel.")
                        },
                        onBack = { showingNotificationSettingsScreen = false },
                        onShowToast = ::showToast
                    )
                } else {
                    when (activeTab) {
                        0 -> HomeView(
                            playerData = playerData,
                            tournaments = tournaments,
                            leaderboard = leaderboard,
                            appSettings = appSettings,
                            onJoinTournament = { tournamentToConfirmJoin = it },
                            onToggleReminder = { tId, title, time, isSet ->
                                repository.toggleTournamentReminder(tId, title, time, isSet)
                                showToast("Reminder", if (isSet) "15m Match Alert Set!" else "Reminder removed")
                            },
                            onOpenLeaderboardModal = { showLeaderboardModal = true },
                            onOpenPlayerModal = { selectedPlayerForModal = it },
                            onOpenAddCashModal = { showAddCashModal = true },
                            onOpenWithdrawModal = { showWithdrawModal = true }
                        )

                        1 -> MyMatchesView(
                            currentUid = currentUser?.uid ?: "",
                            tournaments = tournaments,
                            onShowResultsModal = { selectedTournamentForResults = it },
                            onShowToast = ::showToast
                        )

                        2 -> WalletView(
                            playerData = playerData,
                            depositRequests = depositRequests,
                            withdrawRequests = withdrawRequests,
                            onOpenAddCashModal = { showAddCashModal = true },
                            onOpenWithdrawModal = { showWithdrawModal = true },
                            onShowToast = ::showToast
                        )

                        3 -> ProfileView(
                            playerData = playerData,
                            appSettings = appSettings,
                            onUpdateBio = { bio ->
                                repository.updateBio(bio) { success, err ->
                                    if (success) showToast("Bio Updated", "Gamer bio saved!")
                                    else showToast("Error", err ?: "Failed")
                                }
                            },
                            onUpdateProfilePic = { pic ->
                                repository.updateProfilePic(pic) { success, err ->
                                    if (success) showToast("Avatar Updated", "Profile picture updated successfully!")
                                    else showToast("Error", err ?: "Failed to update profile picture")
                                }
                            },
                            onRequestUsernameChange = { newName ->
                                repository.requestUsernameChange(newName) { success, err ->
                                    if (success) showToast("Request Sent", "Submitted to Admin for review!")
                                    else showToast("Error", err ?: "Failed")
                                }
                            },
                            onNavigateToNotificationSettings = { showingNotificationSettingsScreen = true },
                            onSignOut = {
                                FirebaseAuth.getInstance().signOut()
                                showToast("Signed Out", "Logged out successfully")
                            },
                            onShowToast = ::showToast
                        )
                    }
                }
            }
        }

        // Modals & Bottom Sheets
        if (showNotificationsSheet) {
            NotificationsSheet(
                notifications = visibleNotifications,
                currentUid = currentUser?.uid ?: "",
                onClose = { showNotificationsSheet = false },
                onNavigateToSettings = {
                    showNotificationsSheet = false
                    showingNotificationSettingsScreen = true
                },
                onClearAll = {
                    clearedNotificationIds = clearedNotificationIds + notifications.map { it.id }.toSet()
                    showToast("Cleared", "All notifications cleared.")
                },
                onDismissNotification = { notif ->
                    clearedNotificationIds = clearedNotificationIds + notif.id
                },
                onSelectNotification = { notif ->
                    showNotificationsSheet = false
                    val type = notif.type.lowercase()
                    val title = notif.title.lowercase()
                    val msg = notif.message.lowercase()
                    when {
                        type.contains("wallet") || title.contains("wallet") || title.contains("deposit") || title.contains("withdraw") || msg.contains("deposit") || msg.contains("withdraw") || msg.contains("cash") -> {
                            activeTab = 2
                            showToast("Navigation", "Navigated to Wallet tab")
                        }
                        type.contains("tournament") || type.contains("winner") || title.contains("tournament") || title.contains("match") || title.contains("winner") || msg.contains("passcode") || msg.contains("room") -> {
                            if (msg.contains("passcode") || msg.contains("my match") || msg.contains("joined")) {
                                activeTab = 1
                                showToast("Navigation", "Navigated to My Matches tab")
                            } else {
                                activeTab = 0
                                showToast("Navigation", "Navigated to Tournaments tab")
                            }
                        }
                        title.contains("profile") || title.contains("username") || msg.contains("gamertag") -> {
                            activeTab = 3
                            showToast("Navigation", "Navigated to Profile tab")
                        }
                        else -> {
                            activeTab = 0
                            showToast("Navigation", "Navigated to Home tab")
                        }
                    }
                }
            )
        }

        if (showLeaderboardModal) {
            LeaderboardModal(
                leaderboard = leaderboard,
                currentUid = currentUser?.uid ?: "",
                onClose = { showLeaderboardModal = false },
                onSelectPlayer = { player ->
                    showLeaderboardModal = false
                    selectedPlayerForModal = player
                }
            )
        }

        selectedPlayerForModal?.let { player ->
            PlayerCardModal(
                player = player,
                onClose = { selectedPlayerForModal = null }
            )
        }

        selectedTournamentForResults?.let { tournament ->
            ResultsModal(
                tournament = tournament,
                onClose = { selectedTournamentForResults = null }
            )
        }

        if (showAddCashModal) {
            AddCashModal(
                appSettings = appSettings,
                onClose = { showAddCashModal = false },
                onSubmitAddMoney = { amount, txnId ->
                    repository.submitAddMoney(amount, txnId) { success, err ->
                        if (success) {
                            showToast("Deposit Submitted", "₹$amount request sent to Admin for approval!")
                            notificationHelper.playTone(NotificationHelper.ToneType.SUCCESS)
                        } else {
                            showToast("Error", err ?: "Failed to submit request")
                        }
                    }
                },
                onShowToast = ::showToast
            )
        }

        if (showWithdrawModal) {
            WithdrawCashModal(
                availableBalance = playerData?.wallet ?: 0.0,
                onClose = { showWithdrawModal = false },
                onSubmitWithdraw = { amount, mobile, upiId ->
                    repository.submitWithdraw(amount, mobile, upiId) { success, err ->
                        if (success) {
                            showToast("Withdrawal Submitted", "₹$amount payout request sent to Admin!")
                            notificationHelper.playTone(NotificationHelper.ToneType.SUCCESS)
                        } else {
                            showToast("Error", err ?: "Failed to submit payout request")
                        }
                    }
                },
                onShowToast = ::showToast
            )
        }

        // Tournament Join Confirmation Dialog
        tournamentToConfirmJoin?.let { tournament ->
            AlertDialog(
                onDismissRequest = { tournamentToConfirmJoin = null },
                title = { Text("Confirm Tournament Registration", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Match: ${tournament.title}", fontWeight = FontWeight.Bold)
                        Text("Entry Fee: ₹${String.format("%.0f", tournament.entry_fee)}")
                        Text("Your Balance: ₹${String.format("%.0f", playerData?.wallet ?: 0.0)}")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Joining will deduct ₹${String.format("%.0f", tournament.entry_fee)} from your wallet. Room ID & password will be published when match goes live.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = tournamentToConfirmJoin ?: return@Button
                            tournamentToConfirmJoin = null
                            repository.joinTournament(target) { success, err ->
                                if (success) {
                                    showToast("Success! Registered", "You joined ${target.title}")
                                    notificationHelper.playTone(NotificationHelper.ToneType.TOURNAMENT)
                                } else {
                                    showToast("Join Failed", err ?: "Error joining tournament")
                                    notificationHelper.playTone(NotificationHelper.ToneType.ERROR)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldCash)
                    ) {
                        Text("Confirm & Pay Entry Fee", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { tournamentToConfirmJoin = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
