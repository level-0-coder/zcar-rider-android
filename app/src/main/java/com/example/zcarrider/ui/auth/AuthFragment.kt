package com.example.zcarrider.ui.auth

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.NoCredentialException
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import com.example.zcarrider.R
import com.example.zcarrider.databinding.FragmentAuthBinding
import com.example.zcarrider.ui.home.HomeActivity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch

class AuthFragment : Fragment() {

    private lateinit var binding: FragmentAuthBinding
    private lateinit var navController: NavController

    private lateinit var credentialManager: CredentialManager
    private val auth = FirebaseAuth.getInstance()

    private val viewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        binding = FragmentAuthBinding.inflate(inflater, container, false)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        navController = findNavController()

        credentialManager = CredentialManager.create(requireContext())

        binding.phoneButton.setOnClickListener {
            navController.navigate(R.id.action_authFragment_to_phoneAuthFragment)
        }

        binding.googleButton.setOnClickListener {
            signInWithGoogle()
        }
    }

    private fun signInWithGoogle() {
        val googleIdOption = GetGoogleIdOption.Builder()
            // Your server's client ID, not your Android client ID.
            .setServerClientId(getString(R.string.google_web_client_id))
            // Only show accounts previously used to sign in.
            .setFilterByAuthorizedAccounts(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        lifecycleScope.launch {
            try {
                val result = credentialManager.getCredential(requireContext(), request)
//                signInWithGoogleResultHandler(result)
                signInWithGoogleResultHandlerSupabase(result)
            } catch (e: NoCredentialException) {
                Toast.makeText(
                    requireContext(),
                    "No Google Account Found, please add one!",
                    Toast.LENGTH_SHORT
                ).show()
                startActivity(Intent(Settings.ACTION_ADD_ACCOUNT))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun signInWithGoogleResultHandlerSupabase(result: GetCredentialResponse) {
        // Handle the successfully returned credential.
        val credential = result.credential

        when (credential) {
            is CustomCredential -> {
                if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    try {
                        // Use googleIdTokenCredential and extract the ID for server-side validation.
                        val googleIdTokenCredential = GoogleIdTokenCredential
                            .createFrom(credential.data)

                        val googleIdToken = googleIdTokenCredential.idToken

                        lifecycleScope.launch {

                            viewModel.signInWithGoogle(googleIdToken)
                                .onSuccess {

                                    viewModel.userInfoExists { exists ->
                                        if (exists) {
                                            startActivity(
                                                Intent(
                                                    requireContext(),
                                                    HomeActivity::class.java
                                                )
                                            )
                                            requireActivity().finish()
                                        } else {
                                            navController.navigate(R.id.action_authFragment_to_registerFragment)
                                        }
                                    }
                                }
                                .onFailure { exception ->
                                    Toast.makeText(
                                        requireContext(),
                                        "Cannot sign in with supabase, please try again!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    exception.printStackTrace()
                                }
                        }

                    } catch (e: GoogleIdTokenParsingException) {
                        Log.e(
                            this.javaClass.simpleName,
                            "Received an invalid google id token response",
                            e
                        )
                    }

                } else {
                    // Catch any unrecognized credential type here.
                    Log.e(this.javaClass.simpleName, "Unexpected type of credential")
                }
            }

            else -> {
                // Catch any unrecognized credential type here.
                Log.e(this.javaClass.simpleName, "Unexpected type of credential")
            }
        }

    }

    private fun signInWithGoogleResultHandler(result: GetCredentialResponse) {
        // Handle the successfully returned credential.
        val credential = result.credential

        when (credential) {
            is CustomCredential -> {
                if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    try {
                        // Use googleIdTokenCredential and extract the ID for server-side validation.
                        val googleIdTokenCredential = GoogleIdTokenCredential
                            .createFrom(credential.data)

                        val firebaseCredential =
                            GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)

                        auth.signInWithCredential(firebaseCredential)
                            .addOnSuccessListener {
                                viewModel.userInfoExists { exists ->
                                    if (exists) {
                                        startActivity(
                                            Intent(
                                                requireContext(),
                                                HomeActivity::class.java
                                            )
                                        )
                                        requireActivity().finish()
                                    } else {
                                        navController.navigate(R.id.action_authFragment_to_registerFragment)
                                    }
                                }
//                                startActivity(Intent(requireContext(), MapsActivity::class.java))
//                                requireActivity().finish()
                            }
                            .addOnFailureListener {
                                Toast.makeText(
                                    requireContext(),
                                    "Cannot sign in with firebase, please try again!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                    } catch (e: GoogleIdTokenParsingException) {
                        Log.e(
                            this.javaClass.simpleName,
                            "Received an invalid google id token response",
                            e
                        )
                    }
                } else {
                    // Catch any unrecognized credential type here.
                    Log.e(this.javaClass.simpleName, "Unexpected type of credential")
                }
            }

            else -> {
                // Catch any unrecognized credential type here.
                Log.e(this.javaClass.simpleName, "Unexpected type of credential")
            }
        }
    }
}