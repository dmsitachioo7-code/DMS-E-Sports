package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.NotificationSettings
import com.example.model.PlayerData
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.GoldWinner
import com.example.ui.theme.TealPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    playerData: PlayerData?,
    isAdminConnected: Boolean,
    onUpdateSettings: (NotificationSettings) -> Unit,
    onBack: () -> Unit,
    onShowToast: (String, String) -> Unit
) {
    val context = LocalContext.current

    // Check notification permission status
    var hasPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            onShowToast("Permission Granted", "Push notification permissions enabled successfully!")
        } else {
            onShowToast("Permission Denied", "Push alerts are disabled in device settings.")
        }
    }

    val currentSettings = playerData?.notificationSettings ?: NotificationSettings()

    var tournamentReminders by remember(currentSettings.tournamentReminders) { mutableStateOf(currentSettings.tournamentReminders) }
    var matchUpdates by remember(currentSettings.matchUpdates) { mutableStateOf(currentSettings.matchUpdates) }
    var walletActivity by remember(currentSettings.walletActivity) { mutableStateOf(currentSettings.walletActivity) }

    fun pushUpdate() {
        onUpdateSettings(
            NotificationSettings(
                tournamentReminders = tournamentReminders,
                matchUpdates = matchUpdates,
                walletActivity = walletActivity
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alerts & Notifications", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp)
        ) {
            // Push Notification Permission Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (hasPermission) EmeraldCash else GoldWinner,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Push Notification Permission",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (hasPermission) "Granted & Active" else "Action Required",
                                        fontSize = 11.sp,
                                        color = if (hasPermission) EmeraldCash else GoldWinner,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (hasPermission) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldCash)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Receive live match room passcodes, tournament start announcements, and deposit approvals directly from the app server.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )

                        if (!hasPermission) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        hasPermission = true
                                        onShowToast("Permission Granted", "Notifications enabled.")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                            ) {
                                Icon(Icons.Default.Vibration, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Grant System Push Permission", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Preference Toggles Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Notification Category Preferences",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Toggle 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tournament Reminders", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Alerts 15 minutes before registered matches start", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = tournamentReminders,
                                onCheckedChange = {
                                    tournamentReminders = it
                                    pushUpdate()
                                }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.surface)

                        // Toggle 2
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Room ID & Bracket Updates", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Notifications when match room ID and passcodes are published", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = matchUpdates,
                                onCheckedChange = {
                                    matchUpdates = it
                                    pushUpdate()
                                }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.surface)

                        // Toggle 3
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Wallet Deposit & Payout Alerts", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Instant confirmation when deposit/withdrawal is approved", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = walletActivity,
                                onCheckedChange = {
                                    walletActivity = it
                                    pushUpdate()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
