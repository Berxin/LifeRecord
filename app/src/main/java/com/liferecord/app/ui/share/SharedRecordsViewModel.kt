package com.liferecord.app.ui.share

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.liferecord.app.data.local.PermissionRepository
import com.liferecord.app.data.local.RecordRepository
import com.liferecord.app.data.model.LifeRecord
import com.liferecord.app.network.NetworkService
import kotlinx.coroutines.launch

class SharedRecordsViewModel(application: Application) : AndroidViewModel(application) {
    
    private val recordRepository = RecordRepository(application)
    private val permissionRepository = PermissionRepository(application)
    private val networkService = NetworkService(application, recordRepository, permissionRepository)
    
    private val _sharedRecords = MutableLiveData<List<LifeRecord>>()
    val sharedRecords: LiveData<List<LifeRecord>> = _sharedRecords
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    fun fetchRecordsFromUser(userIp: String, userPort: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            // Fetch records from remote user
            _isLoading.value = false
        }
    }
}
