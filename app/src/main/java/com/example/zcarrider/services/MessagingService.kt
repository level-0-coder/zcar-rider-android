package com.example.zcarrider.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.zcarrider.R
import com.example.zcarrider.repository.LocationRepository
import com.example.zcarrider.repository.UserRepository
import com.example.zcarrider.utils.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MessagingService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val userRepository = UserRepository.getInstance()
    override fun onCreate() {
        super.onCreate()
        // show a notification first
        val notification = NotificationCompat.Builder(this, Constants.RIDER_NOTIFICATION_CHANNEL_ID)
            .setContentTitle("Searching For Drivers")
            .setContentText("Do not close the app currently searching for drivers")
            .setSmallIcon(R.drawable.cart)
            .setOngoing(true)
            .build()
        startForeground(1, notification)

        Log.d("service", "onCreate: messaging service started")

        serviceScope.launch {
            userRepository.startMesssagingFlow()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        return START_STICKY
    }

    override fun onBind(p0: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        Log.d("service", "onDestroy: messaging stopped")
        super.onDestroy()
        serviceScope.cancel()
    }
}