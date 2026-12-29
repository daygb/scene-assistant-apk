package com.sceneassistant.app.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sceneassistant.app.MainActivity
import com.sceneassistant.app.R
import com.sceneassistant.app.data.SceneRepository
import com.sceneassistant.app.model.DeviceState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class SceneMonitorService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private lateinit var repo: SceneRepository
    private lateinit var controller: SystemController
    private val tickTask = object : Runnable {
        override fun run() {
            if (!running) return
            runCatching { tick() }
            handler.postDelayed(this, 5000L)
        }
    }
    private val eventReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            handler.post { runCatching { tick() } }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repo = SceneRepository(this)
        controller = SystemController(this)
        startForeground(NOTI_ID, buildNotification())
        running = true
        registerEventReceiver()
        handler.postDelayed(tickTask, 1000L)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!running) {
            running = true
            handler.post(tickTask)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(tickTask)
        runCatching { unregisterReceiver(eventReceiver) }
        super.onDestroy()
    }

    private fun registerEventReceiver() {
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_HEADSET_PLUG)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(android.net.wifi.WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(android.net.wifi.WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(Intent.ACTION_TIME_CHANGED)
        }
        runCatching { registerReceiver(eventReceiver, f) }
    }

    private fun tick() {
        val device = repo.loadDevice()
        if (device.simulated) return // 模拟模式由界面独立驱动，不干扰真机
        controller.readDeviceState(device)
        updateLocation(device)
        repo.saveDevice(device)
        val scenes = repo.loadScenes()
        if (!device.autoCheck) return
        ConditionEvaluator.evaluateAll(scenes, device, repo, controller, "后台自动监测")
    }

    /** 用原生 LocationManager 判断当前是否进入用户设置的地点围栏（无 GMS 依赖） */
    private fun updateLocation(device: DeviceState) {
        val places = repo.loadPlaces()
        if (places.isEmpty()) return
        val hasFine = ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = runCatching {
            val providers = lm.getProviders(true)
            providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.accuracy }
        }.getOrNull() ?: return
        val matched = places.entries.firstOrNull { (name, coord) ->
            distanceMeters(loc.latitude, loc.longitude, coord.lat, coord.lon) <= 150.0
        }?.key
        device.location = matched ?: "其他"
    }

    private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL_ID, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW)
            ch.description = getString(R.string.channel_desc)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("场景助手 · 自动监测中")
            .setContentText("条件满足时自动执行预设场景")
            .setContentIntent(pi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "scene_monitor"
        private const val NOTI_ID = 1001
        fun start(context: Context) {
            val intent = Intent(context, SceneMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent)
            else context.startService(intent)
        }
        fun stop(context: Context) = runCatching { context.stopService(Intent(context, SceneMonitorService::class.java)) }
    }
}
