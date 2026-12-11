package com.example.zcarrider.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.zcarrider.dto.AutoCompleteItem
import com.example.zcarrider.utils.Constants
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type

@Entity(Constants.BOOKMARK_TABLENAME)
@TypeConverters(SavedLocationConvertors::class)
data class SavedLocation(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val location: AutoCompleteItem
)


class SavedLocationConvertors {
    private val gson = Gson()

    @TypeConverter
    fun fromAutoCompleteItem(value: AutoCompleteItem): String {
        return gson.toJson(value)
    }

    @TypeConverter
    fun toAutoCompleteItem(value: String): AutoCompleteItem {
        val typetoken = object : TypeToken<AutoCompleteItem>() {}.type
        return gson.fromJson(value, typetoken)
    }
}