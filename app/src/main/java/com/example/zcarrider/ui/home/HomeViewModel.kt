package com.example.zcarrider.ui.home

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.location.Location
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.liveData
import androidx.lifecycle.viewModelScope
import com.example.zcarrider.R
import com.example.zcarrider.dto.AutoCompleteItem
import com.example.zcarrider.dto.RouteResult
import com.example.zcarrider.models.DriverState
import com.example.zcarrider.models.ProcessState
import com.example.zcarrider.models.ResponseState
import com.example.zcarrider.models.RiderInfo
import com.example.zcarrider.repository.LocationRepository
import com.example.zcarrider.repository.UserRepository
import com.example.zcarrider.services.MessagingService
import com.example.zcarrider.ui.ride.RideActivity
import com.example.zcarrider.utils.Constants
import com.google.android.material.snackbar.Snackbar
import com.google.gson.Gson
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.android.geometry.LatLng
import java.io.File
import kotlin.random.Random

class HomeViewModel() : ViewModel() {


    var rider: MutableLiveData<RiderInfo?> = MutableLiveData(null)
    private val locationRepository = LocationRepository.getInstance()
    private val userRepository = UserRepository.getInstance()

    //    var vehicleType: MutableLiveData<VehicleType?> = MutableLiveData<VehicleType?>(null)
    var phoneLabelFloatState: MutableLiveData<Boolean> = MutableLiveData(false)
    var enablePhoneField: Boolean = true

    val avatarGender: MutableLiveData<String> = MutableLiveData("MALE")

    val onlineDrivers: MutableMap<String, DriverState> = mutableMapOf()
    var showBottomSheet: Boolean = true
//    var expandBottomSheet: Boolean = false

    var currentLocationOptionUsed: Boolean = false
    var currentLocationOptionShow: MutableLiveData<Boolean> = MutableLiveData(false)
    var currentLocationCache: Location? = null

    val autoCompleteList: MutableLiveData<List<AutoCompleteItem>> = MutableLiveData(emptyList())

    var startLocation: AutoCompleteItem? = null
    var endLocation: AutoCompleteItem? = null
    val routeResult: MutableLiveData<RouteResult?> = MutableLiveData(null)
    var shouldShowWelcomeGreeting: Boolean = true

    val bottomSheetContentState: MutableLiveData<BottomSheetContentState> =
        MutableLiveData(BottomSheetContentState.SEARCH)

    val searchProgress: MutableLiveData<Int> = MutableLiveData(0)
    fun setAvatarGender(gender: String) {
        avatarGender.value = gender
    }

    fun getAvatarGender(): String {
        return avatarGender.value.toString()
    }
//    var phoneNumber: String? = null

//    fun setVehicleType(type: VehicleType) {
//        vehicleType.value = type
//    }
//
//    fun getVehicleType(): VehicleType? {
//        return vehicleType.value
//    }

    fun setphoneLabelFloatState(floatingLabel: Boolean) {
        phoneLabelFloatState.value = floatingLabel
    }


    fun updateUserInfo(context: Context, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (rider.value == null) {
                Log.d(
                    this@HomeViewModel.javaClass.simpleName,
                    "updateUserInfo: No Driver Info Found!"
                )
                return@launch
            } else {
                userRepository.updateRiderInfo(context, rider.value!!)
                    .onSuccess {
                        onComplete(true)
                        setAvatarGender(rider.value?.gender.toString())
                    }
                    .onFailure { exception ->
                        exception.printStackTrace()
                        onComplete(false)
                    }
            }
        }
    }


    var currentLocationItem: AutoCompleteItem? = null
    fun riderOnline(lat: Double, lon: Double) {
        viewModelScope.launch {
            locationRepository.startOnlineListener(lat, lon)
            locationRepository.getAutoCompleteItemForLatLng(lat, lon)
                .onSuccess { item ->
                    currentLocationItem = item
                }
                .onFailure { exception ->
                    exception.printStackTrace()
                }
        }
    }

    fun riderOffline() {
        locationRepository.stopOnlineListener()
    }

    fun updateLocation(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            locationRepository.updateLocation(latitude, longitude)
        }
    }

    fun getRiderInfo(onComplete: (riderInfo: RiderInfo) -> Unit = {}) {
        viewModelScope.launch {
            userRepository.fetchRiderInfo()
                .onSuccess { riderInfo ->
                    rider.value = riderInfo
                    setAvatarGender(riderInfo.gender)

                    onComplete(riderInfo)
                }
                .onFailure { exception ->
                    exception.printStackTrace()
                }
        }
    }

    fun downloadUrl(url: String, file: File, onComplete: () -> Unit) {
        viewModelScope.launch {
            userRepository.downloadFromUrl(
                url = url,
                file = file,
                onComplete = {
                    onComplete()
                }
            )
        }
    }

    suspend fun logout(): Result<Unit> {
        return userRepository.logout()
    }

    fun setDriverListeners(lat: Double, lon: Double) {
        viewModelScope.launch {
            locationRepository.getOnlineDrivers(
                lat,
                lon,
                { key, location ->
                    Log.d("map", "setDriverListeners: new driver")
                    val currentLatLng = LatLng(location.latitude, location.longitude)
                    val bearing = Random.nextInt(0, 360).toDouble()
                    onlineDrivers[key] = DriverState(
                        key,
                        currentLatLng,
                        currentLatLng,
                        bearing,
                        bearing,
                        System.currentTimeMillis()
                    )
                },
                { key, location ->
                    Log.d("map", "setDriverListeners: old driver $key")
                    val currentLatLng = LatLng(location.latitude, location.longitude)
                    val bearing = Random.nextInt(0, 360).toDouble()
                    if (onlineDrivers[key] != null) {
                        onlineDrivers[key]!!.targetPosition = currentLatLng
                        onlineDrivers[key]!!.startTime = System.currentTimeMillis()
                        onlineDrivers[key]!!.initialBearing = onlineDrivers[key]!!.bearing
                    } else {
                        onlineDrivers[key] = DriverState(
                            key,
                            currentLatLng,
                            currentLatLng,
                            bearing,
                            bearing,
                            System.currentTimeMillis()
                        )
                    }
                },
                { key ->
                    Log.d("map", "setDriverListeners: delete old driver $key")
                    onlineDrivers.remove(key)
                }
            )
        }
    }

    fun driverSymbolLoop(onPositionUpdate: () -> Unit) {
        viewModelScope.launch {
            val tempStart = Location("temp")
            val tempTar = Location("temp")
            while (true) {

                val currentTime = System.currentTimeMillis()
                var update = false

                onlineDrivers.forEach { (key, driverState) ->
                    val distanceDif =
                        driverState.currentPosition.distanceTo(driverState.targetPosition)
                    if (driverState.currentPosition != driverState.targetPosition && distanceDif < Constants.DRIVER_UPDATE_MIN_DIST) {
                        return@forEach
                    }

                    update = true

                    tempStart.latitude = driverState.currentPosition.latitude
                    tempStart.longitude = driverState.currentPosition.longitude

                    tempTar.latitude = driverState.targetPosition.latitude
                    tempTar.longitude = driverState.targetPosition.longitude

                    val targetBearing = tempStart.bearingTo(tempTar).toDouble()

                    val elapsed = currentTime - driverState.startTime
                    // currently where are we at the animation timeline
                    var t = (elapsed.toDouble() / Constants.DRIVER_UPDATE_RATE_MILLIS)
//                    Log.d("map_update", "driverSymbolLoop: t=$t")
                    t = t.coerceIn(0.0, 1.0)
                    if (t < Constants.ROTATION_PORTION) {
                        val angleT = t / Constants.ROTATION_PORTION
                        val angle = lerpAngle(driverState.initialBearing, targetBearing, angleT)
                        driverState.bearing = angle
                    } else {
                        val distanceT = (t - Constants.ROTATION_PORTION).toFloat()
//                    val distanceT = t.toFloat()
                        val newLat = lerp(
                            driverState.currentPosition.latitude,
                            driverState.targetPosition.latitude,
                            distanceT
                        )

                        val newLng = lerp(
                            driverState.currentPosition.longitude,
                            driverState.targetPosition.longitude,
                            distanceT
                        )

                        val newPos = LatLng(newLat, newLng)
                        driverState.currentPosition = newPos
                    }
                }

//                if (update) {
                onPositionUpdate()
//                }

                delay(50)
            }
        }
    }

    private fun lerp(start: Double, end: Double, fraction: Float): Double {
        return start + (end - start) * fraction
    }

    private fun lerpAngle(start: Double, end: Double, fraction: Double): Double {
        var delta = (end - start + 540) % 360 - 180
        return (start + delta * fraction + 360) % 360
    }

    fun getAutoCompleteData(context: Context, searchQuery: String) {
        viewModelScope.launch {
            locationRepository.getAutoCompleteResults(context, searchQuery)
                .onSuccess { result ->
                    autoCompleteList.value = result
                }
                .onFailure { exception ->
                    exception.printStackTrace()
                }
        }
    }

    fun searchDrivers(context: Context) {
        var startPos = startLocation
        var endPos = endLocation

        if(currentLocationOptionUsed){
            if(startPos?.display_name == Constants.CURRENT_LOCATION_TEXT){
                startPos = currentLocationItem
            }
            if(endPos?.display_name == Constants.CURRENT_LOCATION_TEXT){
                endPos = currentLocationItem
            }
        }

        if (startPos == null || endPos == null) {
            Log.d("search", "searchDrivers: set start and end positions")
            return
        }

        val intent = Intent(context, MessagingService::class.java)
        ContextCompat.startForegroundService(context, intent)

        viewModelScope.launch {
            try {
                bottomSheetContentState.value = BottomSheetContentState.LOAD_DRIVER
                searchProgress.value = 0

                // first get route
                locationRepository.getRoute(
                    LatLng(startPos.lat, startPos.lon),
                    LatLng(endPos.lat, endPos.lon)
                )
                    .onSuccess { routeResult ->
                        this@HomeViewModel.routeResult.value = routeResult
                        searchProgress.value = 20
                    }
                    .onFailure { exception ->
                        exception.printStackTrace()
                        bottomSheetContentState.value = BottomSheetContentState.ERROR
                        return@launch
                    }

                onlineDrivers.clear()
                locationRepository.getOnlineDrivers(
                    startPos.lat,
                    startPos.lon,
                    { key, location ->
                        Log.d("map", "setDriverListeners: new driver")
                        val currentLatLng = LatLng(location.latitude, location.longitude)
                        val bearing = Random.nextInt(0, 360).toDouble()
                        onlineDrivers[key] = DriverState(
                            key,
                            currentLatLng,
                            currentLatLng,
                            bearing,
                            bearing,
                            System.currentTimeMillis()
                        )
                    },
                    { key, location ->
                        Log.d("map", "setDriverListeners: old driver $key")
                        val currentLatLng = LatLng(location.latitude, location.longitude)
                        val bearing = Random.nextInt(0, 360).toDouble()
                        if (onlineDrivers[key] != null) {
                            onlineDrivers[key]!!.targetPosition = currentLatLng
                            onlineDrivers[key]!!.startTime = System.currentTimeMillis()
                            onlineDrivers[key]!!.initialBearing = onlineDrivers[key]!!.bearing
                        } else {
                            onlineDrivers[key] = DriverState(
                                key,
                                currentLatLng,
                                currentLatLng,
                                bearing,
                                bearing,
                                System.currentTimeMillis()
                            )
                        }
                    },
                    { key ->
                        Log.d("map", "setDriverListeners: delete old driver $key")
                        onlineDrivers.remove(key)
                    }
                )

                locationRepository.geoQueryReadyFlow.first()
//                delay(3000)
                Log.d("search", "searchDrivers: Query finished ${onlineDrivers.size}")

                bottomSheetContentState.value = BottomSheetContentState.CONTACT_DRIVER
                searchProgress.value = 40

                val startLatLng = LatLng(startPos.lat, startPos.lon)

                val drivers =
                    onlineDrivers.values.sortedBy { startLatLng.distanceTo(it.currentPosition) }

                drivers.forEachIndexed { index, driver ->
                    userRepository.sendRequest(driver.id, startPos, endPos)



                    val driverResponse = withTimeoutOrNull(120_000) {
                        userRepository.messageFlow
                            .filter { it.fromUid == driver.id }
                            .first()
                    }
//                    val driverResponse = userRepository.messageFlow
//                        .filter { it.fromUid == driver.id }
//                        .first()

                    if(driverResponse == null){
                        Log.d("search", "searchDrivers: Driver request timeout")
                        return@forEachIndexed
                    }

                    searchProgress.value = (((index+1).toFloat() / drivers.size) * 100).toInt()

                    if (driverResponse.responseState == ResponseState.ACCEPTED) {
//                        Toast.makeText(
//                            context,
//                            "Driver accepted: ${driverResponse.driverInfo?.firstName} ${driverResponse.driverInfo?.lastName}",
//                            Toast.LENGTH_SHORT
//                        ).show()


                        // show notification
                        val name = "${driverResponse.driverInfo?.firstName} ${driverResponse.driverInfo?.lastName}"
                        val notification = NotificationCompat.Builder(context, Constants.RIDER_NOTIFICATION_CHANNEL_ID)
                            .setContentTitle("$name has accepted your ride")
                            .setSmallIcon(R.drawable.cart)
                            .setLargeIcon(BitmapFactory.decodeResource(context.resources, R.drawable.car))
                            .build()

                        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                        notificationManager.notify(Random.nextInt(),notification)

                        // storing temporarily for access in next activity
                        userRepository.currentDriverInfo = driverResponse.driverInfo
                        locationRepository.pickupLocation = startLocation
                        locationRepository.dropLocation = endLocation
                        locationRepository.acceptedDriverUid = driver.id

                        val nextActivityIntent = Intent(context, RideActivity::class.java)
                        context.startActivity(nextActivityIntent)
                        bottomSheetContentState.value = BottomSheetContentState.SUCCESS
                        return@launch
                    }
                }

                bottomSheetContentState.value = BottomSheetContentState.ERROR
            } catch (e: Exception) {
                e.printStackTrace()
                bottomSheetContentState.value = BottomSheetContentState.ERROR
            } finally {
                context.stopService(intent)
            }
        }
    }

    fun resetSearch() {
        routeResult.value = null
        startLocation = null
        endLocation = null
        bottomSheetContentState.value = BottomSheetContentState.SEARCH
    }
}

enum class BottomSheetContentState {
    SEARCH,
    LOAD_DRIVER,
    CONTACT_DRIVER,
    ERROR,
    SUCCESS
}