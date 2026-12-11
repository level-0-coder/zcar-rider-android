package com.example.zcarrider.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.activityViewModels
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.zcarrider.R
import com.example.zcarrider.databinding.FragmentProfileBinding
import com.example.zcarrider.databinding.UploadDialogBinding
import com.example.zcarrider.models.DriverInfo
import com.example.zcarrider.models.RiderInfo
import com.example.zcarrider.models.VehicleInfo
import com.example.zcarrider.models.VehicleType
import com.example.zcarrider.repository.UserRepository
import com.example.zcarrider.utils.Constants
import com.example.zcarrider.utils.UrlUtils
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.i18n.phonenumbers.PhoneNumberUtil
import de.hdodenhof.circleimageview.CircleImageView
import io.github.jan.supabase.auth.auth
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

class ProfileFragment : Fragment() {
    private lateinit var binding: FragmentProfileBinding

    private val viewModel: HomeViewModel by activityViewModels()

    val Int.dp: Int
        get() {
            return (requireContext().resources.displayMetrics.density * this).toInt()
        }

    private var selectedDateInMillis: Long? = null
    private val auth = FirebaseAuth.getInstance()
    private val phoneNumberUtil = PhoneNumberUtil.getInstance()


    private lateinit var vehicleTypesList: List<Triple<LinearLayout, CircleImageView, VehicleType>>


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentProfileBinding.inflate(inflater, container, false)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root){v, insets ->
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(
                0,
                0,
                0,
                ime.bottom
            )
            insets
        }
        binding.dob.setOnClickListener {
            showDatePicker()
        }
        val genderOptions = listOf("Male", "Female", "Prefer Not To Say")
        val adapter = ArrayAdapter(
            requireContext(),
//            android.R.layout.simple_dropdown_item_1line,
            R.layout.gender_popup_item_dark,
            R.id.genderTextview,
            genderOptions
        )
        binding.selectGender.setAdapter(adapter)
        binding.selectGender.onItemClickListener = object : AdapterView.OnItemClickListener {
            override fun onItemClick(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                Log.d(this@ProfileFragment.javaClass.simpleName, "selected: ${genderOptions[position]}")
                setAvatar(genderOptions[position])
            }

        }

        binding.phoneNumber.onFocusChangeListener = View.OnFocusChangeListener { view, hasFocus ->
            if (hasFocus) {
                binding.phoneNumberField.isSelected = true
                if (binding.phoneNumber.text.isEmpty()) {
                    viewModel.setphoneLabelFloatState(true)
                }
            } else {
                binding.phoneNumberField.isSelected = false
                if (binding.phoneNumber.text.isEmpty()) {
                    viewModel.setphoneLabelFloatState(false)
                }
            }
        }
        binding.firstName.setOnEditorActionListener { view, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                binding.lastName.requestFocus()
                true
            } else {
                false
            }
        }
        binding.lastName.setOnEditorActionListener { view, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                showDatePicker() {
                    binding.selectGender.showDropDown()
                }
                true
            } else {
                false
            }
        }

        binding.ccp.registerCarrierNumberEditText(binding.phoneNumber)
        if (UserRepository.getSupabaseClientInstance().auth.currentUserOrNull()?.phone?.isNotEmpty() == true) {
            val phonenumber =
                UserRepository.getSupabaseClientInstance().auth.currentUserOrNull()?.phone.toString()
            binding.ccp.fullNumber = phonenumber
            viewModel.setphoneLabelFloatState(true)
            viewModel.enablePhoneField = false
        }
        if (!viewModel.enablePhoneField) {
            binding.phoneNumber.isEnabled = false
            binding.ccp.setCcpClickable(false)
        }
        viewModel.phoneLabelFloatState.observe(viewLifecycleOwner) { floatingLabel ->
            if (floatingLabel) {
                floatLabel(binding.phoneNumberLabel)
            } else {
                unfloatLabel(binding.phoneNumberLabel)
            }
        }

        binding.updateProfile.setOnClickListener {
            verifyRegisterForm()
            return@setOnClickListener
        }


        // loadData for the first time
        binding.loadingScreen.visibility = View.VISIBLE
        viewModel.getRiderInfo() { driverInfo ->
            setAvatar(driverInfo.gender)
        }
        viewModel.rider.observe(viewLifecycleOwner) { riderInfo ->
            riderInfo?.let {
                bindDataToForm(riderInfo)
                binding.loadingScreen.visibility = View.GONE
            }
        }


        return binding.root
    }

    private fun setAvatar(gender: String) {
        if (gender == "Female") {
            binding.avatar.setImageResource(R.drawable.woman)
        } else {
            binding.avatar.setImageResource(R.drawable.man)
        }
    }

    private fun verifyRegisterForm() {
        if (binding.firstName.text!!.isEmpty()) {
            Snackbar.make(binding.root, "Enter First Name", Snackbar.LENGTH_SHORT).show()
            binding.firstName.requestFocus()
            return
        }
        if (binding.lastName.text!!.isEmpty()) {
            Snackbar.make(binding.root, "Enter Last Name", Snackbar.LENGTH_SHORT).show()
            binding.lastName.requestFocus()
            return
        }
        if (selectedDateInMillis == null) {
            Snackbar.make(binding.root, "Select Date Of Birth", Snackbar.LENGTH_SHORT).show()
            return
        }
        if (binding.selectGender.text.isEmpty()) {
            Snackbar.make(binding.root, "Select Gender", Snackbar.LENGTH_SHORT).show()
            binding.selectGender.showDropDown()
            return
        }
        if (binding.phoneNumber.text!!.isEmpty()) {
            Snackbar.make(binding.root, "Enter Phone Number", Snackbar.LENGTH_SHORT).show()
            binding.phoneNumber.requestFocus()
            return
        }

        binding.loadingScreen.visibility = View.VISIBLE

        val firstName = binding.firstName.text!!.toString()
        val lastName = binding.lastName.text!!.toString()
        val phoneNumber = binding.ccp.fullNumberWithPlus
        val gender = binding.selectGender.text!!.toString()
        val dob = selectedDateInMillis!!

        viewModel.rider.value?.let {


            val driver = RiderInfo(
                firstName,
                lastName,
                gender,
                dob,
                it.doj,
                phoneNumber,
                it.trips
            )


            viewModel.rider.value = driver

            viewModel.updateUserInfo(requireContext()) { completed ->
                if (!completed) {
                    Snackbar.make(
                        binding.root,
                        "Cannot update driver info, please try again!",
                        Snackbar.LENGTH_SHORT
                    ).show()
                }

                binding.loadingScreen.visibility = View.GONE
            }
        }
    }

    private fun showDatePicker(afterDateSelected: () -> Unit = {}) {

        val dateContraints = CalendarConstraints.Builder()
            .setValidator(DateValidatorPointBackward.now())
            .build()

        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Date")
            .setTheme(R.style.LightDatePickerTheme)
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .setCalendarConstraints(dateContraints)
            .build()
        datePicker.show(parentFragmentManager, "DATE_PICKER")

        datePicker.addOnPositiveButtonClickListener { selection ->
            selectedDateInMillis = selection
            val selectedDate = Date(selection)
            val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val formattedDate = format.format(selectedDate)
            binding.dob.setText(formattedDate)

            afterDateSelected()
        }

//        val calendar = Calendar.getInstance()
//        val dialog = DatePickerDialog(
//            requireContext(),
//            { view, year, month, dayOfMonth ->
//                val dobDate = "$dayOfMonth/$month/$year"
//                binding.dob.setText(dobDate)
//            },
//            calendar.get(Calendar.YEAR),
//            calendar.get(Calendar.MONTH),
//            calendar.get(Calendar.DAY_OF_MONTH)
//        )
//        dialog.datePicker.maxDate = System.currentTimeMillis()
//        dialog.show()
    }

    private fun createEmptyFile() {
        val profileDir = File(requireContext().filesDir, "Profile")
        if (!profileDir.exists()) {
            profileDir.mkdirs()
        }
        val profileFile = File(profileDir, "profile_${System.currentTimeMillis()}.jpg")
        if (!profileFile.exists()) {
            profileFile.createNewFile()
        }
        val sharedUri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            profileFile
        )
//        return sharedUri
    }

    private fun urlImageHandler(url: String, imageView: ImageView) {
        val profileFile = UrlUtils.getProfileCacheFile(url, requireContext())
        if (profileFile.exists()) {
            Log.d(this.javaClass.simpleName, "urlImageHandler: Using cached profile")
            imageView.setImageURI(Uri.fromFile(profileFile))
            return
        }

        viewModel.downloadUrl(
            url = url,
            file = profileFile,
            onComplete = {
                Log.d("in fragment", "urlImageHandler: loading file")
                imageView.setImageURI(Uri.fromFile(profileFile))
            }
        )
    }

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

    private fun bindDataToForm(riderInfo: RiderInfo) {

        binding.firstName.setText(riderInfo.firstName)
        binding.lastName.setText(riderInfo.lastName)
        binding.selectGender.setText(riderInfo.gender, false)

        val selectedDate = Date(riderInfo.dob)
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val formattedDate = format.format(selectedDate)
        binding.dob.setText(formattedDate)
        selectedDateInMillis = riderInfo.dob

        binding.ccp.fullNumber = riderInfo.phoneNumber
        viewModel.setphoneLabelFloatState(true)
    }

}