package com.example.ui.matches

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.model.Tournament
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.GoldWinner
import com.example.ui.theme.TealPrimary

@Composable
fun MyMatchesView(
    currentUid: String,
    tournaments: Map<String, Tournament>,
    onShowResultsModal: (Tournament) -> Unit,
    onShowToast: (String, String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Upcoming/Live, 1 = Completed

    val userTournaments = remember(tournaments, currentUid) {
        tournaments.values.filter { it.participants.containsKey(currentUid) }
    }

    val liveOrUpcoming = remember(userTournaments) {
        userTournaments.filter { it.status == "upcoming" || it.status == "live" }
    }

    val completed = remember(userTournaments) {
        userTournaments.filter { it.status == "completed" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "🎮 My Match Center",
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Tab Row Switcher
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                Surface(
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedTab == 0) MaterialTheme.colorScheme.surface else Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Live & Upcoming (${liveOrUpcoming.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == 0) BlueSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedTab == 1) MaterialTheme.colorScheme.surface else Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Completed (${completed.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == 1) TealPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val currentList = if (selectedTab == 0) liveOrUpcoming else completed

        if (currentList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (selectedTab == 0) "No active match registrations" else "No match history available",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 80.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(currentList) { tournament ->
                    MyMatchCard(
                        tournament = tournament,
                        onShowResultsModal = { onShowResultsModal(tournament) },
                        onShowToast = onShowToast
                    )
                }
            }
        }
    }
}

@Composable
fun MyMatchCard(
    tournament: Tournament,
    onShowResultsModal: () -> Unit,
    onShowToast: (String, String) -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BlueSecondary.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = tournament.game_mode,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlueSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when (tournament.status) {
                        "live" -> Color.Red.copy(alpha = 0.2f)
                        "completed" -> EmeraldCash.copy(alpha = 0.2f)
                        else -> GoldWinner.copy(alpha = 0.2f)
                    }
                ) {
                    Text(
                        text = tournament.status.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = when (tournament.status) {
                            "live" -> Color.Red
                            "completed" -> EmeraldCash
                            else -> GoldWinner
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = tournament.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "⏰ Match Time: ${tournament.match_time}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Room ID and Room Password Box (if match is Live or room is set)
            if (!tournament.room_id.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(TealPrimary))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("ROOM ID", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(tournament.room_id, fontSize = 16.sp, fontWeight = FontWeight.Black, color = TealPrimary)
                            }

                            IconButton(onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Room ID", tournament.room_id)
                                clipboard.setPrimaryClip(clip)
                                onShowToast("Copied", "Room ID copied to clipboard!")
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Room ID", tint = TealPrimary)
                            }
                        }

                        if (!tournament.room_password.isNullOrBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("ROOM PASSWORD", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(tournament.room_password, fontSize = 16.sp, fontWeight = FontWeight.Black, color = GoldWinner)
                                }

                                IconButton(onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Room Password", tournament.room_password)
                                    clipboard.setPrimaryClip(clip)
                                    onShowToast("Copied", "Room Password copied to clipboard!")
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Password", tint = GoldWinner)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // External match stream or update link
            tournament.update_link?.let { link ->
                if (link.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Watch Official Live Stream / Match Updates", fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Results button for completed match
            if (tournament.status == "completed") {
                Button(
                    onClick = onShowResultsModal,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldWinner)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Match Standings & Winners", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
