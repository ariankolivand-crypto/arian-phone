package com.ariankolivand.phone

import android.telecom.Call
import android.telecom.InCallService

class ArianInCallService : InCallService() {
    override fun onCallAdded(call: Call?) { super.onCallAdded(call) }
    override fun onCallRemoved(call: Call?) { super.onCallRemoved(call) }
}
