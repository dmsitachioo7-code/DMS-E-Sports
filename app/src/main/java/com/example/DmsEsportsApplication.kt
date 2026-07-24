package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class DmsEsportsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initFirebase()
    }

    private fun initFirebase() {
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setApplicationId("1:1053738576430:web:830c3e8be7f43a52f34dbf")
                    .setApiKey("AIzaSyDSqCHgOMJFPmjEEt4ZO4NzgqNBuHO1tpE")
                    .setDatabaseUrl("https://dms-e-sportes-default-rtdb.firebaseio.com")
                    .setProjectId("dms-e-sportes")
                    .setStorageBucket("dms-e-sportes.firebasestorage.app")
                    .setGcmSenderId("1053738576430")
                    .build()
                FirebaseApp.initializeApp(this, options)
                Log.d("DmsApplication", "Firebase initialized successfully.")
            }
        } catch (e: Exception) {
            Log.e("DmsApplication", "Failed to initialize Firebase: ${e.message}", e)
        }
    }
}
