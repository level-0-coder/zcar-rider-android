package com.example.zcarrider.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.zcarrider.utils.Constants

@Dao
interface SavedLocationDao {

    @Insert
    suspend fun insert(locationItem: SavedLocation)

    @Delete
    suspend fun delete(locationItem: SavedLocation)

    @Query("SELECT * FROM ${Constants.BOOKMARK_TABLENAME} ORDER BY title ASC")
    suspend fun getBookmarks(): List<SavedLocation>
}