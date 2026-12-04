package com.example.mymoney

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.Surface
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.WindowInsetsControllerCompat
import com.example.mymoney.data.local.SqliteLocalFinanceStore
import com.example.mymoney.notification.ReminderScheduler
import com.example.mymoney.notification.VcnMessagingService
import com.example.mymoney.ui.theme.AndroidzTheme
import com.example.mymoney.ui.viewmodel.AuthViewModel
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import com.example.mymoney.util.VcnFeedbackManager
import kotlin.math.hypot

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()
    private val financeViewModel: FinanceViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Kết quả cấp quyền thông báo cho Android 13+ (phục vụ nhận FCM và nhắc nhở)
    }

    private var touchDownX = 0f
    private var touchDownY = 0f
    private var touchDownTime = 0L
    private var touchSlopPx = 24f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        touchSlopPx = ViewConfiguration.get(this).scaledTouchSlop.toFloat()
        financeViewModel.attachLocalStore(SqliteLocalFinanceStore(applicationContext))
        VcnFeedbackManager.init(this)
        VcnFeedbackManager.attachRootView(window.decorView)
        ReminderScheduler.ensureNotificationChannel(this)
        VcnMessagingService.subscribeToAllUsersTopic()
        requestNotificationPermissionOnceIfNeeded()

        enableEdgeToEdge()
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        setContent {
            AndroidzTheme {
                Surface {
                    AuthApp(
                        authViewModel = authViewModel,
                        financeViewModel = financeViewModel
                    )
                }
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev != null) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    touchDownX = ev.rawX
                    touchDownY = ev.rawY
                    touchDownTime = ev.eventTime
                }
                MotionEvent.ACTION_UP -> {
                    val moved = hypot(ev.rawX - touchDownX, ev.rawY - touchDownY)
                    val duration = ev.eventTime - touchDownTime
                    val handled = super.dispatchTouchEvent(ev)
                    // Chỉ phát âm chạm cho thao tác bấm thực sự (không phát khi cuộn/kéo)
                    if (moved <= touchSlopPx && duration in 0..450) {
                        VcnFeedbackManager.playGlobalTapIfSilent(window.decorView)
                    }
                    return handled
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onDestroy() {
        VcnFeedbackManager.attachRootView(null)
        super.onDestroy()
    }

    private fun requestNotificationPermissionOnceIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return

        val prefs = getSharedPreferences("vcn_ui_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("fcm_notif_prompted", false)) {
            prefs.edit { putBoolean("fcm_notif_prompted", true) }
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
