package com.example.zcarrider.utils

import android.content.Context
import androidx.core.content.ContentProviderCompat.requireContext
import java.io.File
import java.security.MessageDigest

object UrlUtils {

    fun hashUrlToFileName(url: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(url.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) } + ".jpg"
    }

    fun getProfileCacheFile(url: String, context: Context): File {
        val profileCacheDir = File(context.filesDir, "Profile")
        if (!profileCacheDir.exists()) {
            profileCacheDir.mkdirs()
        }
        val profileFileName = hashUrlToFileName(url)
        val profileFile = File(profileCacheDir, profileFileName)

        return profileFile
    }


}