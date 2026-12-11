package com.example.zcarrider.repository

import android.content.Context
import android.location.Location
import android.util.Log
import com.example.zcarrider.data.AutoCompleteQuery
import com.example.zcarrider.data.LocationDatabase
import com.example.zcarrider.dto.AutoCompleteItem
import com.example.zcarrider.dto.RetrofitInstance
import com.example.zcarrider.dto.RouteResult
import com.example.zcarrider.utils.AuthProvider
import com.example.zcarrider.utils.Constants
import com.firebase.geofire.GeoFire
import com.firebase.geofire.GeoLocation
import com.firebase.geofire.GeoQuery
import com.firebase.geofire.GeoQueryEventListener
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import org.maplibre.android.geometry.LatLng
import kotlin.coroutines.RestrictsSuspension

class LocationRepository {
    private constructor()

    var acceptedDriverUid: String? = null
    var pickupLocation: AutoCompleteItem? = null
    var dropLocation: AutoCompleteItem? = null
    private var driverGeoQuery: GeoQuery? = null
    private var driverGeoQueryListener: GeoQueryEventListener? = null
    private val searchRadius: Double = 1000.0
    private var currentLocation: LatLng? = null
    private var currentCity: String? = null
    private val auth = FirebaseAuth.getInstance()
    private val db = Firebase.database
    private val connectedInfoRef = db.getReference(".info/connected")
    private val driverLocationRef = db.getReference(Constants.ONLINE_DRIVER_LOCATIONS_REF)
    private val riderLocationRef = db.getReference(Constants.ONLINE_RIDER_LOCATIONS_REF)
    private lateinit var currentRiderLocationRef: DatabaseReference
//    private var driverGeoFire: GeoFire = GeoFire(driverLocationRef)


    companion object {
        var supabaseClient: SupabaseClient? = null
        fun getSupabaseClientInstance(): SupabaseClient {
            if (supabaseClient == null) {
                val supabase = createSupabaseClient(
                    supabaseUrl = Constants.SUPABASE_URL,
                    supabaseKey = Constants.SUPABASE_KEY
                ) {
                    install(Auth)
                    install(Storage)
                }
                supabaseClient = supabase
                return supabase
            } else {
                return supabaseClient!!
            }
        }

        private var INSTANCE: LocationRepository? = null
        fun getInstance(): LocationRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LocationRepository().also {
                    INSTANCE = it
                }
            }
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


    private val connectionListener: ValueEventListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            val isConnected = snapshot.getValue(Boolean::class.java) ?: false
            if (isConnected) {
                currentRiderLocationRef.onDisconnect().removeValue()
            }
        }

        override fun onCancelled(p0: DatabaseError) {}
    }

    suspend fun startOnlineListener(lat: Double, lon: Double, city: String? = null) {
        // here the value event listener makes sure that for every connected session a onDisconnect() is connected
        // (it gets lost after the session gets disconnected) so it is called repeadtedly here
        // whenever connection status (connected or not connected) changes connectionListener is triggered
        // in connectionListener we check when database is connected then we attach the onDisconnect().removeValue()
        val uid = getUID() ?: return
        var cityParam: String? = city
        withContext(Dispatchers.IO) {
            if (cityParam == null) {
                cityParam = getCity(lat, lon) ?: return@withContext
            }
            if (currentCity != cityParam) {
                currentLocation = LatLng(lat, lon)
                currentCity = cityParam
            }
            currentRiderLocationRef = riderLocationRef.child(cityParam).child(uid)
            connectedInfoRef.addValueEventListener(connectionListener)
        }
    }

    fun stopOnlineListener() {
        connectedInfoRef.removeEventListener(connectionListener)
    }

    suspend fun updateLocation(latitude: Double, longitude: Double) {

        val uid = getUID() ?: return

        withContext(Dispatchers.IO) {
            val city = getCity(latitude, longitude) ?: return@withContext

            if (currentCity != city) {
                stopOnlineListener()
                startOnlineListener(latitude, longitude, city)
//                handled inside the startOnlineListener itself
//                currentLocation = LatLng(latitude, longitude)
//                currentCity = city
            }
            val riderGeoFire: GeoFire = GeoFire(riderLocationRef.child(city))

            riderGeoFire.setLocation(
                uid, GeoLocation(latitude, longitude)
            ) { key, error ->
                if (error != null) {
                    error.toException().printStackTrace()
                }
            }
        }

    }

    suspend fun getCity(lat: Double, lon: Double): String? {
        currentLocation?.let {
            if (it.distanceTo(LatLng(lat, lon)) < Constants.MIN_CITY_RADIUS) {
                if (currentCity != null) {
                    return currentCity
                }
            }
        }

        val response = RetrofitInstance.locationIQApi.reverseGeocode(
            Constants.LOCATION_IQ_ACCESS_TOKEN,
            lat, lon
        )
        try {
            if (response.isSuccessful) {
                val result = response.body()
                //                currentLocation = LatLng(lat,lon)
                //                currentCity = result?.address?.city.toString()
                Log.d("city", "getCity: $currentCity")
                return result?.address?.city.toString()
            } else {
                throw RuntimeException(
                    "Cannot fetch location info: Reverse Geocoding failed\n" +
                            "${response.errorBody()?.string()}"
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }


    val geoQueryReadyFlow = MutableSharedFlow<Unit>(replay = 1)
    suspend fun getOnlineDrivers(
        lat: Double,
        lon: Double,
        newDriver: (key: String, location: GeoLocation) -> Unit,
        updateDriverTarget: (key: String, location: GeoLocation) -> Unit,
        deleteDriver: (key: String) -> Unit,
    ) {
        val requestedCity = getCity(lat, lon) ?: return

        resetOnlineDrivers()

        val geoFire = GeoFire(driverLocationRef.child(requestedCity))
        driverGeoQuery = geoFire.queryAtLocation(
            GeoLocation(lat, lon),
            searchRadius
        )

        driverGeoQueryListener = object : GeoQueryEventListener {
            override fun onKeyEntered(key: String, location: GeoLocation) {
                newDriver(key, location)
            }

            override fun onKeyExited(key: String) {
                deleteDriver(key)
            }

            override fun onKeyMoved(key: String, location: GeoLocation) {
                updateDriverTarget(key, location)
            }

            override fun onGeoQueryReady() {
                Log.d("geoquery", "onGeoQueryReady")
                geoQueryReadyFlow.tryEmit(Unit)
            }

            override fun onGeoQueryError(p0: DatabaseError?) {}
        }
        driverGeoQuery?.addGeoQueryEventListener(driverGeoQueryListener!!)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun resetOnlineDrivers() {
        geoQueryReadyFlow.resetReplayCache()
        driverGeoQueryListener?.let {
            driverGeoQuery?.removeGeoQueryEventListener(it)
        }

        driverGeoQuery?.removeAllListeners()

        driverGeoQuery = null
        driverGeoQueryListener = null
    }

    suspend fun getAutoCompleteResults(
        context: Context,
        searchQuery: String
    ): Result<List<AutoCompleteItem>> {
        val db = LocationDatabase.getInstance(context)

        val local = db.getAutocompleteDao().getQueryMatch(searchQuery)
        val localfirst = local.firstOrNull()
        if (localfirst != null) {
            Log.d(
                "auto", "getAutoCompleteResults:\n" +
                        "Using cached result"
            )
            return Result.success(localfirst.response)
        }

        // not in local fetch from api
        val response = RetrofitInstance.autoCompleteApi.getAutoCompleteData(
            Constants.LOCATION_IQ_ACCESS_TOKEN,
            searchQuery
        )

        if (response.isSuccessful) {
            val result = response.body()
            result?.let {
                db.getAutocompleteDao().insert(
                    AutoCompleteQuery(
                        searchQuery = searchQuery,
                        response = result
                    )
                )
//                Log.d(
//                    "auto",
//                    "getAutoCompleteResults: ${result.joinToString("\n") { it.display_name + "->" + it.display_place }}"
//                )
                Log.d(
                    "auto", "getAutoCompleteResults:\n" +
                            "Using Live result"
                )
                return Result.success(result)
            }
            return Result.failure(RuntimeException("No autocomplete data in the result"))
        } else {
            return Result.failure(Exception(response.errorBody()?.string()))
        }
    }

    suspend fun getRoute(start: LatLng, end: LatLng): Result<RouteResult> {
        try {
            val coords =
                "" + start.longitude + "," + start.latitude + ";" + end.longitude + "," + end.latitude
            val response =
                RetrofitInstance.locationIQApi.getRoute(coords, Constants.LOCATION_IQ_ACCESS_TOKEN)
            if (response.isSuccessful) {
                val result = response.body()
                result?.let {
                    return Result.success(result)
                }
                throw RuntimeException("No Route data in the result")
            } else {
                throw RuntimeException(response.errorBody()?.string())
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    var autoCompleteOfCurrentLocation: AutoCompleteItem? = null
    suspend fun getAutoCompleteItemForLatLng(lat: Double, lon: Double): Result<AutoCompleteItem> {
        try {
            val cachedItem = autoCompleteOfCurrentLocation
            if(cachedItem != null){
                return Result.success(cachedItem)
            }
            val response = RetrofitInstance.locationIQApi.reverseGeocode(
                Constants.LOCATION_IQ_ACCESS_TOKEN, lat, lon
            )
            if (response.isSuccessful) {
                val result =
                    response.body() ?: return Result.failure(RuntimeException("Empty response"))

                val displayName = result.displayName
                val commaIndex = displayName.indexOf(',')
                val displayPlace = if (commaIndex != -1) displayName.substring(0, commaIndex).trim() else displayName
                val displayAddress = if (commaIndex != -1) displayName.substring(commaIndex + 1).trim() else displayName

                val autoCompleteItem = AutoCompleteItem(
                    lat = lat,
                    lon = lon,
                    display_name = displayName,
                    display_place = displayPlace,
                    display_address = displayAddress,
                )
                autoCompleteOfCurrentLocation = autoCompleteItem
                return Result.success(autoCompleteItem)
            } else {
                return Result.failure(RuntimeException("Reverse geocode failed: ${response.errorBody()?.string()}"))
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }


    private val driverLocationRootRef = db.getReference(Constants.BOOKED_DRIVER_LOCATION_REF)

    fun getDriverLocationAsFlow(fromUid: String): Flow<Location> = callbackFlow {

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lat = snapshot.child("l").child("0").getValue(Double::class.java)
                    ?: snapshot.child("lat").getValue(Double::class.java)
                val lon = snapshot.child("l").child("1").getValue(Double::class.java)
                    ?: snapshot.child("lon").getValue(Double::class.java)

                if (lat != null && lon != null) {
                    val location = Location("firebase").apply {
                        latitude = lat
                        longitude = lon
                    }
                    trySend(location)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        driverLocationRootRef.child(fromUid).addValueEventListener(listener)

        awaitClose {
            driverLocationRootRef.child(fromUid).removeEventListener(listener)
        }
    }
}
