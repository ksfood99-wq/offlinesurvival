package com.ark0.survival

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlin.math.abs

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private var cameraManager: CameraManager? = null
    private var torchCameraId: String? = null

    private val handler = Handler(Looper.getMainLooper())
    private val chargeHistory = ArrayDeque<Boolean>()
    private var lastChargingState: Boolean? = null
    private var transitionCountWindow = ArrayDeque<Int>() // 1 if state flipped, 0 otherwise

    private val powerPollRunnable = object : Runnable {
        override fun run() {
            pushRealBatteryTelemetry()
            handler.postDelayed(this, 5000L) // Poll every 5 seconds
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        initTorch()

        webView = WebView(this).apply {
            fitsSystemWindows = true
        }.apply {
            setBackgroundColor(Color.BLACK)
            webViewClient = WebViewClient()
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            settings.mediaPlaybackRequiresUserGesture = false
            addJavascriptInterface(AndroidBridge(), "AndroidBridge")
            loadUrl("file:///android_asset/index.html")
        }
        setContentView(webView)
    }

    override fun onResume() {
        super.onResume()
        handler.postDelayed(powerPollRunnable, 1500L)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(powerPollRunnable)
        setTorchSafe(false)
    }

    private fun initTorch() {
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cameraManager = cm
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                if (hasFlash) {
                    torchCameraId = id
                    break
                }
            }
        } catch (_: Exception) {
            torchCameraId = null
        }
    }

    private fun setTorchSafe(on: Boolean) {
        val cm = cameraManager ?: return
        val id = torchCameraId ?: return
        try {
            cm.setTorchMode(id, on)
        } catch (_: Exception) {
            // Ignore on devices without flash or restricted state
        }
    }

    private fun pushRealBatteryTelemetry() {
        try {
            val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 3850) ?: 3850
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

            val isCharging = (status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL)

            // Detect unstable solar charging via state transitions in last 60s (12 samples)
            val flipped = if (lastChargingState != null && lastChargingState != isCharging) 1 else 0
            lastChargingState = isCharging
            transitionCountWindow.addLast(flipped)
            if (transitionCountWindow.size > 12) transitionCountWindow.removeFirst()
            val isUnstable = transitionCountWindow.sum() >= 3

            val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val chargeCounterUah = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            val currentNowUa = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)

            val voltageV = (if (voltageMv > 0) voltageMv else 3850) / 1000.0
            val pct = if (level >= 0 && scale > 0) level.toDouble() / scale.toDouble() else 0.5

            // Remaining energy in Wh (real charge counter if supported, else 15Wh typical phone fallback)
            val eRemWh = if (chargeCounterUah > 0) {
                (chargeCounterUah / 1_000_000.0) * voltageV
            } else {
                pct * 15.0
            }

            // Conservative charge power estimate (W)
            // Note: BATTERY_PROPERTY_CURRENT_NOW is net battery current (uA)
            val pChgW = if (isCharging && !isUnstable && currentNowUa != Int.MIN_VALUE && currentNowUa != 0) {
                val netCurrentA = abs(currentNowUa) / 1_000_000.0
                val estLoadW = 1.8 // conservative baseline phone load
                (netCurrentA * voltageV + estLoadW).coerceIn(0.0, 15.0)
            } else {
                0.0
            }

            val js = String.format(
                java.util.Locale.US,
                "if(window.onAndroidPowerUpdate){window.onAndroidPowerUpdate(%.3f, %.2f, %b);}",
                eRemWh, pChgW, isUnstable
            )
            webView.evaluateJavascript(js, null)
        } catch (_: Exception) {
            // Keep running with last known or simulated values
        }
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun setTorch(on: Boolean) {
            runOnUiThread { setTorchSafe(on) }
        }
    }
}
