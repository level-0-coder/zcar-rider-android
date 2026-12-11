package com.example.zcarrider.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.zcarrider.dto.AutoCompleteItem
import com.example.zcarrider.utils.Constants
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@Entity(tableName = Constants.AUTOCOMPLETE_CACHE_TABLENAME)
@TypeConverters(AutoCompleteQueryConvertors::class)
data class AutoCompleteQuery(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val searchQuery: String,
    val response: List<AutoCompleteItem>
)

class AutoCompleteQueryConvertors {
    private val gson = Gson()
    @TypeConverter
    fun fromAutoCompleteItem(value: List<AutoCompleteItem>): String {
        return gson.toJson(value)
    }
    @TypeConverter
    fun toAutoCompleteItem(value: String): List<AutoCompleteItem> {
        val typetoken = object: TypeToken<List<AutoCompleteItem>>(){}.type
        return gson.fromJson(value, typetoken)
    }
}