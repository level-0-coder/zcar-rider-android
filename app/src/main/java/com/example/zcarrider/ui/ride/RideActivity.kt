package com.example.zcarrider.ui.ride

import android.Manifest
import android.animation.ValueAnimator
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.registerForActivityResult
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.graphics.scale
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import coil3.load
import com.example.zcarrider.R
import com.example.zcarrider.databinding.ActivityRideBinding
import com.example.zcarrider.utils.Constants
import com.example.zcarrider.utils.MapUtils
import com.google.i18n.phonenumbers.PhoneNumberUtil
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.OnMapReadyCallback
import org.maplibre.android.plugins.annotation.Symbol
import org.maplibre.android.plugins.annotation.SymbolManager
import org.maplibre.android.plugins.annotation.SymbolOptions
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
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import androidx.core.net.toUri
import com.example.zcarrider.ui.home.HomeActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.JsonObject
import kotlinx.coroutines.cancel
import org.maplibre.android.maps.Style
import org.maplibre.geojson.Feature
import kotlin.random.Random

class RideActivity : AppCompatActivity(), OnMapReadyCallback {
    private var currentBounds: LatLngBounds? = null
    private var destBounds: LatLngBounds? = null
    private lateinit var binding: ActivityRideBinding
    private val viewModel: RideViewModel by viewModels()

    val Int.dp: Int
        get() {
            return (this@RideActivity.resources.displayMetrics.density * this).toInt()
        }
    private var currentSymbolTwo: Symbol? = null
    private var destinationSymbolTwo: Symbol? = null
    private var glowLineAnimatorTwo: ValueAnimator? = null
    private var glowLineAnimator: ValueAnimator? = null

    private lateinit var allPermissionsLauncher: ActivityResultLauncher<Array<String>>
    private val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.POST_NOTIFICATIONS
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
        )
    }

    // maplibre mapview
    private lateinit var mMap: MapLibreMap
    private var mMapStyle: Style? = null
    private lateinit var symbolManager: SymbolManager
    private var currentSymbol: Symbol? = null
    private var pickupSymbol: Symbol? = null
    private var destinationSymbol: Symbol? = null
    private val phoneNumberUtil = PhoneNumberUtil.getInstance()
    private lateinit var phonePermissionLauncher: ActivityResultLauncher<String>


    override fun onCreate(savedInstanceState: Bundle?) {
//        MapLibre.getInstance(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRideBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.rideToolbar)

        phonePermissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->

            }

        binding.mapView.getMapAsync(this)
    }

    override fun onMapReady(mapLibreMap: MapLibreMap) {
        mMap = mapLibreMap

        mMap.setStyle(Constants.LOCATION_IQ_STYLE_URL) { style ->
            mMapStyle = style
            symbolManager = SymbolManager(binding.mapView, mMap, style)

            // optional
            symbolManager.iconAllowOverlap = true
            symbolManager.textAllowOverlap = true

            // one
            val routeSource = GeoJsonSource("route-source")
            style.addSource(routeSource)

            val lineLayer = LineLayer("route-layer", "route-source")
            lineLayer.setProperties(
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineColor(this.getColor(R.color.black))
            )
            style.addLayer(lineLayer)

            val glowRouteSource = GeoJsonSource("glow-route-source")
            style.addSource(glowRouteSource)

            val glowLineLayer = LineLayer("glow-route-layer", "glow-route-source")
            glowLineLayer.setProperties(
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineColor(this.getColor(R.color.grey))
            )
            style.addLayer(glowLineLayer)

            // two
            val routeSource2 = GeoJsonSource("route-source-two")
            style.addSource(routeSource2)

            val lineLayer2 = LineLayer("route-layer-two", "route-source-two")
            lineLayer2.setProperties(
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineColor(this.getColor(R.color.black))
            )
            style.addLayer(lineLayer2)

            val glowRouteSource2 = GeoJsonSource("glow-route-source-two")
            style.addSource(glowRouteSource2)

            val glowLineLayer2 = LineLayer("glow-route-layer-two", "glow-route-source-two")
            glowLineLayer2.setProperties(
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineColor(this.getColor(R.color.grey))
            )
            style.addLayer(glowLineLayer2)


            val original = BitmapFactory.decodeResource(resources, R.drawable.location)
            val scaled = original.scale(50, 50)
            style.addImage(
                "marker-icon",
                scaled
            )

            val carBitmap = BitmapFactory.decodeResource(resources, R.drawable.car_top)
            val scaledCar = carBitmap.scale(140, 140)
            style.addImage("car-icon", scaledCar)

            val circleMarkerBitmap =
                BitmapFactory.decodeResource(resources, R.drawable.location_point)
            val scaledCircleMarker = circleMarkerBitmap.scale(25.dp, 25.dp)
            style.addImage("circle-marker-icon", scaledCircleMarker)


            val geoJsonSource =
                GeoJsonSource("drivers-source", FeatureCollection.fromFeatures(arrayOf()))
            style.addSource(geoJsonSource)


            val carsSymbolLayer = SymbolLayer("drivers-layer", "drivers-source")
            carsSymbolLayer.setProperties(
                iconImage("car-icon"),
                iconRotate(Expression.get("bearing")),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
                iconRotationAlignment(ICON_ROTATION_ALIGNMENT_MAP)
            )
            style.addLayer(carsSymbolLayer)

            viewModel.observeDriverLocation(this)
            viewModel.getCustomerRoute()
            startDriverAnimationLoop()

            viewModel.customerRouteResult.observe(this) { routeResult ->
                if (!::symbolManager.isInitialized || !::mMap.isInitialized) return@observe
                clearRouteOne()
                routeResult?.let {
                    val coordinates = routeResult.routes[0].geometry.coordinates
                    val lineString = LineString.fromLngLats(
                        coordinates.map {
                            Point.fromLngLat(it[0], it[1])
                        }
                    )

                    binding.routeBound.visibility = View.VISIBLE

                    val startLatLng = LatLng(
                        viewModel.pickupLocation!!.lat,
                        viewModel.pickupLocation!!.lon
                    )
                    val endLatLng = LatLng(
                        viewModel.dropLocation!!.lat,
                        viewModel.dropLocation!!.lon
                    )

                    mMap.getStyle { style ->
                        val source =
                            style.getSourceAs<GeoJsonSource>("route-source") ?: return@getStyle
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
                                coordinates[i - 1][1], coordinates[i - 1][0],
                                coordinates[i][1], coordinates[i][0],
                                result
                            )
                            segmentDistances.add(result[0].toDouble())
                            totalRouteLength += result[0]
                        }

                        val glowLengthMeters = 300.0

                        glowLineAnimator =
                            ValueAnimator.ofFloat(0f, totalRouteLength.toFloat()).apply {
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
                                                val lon =
                                                    coordinates[i][0] + t * (coordinates[i + 1][0] - coordinates[i][0])
                                                val lat =
                                                    coordinates[i][1] + t * (coordinates[i + 1][1] - coordinates[i][1])
                                                return listOf(lon, lat)
                                            }
                                            accumulated += segLen
                                        }
                                        return coordinates.last()
                                    }

                                    val tailDistance =
                                        (headDistance - glowLengthMeters).coerceAtLeast(0.0)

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


//                    val originBitmap = MapUtils.createOriginSymbol(
//                        requireContext(),
//                        (routeResult.routes[0].duration / 60).toInt(),
//                        viewModel.pickupLocation!!.display_place
//                    )
                        val destinationBitmap = MapUtils.createOriginSymbol(
                            this,
                            (routeResult.routes[0].duration / 60).toInt(),
                            viewModel.dropLocation!!.display_place
                        )

//                    style.addImage("origin-marker", originBitmap)
                        style.addImage("destination-marker", destinationBitmap)

//                    if (pickupSymbol == null) {
//                        pickupSymbol = symbolManager.create(
//                            SymbolOptions()
//                                .withLatLng(startLatLng)
//                                .withIconImage("origin-marker")
//                                .withTextSize(10f)
//                        )
//
//                    } else {
//                        pickupSymbol!!.latLng = startLatLng
//                        symbolManager.update(pickupSymbol)
//                    }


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

                        destBounds = LatLngBounds.Builder().apply {
                            coordinates.forEach {
                                include(LatLng(it[1], it[0]))
                            }
                        }.build()
//                    mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100))
                        setBounds()
                    }


                }
            }

            viewModel.currentToPickupRouteResult.observe(this) { routeResult ->
                if (!::symbolManager.isInitialized || !::mMap.isInitialized) return@observe
                clearRouteTwo()
                routeResult?.let {
                    val coordinates = routeResult.routes[0].geometry.coordinates
                    val lineString = LineString.fromLngLats(
                        coordinates.map {
                            Point.fromLngLat(it[0], it[1])
                        }
                    )


//                val startLatLng = LatLng(
//                    viewModel.driverLocation!!.latitude,
//                    viewModel.driverLocation!!.longitude
//                )
                    val endLatLng = LatLng(
                        viewModel.pickupLocation!!.lat,
                        viewModel.pickupLocation!!.lon
                    )

                    mMap.getStyle { style ->
                        val source =
                            style.getSourceAs<GeoJsonSource>("route-source-two") ?: return@getStyle
                        source.setGeoJson(lineString)

                        val glowSource =
                            style.getSourceAs<GeoJsonSource>("glow-route-source-two")
                                ?: return@getStyle

//                    glowLineAnimatorTwo = ValueAnimator.ofInt(0, coordinates.size - 1).apply {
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
//                    glowLineAnimatorTwo?.start()

                        // precompute this once outside the animator, not inside addUpdateListener
                        val segmentDistances = mutableListOf<Double>()
                        var totalRouteLength = 0.0
                        for (i in 1 until coordinates.size) {
                            val result = FloatArray(1)
                            android.location.Location.distanceBetween(
                                coordinates[i - 1][1], coordinates[i - 1][0],
                                coordinates[i][1], coordinates[i][0],
                                result
                            )
                            segmentDistances.add(result[0].toDouble())
                            totalRouteLength += result[0]
                        }

                        val glowLengthMeters = 300.0

                        glowLineAnimatorTwo =
                            ValueAnimator.ofFloat(0f, totalRouteLength.toFloat()).apply {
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
                                                val lon =
                                                    coordinates[i][0] + t * (coordinates[i + 1][0] - coordinates[i][0])
                                                val lat =
                                                    coordinates[i][1] + t * (coordinates[i + 1][1] - coordinates[i][1])
                                                return listOf(lon, lat)
                                            }
                                            accumulated += segLen
                                        }
                                        return coordinates.last()
                                    }

                                    val tailDistance =
                                        (headDistance - glowLengthMeters).coerceAtLeast(0.0)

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
                        glowLineAnimatorTwo?.start()


                        val pickupPointBitmap = MapUtils.createOriginSymbol(
                            this,
                            (routeResult.routes[0].duration / 60).toInt(),
                            viewModel.pickupLocation!!.display_place
                        )

                        style.addImage("destination-marker-two", pickupPointBitmap)

//                    if (currentSymbolTwo == null) {
//                        currentSymbolTwo = symbolManager.create(
//                            SymbolOptions()
//                                .withLatLng(startLatLng)
//                                .withIconImage("circle-marker-icon")
//                        )
//                    } else {
//                        currentSymbolTwo!!.latLng = startLatLng
//                        symbolManager.update(currentSymbolTwo)
//                    }


                        if (destinationSymbolTwo == null) {
                            destinationSymbolTwo = symbolManager.create(
                                SymbolOptions()
                                    .withLatLng(endLatLng)
                                    .withIconImage("destination-marker-two")
                            )
                        } else {
                            destinationSymbolTwo!!.latLng = endLatLng
                            symbolManager.update(destinationSymbolTwo)
                        }

                        currentBounds = LatLngBounds.Builder().apply {
                            coordinates.forEach {
                                include(LatLng(it[1], it[0]))
                            }
                        }.build()
//                    mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100))

                        if (viewModel.firstTimeZoom) {
                            setBounds()
                            viewModel.firstTimeZoom = false
                        }
                    }


                }
            }

            Log.d("mapride", "onMapReady: ${viewModel.currentDriverInfo?.firstName}")
            viewModel.currentDriverInfo?.let { driverInfo ->
                val name = driverInfo.firstName + " " + driverInfo.lastName
                binding.name.text = name
                val phoneNumberProto = phoneNumberUtil.parse(driverInfo.phoneNumber, "ZZ")
                binding.phone.text = phoneNumberUtil.format(
                    phoneNumberProto,
                    PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL
                )
                val rating = "Rating: " + driverInfo.rating
                binding.rating.text = rating

                driverInfo.profileUrl?.let { url ->
                    binding.profile.load(url)
                }
                binding.call.setOnClickListener {
                    if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                        val intent = Intent(Intent.ACTION_CALL).apply {
                            data = "tel:${driverInfo.phoneNumber}".toUri()
                        }
                        startActivity(intent)
                    } else {
                        phonePermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                    }
                }
            }

            binding.routeBound.setOnClickListener {
                setBounds()
            }

            binding.currentPin.setOnClickListener {
                if (!::symbolManager.isInitialized || !::mMap.isInitialized) return@setOnClickListener
                val currentLocationInstance = viewModel.driverLocation.value
                currentLocationInstance?.let {
                    val currentLatLng =
                        LatLng(
                            currentLocationInstance.currentPosition.latitude,
                            currentLocationInstance.currentPosition.longitude
                        )
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 17.0))
                }
            }
        }
    }

    private fun setBounds() {
        val currentBoundsInstance = currentBounds
        val destBoundsInstance = destBounds
        val fullBounds = LatLngBounds.Builder()

        if (destBoundsInstance != null) {
            fullBounds.apply {
                include(destBoundsInstance.northEast)
                include(destBoundsInstance.southWest)
            }
        }
        if (currentBoundsInstance != null) {
            fullBounds.apply {
                include(currentBoundsInstance.northEast)
                include(currentBoundsInstance.southWest)
            }
        }
        val bottomPadding = binding.driverInfoPanel.height
        mMap.animateCamera(
            CameraUpdateFactory.newLatLngBounds(
                fullBounds.build(),
                paddingBottom = bottomPadding,
                paddingTop = 100,
                paddingLeft = 100,
                paddingRight = 100
            )
        )
    }


    private fun clearRouteOne() {
        binding.routeBound.visibility = View.GONE
        destBounds = null

        glowLineAnimator?.cancel()
        glowLineAnimator = null

        destinationSymbol?.let { symbolManager.delete(it) }
        destinationSymbol = null

//        mMap.getStyle { style ->
//            style.getSourceAs<GeoJsonSource>("route-source")
//                ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
//            style.getSourceAs<GeoJsonSource>("glow-route-source")
//                ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
//        }


//        mMap.getStyle { style ->
        mMapStyle?.getSourceAs<GeoJsonSource>("route-source")
            ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
        mMapStyle?.getSourceAs<GeoJsonSource>("glow-route-source")
            ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
//        }
    }

    private fun clearRouteTwo() {
        currentBounds = null

        glowLineAnimatorTwo?.cancel()
        glowLineAnimatorTwo = null

        destinationSymbolTwo?.let { symbolManager.delete(it) }
        destinationSymbolTwo = null
        currentSymbolTwo?.let { symbolManager.delete(it) }
        currentSymbolTwo = null

//        mMap.getStyle { style ->
//            style.getSourceAs<GeoJsonSource>("route-source-two")
//                ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
//            style.getSourceAs<GeoJsonSource>("glow-route-source-two")
//                ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
//        }


        mMapStyle?.getSourceAs<GeoJsonSource>("route-source-two")
            ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
        mMapStyle?.getSourceAs<GeoJsonSource>("glow-route-source-two")
            ?.setGeoJson(FeatureCollection.fromFeatures(arrayOf()))
    }


    private var driverSymbol: Symbol? = null
    private var driverAnimator: ValueAnimator? = null

    // call this after map is ready, inside onMapReady after style is set
    private fun startDriverAnimationLoop() {
        driverAnimator?.cancel()
        driverAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 50L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()

            addUpdateListener {
                val state = viewModel.driverLocation.value ?: return@addUpdateListener

                val currentTime = System.currentTimeMillis()
                val elapsed = currentTime - state.startTime
                var t = elapsed.toDouble() / Constants.DRIVER_UPDATE_RATE_MILLIS
                t = t.coerceIn(0.0, 1.0)

                val tempStart = Location("temp").apply {
                    latitude = state.currentPosition.latitude
                    longitude = state.currentPosition.longitude
                }
                val tempTarget = Location("temp").apply {
                    latitude = state.targetPosition.latitude
                    longitude = state.targetPosition.longitude
                }
                val targetBearing = tempStart.bearingTo(tempTarget).toDouble()

                if (t < Constants.ROTATION_PORTION) {
                    val angleT = t / Constants.ROTATION_PORTION
                    state.bearing = lerpAngle(state.initialBearing, targetBearing, angleT)
                } else {
                    val distanceT = (t - Constants.ROTATION_PORTION).toFloat()
                    val newLat = lerp(
                        state.currentPosition.latitude,
                        state.targetPosition.latitude,
                        distanceT
                    )
                    val newLng = lerp(
                        state.currentPosition.longitude,
                        state.targetPosition.longitude,
                        distanceT
                    )
                    state.currentPosition = LatLng(newLat, newLng)
                }

                // update the symbol on map
                mMap.getStyle { style ->
                    val source =
                        style.getSourceAs<GeoJsonSource>("drivers-source") ?: return@getStyle
                    val properties = JsonObject()
                    properties.addProperty("bearing", state.bearing)
                    val feature = Feature.fromGeometry(
                        Point.fromLngLat(
                            state.currentPosition.longitude,
                            state.currentPosition.latitude
                        ),
                        properties
                    )
                    source.setGeoJson(FeatureCollection.fromFeatures(listOf(feature)))

                    // once destination is reached
                    if(viewModel.reachedPickup && !viewModel.reachedDrop && state.currentPosition.distanceTo(LatLng(viewModel.dropLocation!!.lat, viewModel.dropLocation!!.lon)) < Constants.MIN_PICKUP_DIST){
                        // reached destination
                        Log.d("driver", "observeDriverLocation: reached drop location")
                        viewModel.reachedDrop = true
                        viewModel.currentToPickupRouteResult.value = null
                        viewModel.customerRouteResult.value = null

                        // show notification
                        val name = "${viewModel.currentDriverInfo!!.firstName} ${viewModel.currentDriverInfo?.lastName}"
                        val notification = NotificationCompat.Builder(this@RideActivity,Constants.RIDER_NOTIFICATION_CHANNEL_ID)
                            .setContentTitle("$name has arrived at ${viewModel.dropLocation?.display_place}")
                            .setSmallIcon(R.drawable.cart)
                            .setLargeIcon(
                                BitmapFactory.decodeResource(
                                    resources,
                                    R.drawable.car
                                )
                            )
                            .build()

                        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                        notificationManager.notify(Random.nextInt(), notification)

                        MaterialAlertDialogBuilder(this@RideActivity)
                            .setTitle("$name has reached the drop location")
                            .setMessage("Thank you for using ZCAR")
                            .setPositiveButton("Ok"){ dialog, _ ->
                                startActivity(Intent(this@RideActivity, HomeActivity::class.java))
                                cancel()
                                finish()
                            }
                            .show()
                    }
                }
            }
        }
        driverAnimator?.start()
    }

    private fun lerp(start: Double, end: Double, fraction: Float): Double {
        return start + (end - start) * fraction
    }

    private fun lerpAngle(start: Double, end: Double, fraction: Double): Double {
        val delta = (end - start + 540) % 360 - 180
        return (start + delta * fraction + 360) % 360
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
        driverAnimator?.cancel()
        clearRouteOne()
        clearRouteTwo()
        binding.mapView.onDestroy()
        glowLineAnimator?.cancel()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        binding.mapView.onSaveInstanceState(outState)
        super.onSaveInstanceState(outState)
    }
}