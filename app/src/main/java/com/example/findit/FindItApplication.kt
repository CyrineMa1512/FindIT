package com.example.findit

import android.app.Application
import com.cloudinary.android.MediaManager

class FindItApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            val config = HashMap<String, String>().apply {
                put("cloud_name", "jsqd09ck")
            }
            MediaManager.init(this, config)
        } catch (_: IllegalStateException) {
            // MediaManager déjà initialisé
        }
    }
}
