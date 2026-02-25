package com.liferecord.app.network

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import com.google.gson.Gson
import com.liferecord.app.data.model.AccessPermission
import com.liferecord.app.data.model.AccessRequest
import com.liferecord.app.data.model.AccessStatus
import com.liferecord.app.data.model.LifeRecord
import com.liferecord.app.data.model.NetworkUser
import com.liferecord.app.data.local.PermissionRepository
import com.liferecord.app.data.local.RecordRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class NetworkService(
    private val context: Context,
    private val recordRepository: RecordRepository,
    private val permissionRepository: PermissionRepository
) {
    companion object {
        private const val TAG = "NetworkService"
        private const val DISCOVERY_PORT = 9527
        private const val SERVICE_PORT = 9528
        private const val MULTICAST_ADDRESS = "239.255.255.250"
    }
    
    private val gson = Gson()
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
    
    private var serverSocket: ServerSocket? = null
    private var isServerRunning = false
    private val discoveredUsers = ConcurrentHashMap<String, NetworkUser>()
    private val serverScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    val discoveredUsersChannel = Channel<List<NetworkUser>>(Channel.CONFLATED)
    val accessRequestChannel = Channel<AccessRequest>(Channel.CONFLATED)
    
    private val wifiManager: WifiManager by lazy {
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    }
    
    fun getLocalIpAddress(): String? {
        try {
            val multicastLock = wifiManager.createMulticastLock("liferecord")
            multicastLock.acquire()
            val interfaces = java.net.NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (networkInterface.isLoopback || !networkInterface.isUp) continue
                
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address.isLoopbackAddress) continue
                    if (address is java.net.Inet4Address) {
                        multicastLock.release()
                        return address.hostAddress
                    }
                }
            }
            multicastLock.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting local IP", e)
        }
        return null
    }
    
    fun startServer(onRequestReceived: (AccessRequest) -> Unit) {
        if (isServerRunning) return
        
        serverScope.launch {
            try {
                serverSocket = ServerSocket(SERVICE_PORT)
                isServerRunning = true
                Log.d(TAG, "Server started on port $SERVICE_PORT")
                
                while (isServerRunning) {
                    try {
                        val clientSocket = serverSocket?.accept() ?: break
                        launch {
                            handleClient(clientSocket, onRequestReceived)
                        }
                    } catch (e: Exception) {
                        if (isServerRunning) {
                            Log.e(TAG, "Error accepting connection", e)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error starting server", e)
            }
        }
    }
    
    private suspend fun handleClient(
        socket: java.net.Socket,
        onRequestReceived: (AccessRequest) -> Unit
    ) {
        try {
            val input = socket.getInputStream().bufferedReader()
            val output = socket.getOutputStream()
            
            val requestLine = input.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            
            val method = parts[0]
            val path = parts[1]
            
            // Read headers
            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = input.readLine() ?: break
                if (line.isEmpty()) break
                val headerParts = line.split(": ", limit = 2)
                if (headerParts.size == 2) {
                    headers[headerParts[0]] = headerParts[1]
                }
            }
            
            when {
                path.startsWith("/discover") -> {
                    handleDiscovery(output)
                }
                path.startsWith("/request-access") -> {
                    handleAccessRequest(output, input, headers, socket.inetAddress.hostAddress, onRequestReceived)
                }
                path.startsWith("/records") -> {
                    handleGetRecords(output, headers)
                }
                path.startsWith("/image/") -> {
                    handleGetImage(output, path, headers)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling client", e)
        } finally {
            try {
                socket.close()
            } catch (e: Exception) {}
        }
    }
    
    private fun handleDiscovery(output: java.io.OutputStream) {
        val response = gson.toJson(mapOf(
            "status" to "ok",
            "name" to android.os.Build.MODEL,
            "version" to "1.0"
        ))
        val httpResponse = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: ${response.toByteArray().size}\r\n" +
                "Connection: close\r\n" +
                "\r\n$response"
        output.write(httpResponse.toByteArray())
        output.flush()
    }
    
    private suspend fun handleAccessRequest(
        output: java.io.OutputStream,
        input: java.io.BufferedReader,
        headers: Map<String, String>,
        clientIp: String?,
        onRequestReceived: (AccessRequest) -> Unit
    ) {
        val contentLength = headers["Content-Length"]?.toIntOrNull() ?: 0
        val body = CharArray(contentLength)
        input.read(body, 0, contentLength)
        val requestBody = String(body)
        
        val request = try {
            gson.fromJson(requestBody, AccessRequest::class.java)
        } catch (e: Exception) {
            null
        }
        
        if (request != null && clientIp != null) {
            val accessRequest = request.copy(
                fromIpAddress = clientIp
            )
            permissionRepository.addRequest(accessRequest)
            onRequestReceived(accessRequest)
            
            sendResponse(output, 200, mapOf("status" to "received"))
        } else {
            sendResponse(output, 400, mapOf("status" to "error", "message" to "Invalid request"))
        }
    }
    
    private suspend fun handleGetRecords(
        output: java.io.OutputStream,
        headers: Map<String, String>
    ) {
        val userId = headers["X-User-Id"]
        if (userId == null) {
            sendResponse(output, 401, mapOf("status" to "error", "message" to "Unauthorized"))
            return
        }
        
        if (!permissionRepository.hasPermission(userId)) {
            sendResponse(output, 403, mapOf("status" to "error", "message" to "Forbidden"))
            return
        }
        
        val records = recordRepository.getAllRecords()
        val responseData = records.map { record ->
            mapOf(
                "id" to record.id,
                "description" to record.description,
                "createdAt" to record.createdAt.time,
                "imageUrl" to "/image/${record.id}"
            )
        }
        
        sendResponse(output, 200, mapOf("records" to responseData))
    }
    
    private suspend fun handleGetImage(
        output: java.io.OutputStream,
        path: String,
        headers: Map<String, String>
    ) {
        val userId = headers["X-User-Id"]
        if (userId == null || !permissionRepository.hasPermission(userId)) {
            sendResponse(output, 403, mapOf("status" to "error"))
            return
        }
        
        val recordId = path.removePrefix("/image/")
        val record = recordRepository.getRecordById(recordId)
        
        if (record != null) {
            val imageFile = File(record.imagePath)
            if (imageFile.exists()) {
                val imageData = imageFile.readBytes()
                val response = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: image/jpeg\r\n" +
                        "Content-Length: ${imageData.size}\r\n" +
                        "Connection: close\r\n" +
                        "\r\n"
                output.write(response.toByteArray())
                output.write(imageData)
                output.flush()
                return
            }
        }
        sendResponse(output, 404, mapOf("status" to "error", "message" to "Image not found"))
    }
    
    private fun sendResponse(output: java.io.OutputStream, code: Int, data: Map<String, Any>) {
        val body = gson.toJson(data)
        val response = "HTTP/1.1 $code ${getStatusMessage(code)}\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: ${body.toByteArray().size}\r\n" +
                "Connection: close\r\n" +
                "\r\n$body"
        output.write(response.toByteArray())
        output.flush()
    }
    
    private fun getStatusMessage(code: Int) = when (code) {
        200 -> "OK"
        400 -> "Bad Request"
        401 -> "Unauthorized"
        403 -> "Forbidden"
        404 -> "Not Found"
        else -> "Unknown"
    }
    
    fun stopServer() {
        isServerRunning = false
        serverSocket?.close()
        serverSocket = null
    }
    
    // Client methods
    suspend fun discoverUsers(): List<NetworkUser> = withContext(Dispatchers.IO) {
        val localIp = getLocalIpAddress() ?: return@withContext emptyList()
        val subnet = localIp.substringBeforeLast(".")
        val users = mutableListOf<NetworkUser>()
        
        val deferredList = (1..254).map { i ->
            async {
                val ip = "$subnet.$i"
                if (ip != localIp) {
                    try {
                        val client = OkHttpClient.Builder()
                            .connectTimeout(500, TimeUnit.MILLISECONDS)
                            .build()
                        val request = Request.Builder()
                            .url("http://$ip:$SERVICE_PORT/discover")
                            .get()
                            .build()
                        
                        val response = client.newCall(request).execute()
                        if (response.isSuccessful) {
                            val body = response.body?.string()
                            val json = gson.fromJson(body, Map::class.java)
                            NetworkUser(
                                id = ip,
                                name = json["name"] as? String ?: "Unknown",
                                ipAddress = ip,
                                port = SERVICE_PORT
                            )
                        } else null
                    } catch (e: Exception) {
                        null
                    }
                } else null
            }
        }
        
        val results = deferredList.awaitAll().filterNotNull()
        discoveredUsersChannel.trySend(results)
        results
    }
    
    suspend fun requestAccess(user: NetworkUser, myName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = AccessRequest(
                id = System.currentTimeMillis().toString(),
                fromUserId = getLocalIpAddress() ?: "unknown",
                fromUserName = myName,
                fromIpAddress = getLocalIpAddress() ?: "",
                timestamp = System.currentTimeMillis()
            )
            
            val requestBody = gson.toJson(request).toRequestBody("application/json".toMediaType())
            
            val httpRequest = Request.Builder()
                .url("http://${user.ipAddress}:${user.port}/request-access")
                .post(requestBody)
                .build()
            
            val response = okHttpClient.newCall(httpRequest).execute()
            response.isSuccessful
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting access", e)
            false
        }
    }
    
    suspend fun fetchRecords(user: NetworkUser): List<LifeRecord>? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("http://${user.ipAddress}:${user.port}/records")
                .header("X-User-Id", getLocalIpAddress() ?: "unknown")
                .get()
                .build()
            
            val response = okHttpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string()
                val json = gson.fromJson(body, Map::class.java)
                val records = (json["records"] as? List<*>)?.mapNotNull { item ->
                    @Suppress("UNCHECKED_CAST")
                    val map = item as? Map<String, Any> ?: return@mapNotNull null
                    LifeRecord(
                        id = map["id"] as? String ?: "",
                        imagePath = map["imageUrl"] as? String ?: "",
                        description = map["description"] as? String ?: "",
                        createdAt = java.util.Date((map["createdAt"] as? Double)?.toLong() ?: 0)
                    )
                } ?: emptyList()
                records
            } else null
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching records", e)
            null
        }
    }
    
    suspend fun fetchImage(user: NetworkUser, recordId: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("http://${user.ipAddress}:${user.port}/image/$recordId")
                .header("X-User-Id", getLocalIpAddress() ?: "unknown")
                .get()
                .build()
            
            val response = okHttpClient.newCall(request).execute()
            if (response.isSuccessful) {
                response.body?.bytes()
            } else null
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching image", e)
            null
        }
    }
}
