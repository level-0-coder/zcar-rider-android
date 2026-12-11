package com.example.zcarrider.ui.home

import android.Manifest
import android.animation.ValueAnimator
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresPermission
import androidx.core.app.ActivityCompat
import androidx.fragment.app.activityViewModels
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import com.example.zcarrider.R
import com.example.zcarrider.databinding.FragmentMapBinding
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.OnMapReadyCallback
import org.maplibre.android.plugins.annotation.Symbol
import org.maplibre.android.plugins.annotation.SymbolManager
import org.maplibre.android.plugins.annotation.SymbolOptions
import androidx.core.graphics.scale
import com.example.zcarrider.utils.Constants
import com.example.zcarrider.utils.MapUtils
import com.example.zcarrider.utils.UserUtils
import com.google.gson.JsonObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property.ICON_ROTATION_ALIGNMENT_MAP
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconRotate
import org.maplibre.android.style.layers.PropertyFactory.iconRotationAlignment
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.collections.get
import kotlin.random.Random

class MapFragment : Fragment(), OnMapReadyCallback {
    private var glowLineAnimator: ValueAnimator? = null
    private lateinit var navController: NavController
    private var locationCallback: LocationCallback? = null
    private lateinit var locationRequest: LocationRequest
    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private lateinit var allPermissionsLauncher: ActivityResultLauncher<Array<String>>
    private val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.FOREGROUND_SERVICE,
            Manifest.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING,
            Manifest.permission.POST_NOTIFICATIONS
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.FOREGROUND_SERVICE,
            Manifest.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING
        )
    }
    private lateinit var permissionLauncher: ActivityResultLauncher<String>
    private val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION
    )
    private lateinit var binding: FragmentMapBinding


    // maplibre mapview
    private lateinit var mMap: MapLibreMap
    private lateinit var symbolManager: SymbolManager
    private var currentSymbol: Symbol? = null

    private var pickupSymbol: Symbol? = null
    private var destinationSymbol: Symbol? = null

    private val viewModel: HomeViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        binding = FragmentMapBinding.inflate(inflater, container, false)



        permissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
                if (isGranted) {
                    if (ActivityCompat.checkSelfPermission(
                            requireContext(),
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) != PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(
                            requireContext(),
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        return@registerForActivityResult
                    }
                    setupLocationProvider()
                } else {
                    requireActivity().finish()
                }

            }
        allPermissionsLauncher =
            registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
                if (permissions.all { it.value }) {
                    // granted
                    setupLocationProvider()
                } else {
                    // not granted
                    requireActivity().finish()
                }
            }


        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

//        MapLibre.getInstance(requireContext())
        binding.mapView.getMapAsync(this)


        navController = findNavController()
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun setupLocationProvider() {
//        UserUtils.showNotification(
//            requireContext(),
//            Random.nextInt(),
//            "default",
//            "default",
//            null
//        )

        fusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(requireContext())

        locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 3000L
        ).build()


        fusedLocationProviderClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                viewModel.currentLocationCache = location
                viewModel.riderOnline(location.latitude, location.longitude)
                setOnlineDrivers(location.latitude, location.longitude)

                val currentMapLocation = LatLng(location.latitude, location.longitude)
                val cameraPostion = CameraPosition.Builder()
                    .target(currentMapLocation)
                    .zoom(17.0)
                    .bearing(0.0)
                    .build()
                mMap.animateCamera(
                    CameraUpdateFactory.newCameraPosition(cameraPostion), 1000, null
                )
            }

//        locationCallback = object : LocationCallback() {
//
//            override fun onLocationResult(result: LocationResult) {
//                super.onLocationResult(result)
//
//                val currentPos = result.lastLocation
//                currentPos?.let {
//                    viewModel.updateLocation(currentPos.latitude, currentPos.longitude)
//
//                    // plot on map
//                    val currentMapLocation = LatLng(currentPos.latitude, currentPos.longitude)
//
//
//
//                    if (currentSymbol == null) {
//                        currentSymbol = symbolManager.create(
//                            SymbolOptions()
//                                .withLatLng(currentMapLocation)
//                                .withIconImage("car-icon")
//                                .withTextField("Your Location")
//                                .withTextSize(10f)
//                        )
//
//                    } else {
//                        currentSymbol!!.latLng = currentMapLocation
//                        symbolManager.update(currentSymbol)
//                    }
//                    val cameraPostion =
//                        CameraPosition.Builder().target(currentMapLocation).zoom(17.0)
//                            .bearing(0.0).build()
////                    mMap.animateCamera(
////                        CameraUpdateFactory.newCameraPosition(cameraPostion), 1000, null
////                    )
//                }
//            }
//        }
//
//        fusedLocationProviderClient.requestLocationUpdates(
//            locationRequest, locationCallback!!, Looper.myLooper()
//        )
    }


    private fun requestLocationPermission() {
        if (!checkLocationPermission()) {
            if (shouldShowRequestPermissionRationale(locationPermissions[0])) {
                MaterialAlertDialogBuilder(requireContext()).setTitle("Grant Location Permission")
                    .setMessage("This app requires the location permission to display the driver's live location")
                    .setPositiveButton("Grant") { dialog, p1 ->
                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }.show()
            } else {
                permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    private fun checkPermissions(): Boolean {
        return requiredPermissions.all {
            requireContext().checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestPermissions() {
        if (checkPermissions()) return

        val permissionsNeedingRationale = mutableListOf<String>()
        val permissionsToRequest = mutableListOf<String>()

        requiredPermissions.forEach { permission ->
            if (requireContext().checkSelfPermission(permission)
                != PackageManager.PERMISSION_GRANTED
            ) {
                if (shouldShowRequestPermissionRationale(permission)) {
                    permissionsNeedingRationale.add(permission)
                } else {
                    permissionsToRequest.add(permission)
                }
            }
        }

        if (permissionsNeedingRationale.isNotEmpty()) {
            MaterialAlertDialogBuilder(requireContext()).setTitle("Grant Location Permission")
                .setMessage("Please grant all the permissions to access the app")
                .setPositiveButton("Grant") { dialog, p1 ->
                    val perms = (permissionsToRequest + permissionsNeedingRationale).toTypedArray()
                    allPermissionsLauncher.launch(perms)
                }.show()
        } else {
            allPermissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }

    }

    private fun checkLocationPermission(): Boolean =
        locationPermissions.all { requireContext().checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    override fun onMapReady(mapLibreMap: MapLibreMap) {
        mMap = mapLibreMap

        mMap.setStyle(Constants.LOCATION_IQ_STYLE_URL) { style ->
            symbolManager = SymbolManager(binding.mapView, mMap, style)

            // optional
            symbolManager.iconAllowOverlap = true
            symbolManager.textAllowOverlap = true

            val routeSource = GeoJsonSource("route-source")
            style.addSource(routeSource)

            val lineLayer = LineLayer("route-layer", "route-source")
            lineLayer.setProperties(
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineColor(requireContext().getColor(R.color.black))
            )
            style.addLayer(lineLayer)

            val glowRouteSource = GeoJsonSource("glow-route-source")
            style.addSource(glowRouteSource)

            val glowLineLayer = LineLayer("glow-route-layer", "glow-route-source")
            glowLineLayer.setProperties(
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineColor(requireContext().getColor(R.color.grey))
            )
            style.addLayer(glowLineLayer)

            val original = BitmapFactory.decodeResource(resources, R.drawable.location)
            val scaled = original.scale(50, 50)
            style.addImage(
                "marker-icon",
                scaled
            )

            val carBitmap = BitmapFactory.decodeResource(resources, R.drawable.car_top)
            val scaledCar = carBitmap.scale(140, 140)
            style.addImage("car-icon", scaledCar)


            val geoJsonSource =
                GeoJsonSource("drivers-source", FeatureCollection.fromFeatures(arrayOf()))
            style.addSource(geoJsonSource)

            // when calling with apply they are not applied to properties here, it should be called inside setProperties
            val symbolLayer = SymbolLayer("drivers-layer", "drivers-source").apply {
                iconImage("marker-icon") // Add your car drawable as style image
                iconRotate(Expression.get("bearing")) // rotate symbol based on property
                iconAllowOverlap(true)
                iconIgnorePlacement(true)
            }

            val carsSymbolLayer = SymbolLayer("drivers-layer", "drivers-source")
            carsSymbolLayer.setProperties(
                iconImage("car-icon"),
                iconRotate(Expression.get("bearing")),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
                iconRotationAlignment(ICON_ROTATION_ALIGNMENT_MAP)
            )
            style.addLayer(carsSymbolLayer)


//            mMap.cameraPosition = CameraPosition.Builder().target(LatLng(0.0, 0.0)).zoom(1.0).build()


//            if (!checkLocationPermission()) {
//                requestLocationPermission()
//            } else {
//                setupLocationProvider()
//            }
            if (!checkPermissions()) {
                requestPermissions()
            } else {
                if (ActivityCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return@setStyle
                }
                setupLocationProvider()
            }
        }

        viewModel.routeResult.observe(viewLifecycleOwner) { routeResult ->
            clearRoute()
            routeResult?.let {
                val coordinates = routeResult.routes[0].geometry.coordinates
                val lineString = LineString.fromLngLats(
                    coordinates.map {
                        Point.fromLngLat(it[0], it[1])
                    }
                )


                val startLatLng = LatLng(
                    viewModel.startLocation!!.lat,
                    viewModel.startLocation!!.lon
                )
                val endLatLng = LatLng(
                    viewModel.endLocation!!.lat,
                    viewModel.endLocation!!.lon
                )

                mMap.getStyle { style ->
                    val source = style.getSourceAs<GeoJsonSource>("route-source") ?: return@getStyle
                    source.setGeoJson(lineString)

                    val glowSource =
                        style.getSourceAs<GeoJsonSource>("glow-route-source") ?: return@getStyle

//                    glowLineAnimator = ValueAnimator.ofInt(0, coordinates.size - 1).apply {
//                        duration = 4000L
//                        repeatCount = ValueAnimator.INFINITE
//                        interpolator = LinearInterpolator()
//
//                        addUpdateListener { animation ->
//                            val index = animation.animatedValue as Int
//                            val windowSize = 10
//                            val end = minOf(index + windowSize, coordinates.size)
//                            val segment = coordinates.subList(index, end)
//
//                            val glowLineString = LineString.fromLngLats(
//                                segment.map {
//                                    Point.fromLngLat(it[0], it[1])
//                                }
//                            )
//
//                            glowSource.setGeoJson(glowLineString)
//                        }
//                    }
//                    glowLineAnimator?.start()
                    // precompute this once outside the animator, not inside addUpdateListener
                    val segmentDistances = mutableListOf<Double>()
                    var totalRouteLength = 0.0
                    for (i in 1 until coordinates.size) {
                        val result = FloatArray(1)
                        android.location.Location.distanceBetween(
                            coordinates[i-1][1], coordinates[i-1][0],
                            coordinates[i][1], coordinates[i][0],
                            result
                        )
                        segmentDistances.add(result[0].toDouble())
                        totalRouteLength += result[0]
                    }

                    val glowLengthMeters = 300.0

                    glowLineAnimator = ValueAnimator.ofFloat(0f, totalRouteLength.toFloat()).apply {
                        duration = 4000L
                        repeatCount = ValueAnimator.INFINITE
                        interpolator = LinearInterpolator()

                        addUpdateListener { animation ->
                            val headDistance = animation.animatedValue as Float

                            // find the interpolated point at a given distance along the route
                            fun pointAtDistance(targetDist: Double): List<Double> {
                                var accumulated = 0.0
                                for (i in segmentDistances.indices) {
                                    val segLen = segmentDistances[i]
                                    if (accumulated + segLen >= targetDist) {
                                        val t = (targetDist - accumulated) / segLen
                                        val lon = coordinates[i][0] + t * (coordinates[i+1][0] - coordinates[i][0])
                                        val lat = coordinates[i][1] + t * (coordinates[i+1][1] - coordinates[i][1])
                                        return listOf(lon, lat)
                                    }
                                    accumulated += segLen
                                }
                                return coordinates.last()
                            }

                            val tailDistance = (headDistance - glowLengthMeters).coerceAtLeast(0.0)

                            // collect all route points between tail and head, plus interpolated endpoints
                            val segment = mutableListOf<List<Double>>()
                            segment.add(pointAtDistance(tailDistance))

                            var accumulated = 0.0
                            for (i in segmentDistances.indices) {
                                val segStart = accumulated
                                val segEnd = accumulated + segmentDistances[i]

                                if (segEnd > tailDistance && segStart < headDistance) {
                                    // this segment falls within our window, include its end point if before head
                                    if (segEnd < headDistance) {
                                        segment.add(coordinates[i + 1])
                                    }
                                }
                                accumulated += segmentDistances[i]
                                if (accumulated >= headDistance) break
                            }

                            segment.add(pointAtDistance(headDistance.toDouble()))

                            val glowLineString = LineString.fromLngLats(
                                segment.map { Point.fromLngLat(it[0], it[1]) }
                            )
                            glowSource.setGeoJson(glowLineString)
                        }
                    }
                    glowLineAnimator?.start()

                    val originBitmap = MapUtils.createOriginSymbol(
                        requireContext(),
                        (routeResult.routes[0].duration / 60).toInt(),
                        viewModel.startLocation!!.display_place
                    )
                    val destinationBitmap = MapUtils.createDestinationSymbol(
                        requireContext(),
                        viewModel.endLocation!!.display_place
                    )

                    style.addImage("origin-marker", originBitmap)
                    style.addImage("destination-marker", destinationBitmap)

                    if (pickupSymbol == null) {
                        pickupSymbol = symbolManager.create(
                            SymbolOptions()
                                .withLatLng(startLatLng)
                                .withIconImage("origin-marker")
                                .withTextSize(10f)
                        )

                    } else {
                        pickupSymbol!!.latLng = startLatLng
                        symbolManager.update(pickupSymbol)
                    }


                    if (destinationSymbol == null) {
                        destinationSymbol = symbolManager.create(
                            SymbolOptions()
                                .withLatLng(endLatLng)
                                .withIconImage("destination-marker")
                                .withTextSize(10f)
                        )

                    } else {
                        destinationSymbol!!.latLng = endLatLng
                        symbolManager.update(destinationSymbol)
                    }

                    val bounds = LatLngBounds.Builder().apply {
                        coordinates.forEach {
                            include(LatLng(it[1], it[0]))
                        }
                    }.build()
                    mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100))
                    mMap.animateCamera(CameraUpdateFactory.zoomBy(-2.0))
                }


            }
        }

    }

    private fun clearRoute() {
        glowLineAnimator?.cancel()
        glowLineAnimator = null
        destinationSymbol?.let { symbolManager.delete(it) }
        destinationSymbol = null
        currentSymbol?.let { symbolManager.delete(it) }
        currentSymbol = null
        pickupSymbol?.let { symbolManager.delete(it) }
        pickupSymbol = null

        mMap.getStyle { style ->
            style.getSourceAs<GeoJsonSource>("route-source")
                ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
            style.getSourceAs<GeoJsonSource>("glow-route-source")
                ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
        }
    }

    fun stopLocationCallback() {
        locationCallback?.let {
            fusedLocationProviderClient.removeLocationUpdates(it)
        }
        locationCallback = null
    }

    fun setOnlineDrivers(lat: Double, lon: Double) {
        viewModel.setDriverListeners(lat, lon)

        viewModel.driverSymbolLoop {
            activity?.runOnUiThread {
                mMap.getStyle { style ->
                    val source =
                        style.getSourceAs<GeoJsonSource>("drivers-source") ?: return@getStyle

                    val featureArray: MutableList<Feature> = ArrayList<Feature>()

                    viewModel.onlineDrivers.forEach { (_, driverState) ->
                        val properties = JsonObject()
                        properties.addProperty("bearing", driverState.bearing)
                        featureArray.add(
                            Feature.fromGeometry(
                                Point.fromLngLat(
                                    driverState.currentPosition.longitude,
                                    driverState.currentPosition.latitude
                                ),
                                properties
                            )
                        )
                    }

//                    val features = viewModel.onlineDrivers.values.map { driverState ->
//                        val properties = JsonObject()
//                        properties.addProperty("bearing", driverState.bearing)
//                        Feature.fromGeometry(
//                            Point.fromLngLat(
//                                driverState.currentPosition.longitude,
//                                driverState.currentPosition.latitude
//                            ),
//                            properties
//                        )
//                    }

//                    val featureCollection = FeatureCollection.fromFeatures(features)
//                    source.setGeoJson(featureCollection)
//                    Log.d("MapDebug", "Updating source with ${featureArray.size} drivers")
                    source.setGeoJson(FeatureCollection.fromFeatures(featureArray))
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        binding.mapView.onStart()
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
    }

    override fun onPause() {
        binding.mapView.onPause()
        super.onPause()
    }

    override fun onStop() {
//        stopLocationCallback()
        binding.mapView.onStop()
        super.onStop()
    }

    override fun onLowMemory() {
        binding.mapView.onLowMemory()
        super.onLowMemory()
    }

    override fun onDestroy() {
//        stopLocationCallback()
        binding.mapView.onDestroy()
        glowLineAnimator?.cancel()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        binding.mapView.onSaveInstanceState(outState)
        super.onSaveInstanceState(outState)
    }
}