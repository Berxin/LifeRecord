package com.liferecord.app.ui.record

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.liferecord.app.data.local.RecordRepository
import com.liferecord.app.data.model.LifeRecord
import kotlinx.coroutines.launch

class RecordDetailViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = RecordRepository(application)
    
    private val _record = MutableLiveData<LifeRecord?>()
    val record: LiveData<LifeRecord?> = _record
    
    fun loadRecord(id: String) {
        viewModelScope.launch {
            _record.value = repository.getRecordById(id)
        }
    }
}
