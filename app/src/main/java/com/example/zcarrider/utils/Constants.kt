package com.example.zcarrider.utils

object Constants {

    val MIN_PICKUP_DIST = 100 // in meters
    val BOOKED_DRIVER_LOCATION_REF = "bookedDrivers"
    val RIDER_NOTIFICATION_CHANNEL_ID = "DetailsListenerChannel"
    val MESSAGING_REF = "messaging"
//    val LOCATION_IQ_ACCESS_TOKEN = "pk.e6543b5009a24b103072d5dd8c133249"
    val LOCATION_IQ_ACCESS_TOKEN = "pk.09985678fdd3f80ead9355584ef9dd53"

    val LOCATION_IQ_STYLE_URL = "https://tiles.locationiq.com/v3/streets/vector.json?key=${LOCATION_IQ_ACCESS_TOKEN}"

    val MAP_TILER_STYLE_URL = "https://api.maptiler.com/maps/topo-v4/style.json?key=RTfXf23vyTR6lFLxgkGO"
    val PROFILE_IMAGE_BUCKET = "DriverProfiles"
    val AUTH_PROVIDER = AuthProvider.SUPABASE

    val SUPABASE_KEY = "sb_publishable_YoG-CILhcR6N44snkd1G9A_ISzzks2c"
    val SUPABASE_URL = "https://nkrnldndngihdlemnnvo.supabase.co"
    val NOTIFICATION_CHANNEL_ID = "QWERTY"
    val NOTIFICATION_BODY = "body"
    val NOTIFICATION_TITLE = "title"

    val LOCATIONIQ_BASEURL = "https://us1.locationiq.com/v1/"
    val LOCATIONIQ_BASEURL_AUTOCOMPLETE = "https://api.locationiq.com/v1/"

    val MIN_CITY_RADIUS = 100_000
    const val DRIVER_UPDATE_RATE_MILLIS = 3000.0
    const val DRIVER_UPDATE_MIN_DIST = 10.0
    val ROTATION_PORTION = 0.3f
    const val TOKEN_REF = "Tokens"
    const val DRIVER_INFO_REF = "DriverInfo"
    const val RIDER_INFO_REF = "RiderInfo"

    const val OTP_TIMEOUT_SECONDS = 60L

    const val PROFILE_STORAGE_REF = "DriverProfileImages"

    const val ONLINE_DRIVER_LOCATIONS_REF = "OnlineDrivers"
    const val ONLINE_RIDER_LOCATIONS_REF = "OnlineRiders"

    // local
    const val BOOKMARK_TABLENAME = "location_bookmark"
    const val AUTOCOMPLETE_CACHE_TABLENAME = "autocomplete_cache"
    const val LOCATION_DB_NAME = "locations_database"

    const val CURRENT_LOCATION_TEXT = "Current Location"
}
