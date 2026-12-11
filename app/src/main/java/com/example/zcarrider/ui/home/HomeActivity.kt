package com.example.zcarrider.ui.home

import android.Manifest
import android.animation.ValueAnimator
import android.app.ActionBar.LayoutParams
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.NestedScrollView
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.observe
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.zcarrider.R
import com.example.zcarrider.databinding.ActivityDriverHomeBinding
import com.example.zcarrider.dto.AutoCompleteItem
import com.example.zcarrider.models.DriverInfo
import com.example.zcarrider.models.RiderInfo
import com.example.zcarrider.repository.UserRepository
import com.example.zcarrider.ui.auth.AuthActivity
import com.example.zcarrider.utils.Constants
import com.example.zcarrider.utils.TimeUtils.getYears
import com.example.zcarrider.utils.UrlUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.i18n.phonenumbers.PhoneNumberUtil
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import java.util.Random


class HomeActivity : AppCompatActivity() {
    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    val Int.dp: Int
        get() {
            return (this@HomeActivity.resources.displayMetrics.density * this).toInt()
        }
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<LinearLayout>
    private lateinit var navController: NavController
    private val auth = FirebaseAuth.getInstance()
    private lateinit var binding: ActivityDriverHomeBinding
    private val supabase = UserRepository.getSupabaseClientInstance()

    private val phoneNumberUtil = PhoneNumberUtil.getInstance()

    private lateinit var autoCompleteSuggestionAdapter: AutoCompleteSuggestionAdapter
    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapLibre.getInstance(this)
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)

        binding = ActivityDriverHomeBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.appbarLayout) { v, insets ->
            val statusBar = insets.getInsets(WindowInsetsCompat.Type.systemBars())
//            val systemInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
//            val imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime())
            Log.d("windowInset", "appbar adjusted: ${statusBar.top}")
            v.setPadding(
                0,
                statusBar.top,
                0,
                0
            )
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.hiddenContent) { v, insets ->
            val imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime())

            v.updatePadding(bottom = imeInsets.bottom)
            insets
        }


        // handle bottom sheet
        binding.bottomSheet.viewTreeObserver.addOnGlobalLayoutListener {
            val contentHeight = binding.bottomSheetContent.height
            bottomSheetBehavior.peekHeight = contentHeight
        }
        bottomSheetBehavior = BottomSheetBehavior.from(binding.bottomSheet)
//        bottomSheetBehavior.isHideable = true
        bottomSheetBehavior.peekHeight = (resources.displayMetrics.density * 100).toInt()
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
        bottomSheetBehavior.addBottomSheetCallback(object :
            BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, state: Int) {
                when (state) {
                    BottomSheetBehavior.STATE_EXPANDED -> {
                        binding.welcomeMessage.visibility = View.GONE
                    }

                    BottomSheetBehavior.STATE_COLLAPSED -> {
                        if (viewModel.shouldShowWelcomeGreeting) {
                            binding.welcomeMessage.visibility = View.VISIBLE
                        }

                        if (binding.fromAddress.hasFocus()) {
                            binding.fromAddress.clearFocus()
                        }
                        if (binding.toAddress.hasFocus()) {
                            binding.toAddress.clearFocus()
                        }

                        val imm =
                            getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.hideSoftInputFromWindow(binding.root.windowToken, 0)
                    }

                    BottomSheetBehavior.STATE_DRAGGING -> {}

                    else -> {}
                }
            }

            override fun onSlide(bottomSheet: View, offset: Float) {
                if (viewModel.shouldShowWelcomeGreeting) {
                    binding.welcomeMessage.visibility = View.VISIBLE
                    val maxSize = 30f
                    val minSize = 0f
                    binding.welcomeMessage.apply {
//                    alpha = 1 - offset.coerceIn(0f,1f)
                        val newSize = maxSize - (maxSize - minSize) * offset.coerceIn(0f, 1f)
                        textSize = newSize
                    }
                }


                binding.spaceHandler.updateLayoutParams {
                    height = (16.dp * (1 - offset.coerceIn(0f, 1f))).toInt()
                }

                if (viewModel.showBottomSheet && offset in -1.0..0.0) {
                    bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
                }

//                binding.bottomSheetContent.updatePadding(bottom = (16.dp * (1 - offset.coerceIn(0f, 1f)).toInt()))
            }

        })

        binding.fromAddress.onFocusChangeListener = object : View.OnFocusChangeListener {
            override fun onFocusChange(v: View, hasFocus: Boolean) {
                if (hasFocus) {
                    autoCompleteSuggestionAdapter.submitList(emptyList())
                    bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED

                    // handle current location option
                    if (binding.fromAddress.text.toString() == Constants.CURRENT_LOCATION_TEXT) {
                        binding.fromAddress.text?.clear()
                        viewModel.currentLocationOptionShow.value = true
                        viewModel.currentLocationOptionUsed = false
                    }

                    if (!viewModel.currentLocationOptionUsed) {
                        viewModel.currentLocationOptionShow.value = true
                    }

                    if (binding.fromAddress.text.toString().isNotEmpty() == true) {
                        viewModel.currentLocationOptionShow.value = false
                        viewModel.getAutoCompleteData(
                            this@HomeActivity,
                            binding.fromAddress.text.toString()
                        )
                    }

                    v.post {
                        v.requestFocus()
                        val imm =
                            getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT)
                    }
                }
            }
        }
        binding.toAddress.onFocusChangeListener = object : View.OnFocusChangeListener {
            override fun onFocusChange(v: View, hasFocus: Boolean) {
                if (hasFocus) {
                    autoCompleteSuggestionAdapter.submitList(emptyList())
                    bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED

                    if (binding.toAddress.text.toString() == Constants.CURRENT_LOCATION_TEXT) {
                        binding.toAddress.text?.clear()
                        viewModel.currentLocationOptionShow.value = true
                        viewModel.currentLocationOptionUsed = false
                    }

                    if (!viewModel.currentLocationOptionUsed) {
                        viewModel.currentLocationOptionShow.value = true
                    }

                    if (binding.toAddress.text.toString().isNotEmpty() == true) {
                        viewModel.currentLocationOptionShow.value = false
                        viewModel.getAutoCompleteData(
                            this@HomeActivity,
                            binding.toAddress.text.toString()
                        )
                    }

                    v.post {
                        v.requestFocus()
                        val imm =
                            getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT)
                    }
                }
            }
        }

        autoCompleteSuggestionAdapter =
            AutoCompleteSuggestionAdapter(object : AutoCompleteSuggestionAdapter.ItemClickListener {
                override fun onItemClicked(item: AutoCompleteItem) {
                    if (binding.fromAddress.hasFocus()) {
                        binding.fromAddress.setText(item.display_name)
                        viewModel.startLocation = item
                        binding.fromAddress.clearFocus()
                    } else if (binding.toAddress.hasFocus()) {
                        binding.toAddress.setText(item.display_name)
                        viewModel.endLocation = item
                        binding.fromAddress.clearFocus()
                    }
                    autoCompleteSuggestionAdapter.submitList(emptyList())
                }
            })
        binding.placesSuggestion.adapter = autoCompleteSuggestionAdapter
        binding.placesSuggestion.layoutManager = LinearLayoutManager(this)

        binding.fromAddress.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(text: Editable?) {
                if (text.toString() != Constants.CURRENT_LOCATION_TEXT) {
                    viewModel.getAutoCompleteData(this@HomeActivity, text.toString())
                }
                if (viewModel.startLocation != null && text.toString()
                        .trim() != viewModel.startLocation!!.display_name
                ) {
                    viewModel.startLocation = null
                    viewModel.routeResult.value = null
                }

                if (text?.isEmpty() == true && viewModel.currentLocationOptionUsed == false) {
                    viewModel.currentLocationOptionShow.value = true
                }else {
                    viewModel.currentLocationOptionShow.value = false
                }
            }

            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}

            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {
            }
        })

        binding.toAddress.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(text: Editable?) {
                if (text.toString() != Constants.CURRENT_LOCATION_TEXT) {
                    viewModel.getAutoCompleteData(this@HomeActivity, text.toString())
                }
                if (viewModel.endLocation != null && text.toString()
                        .trim() != viewModel.endLocation!!.display_name
                ) {
                    viewModel.endLocation = null
                    viewModel.routeResult.value = null
                }

                if (text?.isEmpty() == true && viewModel.currentLocationOptionUsed == false) {
                    viewModel.currentLocationOptionShow.value = true
                } else {
                    viewModel.currentLocationOptionShow.value = false
                }
            }

            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}

            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
        })

        binding.fromAddressLayout.setEndIconOnClickListener {
            if (binding.fromAddress.text.toString().trim() == Constants.CURRENT_LOCATION_TEXT) {
                viewModel.currentLocationOptionUsed = false
                viewModel.currentLocationOptionShow.value = true
            }
            binding.fromAddress.text?.clear()
            viewModel.startLocation = null
            viewModel.routeResult.value = null
        }

        binding.toAddressLayout.setEndIconOnClickListener {
            if (binding.toAddress.text.toString().trim() == Constants.CURRENT_LOCATION_TEXT) {
                viewModel.currentLocationOptionUsed = false
                viewModel.currentLocationOptionShow.value = true
            }
            binding.toAddress.text?.clear()
            viewModel.endLocation = null
            viewModel.routeResult.value = null
        }

        viewModel.autoCompleteList.observe(this) { autoCompleteItems ->
            autoCompleteSuggestionAdapter.submitList(autoCompleteItems)
        }

        viewModel.currentLocationOptionShow.observe(this) { showCurrentLocationOption ->
            if (showCurrentLocationOption) {
                binding.currentLocationOption.visibility = View.VISIBLE
            } else {
                binding.currentLocationOption.visibility = View.GONE
            }
        }

        binding.currentLocationOption.setOnClickListener {
            val cachedLocation = viewModel.currentLocationCache
            if (cachedLocation == null) {
                if (ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    Snackbar.make(
                        binding.root,
                        "Location Permissions not available",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                fusedLocationProviderClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    null
                )
                    .addOnSuccessListener { location ->
                        viewModel.currentLocationCache = location

                        currentLocationOptionHandler(location)
                    }
            } else {
                currentLocationOptionHandler(cachedLocation)
            }
        }

        binding.search.setOnClickListener {
            if (viewModel.startLocation == null) {
                binding.fromAddress.text?.clear()
                Snackbar.make(binding.root, "Select A Pickup Location", Snackbar.LENGTH_SHORT)
                    .show()
                return@setOnClickListener
            } else if (viewModel.endLocation == null) {
                binding.toAddress.text?.clear()
                Snackbar.make(
                    binding.root,
                    "Select A Destination Location",
                    Snackbar.LENGTH_SHORT
                )
                    .show()
                return@setOnClickListener
            }
            viewModel.shouldShowWelcomeGreeting = false
            viewModel.searchDrivers(this)
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
        }

        viewModel.bottomSheetContentState.observe(this) { bottomSheetContentState ->
            when (bottomSheetContentState) {
                BottomSheetContentState.SEARCH -> {
                    bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
                    bottomSheetBehavior.isDraggable = true

                    binding.hiddenContent.visibility = View.VISIBLE

                    binding.searchType.visibility = View.VISIBLE
                    binding.errorType.visibility = View.GONE
                    binding.loadingType.visibility = View.GONE
                }

                BottomSheetContentState.LOAD_DRIVER -> {
                    bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
                    bottomSheetBehavior.isDraggable = false

                    binding.hiddenContent.visibility = View.GONE

                    binding.searchType.visibility = View.GONE
                    binding.errorType.visibility = View.GONE
                    binding.loadingType.visibility = View.VISIBLE

                    binding.progressText.text = "Searching Drivers..."
                }

                BottomSheetContentState.CONTACT_DRIVER -> {
                    bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
                    bottomSheetBehavior.isDraggable = false

                    binding.hiddenContent.visibility = View.GONE

                    binding.searchType.visibility = View.GONE
                    binding.errorType.visibility = View.GONE
                    binding.loadingType.visibility = View.VISIBLE

                    binding.progressText.text = "Contacting Drivers..."
                }

                BottomSheetContentState.ERROR -> {
                    bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
                    bottomSheetBehavior.isDraggable = false

                    binding.hiddenContent.visibility = View.GONE

                    binding.searchType.visibility = View.GONE
                    binding.errorType.visibility = View.VISIBLE
                    binding.loadingType.visibility = View.GONE
                }

                BottomSheetContentState.SUCCESS -> {
                    finish()
                }
            }
        }
        viewModel.searchProgress.observe(this) { progress ->
            binding.loadingProgress.setProgress(progress, true)
        }

        binding.tryAgain.setOnClickListener {
            binding.fromAddress.text?.clear()
            binding.toAddress.text?.clear()
            viewModel.startLocation = null
            viewModel.endLocation = null
            viewModel.currentLocationOptionShow.value = true
            viewModel.currentLocationOptionUsed = false
            viewModel.resetSearch()

            autoCompleteSuggestionAdapter.submitList(emptyList())

            viewModel.bottomSheetContentState.value = BottomSheetContentState.SEARCH
        }

        binding.root.addDrawerListener(object : DrawerLayout.DrawerListener {
            override fun onDrawerSlide(p0: View, p1: Float) {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(currentFocus?.windowToken, 0)
                currentFocus?.clearFocus()
            }

            override fun onDrawerOpened(drawerView: View) {
                viewModel.showBottomSheet = false
                bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
            }

            override fun onDrawerClosed(p0: View) {}

            override fun onDrawerStateChanged(p0: Int) {}

        })

        setSupportActionBar(binding.homeToolbar as Toolbar)
        val toggleMenuButton = ActionBarDrawerToggle(
            this,
            binding.root,
            binding.homeToolbar as Toolbar,
            R.string.nav_drawer_open_desc,
            R.string.nav_drawer_close_desc
        )
        binding.root.addDrawerListener(toggleMenuButton)
        toggleMenuButton.syncState()
        toggleMenuButton.drawerArrowDrawable.color = getColor(R.color.white)


        viewModel.rider.observe(this) { riderInfo ->
            riderInfo?.let {
                bindDriverInfoToDrawer(it)
                val welcomeText = "Welcome,\u200b ${riderInfo.firstName} ${riderInfo.lastName}"
                binding.welcomeMessage.text = welcomeText
            }
        }

        viewModel.getRiderInfo()
//        navController = findNavController(R.id.mapFragmentContainer)
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.mapFragmentContainer) as NavHostFragment

        navController = navHostFragment.navController
// This is for using app:menu and menu.xml
//        binding.navDrawer.setCheckedItem(R.id.homeItem)
//        binding.navDrawer.setNavigationItemSelectedListener { menuItem ->
//            when (menuItem.itemId) {
//                R.id.homeItem ->{
//                    binding.root.closeDrawer(GravityCompat.START)
//                }
//                R.id.signOutItem -> {
//                    MaterialAlertDialogBuilder(this)
//                        .setTitle("Do you want to sign out?")
//                        .setPositiveButton("Yes") { dialog, _ ->
//                            auth.signOut()
//                            startActivity(Intent(this, AuthActivity::class.java))
//                            finish()
//                        }
//                        .setNegativeButton("No") { dialog, _ ->
//                            binding.navDrawer.setCheckedItem(R.id.homeItem)
//                            dialog.dismiss()
//                        }
//                        .show()
//                    binding.root.closeDrawer(GravityCompat.START)
//                    return@setNavigationItemSelectedListener true
//                }
//            }
//            return@setNavigationItemSelectedListener true
//        }
        onBackPressedDispatcher.addCallback(this) {
            if (binding.root.isDrawerOpen(GravityCompat.START)) {
                binding.root.closeDrawer(GravityCompat.START)
            } else if (bottomSheetBehavior.state == BottomSheetBehavior.STATE_EXPANDED) {
                bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
            } else {
//                onBackPressedDispatcher.onBackPressed()
                finish()
            }
        }

        binding.homeItem.isSelected = true
        binding.homeItem.setOnClickListener {
            viewModel.showBottomSheet = true
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
            bottomSheetBehavior.isHideable = false

            binding.homeItem.isSelected = true
            binding.homeToolbar.title = getString(R.string.app_name)
            navController.navigate(R.id.mapFragment)
            binding.root.closeDrawer(GravityCompat.START)
        }
        binding.logoutItem.setOnClickListener {
            binding.homeItem.isSelected = false
            binding.logoutItem.isSelected = true

            MaterialAlertDialogBuilder(this)
                .setTitle("Do you want to sign out?")
                .setPositiveButton("Yes") { dialog, _ ->
//                    auth.signOut()
                    lifecycleScope.launch {
                        viewModel.logout()
                            .onSuccess {
                                startActivity(
                                    Intent(
                                        this@HomeActivity,
                                        AuthActivity::class.java
                                    )
                                )
                                finish()
                            }
                            .onFailure {
                                Snackbar.make(
                                    binding.root,
                                    "Cannot Logout Now, Try Again Later!",
                                    Snackbar.LENGTH_SHORT
                                ).show()
                            }
                    }
                }
                .setNegativeButton("No") { dialog, _ ->
                    binding.homeItem.isSelected = true
                    binding.logoutItem.isSelected = false
                    dialog.dismiss()
                }
                .show()
            binding.root.closeDrawer(GravityCompat.START)
        }

        binding.headerLayout.profileLayout.setOnClickListener {
            bottomSheetBehavior.isHideable = true
            viewModel.showBottomSheet = false
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
            binding.homeItem.isSelected = false
            binding.homeToolbar.title = "Profile"
            navController.navigate(R.id.profileFragment)
            binding.root.closeDrawer(GravityCompat.START)
        }
        viewModel.avatarGender.observe(this) { gender ->
            if (gender == "Female") {
                binding.headerLayout.avatar.setImageResource(R.drawable.woman)
            } else {
                binding.headerLayout.avatar.setImageResource(R.drawable.man)
            }
        }

    }

    private fun bindDriverInfoToDrawer(riderInfo: RiderInfo) {
        val headerBinding = binding.headerLayout
        //            val header = binding.navDrawer.getHeaderView(0)
        //            val headerBinding = DrawerHeaderBinding.bind(header)


        val fullname = "${riderInfo.firstName}\u200B ${riderInfo.lastName}"
        headerBinding.fullname.text = fullname


        val phoneNumberProto = phoneNumberUtil.parse(riderInfo.phoneNumber, "ZZ")
        headerBinding.phoneNumber.text = phoneNumberUtil.format(
            phoneNumberProto,
            PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL
        )

    }

    private fun urlImageHandler(url: String, imageView: ImageView) {
        val profileFile = UrlUtils.getProfileCacheFile(url, this)
        if (profileFile.exists()) {
            imageView.setImageURI(Uri.fromFile(profileFile))
            return
        }

        viewModel.downloadUrl(
            url = url,
            file = profileFile,
            onComplete = {
                imageView.setImageURI(Uri.fromFile(profileFile))
            }
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        viewModel.riderOffline()
    }

    private fun currentLocationOptionHandler(location: Location) {
        if (binding.fromAddress.hasFocus()) {
            binding.fromAddress.setText(Constants.CURRENT_LOCATION_TEXT)
            viewModel.currentLocationOptionShow.value = false
            viewModel.currentLocationOptionUsed = true
            binding.fromAddress.clearFocus()

            viewModel.startLocation = AutoCompleteItem(
                location.latitude,
                location.longitude,
                Constants.CURRENT_LOCATION_TEXT,
                Constants.CURRENT_LOCATION_TEXT,
                Constants.CURRENT_LOCATION_TEXT
            )
        }
        if (binding.toAddress.hasFocus()) {
            binding.toAddress.setText(Constants.CURRENT_LOCATION_TEXT)
            viewModel.currentLocationOptionShow.value = false
            viewModel.currentLocationOptionUsed = true
            binding.toAddress.clearFocus()

            viewModel.endLocation = AutoCompleteItem(
                location.latitude,
                location.longitude,
                Constants.CURRENT_LOCATION_TEXT,
                Constants.CURRENT_LOCATION_TEXT,
                Constants.CURRENT_LOCATION_TEXT
            )
        }
    }
}