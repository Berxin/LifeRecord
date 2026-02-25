package com.liferecord.app.ui.network

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.liferecord.app.data.local.PermissionRepository
import com.liferecord.app.data.local.RecordRepository
import com.liferecord.app.data.model.NetworkUser
import com.liferecord.app.network.NetworkService
import kotlinx.coroutines.launch

class NetworkViewModel(application: Application) : AndroidViewModel(application) {
    
    private val recordRepository = RecordRepository(application)
    private val permissionRepository = PermissionRepository(application)
    private val networkService = NetworkService(application, recordRepository, permissionRepository)
    
    private val _discoveredUsers = MutableLiveData<List<NetworkUser>>()
    val discoveredUsers: LiveData<List<NetworkUser>> = _discoveredUsers
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _localIpAddress = MutableLiveData<String>()
    val localIpAddress: LiveData<String> = _localIpAddress
    
    private val _accessRequestResult = MutableLiveData<Boolean>()
    val accessRequestResult: LiveData<Boolean> = _accessRequestResult
    
    init {
        _localIpAddress.value = networkService.getLocalIpAddress() ?: "Unknown"
    }
    
    fun discoverUsers() {
        viewModelScope.launch {
            _isLoading.value = true
            val users = networkService.discoverUsers()
            _discoveredUsers.value = users
            _isLoading.value = false
        }
    }
    
    fun requestAccess(user: NetworkUser, myName: String) {
        viewModelScope.launch {
            val success = networkService.requestAccess(user, myName)
            _accessRequestResult.value = success
        }
    }
    
    fun viewSharedRecords(user: NetworkUser) {
        // Navigate to shared records screen with user info
        // This will be handled in the Activity
    }
}
