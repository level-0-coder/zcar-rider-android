package com.example.zcarrider.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.KeyEvent
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.zcarrider.R
import com.example.zcarrider.databinding.FragmentOtpBinding
import com.example.zcarrider.ui.home.HomeActivity
import com.example.zcarrider.utils.Constants
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class OtpFragment : Fragment() {

    private lateinit var callbacks: PhoneAuthProvider.OnVerificationStateChangedCallbacks
    private lateinit var countDownTimer: CountDownTimer
    private lateinit var otpEdittexts: List<EditText>
    private lateinit var binding: FragmentOtpBinding
    private lateinit var navController: NavController
    private val auth = FirebaseAuth.getInstance()
    private val args: OtpFragmentArgs by navArgs()
    private val viewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = FragmentOtpBinding.inflate(inflater, container, false)

        otpInputText()
        binding.otp1.requestFocus()

        binding.otp6.setOnEditorActionListener { view, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
//                verifyOtp()
                verifyOtpSupabase()
                true
            } else {
                false
            }
        }

        binding.confirmOtp.setOnClickListener {
//            verifyOtp()
            verifyOtpSupabase()
        }

        callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(p0: PhoneAuthCredential) {}

            override fun onVerificationFailed(p0: FirebaseException) {}

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                super.onCodeSent(verificationId, token)
                binding.loadingScreenLayout.loadingScreen.visibility = View.GONE
                startResentOtpTimerOld()
//                viewModel.otpTimerStart(Constants.OTP_TIMEOUT_SECONDS)
                viewModel.phoneNumberVerificationId = verificationId
                viewModel.resentOtpToken = token
            }
        }

        return binding.root
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer.cancel()
    }

    private fun verifyOtpSupabase() {
        if(this::otpEdittexts.isInitialized){
            if (otpEdittexts.any { it.text.isEmpty() }) {
                Snackbar.make(binding.root, "Enter the OTP", Snackbar.LENGTH_SHORT).show()
                return
            }
            binding.loadingScreenLayout.loadingScreen.visibility = View.VISIBLE
            val otp = otpEdittexts.joinToString("") {
                it.text.toString()
            }

            lifecycleScope.launch {
                viewModel.verifyOtp(otp)
                    .onSuccess {
                        Snackbar.make(
                            binding.root,
                            "Phone Number Verified!",
                            Snackbar.LENGTH_SHORT
                        ).show()
                        viewModel.userInfoExists { exists ->
                            if (exists) {
                                startActivity(Intent(requireContext(), HomeActivity::class.java))
                                requireActivity().finish()
                            } else {
                                navController.navigate(R.id.action_otpFragment_to_registerFragment)
                            }
                        }

                    }
                    .onFailure { exception ->
                        exception.printStackTrace()
                        Snackbar.make(binding.root, "Invalid OTP", Snackbar.LENGTH_SHORT).show()
                        binding.loadingScreenLayout.loadingScreen.visibility = View.GONE
                    }
            }
        }
    }

    private fun verifyOtp() {
        if (this::otpEdittexts.isInitialized) {
            if (otpEdittexts.any { it.text.isEmpty() }) {
                Snackbar.make(binding.root, "Enter the OTP", Snackbar.LENGTH_SHORT).show()
                return
            }
            binding.loadingScreenLayout.loadingScreen.visibility = View.VISIBLE
            val otp = otpEdittexts.joinToString("") {
                it.text.toString()
            }
            if (viewModel.phoneNumberVerificationId == null) {
                Log.d(
                    this.javaClass.simpleName,
                    "verifyOtp: Phone number verification id not found"
                )
            }

            val verificationId = viewModel.phoneNumberVerificationId!!
//            val verificationId = args.verificationId

            val credential = PhoneAuthProvider.getCredential(verificationId, otp)
            auth.signInWithCredential(credential)
                .addOnSuccessListener {
                    Snackbar.make(
                        binding.root,
                        "Phone Number Verified!",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    viewModel.userInfoExists { exists ->
                        if (exists) {
                            startActivity(Intent(requireContext(), HomeActivity::class.java))
                            requireActivity().finish()
                        } else {
                            navController.navigate(R.id.action_otpFragment_to_registerFragment)
                        }
                    }

                }
                .addOnFailureListener {
                    Snackbar.make(binding.root, "Invalid OTP", Snackbar.LENGTH_SHORT).show()
                    binding.loadingScreenLayout.loadingScreen.visibility = View.GONE
                }
        }
    }

    private fun otpInputText() {
        otpEdittexts = listOf(
            binding.otp1,
            binding.otp2,
            binding.otp3,
            binding.otp4,
            binding.otp5,
            binding.otp6,
        )

        for (i in otpEdittexts.indices) {
            otpEdittexts[i].addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(text: Editable?) {
//                    if (text?.isEmpty() == true && i > 0) {
//                        otpEdittexts[i - 1].requestFocus()
//                    }
                    if(text?.length == 6){
                        val pastedOtp = text.toString()
                        for(i in pastedOtp.indices){
                            if(i < otpEdittexts.size){
                                otpEdittexts[i].setText(pastedOtp[i].toString())
                            }
                        }
                    }
                    if (text?.length == 1 && i < otpEdittexts.size - 1) {
                        otpEdittexts[i + 1].requestFocus()
                    }
                }

                override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) {}

                override fun onTextChanged(text: CharSequence?, start: Int, count: Int, before: Int) {}

            })

            otpEdittexts[i].setOnKeyListener { view, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_DEL && event.action == KeyEvent.ACTION_DOWN &&
                    otpEdittexts[i].text.isEmpty() && i > 0
                ) {
                    otpEdittexts[i - 1].requestFocus()
                }
                false
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        navController = findNavController()

        startResentOtpTimerOld()


//        viewModel.remainingTimerTicks.observe(viewLifecycleOwner){ remainingTicks ->
//            if(remainingTicks == 0L){
//                // finish
//                binding.resendOtpButton.text = "Resend Otp"
//                binding.resendOtpButton.setTextColor(requireContext().getColor(R.color.selectedItemOutline))
//                binding.resendOtpButton.isEnabled = true
//                binding.resendOtpButton.setOnClickListener {
//                    binding.resendOtpButton.setTextColor(requireContext().getColor(R.color.bottomSheetBg))
//                    binding.resendOtpButton.isEnabled = false
//                    forceResendOtp()
//                }
//            }
//            else{
//                // every one second
//                val displayText = "Resend Otp in ${remainingTicks}s"
//                binding.resendOtpButton.text = displayText
//                binding.resendOtpButton.setTextColor(requireContext().getColor(R.color.bottomSheetBg))
//                binding.resendOtpButton.isEnabled = false
//            }
//        }
//        viewModel.otpTimerStart(Constants.OTP_TIMEOUT_SECONDS)
    }

    private fun startResentOtpTimerOld() {
        val otpTimeoutMillis = Constants.OTP_TIMEOUT_SECONDS * 1000

        binding.resendOtpButton.isEnabled = false
        binding.resendOtpButton.setTextColor(requireContext().getColor(R.color.bottomSheetBg))

        countDownTimer = object : CountDownTimer(otpTimeoutMillis, 1000L) {
            override fun onFinish() {
                binding.resendOtpButton.setTextColor(requireContext().getColor(R.color.selectedItemOutline))
                binding.resendOtpButton.text = "Resend Otp"
                binding.resendOtpButton.isEnabled = true
                binding.resendOtpButton.setOnClickListener {
                    binding.resendOtpButton.setTextColor(requireContext().getColor(R.color.bottomSheetBg))
                    binding.resendOtpButton.isEnabled = false
//                    forceResendOtp()
                    lifecycleScope.launch {
                        viewModel.signInWithPhoneNumber(viewModel.phoneNumber!!)
                            .onSuccess {
                                startResentOtpTimerOld()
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

            override fun onTick(millisUntilFinished: Long) {
                val remainingTimeInSeconds = (millisUntilFinished / 1000).toInt()
                val displayText = "Resend Otp in ${remainingTimeInSeconds}s"
                Log.d(this.javaClass.simpleName, "onTick: $displayText")
                binding.resendOtpButton.text = displayText
            }
        }
        countDownTimer.start()
    }

    private fun forceResendOtp() {
        if (viewModel.phoneNumber == null) {
            Log.d(this.javaClass.simpleName, "forceResendOtp: No Phone Number exists")
            return
        }
        if (viewModel.resentOtpToken == null) {
            Log.d(this.javaClass.simpleName, "forceResendOtp: Resend Token not found")
        }

        binding.loadingScreenLayout.loadingScreen.visibility = View.VISIBLE

        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(viewModel.phoneNumber!!)
            .setTimeout(Constants.OTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .setActivity(requireActivity())
            .setCallbacks(callbacks)
            .setForceResendingToken(viewModel.resentOtpToken!!)
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
    }
}