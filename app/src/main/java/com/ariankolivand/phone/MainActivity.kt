package com.ariankolivand.phone

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var body: LinearLayout
    private lateinit var search: EditText
    private var dialInput: EditText? = null
    private var activeTab = 0
    private var incomingNumber = ""
    private val blue = Color.rgb(26, 105, 225)
    private val ink = Color.rgb(23, 35, 54)
    private val muted = Color.rgb(105, 119, 139)
    private val surface = Color.rgb(246, 248, 252)

    data class ContactRow(val name: String, val number: String)
    data class RecentRow(val number: String, val name: String, val type: Int, val date: Long)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = surface
        window.navigationBarColor = surface
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        incomingNumber = intent?.data?.schemeSpecificPart.orEmpty()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 40)
        }
        buildShell()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingNumber = intent.data?.schemeSpecificPart.orEmpty()
        activeTab = 0
        renderTab()
    }

    private fun buildShell() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(surface)
            setPadding(20, 20, 20, 12)
        }
        root.addView(TextView(this).apply {
            text = "Arian Phone"
            textSize = 29f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(ink)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(2, 8, 2, 4)
        })
        root.addView(TextView(this).apply {
            text = "تماس‌ها و مخاطبین، ساده و سریع"
            textSize = 13f
            setTextColor(muted)
            setPadding(3, 0, 3, 14)
        })
        search = EditText(this).apply {
            hint = "جست‌وجوی نام یا شماره"
            textSize = 15f
            setSingleLine(true)
            setPadding(16, 8, 16, 8)
            setBackgroundColor(Color.WHITE)
            visibility = View.GONE
        }
        root.addView(search, LinearLayout.LayoutParams(-1, 50))
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (activeTab == 1 || activeTab == 2) renderTab()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 14, 0, 8)
        }
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 2)
        }
        listOf("صفحه‌کلید", "موارد اخیر", "مخاطبین", "تنظیمات").forEachIndexed { index, label ->
            nav.addView(TextView(this).apply {
                text = label
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(4, 12, 4, 12)
                setOnClickListener {
                    activeTab = index
                    search.setText("")
                    renderTab()
                }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(nav)
        setContentView(root)
        renderTab()
    }

    private fun renderTab() {
        search.visibility = if (activeTab == 1 || activeTab == 2) View.VISIBLE else View.GONE
        body.removeAllViews()
        when (activeTab) {
            0 -> renderKeypad()
            1 -> renderRecent()
            2 -> renderContacts()
            else -> renderSettings()
        }
    }

    private fun sectionTitle(value: String) {
        body.addView(TextView(this).apply {
            text = value
            textSize = 21f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(ink)
            setPadding(2, 4, 2, 12)
        })
    }

    private fun actionButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            setOnClickListener { onClick() }
        }
    }

    private fun renderKeypad() {
        sectionTitle("شماره‌گیر")
        val field = EditText(this).apply {
            hint = "شماره تلفن"
            textSize = 27f
            gravity = Gravity.CENTER
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            setText(incomingNumber)
            setSelection(text.length)
            setPadding(8, 10, 8, 10)
            setTextColor(ink)
            setBackgroundColor(Color.WHITE)
        }
        dialInput = field
        body.addView(field, LinearLayout.LayoutParams(-1, 62))
        val grid = GridLayout(this).apply {
            columnCount = 3
            rowCount = 4
            setPadding(4, 10, 4, 8)
        }
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#").forEach { key ->
            val button = TextView(this).apply {
                text = key
                textSize = 25f
                gravity = Gravity.CENTER
                setTextColor(ink)
                setBackgroundColor(Color.WHITE)
                setOnClickListener { field.append(key) }
            }
            grid.addView(button, GridLayout.LayoutParams().apply {
                width = 0
                height = 58
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(5, 5, 5, 5)
            })
        }
        body.addView(grid, LinearLayout.LayoutParams(-1, -2))
        val actions = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 8, 0, 8)
        }
        actions.addView(actionButton("⌫", {
            val value = field.text.toString()
            if (value.isNotEmpty()) field.setText(value.dropLast(1))
        }), LinearLayout.LayoutParams(70, 54))
        actions.addView(actionButton("تماس", { placeCall(field.text.toString()) }).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(blue)
            textSize = 17f
        }, LinearLayout.LayoutParams(170, 54))
        body.addView(actions)
    }

    private fun renderRecent() {
        sectionTitle("تماس‌های اخیر")
        if (checkSelfPermission(Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            body.addView(actionButton("اجازهٔ دسترسی به تاریخچه تماس", {
                requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG), 22)
            }))
            return
        }
        val entries = mutableListOf<RecentRow>()
        val projection = arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE)
        contentResolver.query(CallLog.Calls.CONTENT_URI, projection, null, null, CallLog.Calls.DATE + " DESC")?.use { cursor ->
            while (cursor.moveToNext() && entries.size < 150) {
                entries.add(RecentRow(cursor.getString(0).orEmpty(), cursor.getString(1).orEmpty(), cursor.getInt(2), cursor.getLong(3)))
            }
        }
        val filtered = entries.filter {
            val q = search.text.toString().trim()
            q.isEmpty() || it.number.contains(q, true) || it.name.contains(q, true)
        }
        if (filtered.isEmpty()) {
            body.addView(TextView(this).apply {
                text = if (entries.isEmpty()) "تماسی در تاریخچه پیدا نشد" else "نتیجه‌ای پیدا نشد"
                textSize = 15f
                setTextColor(muted)
                gravity = Gravity.CENTER
                setPadding(8, 36, 8, 36)
            })
            return
        }
        val rows = filtered.map {
            val kind = when (it.type) {
                CallLog.Calls.INCOMING_TYPE -> "دریافتی"
                CallLog.Calls.OUTGOING_TYPE -> "صادرشده"
                CallLog.Calls.MISSED_TYPE -> "پاسخ‌داده‌نشده"
                CallLog.Calls.REJECTED_TYPE -> "ردشده"
                else -> "تماس"
            }
            val stamp = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.getDefault()).format(Date(it.date))
            (if (it.name.isNotBlank()) it.name else it.number) + "\n" + kind + "  •  " + stamp
        }
        body.addView(ListView(this).apply {
            dividerHeight = 1
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_list_item_1, rows)
            setOnItemClickListener { _, _, position, _ -> placeCall(filtered[position].number) }
            setOnItemLongClickListener { _, _, position, _ ->
                showRecentActions(filtered[position])
                true
            }
        }, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun showRecentActions(item: RecentRow) {
        val options = arrayOf("تماس", "ارسال پیامک", "ذخیره در مخاطبین")
        AlertDialog.Builder(this).setTitle(if (item.name.isBlank()) item.number else item.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> placeCall(item.number)
                    1 -> startActivity(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", item.number, null)))
                    2 -> startActivity(Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE).putExtra(ContactsContract.Intents.Insert.PHONE, item.number))
                }
            }.show()
    }

    private fun renderContacts() {
        sectionTitle("مخاطبین")
        body.addView(actionButton("افزودن مخاطب", {
            startActivity(Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE))
        }))
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            body.addView(actionButton("اجازهٔ دسترسی به مخاطبین", {
                requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), 21)
            }))
            return
        }
        val entries = mutableListOf<ContactRow>()
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER)
        contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projection, null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")?.use { cursor ->
            while (cursor.moveToNext()) entries.add(ContactRow(cursor.getString(0).orEmpty(), cursor.getString(1).orEmpty()))
        }
        val query = search.text.toString().trim()
        val filtered = entries.filter { it.name.contains(query, true) || it.number.contains(query, true) }
        if (filtered.isEmpty()) {
            body.addView(TextView(this).apply {
                text = if (entries.isEmpty()) "مخاطبی پیدا نشد" else "نتیجه‌ای پیدا نشد"
                textSize = 15f
                setTextColor(muted)
                gravity = Gravity.CENTER
                setPadding(8, 36, 8, 36)
            })
            return
        }
        val rows = filtered.map { it.name + "\n" + it.number }
        body.addView(ListView(this).apply {
            dividerHeight = 1
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_list_item_1, rows)
            setOnItemClickListener { _, _, position, _ -> placeCall(filtered[position].number) }
            setOnItemLongClickListener { _, _, position, _ ->
                showContactActions(filtered[position])
                true
            }
        }, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun showContactActions(item: ContactRow) {
        val options = arrayOf("تماس", "ارسال پیامک", "مشاهده مخاطب")
        AlertDialog.Builder(this).setTitle(item.name).setItems(options) { _, which ->
            when (which) {
                0 -> placeCall(item.number)
                1 -> startActivity(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", item.number, null)))
                2 -> startActivity(Intent(Intent.ACTION_VIEW, Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(item.number))))
            }
        }.show()
    }

    private fun renderSettings() {
        sectionTitle("تنظیمات")
        val isDefault = if (Build.VERSION.SDK_INT >= 29) getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_DIALER)
        else (getSystemService(Context.TELECOM_SERVICE) as TelecomManager).defaultDialerPackage == packageName
        body.addView(TextView(this).apply {
            text = if (isDefault) "وضعیت: شماره‌گیر پیش‌فرض فعال است" else "وضعیت: شماره‌گیر پیش‌فرض فعال نیست"
            textSize = 15f
            setTextColor(if (isDefault) Color.rgb(24, 132, 83) else muted)
            setPadding(4, 8, 4, 14)
        })
        body.addView(actionButton("انتخاب به‌عنوان برنامهٔ تماس پیش‌فرض", { requestDialerRole() }))
        body.addView(actionButton("اجازهٔ دسترسی به مخاطبین", {
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), 21)
        }))
        body.addView(actionButton("اجازهٔ دسترسی به تاریخچه تماس", {
            requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG), 22)
        }))
        if (Build.VERSION.SDK_INT >= 33) body.addView(actionButton("اجازهٔ اعلان تماس‌ها", {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 40)
        }))
        body.addView(TextView(this).apply {
            text = "نسخه 1.1.0\nبرای نمایش رابط تماس ورودی و حین تماس، Arian Phone را به‌عنوان برنامه تماس پیش‌فرض انتخاب کن."
            textSize = 13f
            setTextColor(muted)
            setPadding(4, 22, 4, 8)
        })
    }

    private fun requestDialerRole() {
        if (Build.VERSION.SDK_INT >= 29) {
            val manager = getSystemService(RoleManager::class.java)
            if (manager.isRoleAvailable(RoleManager.ROLE_DIALER) && !manager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                startActivityForResult(manager.createRequestRoleIntent(RoleManager.ROLE_DIALER), 30)
            } else Toast.makeText(this, "نقش شماره‌گیر پیش‌فرض فعال است یا در دسترس نیست", Toast.LENGTH_LONG).show()
        } else {
            val telecom = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            startActivity(Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName))
        }
    }

    private fun placeCall(raw: String) {
        val value = raw.trim()
        if (value.isEmpty()) {
            Toast.makeText(this, "ابتدا شماره را وارد کن", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = Uri.fromParts("tel", value, null)
        try {
            val isDefault = if (Build.VERSION.SDK_INT >= 29) getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_DIALER)
            else (getSystemService(Context.TELECOM_SERVICE) as TelecomManager).defaultDialerPackage == packageName
            if (isDefault && Build.VERSION.SDK_INT >= 23) (getSystemService(Context.TELECOM_SERVICE) as TelecomManager).placeCall(uri, Bundle())
            else startActivity(Intent(Intent.ACTION_DIAL, uri))
        } catch (_: Exception) {
            startActivity(Intent(Intent.ACTION_DIAL, uri))
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 30) renderTab()
    }

    @Deprecated("Deprecated in Android API")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) renderTab()
        else if (requestCode == 21 || requestCode == 22 || requestCode == 40) {
            Toast.makeText(this, "برای این قابلیت باید مجوز مربوطه را فعال کنی", Toast.LENGTH_SHORT).show()
        }
    }
}
