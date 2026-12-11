package com.example.zcarrider.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.zcarrider.utils.Constants

@Database(
    entities = [AutoCompleteQuery::class, SavedLocation::class],
    version = 1,
    exportSchema = false
)
abstract class LocationDatabase : RoomDatabase() {

    abstract fun getAutocompleteDao(): AutoCompleteDao
    abstract fun getSavedLocationDao(): SavedLocationDao
    companion object {
        private var INSTANCE: LocationDatabase? = null

        fun getInstance(context: Context): LocationDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context,
                    LocationDatabase::class.java,
                    Constants.LOCATION_DB_NAME
                ).build()
                INSTANCE = instance
                return instance
            }
        }
    }
}