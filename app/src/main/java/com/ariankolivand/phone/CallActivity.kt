package com.ariankolivand.phone

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.VideoProfile
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class CallActivity : Activity() {
    private var call: Call? = null
    private lateinit var status: TextView
    private lateinit var person: TextView
    private var speakerEnabled = false
    private var muted = false
    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            runOnUiThread { refresh() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        call = ArianInCallService.currentCall
        call?.registerCallback(callback)
        render()
    }

    override fun onResume() {
        super.onResume()
        call = ArianInCallService.currentCall
        refresh()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(Color.rgb(17, 34, 58))
        }
        person = TextView(this).apply {
            text = call?.details?.handle?.schemeSpecificPart ?: "تماس تلفنی"
            textSize = 27f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.rgb(180, 203, 231))
            gravity = Gravity.CENTER
            setPadding(0, 14, 0, 40)
        }
        root.addView(person)
        root.addView(status)
        val row1 = LinearLayout(this).apply { gravity = Gravity.CENTER }
        row1.addView(control("پاسخ", Color.rgb(32, 164, 105)) {
            call?.answer(VideoProfile.STATE_AUDIO_ONLY)
        })
        row1.addView(control("قطع تماس", Color.rgb(220, 57, 70)) {
            call?.disconnect()
            finish()
        })
        root.addView(row1)
        val row2 = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, 18, 0, 0) }
        row2.addView(control("بلندگو", Color.rgb(48, 77, 112)) {
            speakerEnabled = !speakerEnabled
            ArianInCallService.activeService?.setAudioRoute(if (speakerEnabled) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE)
        })
        row2.addView(control("بی‌صدا", Color.rgb(48, 77, 112)) {
            muted = !muted
            ArianInCallService.activeService?.setMuted(muted)
        })
        row2.addView(control("انتظار", Color.rgb(48, 77, 112)) {
            val active = call
            if (active?.state == Call.STATE_HOLDING) active.unhold() else active?.hold()
        })
        root.addView(row2)
        setContentView(root)
        refresh()
    }

    private fun control(label: String, color: Int, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(color)
            setOnClickListener { action(); refresh() }
        }
    }

    private fun refresh() {
        val active = ArianInCallService.currentCall ?: call
        call = active
        val state = active?.state
        status.text = when (state) {
            Call.STATE_RINGING -> "تماس ورودی"
            Call.STATE_DIALING, Call.STATE_CONNECTING -> "در حال تماس…"
            Call.STATE_ACTIVE -> "تماس برقرار است"
            Call.STATE_HOLDING -> "تماس در انتظار است"
            Call.STATE_DISCONNECTED -> "تماس پایان یافت"
            else -> "در انتظار وضعیت تماس"
        }
        if (state == Call.STATE_DISCONNECTED) window.decorView.postDelayed({ finish() }, 900)
    }

    override fun onDestroy() {
        call?.unregisterCallback(callback)
        super.onDestroy()
    }
}
