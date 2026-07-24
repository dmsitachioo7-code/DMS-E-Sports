package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.util.parseProfilePicModel
import com.example.model.PlayerData
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.GoldWinner
import com.example.ui.theme.TealPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardModal(
    leaderboard: List<PlayerData>,
    currentUid: String,
    onClose: () -> Unit,
    onSelectPlayer: (PlayerData) -> Unit
) {
    var searchGamertag by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("wins") } // wins, kills, earnings

    val filteredList = remember(leaderboard, searchGamertag, sortBy) {
        leaderboard.filter {
            searchGamertag.isBlank() || it.Playername.contains(searchGamertag, ignoreCase = true)
        }.sortedByDescending {
            when (sortBy) {
                "kills" -> it.kills.toDouble()
                "earnings" -> it.transactions.values.filter { tx -> tx.type == "credit" }.sumOf { tx -> tx.amount }
                else -> it.wins.toDouble()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldWinner, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Global Standings", fontSize = 20.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                }

                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchGamertag,
                onValueChange = { searchGamertag = it },
                placeholder = { Text("Search by gamertag...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = sortBy == "wins",
                    onClick = { sortBy = "wins" },
                    label = { Text("Wins", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )
                FilterChip(
                    selected = sortBy == "kills",
                    onClick = { sortBy = "kills" },
                    label = { Text("Kills", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )
                FilterChip(
                    selected = sortBy == "earnings",
                    onClick = { sortBy = "earnings" },
                    label = { Text("Earnings", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filteredList) { index, player ->
                    val rank = index + 1
                    val tierTitle = when {
                        rank == 1 -> "👑 Legendary Crown"
                        rank == 2 -> "⚔️ Grandmaster"
                        rank == 3 -> "🔥 Master Elite"
                        rank in 4..10 -> "💎 Diamond Slayer"
                        rank in 11..25 -> "🥇 Gold Specialist"
                        rank in 26..50 -> "🥈 Silver Competitor"
                        else -> "🥉 Bronze Recruit"
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPlayer(player) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (player.uid == currentUid) BlueSecondary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Rank Number
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (rank) {
                                            1 -> GoldWinner
                                            2 -> Color(0xFF94A3B8)
                                            3 -> Color(0xFFB45309)
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#$rank",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (rank in 1..3) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(parseProfilePicModel(player.profilePic))
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.Playername,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = tierTitle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = when (sortBy) {
                                        "kills" -> "${player.kills} Kills"
                                        "earnings" -> "₹${String.format("%.0f", player.transactions.values.filter { tx -> tx.type == "credit" }.sumOf { tx -> tx.amount })}"
                                        else -> "${player.wins} Wins"
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = GoldWinner
                                )
                                Text("Stats Detail ›", fontSize = 10.sp, color = BlueSecondary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
