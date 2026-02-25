package com.liferecord.app.data.model

data class NetworkUser(
    val id: String,
    val name: String,
    val ipAddress: String,
    val port: Int,
    val lastSeen: Long = System.currentTimeMillis()
)

data class AccessRequest(
    val id: String,
    val fromUserId: String,
    val fromUserName: String,
    val fromIpAddress: String,
    val timestamp: Long,
    var status: AccessStatus = AccessStatus.PENDING
)

enum class AccessStatus {
    PENDING, APPROVED, REJECTED
}

data class AccessPermission(
    val userId: String,
    val userName: String,
    var grantedAt: Long,
    var isActive: Boolean = true
)
