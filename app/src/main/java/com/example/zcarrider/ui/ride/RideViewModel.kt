package com.example.zcarrider.ui.ride

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.location.Location
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zcarrider.R
import com.example.zcarrider.dto.RouteResult
import com.example.zcarrider.models.DriverState
import com.example.zcarrider.repository.LocationRepository
import com.example.zcarrider.repository.UserRepository
import com.example.zcarrider.ui.home.HomeActivity
import com.example.zcarrider.utils.Constants
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import org.maplibre.android.geometry.LatLng
import java.io.File
import kotlin.random.Random

class RideViewModel : ViewModel() {
    private val locationRepository = LocationRepository.getInstance()
    private val userRepository = UserRepository.getInstance()

    var driverLocation: MutableLiveData<DriverState?> = MutableLiveData(null)
    var driverKey = locationRepository.acceptedDriverUid
    val pickupLocation = locationRepository.pickupLocation
    val dropLocation = locationRepository.dropLocation
    val currentDriverInfo = userRepository.currentDriverInfo


    val customerRouteResult: MutableLiveData<RouteResult?> = MutableLiveData(null)
    val currentToPickupRouteResult: MutableLiveData<RouteResult?> = MutableLiveData(null)

    var firstTimeZoom: Boolean = true

    var reachedPickup: Boolean = false

    var reachedDrop: Boolean = false

    fun getCustomerRoute() {
        viewModelScope.launch {
            locationRepository.getRoute(
                LatLng(pickupLocation!!.lat, pickupLocation.lon),
                LatLng(dropLocation!!.lat, dropLocation.lon)
            ).onSuccess { routeResult ->
                customerRouteResult.value = routeResult
            }.onFailure { exception ->
                exception.printStackTrace()
            }
        }
    }

    fun observeDriverLocation(context: Context) {
        viewModelScope.launch {
            driverKey?.let { driverKey ->
                locationRepository.getDriverLocationAsFlow(driverKey)
                    .collectLatest { location ->
                        Log.d(
                            "driver", "observeDriverLocation: new location\n" +
                                    "${location.latitude}\t${location.longitude}"
                        )
                        val newLatLng = LatLng(location.latitude, location.longitude)
                        val current = driverLocation.value

                        if (current == null) {
                            driverLocation.value = DriverState(
                                driverKey,
                                newLatLng,
                                newLatLng,
                                0.0,
                                0.0,
                                System.currentTimeMillis()
                            )
                        } else {
                            // update target, keep current as starting point for animation
                            current.targetPosition = newLatLng
                            current.initialBearing = current.bearing
                            current.startTime = System.currentTimeMillis()
                            driverLocation.value = current
                        }
                        // use the freshly set value, not the stale `current`
                        val updatedState = driverLocation.value ?: return@collectLatest

                        if (!reachedPickup && updatedState.currentPosition.distanceTo(LatLng(pickupLocation!!.lat, pickupLocation.lon)) < Constants.MIN_PICKUP_DIST) {
                            reachedPickup = true
                            customerRouteResult.value = null
                            currentToPickupRouteResult.value = null

                            // show notification
                            val name = "${currentDriverInfo!!.firstName} ${currentDriverInfo.lastName}"
                            val notification = NotificationCompat.Builder(context,Constants.RIDER_NOTIFICATION_CHANNEL_ID)
                                .setContentTitle("$name has arrived at ${pickupLocation.display_place}")
                                .setSmallIcon(R.drawable.cart)
                                .setLargeIcon(
                                    BitmapFactory.decodeResource(
                                        context.resources,
                                        R.drawable.car
                                    )
                                )
                                .build()

                            val notificationManager =
                                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                            notificationManager.notify(Random.nextInt(), notification)
                        }

                        if(reachedPickup && !reachedDrop && updatedState.currentPosition.distanceTo(LatLng(dropLocation!!.lat, dropLocation.lon)) < Constants.MIN_PICKUP_DIST){
                            // reached destination
                            Log.d("driver", "observeDriverLocation: reached drop location")
                            reachedDrop = true
                            currentToPickupRouteResult.value = null
                            customerRouteResult.value = null

                            // show notification
                            val name = "${currentDriverInfo!!.firstName} ${currentDriverInfo.lastName}"
                            val notification = NotificationCompat.Builder(context,Constants.RIDER_NOTIFICATION_CHANNEL_ID)
                                .setContentTitle("$name has arrived at ${dropLocation.display_place}")
                                .setSmallIcon(R.drawable.cart)
                                .setLargeIcon(
                                    BitmapFactory.decodeResource(
                                        context.resources,
                                        R.drawable.car
                                    )
                                )
                                .build()

                            val notificationManager =
                                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                            notificationManager.notify(Random.nextInt(), notification)

                            MaterialAlertDialogBuilder(context)
                                .setTitle("$name has reached the drop location")
                                .setMessage("Thank you for using ZCAR")
                                .setPositiveButton("Ok"){ dialog, _ ->
                                    context.startActivity(Intent(context, HomeActivity::class.java))
                                    cancel()
                                }
                                .show()
                            return@collectLatest
                        }

                        if (reachedPickup) {
                            // calculate route for current to drop
                            locationRepository.getRoute(
                                LatLng(
                                    updatedState.currentPosition.latitude,
                                    updatedState.currentPosition.longitude
                                ),
                                LatLng(dropLocation!!.lat, dropLocation.lon)
                            ).onSuccess { routeResult ->
                                customerRouteResult.value = routeResult
                            }.onFailure { exception ->
                                exception.printStackTrace()
                            }
                        } else {
                            // calculate route for current to pickup
                            locationRepository.getRoute(
                                LatLng(
                                    updatedState.currentPosition.latitude,
                                    updatedState.currentPosition.longitude
                                ),
                                LatLng(pickupLocation!!.lat, pickupLocation.lon)
                            ).onSuccess { routeResult ->
                                Log.d("driver", "observeDriverLocation: new route for new location")
                                currentToPickupRouteResult.value = routeResult
                            }.onFailure { exception ->
                                exception.printStackTrace()
                            }
                        }

                    }
            }
        }
    }
}