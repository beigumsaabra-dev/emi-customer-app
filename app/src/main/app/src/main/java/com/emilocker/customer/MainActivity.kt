package com.emilocker.customer

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class MainActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var titleText: TextView
    private lateinit var deviceIdText: TextView
    private lateinit var statusText: TextView
    private lateinit var messageText: TextView

    private var isDeviceLocked = false
    private var listenerRegistration: ListenerRegistration? = null

    @SuppressLint("HardwareIds")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val deviceId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown-device"

        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            setBackgroundColor(Color.parseColor("#F8FAFC"))
        }

        titleText = TextView(this).apply {
            text = "EMI Protection Active"
            textSize = 24f
            setTextColor(Color.parseColor("#0F172A"))
            gravity = Gravity.CENTER
        }

        deviceIdText = TextView(this).apply {
            text = "Device ID: $deviceId"
            textSize = 15f
            setTextColor(Color.parseColor("#334155"))
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 16)
            setTextIsSelectable(true)
        }

        statusText = TextView(this).apply {
            text = "Status: UNLOCKED"
            textSize = 18f
            setTextColor(Color.parseColor("#16A34A"))
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }

        messageText = TextView(this).apply {
            text = "Your device is active and in good standing."
            textSize = 16f
            setTextColor(Color.parseColor("#475569"))
            gravity = Gravity.CENTER
            visibility = View.VISIBLE
        }

        rootLayout.addView(titleText)
        rootLayout.addView(deviceIdText)
        rootLayout.addView(statusText)
        rootLayout.addView(messageText)
        setContentView(rootLayout)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!isDeviceLocked) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        listenToDeviceStatus(deviceId)
    }

    private fun listenToDeviceStatus(deviceId: String) {
        val db = FirebaseFirestore.getInstance()
        val docRef = db.collection("devices").document(deviceId)

        listenerRegistration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                messageText.text = "Connection error: ${error.message}"
                return@addSnapshotListener
            }

            if (snapshot != null && snapshot.exists()) {
                val status = snapshot.getString("status") ?: "unlocked"
                val lockMsg = snapshot.getString("lockMessage") ?: "EMI payment overdue. Please contact admin."

                if (status == "locked") {
                    applyLockedUI(lockMsg)
                } else {
                    applyUnlockedUI()
                }
            } else {
                val initialData = hashMapOf(
                    "customerName" to "New Customer",
                    "status" to "unlocked",
                    "lockMessage" to "",
                    "updatedAt" to System.currentTimeMillis()
                )
                docRef.set(initialData)
                applyUnlockedUI()
            }
        }
    }

    private fun applyLockedUI(lockMsg: String) {
        isDeviceLocked = true
        rootLayout.setBackgroundColor(Color.parseColor("#991B1B"))
        titleText.text = "DEVICE LOCKED"
        titleText.setTextColor(Color.WHITE)
        deviceIdText.setTextColor(Color.parseColor("#FECACA"))
        statusText.text = "Status: LOCKED"
        statusText.setTextColor(Color.WHITE)
        messageText.text = lockMsg
        messageText.setTextColor(Color.WHITE)
    }

    private fun applyUnlockedUI() {
        isDeviceLocked = false
        rootLayout.setBackgroundColor(Color.parseColor("#F8FAFC"))
        titleText.text = "EMI Protection Active"
        titleText.setTextColor(Color.parseColor("#0F172A"))
        deviceIdText.setTextColor(Color.parseColor("#334155"))
        statusText.text = "Status: UNLOCKED"
        statusText.setTextColor(Color.parseColor("#16A34A"))
        messageText.text = "Your device is active and in good standing."
        messageText.setTextColor(Color.parseColor("#475569"))
    }

    override fun onDestroy() {
        super.onDestroy()
        listenerRegistration?.remove()
    }
}
