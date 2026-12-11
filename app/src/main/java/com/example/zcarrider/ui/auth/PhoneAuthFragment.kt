package com.example.zcarrider.ui.auth

import android.animation.ValueAnimator
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.marginStart
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import com.example.zcarrider.R
import com.example.zcarrider.databinding.FragmentPhoneAuthBinding
import com.example.zcarrider.repository.UserRepository
import com.example.zcarrider.utils.Constants
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class PhoneAuthFragment : Fragment() {
    val Int.dp: Int
        get() {
            return (requireContext().resources.displayMetrics.density * this).toInt()
        }

    private lateinit var callbacks: PhoneAuthProvider.OnVerificationStateChangedCallbacks
    private val auth = FirebaseAuth.getInstance()
    private lateinit var binding: FragmentPhoneAuthBinding
    private lateinit var navController: NavController

    private val viewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = FragmentPhoneAuthBinding.inflate(inflater, container, false)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        navController = findNavController()


//        callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
//            override fun onVerificationCompleted(p0: PhoneAuthCredential) {}
//
//            override fun onVerificationFailed(e: FirebaseException) {
//                Snackbar.make(
//                    binding.root,
//                    "Phone number verification failed",
//                    Snackbar.LENGTH_SHORT
//                ).show()
//                binding.loadingScreenLayout.loadingScreen.visibility = View.GONE
//                e.printStackTrace()
//            }
//
//            override fun onCodeSent(
//                verificationId: String,
//                token: PhoneAuthProvider.ForceResendingToken
//            ) {
//                super.onCodeSent(verificationId, token)
//
////                val navDirection =
////                    PhoneAuthFragmentDirections.actionPhoneAuthFragmentToOtpFragment(verificationId)
////                navController.navigate(navDirection)
//
//                viewModel.phoneNumberVerificationId = verificationId
//                viewModel.resentOtpToken = token
////                navController.navigate(R.id.action_phoneAuthFragment_to_otpFragment)
//            }
//        }

        binding.phoneNumber.onFocusChangeListener = View.OnFocusChangeListener { view, hasFocus ->
            if (hasFocus) {
                binding.phoneNumberField.isSelected = true
                if (binding.phoneNumber.text.isEmpty()) {
                    floatLabel(binding.phoneNumberLabel)
                }
            } else {
                binding.phoneNumberField.isSelected = false
                if (binding.phoneNumber.text.isEmpty()) {
                    unfloatLabel(binding.phoneNumberLabel)
                }
            }
        }

        binding.ccp.registerCarrierNumberEditText(binding.phoneNumber)
        binding.phoneNumber.requestFocus()
        binding.phoneNumber.post {
            val imm =
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(binding.phoneNumber, InputMethodManager.SHOW_IMPLICIT)
        }
        binding.phoneNumber.setOnEditorActionListener { view, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
//                verifyPhoneNumber()
                verifyPhoneNumberWithSupabase()
                true
            } else {
                false
            }
        }

        binding.verifyPhone.setOnClickListener {
//            verifyPhoneNumber()
            verifyPhoneNumberWithSupabase()
        }
    }

    private fun verifyPhoneNumberWithSupabase() {
        if (binding.phoneNumber.text.isEmpty()) {
            Snackbar.make(binding.root, "Enter Phone Number", Snackbar.LENGTH_SHORT).show()
        } else {
            val phoneNumber = binding.ccp.fullNumberWithPlus
            viewModel.phoneNumber = phoneNumber
            viewModel.countryCode = binding.ccp.selectedCountryNameCode

            binding.loadingScreenLayout.loadingScreen.visibility = View.VISIBLE

            lifecycleScope.launch {
                viewModel.signInWithPhoneNumber(phoneNumber)
                    .onSuccess {

                        navController.navigate(R.id.action_phoneAuthFragment_to_otpFragment)
                    }
                    .onFailure { exception ->
                        Snackbar.make(
                            binding.root,
                            "Phone number verification failed",
                            Snackbar.LENGTH_SHORT
                        ).show()
                        binding.loadingScreenLayout.loadingScreen.visibility = View.GONE
                        exception.printStackTrace()
                    }
            }
        }
    }

//    private fun verifyPhoneNumber() {
//        if (binding.phoneNumber.text.isEmpty()) {
//            Snackbar.make(binding.root, "Enter Phone Number", Snackbar.LENGTH_SHORT).show()
//        } else {
//            val phoneNumber = binding.ccp.fullNumberWithPlus
//            viewModel.phoneNumber = phoneNumber
//            viewModel.countryCode = binding.ccp.selectedCountryNameCode
//
//            binding.loadingScreenLayout.loadingScreen.visibility = View.VISIBLE
//
//            //                Toast.makeText(requireContext(), "$phoneNumber", Toast.LENGTH_SHORT).show()
//
//            val options = PhoneAuthOptions.newBuilder(auth)
//                .setPhoneNumber(phoneNumber)
//                .setTimeout(Constants.OTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
//                .setActivity(requireActivity())
//                .setCallbacks(callbacks)
//                .build()
//
//            PhoneAuthProvider.verifyPhoneNumber(options)
//        }
//    }

    private fun floatLabel(label: TextView) {
        label.post {
            val parent = label.parent as View
            val targetX = parent.x
            val curX = label.x
//            val translationX = targetX - curX
            val translationX = -label.left.toFloat()
            label.animate()
                .scaleX(0.75f)
                .scaleY(0.75f)
                .translationY(-parent.height.toFloat() / 2)
                .translationX(translationX)
                .setDuration(200)
                .start()
        }
    }

    private fun unfloatLabel(label: TextView) {
        label.post {
            label.animate()
                .scaleX(1f)
                .scaleY(1f)
                .translationX(0f)
                .translationY(0f)
                .setDuration(200)
                .start()
        }
    }
}