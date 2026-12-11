package com.example.zcarrider.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.zcarrider.R
import com.example.zcarrider.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

object UserUtils {

    fun updateUserToken(token: String){
        val uid = UserRepository.getInstance().getUID()
        if(uid == null){
            Log.d(this.javaClass.simpleName, "updateUserToken: User Not Logged In")
            return
        }

        val tokenColRef = FirebaseDatabase.getInstance().getReference(Constants.TOKEN_REF)

        tokenColRef
            .child(uid)
            .setValue(token)
            .addOnFailureListener { exception ->
                exception.printStackTrace()
            }
            .addOnSuccessListener {
                Log.d(this.javaClass.simpleName, "Token registered successfully\n" +
                        "$token")
            }
    }

    fun showNotification(
        context: Context,
        requestCode: Int,
        title: String,
        body: String,
        intent: Intent?
    ) {
        var pendingIntent: PendingIntent? = null
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager


        if(intent != null){
            pendingIntent = PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_MUTABLE)
        }

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
            val notification_channel_name = context.getString(R.string.notification_channel_title)
            val notification_channel_description =
                context.getString(R.string.notification_channel_description)
            val notification_channel_importance = NotificationManager.IMPORTANCE_HIGH

            val notification_channel = NotificationChannel(Constants.NOTIFICATION_CHANNEL_ID, notification_channel_name, notification_channel_importance).apply {
                description = notification_channel_description
            }

            notification_channel.vibrationPattern = longArrayOf(0, 1000, 500, 1000, 0, 0, 1000, 500, 1000, 0)
            notification_channel.enableVibration(true)
            notification_channel.enableLights(true)

            notificationManager.createNotificationChannel(notification_channel)
        }

        val notificationBuilder = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_ID)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(R.drawable.cart)
            .setLargeIcon(BitmapFactory.decodeResource(context.resources, R.drawable.car))

        if(pendingIntent != null){
            notificationBuilder.setContentIntent(pendingIntent)
        }
        val notification = notificationBuilder.build()
        notificationManager.notify(requestCode, notification)
    }
}