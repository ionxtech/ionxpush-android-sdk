package com.ionxtech.push.sample

import android.app.Application
import com.google.firebase.FirebaseApp
import com.ionxtech.push.IonXPush

class SampleApp : Application() {
    val configured get() = FirebaseApp.getApps(this).isNotEmpty() &&
        listOf(BuildConfig.IONXPUSH_API_ORIGIN, BuildConfig.IONXPUSH_APP_ID,
            BuildConfig.IONXPUSH_ENROLLMENT_KEY).all { it.isNotBlank() }

    override fun onCreate() {
        super.onCreate()
        com.ionxtech.push.IonXMessagingService.createNotificationChannel(this)
        if (configured && getSharedPreferences("push", MODE_PRIVATE).getBoolean("enabled", false)) enroll()
    }

    fun enroll(): Boolean {
        if (!configured) return false
        return try {
            IonXPush.init(this, BuildConfig.IONXPUSH_API_ORIGIN, BuildConfig.IONXPUSH_APP_ID,
                BuildConfig.IONXPUSH_ENROLLMENT_KEY)
            getSharedPreferences("push", MODE_PRIVATE).edit().putBoolean("enabled", true).apply()
            true
        } catch (_: IllegalArgumentException) { false }
    }
}
