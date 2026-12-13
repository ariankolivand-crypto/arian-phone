package com.ariankolivand.phone

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.InCallService

class ArianInCallService : InCallService() {
    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            updateNotification(call)
        }
    }

    override fun onCreate() {
        super.onCreate()
        activeService = this
        createChannel()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        currentCall?.unregisterCallback(callback)
        currentCall = call
        call.registerCallback(callback)
        updateNotification(call)
    }

    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        if (currentCall === call) currentCall = null
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        super.onCallRemoved(call)
    }

    override fun onDestroy() {
        if (activeService === this) activeService = null
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "تماس‌های تلفنی", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "اعلان تماس ورودی و درحال‌تماس"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun updateNotification(call: Call) {
        val number = call.details?.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() } ?: "تماس تلفنی"
        val title = when (call.state) {
            Call.STATE_RINGING -> "تماس ورودی"
            Call.STATE_DIALING, Call.STATE_CONNECTING -> "در حال برقراری تماس"
            Call.STATE_ACTIVE -> "تماس برقرار است"
            Call.STATE_HOLDING -> "تماس در انتظار"
            else -> "تماس تلفنی"
        }
        val open = Intent(this, CallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(this, 701, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID) else Notification.Builder(this)
        val notification = builder
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(title)
            .setContentText(number)
            .setCategory(Notification.CATEGORY_CALL)
            .setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(call.state != Call.STATE_DISCONNECTED)
            .setContentIntent(pending)
            .setFullScreenIntent(pending, true)
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "arian_phone_calls"
        const val NOTIFICATION_ID = 702
        @Volatile var currentCall: Call? = null
        @Volatile var activeService: ArianInCallService? = null
    }
}
