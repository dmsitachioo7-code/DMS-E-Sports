package com.example.util

import android.graphics.BitmapFactory
import android.util.Base64

fun parseProfilePicModel(model: String?): Any {
    val fallback = "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=150"
    if (model.isNullOrBlank()) return fallback
    val trimmed = model.trim()
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("content://") || trimmed.startsWith("file://")) {
        return trimmed
    }
    return try {
        val cleanBase64 = if (trimmed.contains(",")) trimmed.substringAfter(",") else trimmed
        val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size) ?: fallback
    } catch (e: Exception) {
        fallback
    }
}
