package com.sceneassistant.app.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sceneassistant.app.data.SceneRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.LOCKED_BOOT_COMPLETED") return
        val device = SceneRepository(context).loadDevice()
        if (!device.simulated) runCatching { SceneMonitorService.start(context) }
    }
}
