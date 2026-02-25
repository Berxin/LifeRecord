package com.liferecord.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class LifeRecordApp : Application() {
    
    companion object {
        const val CHANNEL_ID_ACCESS_REQUEST = "access_request"
        const val CHANNEL_ID_NETWORK = "network"
    }
    
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }
    
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val accessRequestChannel = NotificationChannel(
                CHANNEL_ID_ACCESS_REQUEST,
                "访问请求",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "接收他人的访问请求通知"
            }
            
            val networkChannel = NotificationChannel(
                CHANNEL_ID_NETWORK,
                "网络状态",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "局域网连接状态通知"
            }
            
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannels(listOf(accessRequestChannel, networkChannel))
        }
    }
}
