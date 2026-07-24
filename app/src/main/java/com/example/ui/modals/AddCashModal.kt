package com.example.ui.modals

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppSettings
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.GoldWinner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

private fun decodeImageModel(imageStr: String?): Any? {
    if (imageStr.isNullOrBlank()) return null
    if (imageStr.startsWith("http://") || imageStr.startsWith("https://")) {
        return imageStr
    }
    return try {
        val cleanBase64 = if (imageStr.contains(",")) {
            imageStr.substringAfter(",")
        } else {
            imageStr
        }
        val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    } catch (e: Exception) {
        imageStr
    }
}

private suspend fun fetchBitmapFromUrlOrModel(context: Context, model: Any?): Bitmap? {
    return withContext(Dispatchers.IO) {
        try {
            when (model) {
                is Bitmap -> model
                is String -> {
                    if (model.startsWith("http://") || model.startsWith("https://")) {
                        val loader = ImageLoader(context)
                        val request = ImageRequest.Builder(context)
                            .data(model)
                            .allowHardware(false)
                            .build()
                        val result = loader.execute(request)
                        val drawable = result.drawable
                        if (drawable is BitmapDrawable) {
                            drawable.bitmap
                        } else {
                            val conn = URL(model).openConnection()
                            conn.doInput = true
                            conn.connect()
                            val input = conn.getInputStream()
                            BitmapFactory.decodeStream(input)
                        }
                    } else {
                        val cleanBase64 = if (model.contains(",")) model.substringAfter(",") else model
                        val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    }
                }
                else -> null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, title: String): Boolean {
    return try {
        val filename = "${title}_${System.currentTimeMillis()}.png"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DmsEsports")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }
            true
        } else false
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCashModal(
    appSettings: AppSettings?,
    onClose: () -> Unit,
    onSubmitAddMoney: (Double, String) -> Unit,
    onShowToast: (String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var amountText by remember { mutableStateOf("") }
    var txnIdText by remember { mutableStateOf("") }
    var isDownloadingQr by remember { mutableStateOf(false) }

    val upiId = "6362279353@apl"

    // If admin set custom QR code file in settings, parse that; else generate dynamic UPI QR
    val customQrModel = remember(appSettings?.qrCodeFile) {
        decodeImageModel(appSettings?.qrCodeFile?.ifBlank { null })
    }

    val currentAmount = amountText.toDoubleOrNull() ?: 0.0

    // Dynamic QR URL based on amount if no custom QR is provided
    val qrModelToDisplay = customQrModel ?: run {
        val amtParam = if (currentAmount > 0) "&am=$currentAmount" else ""
        "https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=upi://pay?pa=$upiId&pn=DMS%20Esports$amtParam&cu=INR"
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AddCard, contentDescription = null, tint = EmeraldCash, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Cash Deposit", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // QR Code Box
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (currentAmount > 0) "Scan QR to Pay ₹${currentAmount.toInt()}" else "Scan UPI QR to Pay",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(qrModelToDisplay)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Payment QR Code",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(8.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // QR Code Actions: Pay via App & Download Image
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Pay with UPI App Button
                        OutlinedButton(
                            onClick = {
                                try {
                                    val amtParam = if (currentAmount > 0) "&am=$currentAmount" else ""
                                    val uri = Uri.parse("upi://pay?pa=$upiId&pn=DMS%20Esports$amtParam&cu=INR")
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    onShowToast("No App Found", "No supported UPI app found. Please scan QR or copy UPI ID.")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldCash),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pay via UPI App", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        // Download QR Code Button
                        Button(
                            onClick = {
                                scope.launch {
                                    isDownloadingQr = true
                                    val bitmap = fetchBitmapFromUrlOrModel(context, qrModelToDisplay)
                                    if (bitmap != null) {
                                        val saved = saveBitmapToGallery(context, bitmap, "DMS_Esports_UPI_QR")
                                        if (saved) {
                                            onShowToast("Downloaded!", "UPI QR Code saved to Pictures gallery.")
                                        } else {
                                            onShowToast("Error", "Could not save QR code image.")
                                        }
                                    } else {
                                        onShowToast("Error", "Failed to load QR image for download.")
                                    }
                                    isDownloadingQr = false
                                }
                            },
                            enabled = !isDownloadingQr,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (isDownloadingQr) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Download QR", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("UPI ID", upiId)
                        clipboard.setPrimaryClip(clip)
                        onShowToast("Copied!", "UPI ID ($upiId) copied to clipboard.")
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("UPI ID: $upiId (Tap to Copy)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Deposit Amount (Min ₹10)") },
                leadingIcon = { Text("₹", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EmeraldCash) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Transaction Ref Input
            OutlinedTextField(
                value = txnIdText,
                onValueChange = { txnIdText = it },
                label = { Text("Transaction Reference / UPI UTR ID") },
                leadingIcon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt < 10.0) {
                        onShowToast("Error", "Minimum deposit amount is ₹10.")
                        return@Button
                    }
                    if (txnIdText.isBlank()) {
                        onShowToast("Error", "Please enter valid Transaction Reference / UTR ID.")
                        return@Button
                    }
                    onSubmitAddMoney(amt, txnIdText.trim())
                    onClose()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldCash)
            ) {
                Text("Submit Deposit Request", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

