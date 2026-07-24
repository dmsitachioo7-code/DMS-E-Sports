package com.example.ui.home

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.*
import com.example.ui.theme.*
import com.example.util.parseProfilePicModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeView(
    playerData: PlayerData?,
    tournaments: Map<String, Tournament>,
    leaderboard: List<PlayerData>,
    appSettings: AppSettings?,
    onJoinTournament: (Tournament) -> Unit,
    onToggleReminder: (String, String, String, Boolean) -> Unit,
    onOpenLeaderboardModal: () -> Unit,
    onOpenPlayerModal: (PlayerData) -> Unit,
    onOpenAddCashModal: (() -> Unit)? = null,
    onOpenWithdrawModal: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var searchGamertag by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("wins") } // wins, kills, earnings
    var showCommunityLinksSheet by remember { mutableStateOf(false) }

    // Filtered & Sorted Leaderboard
    val sortedLeaderboard = remember(leaderboard, searchGamertag, sortBy) {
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

    val upcomingTournaments = remember(tournaments) {
        tournaments.values.filter { it.status == "upcoming" || it.status == "live" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp)
    ) {
        // Moving Tournament Image Slideshow Banner
        item {
            MovingTournamentCarousel(
                tournaments = tournaments.values.toList(),
                onJoinTournament = onJoinTournament
            )
        }

        // Two Main Action Buttons: Global Leaderboard & Community & Links
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Button 1: Global Leaderboard
                Card(
                    onClick = onOpenLeaderboardModal,
                    modifier = Modifier
                        .weight(1f)
                        .height(72.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFB45309), GoldWinner, Color(0xFFF59E0B))
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Global",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                Text(
                                    text = "Leaderboard",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Button 2: Community & Links
                Card(
                    onClick = { showCommunityLinksSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(72.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(BlueSecondary, Color(0xFF0284C7), Color(0xFF06B6D4))
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Community",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                Text(
                                    text = "& Links",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Editorial Quick Stats Grid (2 Columns)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: Matches Won (Teal)
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(130.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = TealPrimary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("🏆", fontSize = 28.sp)
                        Column {
                            Text(
                                text = "${playerData?.wins ?: 0}",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "MATCHES WON",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.85f),
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }

                // Card 2: Global Rank (Indigo)
                val currentRank = remember(leaderboard, playerData?.uid) {
                    val index = leaderboard.indexOfFirst { it.uid == playerData?.uid }
                    if (index >= 0) "#${index + 1}" else "#--"
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(130.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = IndigoAccent)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("⚡", fontSize = 28.sp)
                        Column {
                            Text(
                                text = currentRank,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "GLOBAL RANK",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.85f),
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }
        }
        // App Update Banner (if configured)
        appSettings?.appUpdate?.let { update ->
            if (!update.link.isNullByBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = IndigoAccent)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🚀 ${update.label ?: "App Update Available"}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Download latest APK for high performance & match features.",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(update.link))
                                    context.startActivity(intent)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Update", color = IndigoAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }





        // Active Tournaments Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🔥 Live & Upcoming Tournaments",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TealPrimary.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "${upcomingTournaments.size} Available",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Tournament Cards List
        if (upcomingTournaments.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No active tournaments available at the moment. Stay tuned!",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            items(upcomingTournaments) { tournament ->
                val isJoined = tournament.participants.containsKey(playerData?.uid)
                val isReminderSet = playerData?.reminders?.containsKey(tournament.id) ?: false

                TournamentCard(
                    tournament = tournament,
                    isJoined = isJoined,
                    isReminderSet = isReminderSet,
                    onJoin = { onJoinTournament(tournament) },
                    onToggleReminder = {
                        onToggleReminder(tournament.id, tournament.title, tournament.match_time, !isReminderSet)
                    }
                )
            }
        }
    }

    if (showCommunityLinksSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCommunityLinksSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                CommunityLinksRow(links = appSettings?.communityLinks)
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
fun MovingTournamentCarousel(
    tournaments: List<Tournament>,
    onJoinTournament: (Tournament) -> Unit
) {
    val bannerImages = remember(tournaments) {
        val extracted = tournaments.mapNotNull { t ->
            if (!t.thumbnail.isNullOrBlank()) t.thumbnail to t else null
        }
        if (extracted.isNotEmpty()) extracted else {
            listOf(
                "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=800" to (tournaments.firstOrNull() ?: Tournament(title = "DMS PUBG Championship")),
                "https://images.unsplash.com/photo-1511512578047-dfb367046420?w=800" to (tournaments.getOrNull(1) ?: Tournament(title = "BGMI Pro League")),
                "https://images.unsplash.com/photo-1538481199705-c710c4e965fc?w=800" to (tournaments.getOrNull(2) ?: Tournament(title = "FreeFire Mega Cup"))
            )
        }
    }

    var currentIndex by remember { mutableIntStateOf(0) }

    // Auto advance slideshow smoothly every 3.5 seconds
    LaunchedEffect(bannerImages.size) {
        if (bannerImages.size > 1) {
            while (true) {
                kotlinx.coroutines.delay(3500)
                currentIndex = (currentIndex + 1) % bannerImages.size
            }
        }
    }

    if (bannerImages.isNotEmpty()) {
        val (imageUrl, tournament) = bannerImages[currentIndex % bannerImages.size]

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = imageUrl,
                    transitionSpec = {
                        fadeIn() + slideInHorizontally { width -> width } togetherWith fadeOut() + slideOutHorizontally { width -> -width }
                    },
                    label = "TournamentBanner"
                ) { targetUrl ->
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(targetUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Tournament Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Gradient Overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.5f),
                                    Color.Black.copy(alpha = 0.9f)
                                )
                            )
                        )
                )

                // Banner Details Overlay
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldCash
                        ) {
                            Text(
                                text = "🔥 LIVE FEATURED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        // Page Dots Indicator
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bannerImages.indices.forEach { index ->
                                Box(
                                    modifier = Modifier
                                        .size(if (index == currentIndex % bannerImages.size) 18.dp else 6.dp, 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (index == currentIndex % bannerImages.size) GoldWinner else Color.White.copy(alpha = 0.5f)
                                        )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tournament.title.ifEmpty { "DMS Esports Championship" },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tournament.game_mode} • Prize: ₹${tournament.prize_pool.toInt()} • Fee: ₹${tournament.entry_fee.toInt()}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GoldWinner
                            )
                        }

                        Button(
                            onClick = { onJoinTournament(tournament) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldWinner),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Join Now", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityLinksRow(links: CommunityLinks?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isOpeningAll by remember { mutableStateOf(false) }

    val list = remember(links) {
        val l = mutableListOf<Triple<String, String, Color>>()
        links?.telegram?.takeIf { it.isNotBlank() }?.let { l.add(Triple("Telegram", it, Color(0xFF0088CC))) }
        links?.whatsapp?.takeIf { it.isNotBlank() }?.let { l.add(Triple("WhatsApp", it, Color(0xFF25D366))) }
        links?.discord?.takeIf { it.isNotBlank() }?.let { l.add(Triple("Discord", it, Color(0xFF5865F2))) }
        links?.youtube?.takeIf { it.isNotBlank() }?.let { l.add(Triple("YouTube", it, Color(0xFFFF0000))) }
        links?.instagram?.takeIf { it.isNotBlank() }?.let { l.add(Triple("Instagram", it, Color(0xFFE4405F))) }

        if (l.isEmpty()) {
            l.add(Triple("Telegram", "https://t.me", Color(0xFF0088CC)))
            l.add(Triple("WhatsApp", "https://whatsapp.com", Color(0xFF25D366)))
            l.add(Triple("Discord", "https://discord.com", Color(0xFF5865F2)))
            l.add(Triple("YouTube", "https://youtube.com", Color(0xFFFF0000)))
        }
        l
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🌐 Community & Links",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Open All Links Touch Button
                    Button(
                        onClick = {
                            scope.launch {
                                isOpeningAll = true
                                for ((_, url, _) in list) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        context.startActivity(intent)
                                        kotlinx.coroutines.delay(800)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                                isOpeningAll = false
                            }
                        },
                        enabled = !isOpeningAll,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        if (isOpeningAll) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Show links line by line in vertical column
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    list.forEach { (name, url, color) ->
                        Surface(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = color.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = url,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = color
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Open Link",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.ArrowOutward,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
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
}

@Composable
fun LeaderboardRowItem(
    rank: Int,
    player: PlayerData,
    isCurrentUser: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rank Badge
        Box(
            modifier = Modifier
                .size(32.dp)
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

        Spacer(modifier = Modifier.width(12.dp))

        // Avatar
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(parseProfilePicModel(player.profilePic))
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
        )

        Spacer(modifier = Modifier.width(10.dp))

        // Name & Badge
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = player.Playername,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrentUser) BlueSecondary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCurrentUser) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BlueSecondary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "YOU",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = BlueSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Text(
                text = "${player.wins} Wins • ${player.kills} Kills",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun TournamentCard(
    tournament: Tournament,
    isJoined: Boolean,
    isReminderSet: Boolean,
    onJoin: () -> Unit,
    onToggleReminder: () -> Unit
) {
    val participantCount = tournament.participants.size
    val maxSlots = if (tournament.slots > 0) tournament.slots else 50
    val progress = (participantCount.toFloat() / maxSlots.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Mode & Status Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BlueSecondary.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = tournament.game_mode,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = BlueSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (tournament.status == "live") {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color.Red)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "LIVE NOW",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                    } else {
                        IconButton(
                            onClick = onToggleReminder,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isReminderSet) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                contentDescription = "Toggle Reminder",
                                tint = if (isReminderSet) GoldWinner else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Title
            Text(
                text = tournament.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "⏰ Match Time: ${tournament.match_time.ifEmpty { "Today 8:00 PM" }}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )

            // Prize & Fee Grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Prize Pool", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("₹${String.format("%.0f", tournament.prize_pool)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GoldWinner)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Per Kill", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("₹${String.format("%.0f", tournament.per_kill)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = EmeraldCash)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Entry Fee", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (tournament.entry_fee <= 0) "FREE" else "₹${String.format("%.0f", tournament.entry_fee)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlueSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Slots Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Joined Slots", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$participantCount / $maxSlots", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .padding(top = 4.dp),
                color = TealPrimary,
                trackColor = MaterialTheme.colorScheme.surface
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Join Action Button
            Button(
                onClick = onJoin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isJoined) EmeraldCash else TealPrimary
                ),
                enabled = !isJoined && participantCount < maxSlots
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isJoined) Icons.Default.CheckCircle else Icons.Default.FlashOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isJoined -> "Already Joined"
                            participantCount >= maxSlots -> "Slots Full"
                            else -> "Join Match (₹${String.format("%.0f", tournament.entry_fee)})"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

private fun String?.isNullByBlank(): Boolean {
    return this == null || this.isBlank()
}
