package com.utilitytrail.app.feature.sidebar.overlay

import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Build
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.platform.ComposeView
import com.utilitytrail.app.core.data.AppsRepository
import com.utilitytrail.app.core.data.ClipsRepository
import com.utilitytrail.app.core.data.SidebarRepository
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.KeyAction
import com.utilitytrail.app.core.model.KeyMap
import com.utilitytrail.app.core.model.KeyTask
import com.utilitytrail.app.core.model.PanelTheme
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.FloatingAppLauncher
import com.utilitytrail.app.feature.sidebar.controls.ControlsState
import com.utilitytrail.app.feature.sidebar.controls.DeviceControls
import com.utilitytrail.app.feature.sidebar.key.EssentialKey
import com.utilitytrail.app.feature.sidebar.key.KeyAnchor
import com.utilitytrail.app.feature.sidebar.key.KeyTarget
import com.utilitytrail.app.feature.sidebar.key.anchor
import com.utilitytrail.app.feature.sidebar.key.essentialKeyPlace
import com.utilitytrail.app.feature.sidebar.overlay.panel.Hud
import com.utilitytrail.app.feature.sidebar.overlay.panel.PanelActions
import com.utilitytrail.app.feature.sidebar.overlay.panel.PanelState
import com.utilitytrail.app.feature.sidebar.overlay.panel.PanelTab
import com.utilitytrail.app.feature.sidebar.overlay.panel.SidebarPanel
import com.utilitytrail.app.feature.sidebar.stats.PerformanceMonitor
import com.utilitytrail.app.feature.sidebar.stats.PerformanceSample
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Everything the overlay needs from the rest of the app. */
class OverlayDependencies
    @Inject
    constructor(
        val apps: AppsRepository,
        val sidebar: SidebarRepository,
        val clips: ClipsRepository,
        val controls: DeviceControls,
        val performance: PerformanceMonitor,
        val launcher: FloatingAppLauncher,
        val essentialKey: EssentialKey,
    )

/** Owns the windows drawn over other apps: the edge handle, the panel and the stats HUD. Main thread only. */
class SidebarOverlay(
    private val context: Context,
    private val scope: CoroutineScope,
    private val dependencies: OverlayDependencies,
    private val onUserAction: () -> Unit,
) : KeyTarget {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val density = context.resources.displayMetrics.density

    private val settings = MutableStateFlow(SidebarSettings())

    /** Measures only while the stats tab or the HUD is on screen, and starts over after a longer break. */
    private val stats: StateFlow<List<PerformanceSample>> =
        dependencies.performance.history.stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000, replayExpirationMillis = 0),
            initialValue = emptyList(),
        )
    private var controls = ControlsState()
    private var sessionStartedAt: Long? = null
    private var lastTab = PanelTab.Apps

    private var handle: EdgeHandleView? = null
    private var move: HandleMove? = null
    private var panel: ComposeWindow? = null
    private var closeOpenPanel: () -> Unit = {}

    /** Counts up and down as the key moves through the apps. Null until the key picks one. */
    private val selection = MutableStateFlow<Int?>(null)

    /** The apps in the open panel, in order. */
    private var shownApps = emptyList<String>()

    /** Where the key is on the screen as it is turned now. Null unless the key opened the panel. */
    private val anchor = MutableStateFlow<KeyAnchor?>(null)
    private var hud: ComposeWindow? = null
    private var updates: Job? = null

    fun show(
        settings: SidebarSettings,
        inGame: Boolean,
    ) {
        // While the handle moves, its new place isn't stored yet.
        this.settings.value = if (move == null) settings else settings.withHandleOf(this.settings.value)
        sessionStartedAt = if (inGame) sessionStartedAt ?: SystemClock.elapsedRealtime() else null
        if (handle == null) {
            handle =
                EdgeHandleView(
                    context = context,
                    onOpen = { openPanel(at = null) },
                    onDragStart = ::pickUpHandle,
                    onDrag = ::dragHandle,
                    onDragEnd = ::dropHandle,
                ).also { windowManager.addView(it, handleParams()) }
            updates =
                scope.launch {
                    launch {
                        dependencies.controls.state.collect {
                            controls = it
                            placeHandle()
                        }
                    }
                    // If the user turns the key's service off, a hidden handle has to come back.
                    dependencies.essentialKey.isConnected.collect { placeHandle() }
                }
        }
        placeHandle()
        if (settings.showHud) showHud() else hideHud()
        dependencies.essentialKey.target = this.takeIf { settings.essentialKey }
    }

    fun hide() {
        if (handle == null) return
        dependencies.essentialKey.target = null
        updates?.cancel()
        move?.animator?.cancel()
        move = null
        closePanel()
        hideHud()
        handle?.let { windowManager.removeViewImmediate(it) }
        handle = null
        sessionStartedAt = null
        dependencies.controls.reset()
    }

    fun onScreenChanged() {
        placeHandle()
        if (anchor.value != null) anchor.value = keyAnchor()
    }

    // Essential Key

    override val keyMap: KeyMap
        get() = if (panel == null) settings.value.keyWhileClosed else settings.value.keyWhileOpen

    override fun run(task: KeyTask) {
        val controls = dependencies.controls
        when (task.action) {
            KeyAction.None -> {}

            KeyAction.OpenSidebar -> {
                openPanel(at = keyAnchor())
            }

            KeyAction.NextApp -> {
                selection.value = selection.value?.plus(1) ?: 0
            }

            KeyAction.PreviousApp -> {
                selection.value = (selection.value ?: 0) - 1
            }

            KeyAction.OpenSelected -> {
                val picked = selection.value ?: return
                if (shownApps.isNotEmpty()) openApp(shownApps[picked.mod(shownApps.size)])
            }

            KeyAction.CloseSidebar -> {
                closeOpenPanel()
            }

            KeyAction.OpenApp -> {
                task.app?.let(::openApp)
            }

            KeyAction.Screenshot, KeyAction.Notifications, KeyAction.QuickSettings, KeyAction.LockScreen -> {
                runOnSystem(task.action)
            }

            KeyAction.Flashlight -> {
                controls.setFlashlight(!controls.state.value.flashlight)
            }

            KeyAction.PlayPause -> {
                controls.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            }

            KeyAction.NextTrack -> {
                controls.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            }

            KeyAction.PreviousTrack -> {
                controls.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            }

            KeyAction.Mute -> {
                onUserAction()
                controls.refresh()
                controls.setMuted(!controls.state.value.muted)
            }

            KeyAction.DoNotDisturb -> {
                controls.refresh()
                controls.setDoNotDisturb(!controls.state.value.doNotDisturb)
            }

            KeyAction.Stats -> {
                updateSettings { it.copy(showHud = !it.showHud) }
            }
        }
    }

    private fun openApp(packageName: String) {
        closeOpenPanel()
        dependencies.launcher.launch(packageName)
    }

    /** The panel goes first, so it doesn't end up in a screenshot. */
    private fun runOnSystem(action: KeyAction) {
        val wasOpen = panel != null
        closeOpenPanel()
        scope.launch {
            if (wasOpen) delay(PANEL_GONE_MILLIS)
            dependencies.essentialKey.system?.invoke(action)
        }
    }

    private fun keyAnchor(): KeyAnchor {
        val place = essentialKeyPlace()

        @Suppress("DEPRECATION") // Its replacement needs a context tied to a display, which a service isn't.
        val rotation = windowManager.defaultDisplay.rotation
        return place.copy(height = settings.value.keyHeight ?: place.height).anchor(rotation)
    }

    private val isHandleHidden: Boolean
        get() =
            settings.value.canHideHandle && settings.value.hideHandle && dependencies.essentialKey.isConnected.value

    // Handle

    private fun placeHandle() {
        val handle = handle ?: return
        handle.settings = settings.value
        handle.visibility = if (isHandleHidden) View.INVISIBLE else View.VISIBLE
        handle.floating = move != null || settings.value.floatingAt != null
        windowManager.updateViewLayout(handle, handleParams())
    }

    private fun pickUpHandle(
        rawX: Float,
        rawY: Float,
    ) {
        val start = move?.center ?: geometry().center(settings.value)
        move?.animator?.cancel()
        val move = HandleMove(center = start, finger = Offset(rawX, rawY))
        this.move = move
        // Glides to the finger rather than jumping there.
        move.animate(CATCH_UP_MILLIS, DecelerateInterpolator()) { fraction ->
            move.caughtUp = fraction
            move.center = lerp(start, move.finger, fraction)
        }
    }

    private fun dragHandle(
        rawX: Float,
        rawY: Float,
    ) {
        val move = move ?: return
        move.finger = Offset(rawX, rawY)
        if (move.caughtUp == 1f) {
            move.center = move.finger
            placeHandle()
        }
    }

    private fun dropHandle() {
        val move = move ?: return
        move.animator?.cancel()
        val start = move.center
        settings.value = geometry().drop(settings.value, start)
        val end = geometry().center(settings.value)
        move.animate(SETTLE_MILLIS, OvershootInterpolator(SETTLE_TENSION), onEnd = ::saveHandle) { fraction ->
            move.center = lerp(start, end, fraction)
        }
    }

    private fun saveHandle() {
        move = null
        placeHandle()
        val moved = settings.value
        updateSettings { it.withHandleOf(moved) }
    }

    /** The handle on its way: under the finger, or gliding to where it was dropped. */
    private inner class HandleMove(
        var center: Offset,
        var finger: Offset,
    ) {
        var caughtUp = 0f
        var animator: ValueAnimator? = null

        fun animate(
            millis: Long,
            interpolator: TimeInterpolator,
            onEnd: () -> Unit = {},
            onFraction: (Float) -> Unit,
        ) {
            animator =
                ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = millis
                    this.interpolator = interpolator
                    addUpdateListener {
                        // A canceled animation reports once more after another one took over.
                        if (animator !== it) return@addUpdateListener
                        onFraction(it.animatedValue as Float)
                        placeHandle()
                        if (it.animatedFraction == 1f) {
                            animator = null
                            onEnd()
                        }
                    }
                    start()
                }
        }
    }

    private fun geometry() = HandleGeometry(screenSize().let { Size(it.x.toFloat(), it.y.toFloat()) }, density)

    /** The handle's window also carries out keep-awake and rotation lock, because it stays up the whole time. */
    @SuppressLint("RtlHardcoded") // The user picks a physical place, whatever the reading direction.
    private fun handleParams(): LayoutParams {
        val geometry = geometry()
        val center = move?.center ?: geometry.center(settings.value)
        val floating = move != null || settings.value.floatingAt != null
        val size = geometry.size(settings.value, floating)
        val left =
            when {
                floating -> center.x - size.width / 2
                settings.value.side == SidebarSide.Left -> 0f
                else -> center.x - size.width
            }
        return overlayParams(width = size.width.toInt(), height = size.height.toInt()).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = left.toInt()
            y = (center.y - size.height / 2).toInt()
            if (isHandleHidden) {
                // Android blocks touches under a window from another app unless it is fully transparent.
                flags = flags or LayoutParams.FLAG_NOT_TOUCHABLE
                alpha = 0f
            }
            if (controls.rotationLocked) screenOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
            if (controls.keepAwake) flags = flags or LayoutParams.FLAG_KEEP_SCREEN_ON
        }
    }

    // Panel

    private fun openPanel(at: KeyAnchor?) {
        if (panel != null) return
        anchor.value = at
        // Opened with the key, the first app is picked right away.
        selection.value = if (at != null && settings.value.keyWhileOpen.has(KeyAction.OpenSelected)) 0 else null
        onUserAction()
        dependencies.controls.refresh()
        dependencies.controls.followBrightness(true)
        handle?.handedOver = at != null || settings.value.floatingAt == null
        val startTab = lastTab
        val visible = MutableTransitionState(false).apply { targetState = true }
        val close = { visible.targetState = false }
        closeOpenPanel = close
        val actions =
            PanelActions(
                loadApps = {
                    dependencies.apps.installedApps().also { apps ->
                        val installed = apps.map { it.packageName }.toSet()
                        shownApps = settings.value.shortcuts.filter { it in installed }
                    }
                },
                openApp = ::openApp,
                editShortcuts = {
                    close()
                    dependencies.launcher.launch(context.packageName)
                },
                setHud = { on -> updateSettings { it.copy(showHud = on) } },
                controls = dependencies.controls,
                saveClipboard = ::saveClipboard,
                copyClip = ::copyClip,
                removeClip = { scope.launch { dependencies.clips.remove(it) } },
                close = close,
                onTabChange = { lastTab = it },
                onHidden = ::closePanel,
            )
        panel =
            ComposeWindow(overlayParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)) {
                val settings by settings.collectAsState()
                val controls by dependencies.controls.state.collectAsState()
                val clips by dependencies.clips.clips.collectAsState(initial = emptyList())
                val anchor by anchor.collectAsState()
                val selection by selection.collectAsState()
                val placed = anchor?.let { geometry().movedTo(settings, it) } ?: settings
                UtilityTrailTheme(darkTheme = settings.panelTheme != PanelTheme.Light) {
                    SidebarPanel(
                        visible = visible,
                        state =
                            PanelState(
                                placed,
                                stats,
                                controls,
                                clips,
                                sessionStartedAt,
                                startTab,
                                anchor,
                                selection,
                            ),
                        actions = actions,
                    )
                }
            }
    }

    private fun closePanel() {
        if (panel == null) return
        dependencies.controls.followBrightness(false)
        panel?.remove()
        panel = null
        closeOpenPanel = {}
        anchor.value = null
        selection.value = null
        handle?.handedOver = false
    }

    // Clipboard

    /** Android only lets the focused window read the clipboard, so the panel takes focus just for this. */
    private fun saveClipboard(onResult: (saved: Boolean) -> Unit) {
        val window = panel ?: return
        val view = window.view
        val finish = {
            val text = readClipboard()
            window.setFocusable(false)
            if (text != null) scope.launch { dependencies.clips.add(text) }
            onResult(text != null)
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(
            object : ViewTreeObserver.OnWindowFocusChangeListener {
                override fun onWindowFocusChanged(hasFocus: Boolean) {
                    if (!hasFocus) return
                    view.viewTreeObserver.removeOnWindowFocusChangeListener(this)
                    view.post { finish() }
                }
            },
        )
        window.setFocusable(true)
    }

    /** Skips anything the source app marked as sensitive, such as a password. */
    private fun readClipboard(): String? {
        val clip = context.getSystemService(ClipboardManager::class.java).primaryClip ?: return null
        val isSensitive =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                clip.description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) == true
        if (isSensitive || clip.itemCount == 0) return null
        return clip
            .getItemAt(0)
            .text
            ?.toString()
            ?.takeIf { it.isNotBlank() }
    }

    private fun copyClip(text: String) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, text))
    }

    // HUD

    private fun showHud() {
        hud?.let {
            it.update(hudParams())
            return
        }
        hud =
            ComposeWindow(hudParams()) {
                val controls by dependencies.controls.state.collectAsState()
                Hud(stats = stats, timerStartedAt = controls.timerStartedAt)
            }
    }

    private fun hideHud() {
        hud?.remove()
        hud = null
    }

    /**
     * Touches go through to the app below. Android only allows that for windows at most 80% opaque.
     */
    @SuppressLint("RtlHardcoded")
    private fun hudParams() =
        overlayParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            // The corner away from the handle.
            gravity = Gravity.TOP or if (settings.value.side == SidebarSide.Left) Gravity.RIGHT else Gravity.LEFT
            x = (HUD_MARGIN_X * density).toInt()
            y = (HUD_MARGIN_Y * density).toInt()
            flags = flags or LayoutParams.FLAG_NOT_TOUCHABLE
            alpha = HUD_OPACITY
        }

    // Shared

    private fun updateSettings(transform: (SidebarSettings) -> SidebarSettings) {
        scope.launch { dependencies.sidebar.update(transform) }
    }

    /** Not focusable, so the app below keeps focus and doesn't pause or bring back the system bars. */
    private fun overlayParams(
        width: Int,
        height: Int,
    ) = LayoutParams(
        width,
        height,
        LayoutParams.TYPE_APPLICATION_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_LAYOUT_IN_SCREEN or LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            fitInsetsTypes = 0
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun screenSize(): Point =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.maximumWindowMetrics.bounds.let { Point(it.width(), it.height()) }
        } else {
            @Suppress("DEPRECATION")
            Point().also { windowManager.defaultDisplay.getRealSize(it) }
        }

    /** A window with Compose content. Dark unless the content says otherwise, so it doesn't glare over a game. */
    private inner class ComposeWindow(
        private val params: LayoutParams,
        content: @Composable () -> Unit,
    ) {
        private val owner = OverlayOwner()
        val view: View =
            ComposeView(context).apply {
                owner.attachTo(this)
                setContent { UtilityTrailTheme(darkTheme = true, content = content) }
            }

        init {
            windowManager.addView(view, params)
        }

        fun update(params: LayoutParams) = windowManager.updateViewLayout(view, params)

        fun setFocusable(focusable: Boolean) {
            if (!view.isAttachedToWindow) return
            params.flags =
                if (focusable) {
                    params.flags and LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                } else {
                    params.flags or LayoutParams.FLAG_NOT_FOCUSABLE
                }
            update(params)
        }

        fun remove() {
            windowManager.removeView(view)
            owner.destroy()
        }
    }

    private companion object {
        const val CATCH_UP_MILLIS = 140L
        const val SETTLE_MILLIS = 320L
        const val SETTLE_TENSION = 1.4f
        const val PANEL_GONE_MILLIS = 350L
        const val HUD_OPACITY = 0.8f
        const val HUD_MARGIN_X = 16
        const val HUD_MARGIN_Y = 12
    }
}

private fun SidebarSettings.withHandleOf(other: SidebarSettings) =
    copy(side = other.side, position = other.position, floatingAt = other.floatingAt)
