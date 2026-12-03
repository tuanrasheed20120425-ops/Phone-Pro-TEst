package com.trd.phonepro

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.InCallService
import androidx.core.app.NotificationCompat

class PhoneInCallService : InCallService() {
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        ActiveCall.call = call
        showCallNotification(call)
        call.registerCallback(object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                ActiveCall.call = call
                showCallNotification(call)
                if (state == Call.STATE_DISCONNECTED) {
                    getSystemService(NotificationManager::class.java).cancel(71)
                    ActiveCall.call = null
                }
            }
        })
    }
    override fun onCallRemoved(call: Call) {
        if (ActiveCall.call == call) ActiveCall.call = null
        getSystemService(NotificationManager::class.java).cancel(71)
        super.onCallRemoved(call)
    }
    private fun showCallNotification(call: Call) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("phonepro_calls", "Phone calls", NotificationManager.IMPORTANCE_HIGH))
        val full = PendingIntent.getActivity(this, 1, Intent(this, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, "phonepro_calls")
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(call.details.handle?.schemeSpecificPart ?: "Phone call")
            .setContentText(if (call.state == Call.STATE_RINGING) "Incoming call" else "Call in progress")
            .setCategory(NotificationCompat.CATEGORY_CALL).setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(full, true).setOngoing(true).build()
        nm.notify(71, notification)
    }
}

object ActiveCall { @Volatile var call: Call? = null }
