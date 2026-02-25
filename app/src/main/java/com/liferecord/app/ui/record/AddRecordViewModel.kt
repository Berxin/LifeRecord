package com.liferecord.app.ui.record

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.liferecord.app.data.local.RecordRepository
import com.liferecord.app.data.model.LifeRecord
import kotlinx.coroutines.launch

class AddRecordViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = RecordRepository(application)
    
    private val _saveResult = MutableLiveData<Boolean>()
    val saveResult: LiveData<Boolean> = _saveResult
    
    fun saveImage(bitmap: Bitmap, recordId: String): String {
        return repository.saveImage(bitmap, recordId)
    }
    
    fun saveRecord(record: LifeRecord) {
        viewModelScope.launch {
            val success = repository.saveRecord(record)
            _saveResult.value = success
        }
    }
}
