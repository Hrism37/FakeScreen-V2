package com.fakescreen.app.floating

import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.fakescreen.app.appContainer
import com.fakescreen.app.core.AppConstants
import com.fakescreen.app.core.AppLog
import com.fakescreen.app.overlay.OverlayLifecycleOwner
import com.fakescreen.app.service.FakeScreenService
import com.fakescreen.app.service.NotificationHelper
import com.fakescreen.app.ui.theme.FakeScreenTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * User-enabled floating shortcut ball that lives above other apps.
 *
 * Tap starts a simulated screen-off session with the current default mode;
 * drag moves the ball and the position is remembered. While a session is
 * active the ball is removed from WindowManager and is added back as soon as
 * the session ends. The service is foreground only so that the window is not
 * tied to MainActivity's lifetime; it does not poll or hold a wake lock.
 */
class FloatingBallService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private var ballView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var ballStarted = false
    private var sessionActive = false
    private var posX = 0f
    private var posY = 0f

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        promoteToForeground()
        AppLog.i("Floating ball service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Every startForegroundService() call must be matched by a
        // startForeground() call, even if the service was already running.
        promoteToForeground()
        // "关闭悬浮球" notification action: remember the choice so the ball is
        // not restarted the next time the app comes to the foreground.
        if (intent?.action == AppConstants.ACTION_STOP_FLOATING_BALL) {
            scope.launch {
                appContainer.settingsRepository.setFloatingBallEnabled(false)
                stopSelf()
            }
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            AppLog.w("Floating ball: overlay permission missing")
            stopSelf()
            return START_NOT_STICKY
        }
        if (!ballStarted) {
            ballStarted = true
            scope.launch {
                val settings = try {
                    appContainer.settingsRepository.settings.first()
                } catch (t: Throwable) {
                    AppLog.e("Floating ball could not read settings", t)
                    null
                }
                if (settings == null || !settings.floatingBallEnabled) {
                    AppLog.i("Floating ball is switched off, stopping")
                    stopSelf()
                    return@launch
                }
                observeSession()
            }
        }
        return START_STICKY
    }

    private fun observeSession() {
        scope.launch {
            appContainer.sessionState.state
                .map { it.active }
                .distinctUntilChanged()
                .collect { active ->
                    sessionActive = active
                    if (active) hideBall() else showBall()
                    updateNotification()
                }
        }
    }

    private fun showBall() {
        if (ballView != null) return
        if (!Settings.canDrawOverlays(this)) {
            AppLog.w("Floating ball: overlay permission missing, not showing")
            return
        }
        val size = dp(BALL_SIZE_DP)
        val bounds = screenBounds()
        val stored = FloatingBallStore.load(this)
        if (stored != null) {
            posX = stored.first.toFloat()
            posY = stored.second.toFloat()
        } else {
            posX = (bounds.width() - size - dp(8)).toFloat()
            posY = ((bounds.height() - size) / 2f)
        }
        clampTo(bounds, size)

        val owner = OverlayLifecycleOwner().also { it.onCreate() }
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                FakeScreenTheme {
                    FloatingBallContent(
                        onTap = { startSessionFromBall() },
                        onDrag = { dx, dy -> moveBall(dx, dy) },
                        onDragEnd = { savePosition() },
                    )
                }
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            title = "FakeScreenFloatingBall"
            x = posX.roundToInt()
            y = posY.roundToInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        try {
            windowManager.addView(view, params)
            ballView = view
            layoutParams = params
            lifecycleOwner = owner
            AppLog.i("Floating ball shown at (${params.x}, ${params.y})")
        } catch (t: Throwable) {
            AppLog.e("Unable to add floating ball window", t)
            owner.onDestroy()
        }
    }

    private fun hideBall() {
        val view = ballView ?: return
        savePosition()
        ballView = null
        layoutParams = null
        try {
            windowManager.removeView(view)
        } catch (t: Throwable) {
            AppLog.w("Floating ball remove failed", t)
        }
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
    }

    private fun moveBall(dx: Float, dy: Float) {
        val params = layoutParams ?: return
        val view = ballView ?: return
        val bounds = screenBounds()
        posX += dx
        posY += dy
        clampTo(bounds, dp(BALL_SIZE_DP))
        params.x = posX.roundToInt()
        params.y = posY.roundToInt()
        try {
            windowManager.updateViewLayout(view, params)
        } catch (t: Throwable) {
            AppLog.w("Floating ball move failed", t)
        }
    }

    private fun clampTo(bounds: Rect, size: Int) {
        val maxX = (bounds.width() - size).coerceAtLeast(0)
        val maxY = (bounds.height() - size).coerceAtLeast(0)
        posX = posX.coerceIn(0f, maxX.toFloat())
        posY = posY.coerceIn(0f, maxY.toFloat())
    }

    private fun savePosition() {
        val params = layoutParams ?: return
        FloatingBallStore.save(this, params.x, params.y)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val view = ballView ?: return
        val params = layoutParams ?: return
        clampTo(screenBounds(), dp(BALL_SIZE_DP))
        params.x = posX.roundToInt()
        params.y = posY.roundToInt()
        try {
            windowManager.updateViewLayout(view, params)
        } catch (t: Throwable) {
            AppLog.w("Floating ball rotation update failed", t)
        }
    }

    private fun startSessionFromBall() {
        if (appContainer.sessionState.state.value.active) return
        scope.launch {
            if (!appContainer.passwordManager.hasPin()) {
                NotificationHelper.notifyAlert(
                    this@FloatingBallService,
                    "无法开始模拟息屏",
                    "请先打开 FakeScreen 设置 PIN 密码。",
                )
                return@launch
            }
            val settings = appContainer.settingsRepository.settings.first()
            val intent = Intent(this@FloatingBallService, FakeScreenService::class.java).apply {
                action = AppConstants.ACTION_START_SESSION
                putExtra(AppConstants.EXTRA_MODE, settings.defaultMode.name)
            }
            try {
                ContextCompat.startForegroundService(this@FloatingBallService, intent)
            } catch (t: Throwable) {
                AppLog.e("Floating ball could not start session service", t)
                NotificationHelper.notifyAlert(
                    this@FloatingBallService,
                    "无法开始模拟息屏",
                    "系统拒绝了服务启动，请先打开 FakeScreen 再试。",
                )
            }
        }
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        try {
            manager.notify(
                AppConstants.FLOATING_NOTIFICATION_ID,
                NotificationHelper.buildFloatingBallNotification(this, sessionActive),
            )
        } catch (t: Throwable) {
            AppLog.w("Unable to update floating ball notification", t)
        }
    }

    private fun promoteToForeground() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(
                this,
                AppConstants.FLOATING_NOTIFICATION_ID,
                NotificationHelper.buildFloatingBallNotification(this, sessionActive),
                type,
            )
        } catch (t: Throwable) {
            AppLog.e("Floating ball startForeground failed", t)
        }
    }

    override fun onDestroy() {
        hideBall()
        scope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        AppLog.i("Floating ball service destroyed")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun screenBounds(): Rect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return windowManager.currentWindowMetrics.bounds
        }
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        return Rect(0, 0, metrics.widthPixels, metrics.heightPixels)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    companion object {
        private const val BALL_SIZE_DP = 58
    }
}
