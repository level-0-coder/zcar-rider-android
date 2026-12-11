package com.example.zcarrider.services

import android.content.Intent
import android.util.Log
import com.example.zcarrider.ui.auth.AuthActivity
import com.example.zcarrider.utils.UserUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlin.random.Random

class MyFirebaseMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(this.javaClass.simpleName, "onNewToken: $token")
        if (FirebaseAuth.getInstance().currentUser != null) {
            UserUtils.updateUserToken(token)
            Log.d(this.javaClass.simpleName, "onNewToken: token registered from custom service class\n" +
                    "$token")
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        Log.d(this.javaClass.simpleName, "onMessageReceived:\n" +
                "${message.notification?.title}\n" +
                "${message.notification?.body}")

//        val data = message.data
//        UserUtils.showNotification(
//            this,
//            Random.nextInt(),
//            data[Constants.NOTIFICATION_TITLE] ?: "default",
//            data[Constants.NOTIFICATION_BODY] ?: "default",
//            null
//        )

        UserUtils.showNotification(
            this,
            Random.nextInt(),
            message.notification?.title!!,
            message.notification?.body!!,
            Intent(this, AuthActivity::class.java)
        )

    }
}