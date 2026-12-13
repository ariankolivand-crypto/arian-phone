package com.ariankolivand.phone

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.view.Gravity
import android.view.View
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var number: EditText
    private lateinit var body: LinearLayout
    private val blue = Color.rgb(35, 112, 220)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(245,248,253)
        window.navigationBarColor = Color.rgb(245,248,253)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        render()
        if (intent?.action == Intent.ACTION_DIAL || intent?.action == Intent.ACTION_VIEW) {
            number.setText(intent.data?.schemeSpecificPart.orEmpty())
        }
    }
    private fun render() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22,28,22,18); setBackgroundColor(Color.rgb(245,248,253)) }
        val header = TextView(this).apply { text = "Arian Phone"; textSize = 28f; setTextColor(Color.rgb(20,35,60)); gravity = Gravity.CENTER_VERTICAL; setPadding(4,8,4,18) }
        root.addView(header)
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf("شماره‌گیر","مخاطبین","تماس‌ها").forEachIndexed { i, label ->
            val b = Button(this).apply { text = label; isAllCaps = false; setOnClickListener { when(i) { 0 -> renderDial(); 1 -> showContacts(); else -> showCalls() } } }
            tabs.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(tabs)
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(0,18,0,0) }
        root.addView(body, LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
        renderDial()
    }
    private fun renderDial() {
        body.removeAllViews()
        number = EditText(this).apply { hint = "شماره تلفن"; textSize = 26f; gravity = Gravity.CENTER; inputType = android.text.InputType.TYPE_CLASS_PHONE; setSingleLine(true) }
        body.addView(number, LinearLayout.LayoutParams(-1,64))
        val grid = GridLayout(this).apply { columnCount = 3; rowCount = 4 }
        val keys = listOf("1","2","3","4","5","6","7","8","9","*","0","#")
        keys.forEach { key ->
            val b = Button(this).apply { text = key; textSize = 22f; setOnClickListener { number.append(key) } }
            grid.addView(b, GridLayout.LayoutParams().apply { width = 0; height = 62; columnSpec = GridLayout.spec(GridLayout.UNDEFINED,1f); setMargins(4,4,4,4) })
        }
        body.addView(grid, LinearLayout.LayoutParams(-1,-2))
        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        val call = Button(this).apply { text = "تماس"; isAllCaps = false; setTextColor(Color.WHITE); setBackgroundColor(blue); setOnClickListener { placeCall() } }
        val erase = Button(this).apply { text = "⌫"; setOnClickListener { val s=number.text.toString(); if(s.isNotEmpty()) number.setText(s.dropLast(1)) } }
        actions.addView(erase); actions.addView(call)
        body.addView(actions)
        val role = Button(this).apply { text = "تنظیم به‌عنوان برنامه تماس پیش‌فرض"; isAllCaps = false; setOnClickListener { requestDialerRole() } }
        body.addView(role)
    }
    private fun placeCall() {
        val n = number.text.toString().trim()
        if (n.isEmpty()) { Toast.makeText(this,"شماره را وارد کن",Toast.LENGTH_SHORT).show(); return }
        val uri = Uri.fromParts("tel", n, null)
        try {
            if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                startActivity(Intent(Intent.ACTION_CALL, uri))
            } else {
                requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), 20)
            }
        } catch (_: Exception) { startActivity(Intent(Intent.ACTION_DIAL, uri)) }
    }
    private fun requestDialerRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER))
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), 30)
            else Toast.makeText(this,"این برنامه از قبل شماره‌گیر پیش‌فرض است یا نقش پشتیبانی نمی‌شود",Toast.LENGTH_LONG).show()
        } else {
            val tm = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            startActivity(Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName))
        }
    }
    private fun showContacts() {
        body.removeAllViews()
        val title = TextView(this).apply { text="مخاطبین"; textSize=23f; setTextColor(Color.DKGRAY) }; body.addView(title)
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            val b=Button(this).apply { text="اجازه دسترسی به مخاطبین"; setOnClickListener { requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS),21) } }; body.addView(b); return
        }
        val list = ListView(this); val rows = mutableListOf<String>()
        contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,ContactsContract.CommonDataKinds.Phone.NUMBER),null,null,ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME+" ASC")?.use { c ->
            while(c.moveToNext()) rows.add(c.getString(0)+"\n"+c.getString(1))
        }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, rows.ifEmpty { listOf("مخاطبی پیدا نشد") })
        list.setOnItemClickListener { _,_,p,_ -> val phone=rows.getOrNull(p)?.substringAfter("\n"); if(!phone.isNullOrBlank()) startActivity(Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",phone,null))) }
        body.addView(list,LinearLayout.LayoutParams(-1,0,1f))
    }
    private fun showCalls() {
        body.removeAllViews()
        val title = TextView(this).apply { text="تماس‌های اخیر"; textSize=23f; setTextColor(Color.DKGRAY) }; body.addView(title)
        if (checkSelfPermission(Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            val b=Button(this).apply { text="اجازه دسترسی به تاریخچه تماس"; setOnClickListener { requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG),22) } }; body.addView(b); return
        }
        val rows=mutableListOf<String>()
        contentResolver.query(CallLog.Calls.CONTENT_URI,arrayOf(CallLog.Calls.NUMBER,CallLog.Calls.TYPE,CallLog.Calls.DATE),null,null,CallLog.Calls.DATE+" DESC")?.use { c ->
            while(c.moveToNext() && rows.size<100) rows.add(c.getString(0)+"\n"+c.getLong(2).toString())
        }
        val list=ListView(this); list.adapter=ArrayAdapter(this,android.R.layout.simple_list_item_1,rows.ifEmpty { listOf("تماسی ثبت نشده") })
        list.setOnItemClickListener { _,_,p,_ -> rows.getOrNull(p)?.substringBefore("\n")?.let { startActivity(Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",it,null))) } }
        body.addView(list,LinearLayout.LayoutParams(-1,0,1f))
    }
}
