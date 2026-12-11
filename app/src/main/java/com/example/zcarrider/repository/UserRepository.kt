package com.example.zcarrider.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.zcarrider.dto.AutoCompleteItem
import com.example.zcarrider.models.DriverInfo
import com.example.zcarrider.models.DriverResponse
import com.example.zcarrider.models.ProcessState
import com.example.zcarrider.models.ResponseState
import com.example.zcarrider.models.RiderRequest
import com.example.zcarrider.models.RiderInfo
import com.example.zcarrider.utils.AuthProvider
import com.example.zcarrider.utils.Constants
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.database
import com.google.firebase.storage.storage
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.UUID

class UserRepository {
    private constructor()

    var currentDriverInfo: DriverInfo? = null
    companion object {
        var supabaseClient: SupabaseClient? = null
        fun getSupabaseClientInstance(): SupabaseClient {
            if (supabaseClient == null) {
                val supabase = createSupabaseClient(
                    supabaseUrl = Constants.SUPABASE_URL,
                    supabaseKey = Constants.SUPABASE_KEY
                ) {
                    install(Auth) {
                        alwaysAutoRefresh = true
                    }
                    install(Storage)
                }
                supabaseClient = supabase
                return supabase
            } else {
                return supabaseClient!!
            }
        }

        private var INSTANCE: UserRepository? = null
        fun getInstance(): UserRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserRepository().also {
                    INSTANCE = it
                }
            }
        }
    }

    suspend fun signInWithPhoneNumber(phonenumber: String): Result<Unit> {
        try {
            val supabase = getSupabaseClientInstance()
            supabase.auth.signInWith(OTP) {
                phone = phonenumber
            }
            return Result.success(Unit)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun verifyPhoneNumberOtp(phonenumber: String, otp: String): Result<Unit> {
        try {
            val supabase = getSupabaseClientInstance()
            supabase.auth.verifyPhoneOtp(
                type = OtpType.Phone.SMS,
                phone = phonenumber,
                token = otp
            )
            return Result.success(Unit)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun signInWithGoogle(googleIdToken: String): Result<Unit> {
        try {
            val supabase = getSupabaseClientInstance()
            supabase.auth.signInWith(IDToken) {
                idToken = googleIdToken
                provider = Google
            }
            return Result.success(Unit)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun logout(): Result<Unit> {
        try {
            val supabase = getSupabaseClientInstance()
            supabase.auth.signOut()
            return Result.success(Unit)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    fun getUIDSupabase(): String? {
        return getSupabaseClientInstance().auth.currentUserOrNull()?.id
    }

    fun getUIDFirebase(): String? {
        return auth.currentUser?.uid
    }

    fun getUID(): String? {
        if (Constants.AUTH_PROVIDER == AuthProvider.SUPABASE) {
            return getUIDSupabase()
        } else {
            return getUIDFirebase()
        }
    }

    suspend fun uploadProfileImage(context: Context, uri: Uri): Result<String> {
        try {


            val supabase = getSupabaseClientInstance()
            val imageBucket = supabase.storage.from(Constants.PROFILE_IMAGE_BUCKET)

            val bytes =
                context.contentResolver.openInputStream(uri)?.readBytes() ?: throw RuntimeException(
                    "Cannot Read File"
                )

            val filename = "${supabase.auth.currentUserOrNull()?.id}.jpg"

            imageBucket.upload(
                path = filename,
                data = bytes
            )

            return Result.success(imageBucket.publicUrl(filename))
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    private val auth = FirebaseAuth.getInstance()
    private val db = Firebase.database
    private val driverInfoRef = db.getReference(Constants.DRIVER_INFO_REF)
    private val storageRef = Firebase.storage.reference
    private val profileColRef = storageRef.child(Constants.PROFILE_STORAGE_REF)

    private val riderInfoRef = db.getReference(Constants.RIDER_INFO_REF)


    suspend fun checkCurrentDriverInfoExists(): Boolean {
        val uid = getUID() ?: return false
        try {
            val snapshot = driverInfoRef.child(uid).get().await()
            return snapshot.exists()
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    suspend fun checkCurrentRiderInfoExists(): Boolean {
        val uid = getUID() ?: return false
        try {
            val snapshot = riderInfoRef.child(uid).get().await()
            return snapshot.exists()
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    suspend fun updateDriverInfo(
        context: Context,
        driverInfo: DriverInfo,
        profileUri: Uri? = null
    ): Result<Unit> {
        val uid =
            getUID() ?: return Result.failure(RuntimeException("User Not Logged In!"))

        try {

            if (profileUri != null) {
                if (Constants.AUTH_PROVIDER == AuthProvider.SUPABASE) {
                    uploadProfileImage(context, profileUri)
                        .onSuccess { url ->
                            driverInfo.profileUrl = url
                        }
                        .onFailure { exception ->
                            throw exception
                        }
                } else {
                    val driverProfileRef = profileColRef.child("${uid}.jpg")
                    driverProfileRef.putFile(profileUri).await()
                    driverInfo.profileUrl = driverProfileRef.downloadUrl.await().toString()
                }
            }


            driverInfoRef.child(uid).setValue(driverInfo).await()
            return Result.success(Unit)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun updateRiderInfo(
        context: Context,
        driverInfo: RiderInfo
    ): Result<Unit> {
        val uid =
            getUID() ?: return Result.failure(RuntimeException("User Not Logged In!"))

        try {

            riderInfoRef.child(uid).setValue(driverInfo).await()
            return Result.success(Unit)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun updateProfile(
        context: Context,
        uri: Uri,
        progressCallback: (progress: Int) -> Unit = {}
    ): Result<String> {
        try {
            val uid = getUID() ?: throw RuntimeException("User Not Logged In")

            var url: String? = null
            if (Constants.AUTH_PROVIDER == AuthProvider.SUPABASE) {
                uploadProfileImage(context, uri)
                    .onSuccess { profileUrl ->
                        url = profileUrl
                    }
                    .onFailure { exception ->
                        throw exception
                    }
            } else {
                val driverProfileRef = profileColRef.child("${uid}.jpg")
                val uploadTask = driverProfileRef.putFile(uri)

                uploadTask.addOnProgressListener { snapshot ->
                    val progress =
                        (100.0 * snapshot.bytesTransferred / snapshot.totalByteCount).toInt()
                    Log.d(this.javaClass.simpleName, "updateProfile: $progress")
                    progressCallback(progress)
                }


                url = driverProfileRef.downloadUrl.await().toString()
            }
            // update the database
            val newUrlField = mapOf(
                "profileUrl" to url.toString()
            )
            driverInfoRef.child(uid).updateChildren(newUrlField).await()

            return Result.success(url.toString())
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.failure(e)
        }
    }

    suspend fun updateProfileCallback(
        context: Context,
        uri: Uri,
        progressCallback: (progress: Int) -> Unit = {},
        successCallback: (String) -> Unit
    ) {
        try {
            val uid = getUID() ?: throw RuntimeException("User Not Logged In")

            if (Constants.AUTH_PROVIDER == AuthProvider.FIREBASE) {


                val driverProfileRef = profileColRef.child("${uid}.jpg")
                val uploadTask = driverProfileRef.putFile(uri)

                uploadTask.addOnProgressListener { snapshot ->
                    val progress =
                        (100.0 * snapshot.bytesTransferred / snapshot.totalByteCount).toInt()
                    progressCallback(progress)
                }
                uploadTask.addOnSuccessListener {
                    // Get download URL
                    driverProfileRef.downloadUrl
                        .addOnSuccessListener { url ->
                            // Update database
                            val newUrlField = mapOf("profileUrl" to url.toString())

                            driverInfoRef
                                .child(uid)
                                .updateChildren(newUrlField)
                                .addOnSuccessListener {
                                    successCallback(url.toString())
                                }
                                .addOnFailureListener { dbException ->
                                    throw RuntimeException(dbException)
                                }
                        }
                        .addOnFailureListener { urlException ->
                            throw RuntimeException(urlException)
                        }
                }

                // Handle upload failure
                uploadTask.addOnFailureListener { uploadException ->
                    throw RuntimeException(uploadException)
                }
            } else {
                CoroutineScope(Dispatchers.Main).launch {
                    for (i in 1..100 step 10) {
                        progressCallback(i)
                        delay(1000)
                    }
                }

                uploadProfileImage(context, uri)
                    .onSuccess { profileUrl ->
                        val newUrlField = mapOf("profileUrl" to profileUrl)

                        driverInfoRef
                            .child(uid)
                            .updateChildren(newUrlField)
                            .addOnSuccessListener {
                                successCallback(profileUrl)
                            }
                            .addOnFailureListener { dbException ->
                                throw RuntimeException(dbException)
                            }
                    }
                    .onFailure { exception ->
                        throw exception
                    }

            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun fetchDriverInfo(): Result<DriverInfo> {
        try {
            val uid = getUID() ?: throw RuntimeException("User Not Logged In")

            val currentDriverInfoRef = driverInfoRef.child(uid)

            val snapshot = currentDriverInfoRef.get().await()
            if (!snapshot.exists()) {
                throw Exception("Driver Info not found in the server")
            }
            val driverInfo = snapshot.getValue(DriverInfo::class.java)
                ?: throw RuntimeException("Couldn't fetch driver information")
            return Result.success(driverInfo)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun fetchRiderInfo(): Result<RiderInfo> {
        try {
            val uid = getUID() ?: throw RuntimeException("User Not Logged In")

            val currentRiderInfoRef = riderInfoRef.child(uid)

            val snapshot = currentRiderInfoRef.get().await()
            if (!snapshot.exists()) {
                throw Exception("Driver Info not found in the server")
            }
            val riderInfo = snapshot.getValue(RiderInfo::class.java)
                ?: throw RuntimeException("Couldn't fetch driver information")
            return Result.success(riderInfo)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun downloadFromUrl(url: String, file: File, onComplete: () -> Unit) {

        val tempFile = File(file.parent, file.name + ".tmp")
        withContext(Dispatchers.IO) {
            tempFile.createNewFile()
            URL(url).openStream().use { inputStream ->
                FileOutputStream(tempFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            tempFile.renameTo(file)
        }
        if (file.exists()) {
            Log.d("repo", "downloadFromUrl: file exists")
            onComplete()
        } else {
            Log.d("repo", "downloadFromUrl: file doesn't exists")
        }
    }

    private val tokenRef = db.getReference(Constants.TOKEN_REF)
    suspend fun getMessageToken(uid: String): Result<String> {
        try {
            val result = tokenRef.child(uid).get().await()
            val token = result.getValue(String::class.java)
            if (token != null) {
                return Result.success(token)
            }

            throw RuntimeException("Cannot fetch token")
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.failure(e)
        }
    }

    private val messagingRef = db.getReference(Constants.MESSAGING_REF)
    suspend fun sendRequest(
        toUid: String,
        startLocation: AutoCompleteItem,
        endLocation: AutoCompleteItem
    ): Boolean {
        try {
            val fromUid = getUID()
            if (fromUid == null) {
                Log.d("sendRequest", "sendRequest: User not logged in")
                return false
            }

            val requestId =
                "request" + UUID.randomUUID().toString().replace("-", "").substring(0, 6)

            val request = RiderRequest(
                fromUid,
                startLocation,
                endLocation,
                ProcessState.REQUEST,
                System.currentTimeMillis()
            )

            messagingRef.child(toUid).child(requestId).setValue(request).await()
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }


    val messageFlow = MutableSharedFlow<DriverResponse>()
    suspend fun startMesssagingFlow(){
        getDbListenerAsFlow().collect {
            Log.d("message", "startMesssagingFlow:\n" +
                    "${it.fromUid}")
            messageFlow.emit(it)
        }
    }
    fun getDbListenerAsFlow() : Flow<DriverResponse> = callbackFlow {
        val fromUid = getUID()
        if (fromUid == null) {
            Log.d("sendRequest", "sendRequest: User not logged in")
            close(IllegalStateException("User Not logged in"))
            return@callbackFlow
        }
        val eventListener = object : ChildEventListener {
            override fun onChildAdded(
                snapshot: DataSnapshot,
                previousChildName: String?
            ) {
                val result = snapshot.getValue(DriverResponse::class.java)
                result?.let {
                    val emitResult = trySend(result)
                    Log.d("messageFlow", "onChildAdded: ${emitResult}")

                    snapshot.ref.removeValue().addOnSuccessListener {
                        Log.d("message", "onChildAdded: processed ${snapshot.ref} and deleted it")
                    }
                }
            }

            override fun onChildChanged(p0: DataSnapshot, p1: String?) {}

            override fun onChildRemoved(p0: DataSnapshot) {}

            override fun onChildMoved(p0: DataSnapshot, p1: String?) {}

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        messagingRef.child(fromUid).addChildEventListener(eventListener)
        awaitClose {
            messagingRef.child(fromUid).removeEventListener(eventListener)
        }
    }

}
