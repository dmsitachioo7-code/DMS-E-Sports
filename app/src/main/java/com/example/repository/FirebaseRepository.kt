package com.example.repository

import android.util.Log
import com.example.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private fun DataSnapshot.getAsString(default: String = ""): String {
    val v = value ?: return default
    return v.toString()
}

private fun DataSnapshot.getAsNullableString(): String? {
    val v = value ?: return null
    val s = v.toString()
    return if (s.isBlank() || s == "null") null else s
}

private fun DataSnapshot.getAsDouble(default: Double = 0.0): Double {
    val v = value ?: return default
    return when (v) {
        is Number -> v.toDouble()
        is String -> v.toDoubleOrNull() ?: default
        is Boolean -> if (v) 1.0 else 0.0
        else -> default
    }
}

private fun DataSnapshot.getAsLong(default: Long = 0L): Long {
    val v = value ?: return default
    return when (v) {
        is Number -> v.toLong()
        is String -> v.toLongOrNull() ?: v.toDoubleOrNull()?.toLong() ?: default
        is Boolean -> if (v) 1L else 0L
        else -> default
    }
}

private fun DataSnapshot.getAsInt(default: Int = 0): Int {
    val v = value ?: return default
    return when (v) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull() ?: v.toDoubleOrNull()?.toInt() ?: default
        is Boolean -> if (v) 1 else 0
        else -> default
    }
}

private fun DataSnapshot.getAsBoolean(default: Boolean = false): Boolean {
    val v = value ?: return default
    return when (v) {
        is Boolean -> v
        is Number -> v.toInt() != 0
        is String -> v.lowercase() in listOf("true", "1", "yes")
        else -> default
    }
}

class FirebaseRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseDatabase by lazy { FirebaseDatabase.getInstance() }

    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _playerData = MutableStateFlow<PlayerData?>(null)
    val playerData: StateFlow<PlayerData?> = _playerData.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<PlayerData>>(emptyList())
    val leaderboard: StateFlow<List<PlayerData>> = _leaderboard.asStateFlow()

    private val _tournaments = MutableStateFlow<Map<String, Tournament>>(emptyMap())
    val tournaments: StateFlow<Map<String, Tournament>> = _tournaments.asStateFlow()

    private val _notifications = MutableStateFlow<List<SystemNotification>>(emptyList())
    val notifications: StateFlow<List<SystemNotification>> = _notifications.asStateFlow()

    private val _appSettings = MutableStateFlow<AppSettings?>(null)
    val appSettings: StateFlow<AppSettings?> = _appSettings.asStateFlow()

    private val _depositRequests = MutableStateFlow<List<WalletRequest>>(emptyList())
    val depositRequests: StateFlow<List<WalletRequest>> = _depositRequests.asStateFlow()

    private val _withdrawRequests = MutableStateFlow<List<WalletRequest>>(emptyList())
    val withdrawRequests: StateFlow<List<WalletRequest>> = _withdrawRequests.asStateFlow()

    // Realtime connection state to Firebase / Admin Panel
    private val _isAdminPanelConnected = MutableStateFlow<Boolean>(false)
    val isAdminPanelConnected: StateFlow<Boolean> = _isAdminPanelConnected.asStateFlow()

    private var playerListener: ValueEventListener? = null
    private var depositsListener: ValueEventListener? = null
    private var withdrawsListener: ValueEventListener? = null

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            _currentUser.value = user
            if (user != null) {
                subscribeToUser(user.uid)
            } else {
                unsubscribeFromUser()
                _playerData.value = null
            }
        }

        subscribeToGlobalNodes()
        subscribeToConnectionState()
    }

    private fun subscribeToConnectionState() {
        db.getReference(".info/connected").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val connected = snapshot.getAsBoolean(false)
                _isAdminPanelConnected.value = connected
            }

            override fun onCancelled(error: DatabaseError) {
                _isAdminPanelConnected.value = false
            }
        })
    }

    private fun subscribeToGlobalNodes() {
        // Subscribe to tournaments
        db.getReference("tournaments").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val map = mutableMapOf<String, Tournament>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val title = child.child("title").getAsString()
                    val gameMode = child.child("game_mode").getAsString("SOLO")
                    val matchTime = child.child("match_time").getAsString()
                    val prizePool = child.child("prize_pool").getAsDouble()
                    val perKill = child.child("per_kill").getAsDouble()
                    val entryFee = child.child("entry_fee").getAsDouble()
                    val slots = if (child.hasChild("slots")) child.child("slots").getAsInt(50) else child.child("max_players").getAsInt(50)
                    val status = child.child("status").getAsString("upcoming")
                    val roomId = child.child("room_id").getAsNullableString()
                    val roomPassword = child.child("room_password").getAsNullableString()
                    val updateLink = child.child("update_link").getAsNullableString()
                    val thumbnail = child.child("thumbnail").getAsNullableString()

                    // Participants
                    val participantsMap = mutableMapOf<String, TournamentParticipant>()
                    val pSnap = child.child("participants")
                    for (pChild in pSnap.children) {
                        val pUid = pChild.key ?: continue
                        val pname = pChild.child("Playername").getAsString("Gamer")
                        val jAt = pChild.child("joinedAt").getAsLong()
                        participantsMap[pUid] = TournamentParticipant(pUid, pname, jAt)
                    }

                    // Results
                    val resultsMap = mutableMapOf<String, TournamentResult>()
                    val rSnap = child.child("results")
                    for (rChild in rSnap.children) {
                        val rankKey = rChild.key ?: continue
                        val rankInt = rankKey.toIntOrNull() ?: 1
                        val pName = rChild.child("playerName").getAsString()
                        val pPrize = rChild.child("prize").getAsDouble()
                        val pKills = rChild.child("kills").getAsInt()
                        resultsMap[rankKey] = TournamentResult(rankInt, pName, pPrize, pKills)
                    }

                    map[id] = Tournament(
                        id = id,
                        title = title,
                        game_mode = gameMode,
                        match_time = matchTime,
                        prize_pool = prizePool,
                        per_kill = perKill,
                        entry_fee = entryFee,
                        slots = slots,
                        max_players = slots,
                        status = status,
                        room_id = roomId,
                        room_password = roomPassword,
                        update_link = updateLink,
                        thumbnail = thumbnail,
                        participants = participantsMap,
                        results = resultsMap
                    )
                }
                _tournaments.value = map
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseRepo", "Tournaments error: ${error.message}")
            }
        })

        // Subscribe to Leaderboard (Players)
        db.getReference("Players").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<PlayerData>()
                for (child in snapshot.children) {
                    val uid = child.key ?: continue
                    val pname = child.child("Playername").getAsString("Gamer")
                    val email = child.child("email").getAsString()
                    val wallet = child.child("wallet").getAsDouble()
                    val wins = child.child("wins").getAsInt()
                    val kills = child.child("kills").getAsInt()
                    val bio = child.child("bio").getAsString()
                    val pic = child.child("profilePic").getAsString("https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=150")

                    // Transactions for calculating earnings
                    val txMap = mutableMapOf<String, TransactionLedger>()
                    for (txChild in child.child("transactions").children) {
                        val txId = txChild.key ?: continue
                        val amt = txChild.child("amount").getAsDouble()
                        val type = txChild.child("type").getAsString("credit")
                        val desc = txChild.child("description").getAsString()
                        val ts = txChild.child("timestamp").getAsLong()
                        txMap[txId] = TransactionLedger(txId, amt, type, desc, ts)
                    }

                    list.add(
                        PlayerData(
                            uid = uid,
                            Playername = pname,
                            email = email,
                            wallet = wallet,
                            wins = wins,
                            kills = kills,
                            bio = bio,
                            profilePic = pic,
                            transactions = txMap
                        )
                    )
                }
                _leaderboard.value = list
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        // Subscribe to System Notifications
        db.getReference("notifications").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<SystemNotification>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val title = child.child("title").getAsString()
                    val message = child.child("message").getAsString()
                    val type = child.child("type").getAsString("info")
                    val targetUid = child.child("targetUid").getAsNullableString()
                    val ts = child.child("timestamp").getAsLong()
                    list.add(SystemNotification(id, title, message, type, targetUid, ts))
                }
                list.sortByDescending { it.timestamp }
                _notifications.value = list
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        // Subscribe to App Settings
        db.getReference("settings").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val qr = snapshot.child("qrCodeFile").getAsNullableString()
                val cSnap = snapshot.child("communityLinks")
                val links = CommunityLinks(
                    telegram = cSnap.child("telegram").getAsNullableString(),
                    whatsapp = cSnap.child("whatsapp").getAsNullableString(),
                    discord = cSnap.child("discord").getAsNullableString(),
                    youtube = cSnap.child("youtube").getAsNullableString(),
                    instagram = cSnap.child("instagram").getAsNullableString(),
                    twitter = cSnap.child("twitter").getAsNullableString(),
                    customUrl1 = cSnap.child("customUrl1").getAsNullableString(),
                    customLabel1 = cSnap.child("customLabel1").getAsNullableString(),
                    customUrl2 = cSnap.child("customUrl2").getAsNullableString(),
                    customLabel2 = cSnap.child("customLabel2").getAsNullableString()
                )

                val uSnap = snapshot.child("appUpdate")
                val appUpdate = AppUpdateInfo(
                    link = uSnap.child("link").getAsNullableString(),
                    label = uSnap.child("label").getAsNullableString()
                )

                _appSettings.value = AppSettings(qr, links, appUpdate)
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun subscribeToUser(uid: String) {
        unsubscribeFromUser()

        val pRef = db.getReference("Players/$uid")
        playerListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return
                val pname = snapshot.child("Playername").getAsString("Gamer")
                val email = snapshot.child("email").getAsString()
                val wallet = snapshot.child("wallet").getAsDouble()
                val wins = snapshot.child("wins").getAsInt()
                val kills = snapshot.child("kills").getAsInt()
                val bio = snapshot.child("bio").getAsString()
                val pic = snapshot.child("profilePic").getAsString("https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=150")
                val pending = snapshot.child("pendingPlayername").getAsNullableString()

                val notifSettingsSnap = snapshot.child("notificationSettings")
                val remPref = notifSettingsSnap.child("tournamentReminders").getAsBoolean(true)
                val updPref = notifSettingsSnap.child("matchUpdates").getAsBoolean(true)
                val walPref = notifSettingsSnap.child("walletActivity").getAsBoolean(true)

                val txMap = mutableMapOf<String, TransactionLedger>()
                for (txChild in snapshot.child("transactions").children) {
                    val txId = txChild.key ?: continue
                    val amt = txChild.child("amount").getAsDouble()
                    val type = txChild.child("type").getAsString("credit")
                    val desc = txChild.child("description").getAsString()
                    val ts = txChild.child("timestamp").getAsLong()
                    txMap[txId] = TransactionLedger(txId, amt, type, desc, ts)
                }

                val remMap = mutableMapOf<String, TournamentReminder>()
                for (rChild in snapshot.child("reminders").children) {
                    val rId = rChild.key ?: continue
                    val title = rChild.child("title").getAsString()
                    val mTime = rChild.child("matchTime").getAsString()
                    val fired = rChild.child("fired").getAsBoolean(false)
                    val cAt = rChild.child("createdAt").getAsLong()
                    remMap[rId] = TournamentReminder(rId, title, mTime, fired, cAt)
                }

                _playerData.value = PlayerData(
                    uid = uid,
                    Playername = pname,
                    email = email,
                    wallet = wallet,
                    wins = wins,
                    kills = kills,
                    bio = bio,
                    profilePic = pic,
                    pendingPlayername = pending,
                    notificationSettings = NotificationSettings(remPref, updPref, walPref),
                    transactions = txMap,
                    reminders = remMap
                )
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        pRef.addValueEventListener(playerListener!!)

        // Listen for deposit requests
        depositsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<WalletRequest>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val amt = child.child("amount").getAsDouble()
                    val txnId = child.child("txnId").getAsString()
                    val status = child.child("status").getAsString("pending")
                    val ts = child.child("timestamp").getAsLong()
                    list.add(WalletRequest(id = id, reqType = "deposit", uid = uid, amount = amt, txnId = txnId, status = status, timestamp = ts))
                }
                list.sortByDescending { it.timestamp }
                _depositRequests.value = list
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        db.getReference("addMoneyRequests").orderByChild("uid").equalTo(uid).addValueEventListener(depositsListener!!)

        // Listen for withdraw requests
        withdrawsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<WalletRequest>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val amt = child.child("amount").getAsDouble()
                    val mobile = child.child("mobile").getAsString()
                    val upi = child.child("upi_id").getAsString()
                    val status = child.child("status").getAsString("pending")
                    val ts = child.child("timestamp").getAsLong()
                    list.add(WalletRequest(id = id, reqType = "withdraw", uid = uid, amount = amt, mobile = mobile, upi_id = upi, status = status, timestamp = ts))
                }
                list.sortByDescending { it.timestamp }
                _withdrawRequests.value = list
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        db.getReference("withdrawRequests").orderByChild("uid").equalTo(uid).addValueEventListener(withdrawsListener!!)
    }

    private fun unsubscribeFromUser() {
        playerListener?.let {
            val uid = auth.currentUser?.uid ?: return@let
            db.getReference("Players/$uid").removeEventListener(it)
        }
        depositsListener?.let {
            db.getReference("addMoneyRequests").removeEventListener(it)
        }
        withdrawsListener?.let {
            db.getReference("withdrawRequests").removeEventListener(it)
        }
        playerListener = null
        depositsListener = null
        withdrawsListener = null
    }

    fun updateBio(newBio: String, onComplete: (Boolean, String?) -> Unit) {
        val uid = auth.currentUser?.uid ?: return
        db.getReference("Players/$uid/bio").setValue(newBio)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { onComplete(false, it.message) }
    }

    fun updateProfilePic(base64: String, onComplete: (Boolean, String?) -> Unit) {
        val uid = auth.currentUser?.uid ?: return
        db.getReference("Players/$uid/profilePic").setValue(base64)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { onComplete(false, it.message) }
    }

    fun requestUsernameChange(newUsername: String, onComplete: (Boolean, String?) -> Unit) {
        val uid = auth.currentUser?.uid ?: return
        db.getReference("Players/$uid/pendingPlayername").setValue(newUsername)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { onComplete(false, it.message) }
    }

    fun updateNotificationSettings(settings: NotificationSettings) {
        val uid = auth.currentUser?.uid ?: return
        val map = mapOf(
            "tournamentReminders" to settings.tournamentReminders,
            "matchUpdates" to settings.matchUpdates,
            "walletActivity" to settings.walletActivity
        )
        db.getReference("Players/$uid/notificationSettings").setValue(map)
    }

    fun toggleTournamentReminder(tournamentId: String, title: String, matchTime: String, isSet: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        val ref = db.getReference("Players/$uid/reminders/$tournamentId")
        if (isSet) {
            val reminder = mapOf(
                "id" to tournamentId,
                "title" to title,
                "matchTime" to matchTime,
                "fired" to false,
                "createdAt" to ServerValue.TIMESTAMP
            )
            ref.setValue(reminder)
        } else {
            ref.removeValue()
        }
    }

    fun joinTournament(tournament: Tournament, onComplete: (Boolean, String?) -> Unit) {
        val uid = auth.currentUser?.uid ?: run {
            onComplete(false, "Not authenticated")
            return
        }
        val pData = _playerData.value ?: run {
            onComplete(false, "Player data not loaded")
            return
        }

        if (pData.wallet < tournament.entry_fee) {
            onComplete(false, "Insufficient balance. Required: ₹${tournament.entry_fee}")
            return
        }

        val newWallet = pData.wallet - tournament.entry_fee
        val updates = mutableMapOf<String, Any>()

        updates["Players/$uid/wallet"] = newWallet
        updates["tournaments/${tournament.id}/participants/$uid"] = mapOf(
            "Playername" to pData.Playername,
            "uid" to uid,
            "joinedAt" to ServerValue.TIMESTAMP
        )

        val txKey = db.getReference("Players/$uid/transactions").push().key ?: System.currentTimeMillis().toString()
        updates["Players/$uid/transactions/$txKey"] = mapOf(
            "amount" to tournament.entry_fee,
            "type" to "debit",
            "description" to "Deducted entry fee for tournament \"${tournament.title}\"",
            "timestamp" to ServerValue.TIMESTAMP
        )

        db.reference.updateChildren(updates)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { onComplete(false, it.message) }
    }

    fun submitAddMoney(amount: Double, txnId: String, onComplete: (Boolean, String?) -> Unit) {
        val user = auth.currentUser ?: return
        val pData = _playerData.value
        val req = mapOf(
            "uid" to user.uid,
            "email" to user.email,
            "Playername" to (pData?.Playername ?: "Gamer"),
            "amount" to amount,
            "txnId" to txnId,
            "status" to "pending",
            "timestamp" to ServerValue.TIMESTAMP
        )
        db.getReference("addMoneyRequests").push().setValue(req)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { onComplete(false, it.message) }
    }

    fun submitWithdraw(amount: Double, mobile: String, upiId: String, onComplete: (Boolean, String?) -> Unit) {
        val user = auth.currentUser ?: return
        val pData = _playerData.value ?: run {
            onComplete(false, "User state invalid")
            return
        }

        if (amount > pData.wallet) {
            onComplete(false, "Amount exceeds available balance.")
            return
        }

        val req = mapOf(
            "uid" to user.uid,
            "email" to user.email,
            "Playername" to pData.Playername,
            "amount" to amount,
            "mobile" to mobile,
            "upi_id" to upiId,
            "status" to "pending",
            "timestamp" to ServerValue.TIMESTAMP
        )
        db.getReference("withdrawRequests").push().setValue(req)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { onComplete(false, it.message) }
    }
}
