package com.example.zcarrider

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.zcarrider.utils.Constants

class BaseApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notification_channel_name = getString(R.string.rider_notification_channel)
            val notification_channel_description =
                getString(R.string.rider_notifcation_channel_for_foreground_service)
            val notification_channel = NotificationChannel(
                Constants.RIDER_NOTIFICATION_CHANNEL_ID, notification_channel_name,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = notification_channel_description
            }
            notification_channel.enableVibration(true)
            notification_channel.enableLights(true)

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(notification_channel)
        }
    }
}