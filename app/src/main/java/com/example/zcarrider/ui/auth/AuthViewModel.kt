package com.example.zcarrider.ui.auth

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.application
import androidx.lifecycle.viewModelScope
import com.example.zcarrider.models.DriverInfo
import com.example.zcarrider.models.RiderInfo
import com.example.zcarrider.models.VehicleType
import com.example.zcarrider.repository.UserRepository
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    var phoneNumber: String? = null
    var countryCode: String? = null

    var rider: RiderInfo? = null
    var profileUri: Uri? = null

    var phoneLabelFloatState: MutableLiveData<Boolean> = MutableLiveData(false)
    var enablePhoneField: Boolean = true

    private val userRepository = UserRepository.getInstance()

    var phoneNumberVerificationId: String? = null
    var resentOtpToken: PhoneAuthProvider.ForceResendingToken? = null
//    var remainingTimerTicks: MutableLiveData<Long> = MutableLiveData(0)

    fun setphoneLabelFloatState(floatingLabel: Boolean) {
        phoneLabelFloatState.value = floatingLabel
    }

    fun userInfoExists(onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                userRepository.checkCurrentRiderInfoExists()
            }
            onComplete(result)
        }
    }

    fun updateUserInfo(onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (rider == null) {
                Log.d(
                    this@AuthViewModel.javaClass.simpleName,
                    "updateUserInfo: No Rider Info Found!"
                )
                return@launch
            } else {
                userRepository.updateRiderInfo(application.applicationContext,rider!!)
                    .onSuccess {
                        onComplete(true)
                    }
                    .onFailure { exception ->
                        exception.printStackTrace()
                        onComplete(false)
                    }
            }
        }
    }


    suspend fun signInWithPhoneNumber(phoneNumber: String): Result<Unit> {
        return userRepository.signInWithPhoneNumber(phoneNumber)
    }

    suspend fun verifyOtp(otp: String): Result<Unit> {
        return userRepository.verifyPhoneNumberOtp(phoneNumber!!, otp)
    }

    suspend fun signInWithGoogle(idToken: String): Result<Unit> {
        return userRepository.signInWithGoogle(idToken)
    }
}