package com.liferecord.app.data.local

import android.content.Context
import com.liferecord.app.data.model.AccessPermission
import com.liferecord.app.data.model.AccessRequest
import com.liferecord.app.data.model.AccessStatus
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class PermissionRepository(private val context: Context) {
    
    private val gson = Gson()
    private val permissionsFile: File by lazy {
        File(context.filesDir, "permissions.json")
    }
    private val requestsFile: File by lazy {
        File(context.filesDir, "access_requests.json")
    }
    
    // Permission management
    suspend fun getGrantedPermissions(): List<AccessPermission> = withContext(Dispatchers.IO) {
        if (!permissionsFile.exists()) {
            emptyList()
        } else {
            try {
                val json = permissionsFile.readText()
                val type = object : TypeToken<List<AccessPermission>>() {}.type
                gson.fromJson(json, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
    
    suspend fun grantPermission(permission: AccessPermission): Boolean = withContext(Dispatchers.IO) {
        try {
            val permissions = getGrantedPermissions().toMutableList()
            val existing = permissions.find { it.userId == permission.userId }
            if (existing != null) {
                existing.isActive = true
                existing.grantedAt = permission.grantedAt
            } else {
                permissions.add(permission)
            }
            permissionsFile.writeText(gson.toJson(permissions))
            true
        } catch (e: Exception) {
            false
        }
    }
    
    suspend fun revokePermission(userId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val permissions = getGrantedPermissions().toMutableList()
            val permission = permissions.find { it.userId == userId }
            if (permission != null) {
                permission.isActive = false
            }
            permissionsFile.writeText(gson.toJson(permissions))
            true
        } catch (e: Exception) {
            false
        }
    }
    
    suspend fun hasPermission(userId: String): Boolean = withContext(Dispatchers.IO) {
        getGrantedPermissions().any { it.userId == userId && it.isActive }
    }
    
    // Access request management
    suspend fun getPendingRequests(): List<AccessRequest> = withContext(Dispatchers.IO) {
        getAllRequests().filter { it.status == AccessStatus.PENDING }
    }
    
    suspend fun getAllRequests(): List<AccessRequest> = withContext(Dispatchers.IO) {
        if (!requestsFile.exists()) {
            emptyList()
        } else {
            try {
                val json = requestsFile.readText()
                val type = object : TypeToken<List<AccessRequest>>() {}.type
                gson.fromJson(json, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
    
    suspend fun addRequest(request: AccessRequest): Boolean = withContext(Dispatchers.IO) {
        try {
            val requests = getAllRequests().toMutableList()
            requests.add(0, request)
            requestsFile.writeText(gson.toJson(requests))
            true
        } catch (e: Exception) {
            false
        }
    }
    
    suspend fun updateRequestStatus(requestId: String, status: AccessStatus): Boolean = withContext(Dispatchers.IO) {
        try {
            val requests = getAllRequests().toMutableList()
            val request = requests.find { it.id == requestId }
            request?.status = status
            requestsFile.writeText(gson.toJson(requests))
            true
        } catch (e: Exception) {
            false
        }
    }
    
    suspend fun clearProcessedRequests(): Boolean = withContext(Dispatchers.IO) {
        try {
            val requests = getAllRequests().filter { it.status == AccessStatus.PENDING }
            requestsFile.writeText(gson.toJson(requests))
            true
        } catch (e: Exception) {
            false
        }
    }
}
