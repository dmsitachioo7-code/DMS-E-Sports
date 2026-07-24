package com.example.model

data class PlayerData(
    val uid: String = "",
    val Playername: String = "Gamer",
    val email: String = "",
    val wallet: Double = 0.0,
    val wins: Int = 0,
    val kills: Int = 0,
    val bio: String = "",
    val profilePic: String = "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=150",
    val pendingPlayername: String? = null,
    val notificationSettings: NotificationSettings = NotificationSettings(),
    val transactions: Map<String, TransactionLedger> = emptyMap(),
    val reminders: Map<String, TournamentReminder> = emptyMap()
)

data class NotificationSettings(
    val tournamentReminders: Boolean = true,
    val matchUpdates: Boolean = true,
    val walletActivity: Boolean = true
)

data class TournamentReminder(
    val id: String = "",
    val title: String = "",
    val matchTime: String = "",
    val fired: Boolean = false,
    val createdAt: Long = 0L
)

data class TournamentParticipant(
    val uid: String = "",
    val Playername: String = "Gamer",
    val joinedAt: Long = 0L
)

data class TournamentResult(
    val rank: Int = 1,
    val playerName: String = "",
    val prize: Double = 0.0,
    val kills: Int = 0
)

data class Tournament(
    val id: String = "",
    val title: String = "",
    val game_mode: String = "SOLO",
    val match_time: String = "",
    val prize_pool: Double = 0.0,
    val per_kill: Double = 0.0,
    val entry_fee: Double = 0.0,
    val slots: Int = 50,
    val max_players: Int = 50,
    val status: String = "upcoming", // upcoming, live, completed
    val room_id: String? = null,
    val room_password: String? = null,
    val update_link: String? = null,
    val thumbnail: String? = null,
    val participants: Map<String, TournamentParticipant> = emptyMap(),
    val results: Map<String, TournamentResult> = emptyMap()
)

data class WalletRequest(
    val id: String = "",
    val reqType: String = "deposit", // deposit, withdraw
    val uid: String = "",
    val email: String = "",
    val Playername: String = "Gamer",
    val amount: Double = 0.0,
    val txnId: String = "",
    val mobile: String = "",
    val upi_id: String = "",
    val status: String = "pending", // pending, approved, rejected
    val timestamp: Long = 0L
)

data class TransactionLedger(
    val id: String = "",
    val amount: Double = 0.0,
    val type: String = "credit", // credit, debit
    val description: String = "",
    val timestamp: Long = 0L
)

data class SystemNotification(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "info", // tournament_created, tournament_live, wallet_approved, wallet_rejected, winner_announcement, info
    val targetUid: String? = null,
    val timestamp: Long = 0L
)

data class CommunityLinks(
    val telegram: String? = null,
    val whatsapp: String? = null,
    val discord: String? = null,
    val youtube: String? = null,
    val instagram: String? = null,
    val twitter: String? = null,
    val customUrl1: String? = null,
    val customLabel1: String? = null,
    val customUrl2: String? = null,
    val customLabel2: String? = null
)

data class AppUpdateInfo(
    val link: String? = null,
    val label: String? = null
)

data class AppSettings(
    val qrCodeFile: String? = null,
    val communityLinks: CommunityLinks? = null,
    val appUpdate: AppUpdateInfo? = null
)
