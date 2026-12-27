package com.utilitytrail.app.feature.sidebar.fps

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FrameRateReaderTest {
    @Test
    fun `finds the game behind a floating window`() {
        val stacks =
            root(display = 7, mode = "fullscreen", app = "com.other.screen") +
                root(display = 0, mode = "windowform", app = "com.whatsapp") +
                root(display = 0, mode = "fullscreen", app = "com.hidden", visible = false) +
                root(display = 0, mode = "fullscreen", app = GAME)

        assertThat(mainApp(stacks)).isEqualTo(GAME)
    }

    @Test
    fun `there is no app on the home screen`() {
        val stacks =
            root(display = 0, mode = "fullscreen", app = "com.launcher", type = "home") +
                root(display = 0, mode = "fullscreen", app = GAME, visible = false)

        assertThat(mainApp(stacks)).isNull()
        assertThat(mainApp("")).isNull()
    }

    @Test
    fun `reads the game surface and not its window or helper layers`() {
        assertThat(surfacesOf(GAME, LAYERS)).containsExactly("5c1 SurfaceView[$GAME/.Main](BLAST)#15")
    }

    @Test
    fun `reads the window of an app without a game surface`() {
        assertThat(surfacesOf("com.whatsapp", LAYERS)).containsExactly("VRI-com.whatsapp/.Home#20")
    }

    @Test
    fun `understands the layer names of Android 14`() {
        val layers = "RequestedLayerState{SurfaceView[$GAME/.Main](BLAST)#15 parentId=14 relativeParentId=1}"

        assertThat(surfacesOf(GAME, layers)).containsExactly("SurfaceView[$GAME/.Main](BLAST)#15")
    }

    @Test
    fun `measures steady frame rates`() {
        assertThat(frameRate(frames(count = 63, perSecond = 30), NOW)).isWithin(1f).of(30f)
        assertThat(frameRate(frames(count = 63, perSecond = 60), NOW)).isWithin(1f).of(60f)
        assertThat(frameRate(frames(count = 63, perSecond = 120), NOW)).isWithin(1f).of(120f)
        assertThat(frameRate(frames(count = 127, perSecond = 120), NOW)).isWithin(1f).of(120f)
    }

    @Test
    fun `two quick frames on a still screen are not a high frame rate`() {
        assertThat(frameRate(frames(count = 2, perSecond = 120), NOW)).isEqualTo(2f)
    }

    @Test
    fun `is zero when nothing was drawn lately`() {
        assertThat(frameRate(frames(count = 63, perSecond = 60), NOW + 2 * SECOND)).isEqualTo(0f)
        assertThat(frameRate("8333333\n0\t0\t0\n", NOW)).isEqualTo(0f)
        assertThat(frameRate("", NOW)).isEqualTo(0f)
    }

    @Test
    fun `ignores frames that are not on screen yet`() {
        val pending = "1\t${Long.MAX_VALUE}\t1\n"

        assertThat(frameRate(frames(count = 63, perSecond = 60) + pending, NOW)).isWithin(1f).of(60f)
    }

    @Test
    fun `reports the busiest surface of the app on screen`() {
        val reader =
            FrameRateReader { command ->
                when (command.last()) {
                    "--list" -> "SurfaceView[$GAME/.Ad]#1\nSurfaceView[$GAME/.Main]#2"
                    "SurfaceView[$GAME/.Ad]#1" -> frames(count = 63, perSecond = 10)
                    else -> frames(count = 63, perSecond = 60)
                }
            }

        assertThat(reader.read(setOf(GAME), NOW)).isWithin(1f).of(60f)
    }

    @Test
    fun `measures nothing without an app on screen`() {
        val reader = FrameRateReader { error("Must not ask the system") }

        assertThat(reader.read(emptySet(), NOW)).isNull()
    }

    @Test
    fun `measures the game and not the app floating over it`() {
        val visible = setOf(GAME, "com.instagram.android")

        assertThat(appsToMeasure(visible) { it == GAME }).containsExactly(GAME)
        assertThat(appsToMeasure(visible) { false }).isEqualTo(visible)
    }

    private fun root(
        display: Int,
        mode: String,
        app: String,
        visible: Boolean = true,
        type: String = "standard",
    ) = """
        |RootTask id=1 bounds=[0,0][1080,2400] displayId=$display userId=0
        | configuration={1.0 winConfig={ mWindowingMode=$mode mActivityType=$type mRotation=ROTATION_0}}
        |  taskId=1: $app/$app.Main bounds=[0,0][1080,2400] userId=0 visible=$visible topActivity=ComponentInfo{$app/$app.Main}
        |
        """.trimMargin()

    /** The last frame was shown at [NOW]. */
    private fun frames(
        count: Int,
        perSecond: Int,
    ) = (count - 1 downTo 0).joinToString(separator = "", prefix = "8333333\n") {
        val shownAt = NOW - it * SECOND / perSecond
        "${shownAt - 1000}\t$shownAt\t${shownAt - 500}\n"
    }

    private companion object {
        const val GAME = "com.example.game"
        const val SECOND = 1_000_000_000L
        const val NOW = 500 * SECOND
        val LAYERS =
            """
            a32 $GAME/.Main#11
            ActivityRecord{155 u0 $GAME/.Main t2339}#12
            d8a ActivityRecordInputSink $GAME/.Main#13
            Background for 5c1 SurfaceView[$GAME/.Main]#14
            5c1 SurfaceView[$GAME/.Main](BLAST)#15
            VRI-$GAME/.Main#16
            Bounds for - $GAME/.Main#17
            VRI-com.whatsapp/.Home#20
            """.trimIndent()
    }
}
