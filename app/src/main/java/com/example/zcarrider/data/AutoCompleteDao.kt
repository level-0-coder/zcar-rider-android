package com.example.zcarrider.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query


@Dao
interface AutoCompleteDao {

    @Insert
    suspend fun insert(entry: AutoCompleteQuery)

    @Query("SELECT * FROM autocomplete_cache WHERE searchQuery = :searchQuery")
    suspend fun getQueryMatch(searchQuery: String): List<AutoCompleteQuery>
}