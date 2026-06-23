package com.itsanewdawnnn.kiosk

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class DeviceAdminReceiver : DeviceAdminReceiver() {
    
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        // Signal MainActivity to immediately enable Kiosk Mode
        val broadcastIntent = Intent("com.itsanewdawnnn.kiosk.DEVICE_OWNER_ACTIVATED")
        broadcastIntent.`package` = context.packageName
        context.sendBroadcast(broadcastIntent)
        
        Toast.makeText(context, "Kiosk Admin: Authorized", Toast.LENGTH_SHORT).show()
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Toast.makeText(context, "Kiosk Admin: Deactivated", Toast.LENGTH_SHORT).show()
    }
}
