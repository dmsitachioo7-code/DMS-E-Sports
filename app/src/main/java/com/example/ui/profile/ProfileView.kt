package com.example.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppSettings
import com.example.model.PlayerData
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.GoldWinner
import com.example.ui.theme.TealPrimary
import com.example.util.parseProfilePicModel
import com.google.firebase.auth.FirebaseAuth
import java.io.ByteArrayOutputStream

private val PRESET_GAMER_AVATARS = listOf(
    "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=300",
    "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=300",
    "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300",
    "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=300",
    "https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?w=300",
    "https://images.unsplash.com/photo-1522075469751-3a6694fb2f61?w=300"
)

private fun convertUriToBase64(context: Context, uri: Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream) ?: return null
        val maxDim = 300
        val width = bitmap.width
        val height = bitmap.height
        val scale = maxDim.toFloat() / Math.max(width, height)
        val scaled = if (scale < 1.0f) {
            Bitmap.createScaledBitmap(bitmap, (width * scale).toInt(), (height * scale).toInt(), true)
        } else {
            bitmap
        }
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, baos)
        val bytes = baos.toByteArray()
        "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileView(
    playerData: PlayerData?,
    appSettings: AppSettings?,
    onUpdateBio: (String) -> Unit,
    onUpdateProfilePic: (String) -> Unit,
    onRequestUsernameChange: (String) -> Unit,
    onNavigateToNotificationSettings: () -> Unit,
    onSignOut: () -> Unit,
    onShowToast: (String, String) -> Unit
) {
    val context = LocalContext.current
    var editingBio by remember { mutableStateOf(false) }
    var bioText by remember(playerData?.bio) { mutableStateOf(playerData?.bio ?: "") }

    var editingUsername by remember { mutableStateOf(false) }
    var newUsernameText by remember { mutableStateOf("") }

    var showAvatarModal by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val base64 = convertUriToBase64(context, uri)
            if (base64 != null) {
                onUpdateProfilePic(base64)
                showAvatarModal = false
                onShowToast("Avatar Updated", "Gamer profile picture updated from gallery!")
            } else {
                onShowToast("Error", "Failed to process selected image.")
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp)
    ) {
        item {
            Text(
                text = "👤 Gamer Profile",
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Profile Identity Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.BottomEnd,
                        modifier = Modifier.clickable { showAvatarModal = true }
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(parseProfilePicModel(playerData?.profilePic))
                                .crossfade(true)
                                .build(),
                            contentDescription = "Profile Pic",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 3.dp,
                                    brush = Brush.horizontalGradient(listOf(TealPrimary, BlueSecondary)),
                                    shape = CircleShape
                                )
                        )

                        Surface(
                            shape = CircleShape,
                            color = BlueSecondary,
                            modifier = Modifier
                                .size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Edit Avatar",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = playerData?.Playername ?: "Gamer",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = playerData?.email ?: "",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    playerData?.pendingPlayername?.let { pending ->
                        Surface(
                            modifier = Modifier.padding(top = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = GoldWinner.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "⏳ Pending Username Change to: \"$pending\"",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldWinner,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Stats Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldWinner, modifier = Modifier.size(24.dp))
                        Text(
                            text = "${playerData?.wins ?: 0}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Text("Tournament Wins", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.GpsFixed, contentDescription = null, tint = Color.Red, modifier = Modifier.size(24.dp))
                        Text(
                            text = "${playerData?.kills ?: 0}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Text("Total Kills", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // About / Bio Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Gamer Bio & Status", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)

                        TextButton(onClick = {
                            if (editingBio) {
                                onUpdateBio(bioText)
                                editingBio = false
                            } else {
                                editingBio = true
                            }
                        }) {
                            Text(if (editingBio) "Save" else "Edit Bio", fontWeight = FontWeight.Bold, color = BlueSecondary)
                        }
                    }

                    if (editingBio) {
                        OutlinedTextField(
                            value = bioText,
                            onValueChange = { bioText = it },
                            placeholder = { Text("Write something about your gaming setup or favorite title...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        Text(
                            text = playerData?.bio?.ifEmpty { "No gamer bio written yet. Click edit to customize!" } ?: "",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        // Operations & Settings List
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    // Notification Settings
                    ListItem(
                        headlineContent = { Text("Notification Settings", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                        supportingContent = { Text("Manage push alerts and notification preferences", fontSize = 11.sp) },
                        leadingContent = { Icon(Icons.Default.Notifications, contentDescription = null, tint = TealPrimary) },
                        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigateToNotificationSettings() }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.surface)

                    // Request Username Change
                    ListItem(
                        headlineContent = { Text("Request Gamertag Change", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                        supportingContent = { Text("Submit new username to tournament admins", fontSize = 11.sp) },
                        leadingContent = { Icon(Icons.Default.Badge, contentDescription = null, tint = BlueSecondary) },
                        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { editingUsername = true }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.surface)

                    // Password Reset
                    ListItem(
                        headlineContent = { Text("Reset Password via Email", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                        supportingContent = { Text("Send password reset link to your email", fontSize = 11.sp) },
                        leadingContent = { Icon(Icons.Default.LockReset, contentDescription = null, tint = GoldWinner) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                playerData?.email?.let { email ->
                                    FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                                        .addOnSuccessListener {
                                            onShowToast("Email Sent", "Password reset link sent to $email")
                                        }
                                        .addOnFailureListener {
                                            onShowToast("Error", it.message ?: "Failed to send reset link")
                                        }
                                }
                            }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.surface)

                    // Logout
                    ListItem(
                        headlineContent = { Text("Sign Out", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.Red) },
                        leadingContent = { Icon(Icons.Default.Logout, contentDescription = null, tint = Color.Red) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSignOut() }
                    )
                }
            }
        }
    }

    // Username Request Dialog
    if (editingUsername) {
        AlertDialog(
            onDismissRequest = { editingUsername = false },
            title = { Text("Request Username Change", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter your desired new Gamertag username for Admin approval:", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newUsernameText,
                        onValueChange = { newUsernameText = it },
                        label = { Text("New Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newUsernameText.isNotBlank()) {
                            onRequestUsernameChange(newUsernameText.trim())
                            editingUsername = false
                            newUsernameText = ""
                            onShowToast("Submitted", "Request sent to Admin for approval!")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary)
                ) {
                    Text("Submit Request")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingUsername = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Avatar Selection Modal Sheet
    if (showAvatarModal) {
        ModalBottomSheet(
            onDismissRequest = { showAvatarModal = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Choose Gamer Avatar",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Pick a preset avatar or upload a custom photo from device gallery",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Custom Upload Button
                Button(
                    onClick = {
                        galleryLauncher.launch("image/*")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Upload Photo from Gallery", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Preset Gamer Avatars",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    items(PRESET_GAMER_AVATARS) { avatarUrl ->
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(avatarUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Avatar Preset",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = if (playerData?.profilePic == avatarUrl) BlueSecondary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    onUpdateProfilePic(avatarUrl)
                                    showAvatarModal = false
                                    onShowToast("Avatar Updated", "Selected new gamer avatar!")
                                }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
