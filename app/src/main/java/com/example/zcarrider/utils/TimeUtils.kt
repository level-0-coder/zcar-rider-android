package com.example.zcarrider.utils

import android.os.Build
import java.time.Instant
import java.time.Period
import java.time.ZoneId

object TimeUtils {

    fun getYears(start: Long, end: Long): Double{
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val startDate = Instant.ofEpochMilli(start)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()

            val endDate = Instant.ofEpochMilli(end)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()

            val period = Period.between(startDate, endDate)
            return period.years + (period.months / 12.0)
        }
        else{
            return getYearsOld(start, end)
        }
    }

    fun getYearsOld(start: Long, end: Long): Double{
        return (end - start) / (1000.0 * 60 * 60 * 24 * 365.2425)
    }
}