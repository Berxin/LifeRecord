package com.liferecord.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.liferecord.app.data.model.LifeRecord
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Date

class RecordRepository(private val context: Context) {
    
    private val gson = Gson()
    private val recordsFile: File by lazy {
        File(context.filesDir, "records.json")
    }
    private val imagesDir: File by lazy {
        File(context.filesDir, "images").apply { mkdirs() }
    }
    
    suspend fun getAllRecords(): List<LifeRecord> = withContext(Dispatchers.IO) {
        if (!recordsFile.exists()) {
            emptyList()
        } else {
            try {
                val json = recordsFile.readText()
                val type = object : TypeToken<List<LifeRecord>>() {}.type
                gson.fromJson(json, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
    
    suspend fun getRecordById(id: String): LifeRecord? = withContext(Dispatchers.IO) {
        getAllRecords().find { it.id == id }
    }
    
    suspend fun saveRecord(record: LifeRecord): Boolean = withContext(Dispatchers.IO) {
        try {
            val records = getAllRecords().toMutableList()
            val existingIndex = records.indexOfFirst { it.id == record.id }
            if (existingIndex >= 0) {
                records[existingIndex] = record
            } else {
                records.add(0, record)
            }
            val json = gson.toJson(records)
            recordsFile.writeText(json)
            true
        } catch (e: Exception) {
            false
        }
    }
    
    suspend fun deleteRecord(id: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val records = getAllRecords().toMutableList()
            val record = records.find { it.id == id }
            if (record != null) {
                records.remove(record)
                val json = gson.toJson(records)
                recordsFile.writeText(json)
                // Delete associated image
                File(record.imagePath).delete()
            }
            true
        } catch (e: Exception) {
            false
        }
    }
    
    fun saveImage(bitmap: Bitmap, recordId: String): String {
        val imageFile = File(imagesDir, "$recordId.jpg")
        FileOutputStream(imageFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return imageFile.absolutePath
    }
    
    fun saveImageFromFile(sourcePath: String, recordId: String): String {
        val imageFile = File(imagesDir, "$recordId.jpg")
        File(sourcePath).copyTo(imageFile, overwrite = true)
        return imageFile.absolutePath
    }
    
    fun getImagePath(recordId: String): String {
        return File(imagesDir, "$recordId.jpg").absolutePath
    }
    
    suspend fun searchRecords(query: String): List<LifeRecord> = withContext(Dispatchers.IO) {
        getAllRecords().filter { 
            it.description.contains(query, ignoreCase = true) ||
            it.tags.any { tag -> tag.contains(query, ignoreCase = true) }
        }
    }
}
