package com.liferecord.app.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.util.Date

@Parcelize
data class LifeRecord(
    val id: String,
    val imagePath: String,
    val description: String,
    val createdAt: Date,
    val updatedAt: Date = createdAt,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val tags: List<String> = emptyList()
) : Parcelable {
    companion object {
        fun generateId(): String = System.currentTimeMillis().toString()
    }
}
