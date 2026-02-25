package com.liferecord.app.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.liferecord.app.LifeRecordApp
import com.liferecord.app.data.local.PermissionRepository
import com.liferecord.app.data.local.RecordRepository
import com.liferecord.app.data.model.AccessPermission
import com.liferecord.app.data.model.AccessRequest
import com.liferecord.app.data.model.AccessStatus
import com.liferecord.app.data.model.LifeRecord
import com.liferecord.app.network.NetworkService
import com.liferecord.app.utils.SharedPrefsHelper
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    
    private val recordRepository = RecordRepository(application)
    private val permissionRepository = PermissionRepository(application)
    private val networkService = NetworkService(application, recordRepository, permissionRepository)
    
    private val _records = MutableLiveData<List<LifeRecord>>()
    val records: LiveData<List<LifeRecord>> = _records
    
    private val _accessRequest = MutableLiveData<AccessRequest>()
    val accessRequest: LiveData<AccessRequest> = _accessRequest
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    init {
        startNetworkService()
    }
    
    private fun startNetworkService() {
        networkService.startServer { request ->
            _accessRequest.postValue(request)
        }
        SharedPrefsHelper.setServerRunning(getApplication(), true)
    }
    
    fun loadRecords() {
        viewModelScope.launch {
            _isLoading.value = true
            _records.value = recordRepository.getAllRecords()
            _isLoading.value = false
        }
    }
    
    fun deleteRecord(record: LifeRecord) {
        viewModelScope.launch {
            recordRepository.deleteRecord(record.id)
            loadRecords()
        }
    }
    
    fun checkPendingRequests() {
        viewModelScope.launch {
            val pending = permissionRepository.getPendingRequests()
            pending.firstOrNull()?.let {
                _accessRequest.value = it
            }
        }
    }
    
    fun approveRequest(request: AccessRequest) {
        viewModelScope.launch {
            permissionRepository.updateRequestStatus(request.id, AccessStatus.APPROVED)
            val permission = AccessPermission(
                userId = request.fromUserId,
                userName = request.fromUserName,
                grantedAt = System.currentTimeMillis()
            )
            permissionRepository.grantPermission(permission)
        }
    }
    
    fun rejectRequest(request: AccessRequest) {
        viewModelScope.launch {
            permissionRepository.updateRequestStatus(request.id, AccessStatus.REJECTED)
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        networkService.stopServer()
        SharedPrefsHelper.setServerRunning(getApplication(), false)
    }
}
