package com.utilitytrail.app.core.model

/** Ways to press the Essential Key. [key] is what gets stored. */
enum class KeyGesture(
    val key: String,
) {
    Press("press"),
    PressTwice("press_twice"),
    PressThrice("press_thrice"),
    Hold("hold"),
}

/** What the Essential Key can do. [key] is what gets stored. */
enum class KeyAction(
    val key: String,
    /** Whether it makes sense while the sidebar is closed, or open. */
    val whileClosed: Boolean = true,
    val whileOpen: Boolean = true,
) {
    None("none"),
    OpenSidebar("open_sidebar", whileOpen = false),
    NextApp("next_app", whileClosed = false),
    PreviousApp("previous_app", whileClosed = false),
    OpenSelected("open_selected", whileClosed = false),
    CloseSidebar("close_sidebar", whileClosed = false),
    OpenApp("open_app"),
    Screenshot("screenshot"),
    Flashlight("flashlight"),
    PlayPause("play_pause"),
    NextTrack("next_track"),
    PreviousTrack("previous_track"),
    Mute("mute"),
    DoNotDisturb("do_not_disturb"),
    Stats("stats"),
    Notifications("notifications"),
    QuickSettings("quick_settings"),
    LockScreen("lock_screen"),
}

data class KeyTask(
    val action: KeyAction,
    /** Package name, only for [KeyAction.OpenApp]. */
    val app: String? = null,
)

/** What each way to press the key does. */
@ConsistentCopyVisibility
data class KeyMap private constructor(
    /** Only presses that do something, so equal setups are equal. */
    private val tasks: Map<KeyGesture, KeyTask>,
) {
    constructor(vararg actions: Pair<KeyGesture, KeyAction>) :
        this(used(actions.associate { (gesture, action) -> gesture to KeyTask(action) }))

    operator fun get(gesture: KeyGesture): KeyTask = tasks[gesture] ?: Unset

    fun isUsed(gesture: KeyGesture): Boolean = this[gesture].action != KeyAction.None

    fun has(action: KeyAction): Boolean = tasks.values.any { it.action == action }

    fun with(
        gesture: KeyGesture,
        task: KeyTask,
    ): KeyMap = KeyMap(used(tasks + (gesture to task)))

    /** Package names never contain the separators. */
    fun encode(): String =
        tasks.entries.joinToString(";") { (gesture, task) ->
            listOfNotNull(gesture.key, task.action.key, task.app).joinToString("=")
        }

    companion object {
        private val Unset = KeyTask(KeyAction.None)

        private fun used(tasks: Map<KeyGesture, KeyTask>) = tasks.filterValues { it.action != KeyAction.None }

        val WhileClosed = KeyMap(KeyGesture.Press to KeyAction.OpenSidebar)
        val WhileOpen =
            KeyMap(
                KeyGesture.Press to KeyAction.NextApp,
                KeyGesture.PressTwice to KeyAction.CloseSidebar,
                KeyGesture.Hold to KeyAction.OpenSelected,
            )

        /** Leaves out anything a newer version may have stored. */
        fun decode(stored: String): KeyMap = KeyMap(used(stored.split(";").mapNotNull(::decodeEntry).toMap()))

        private fun decodeEntry(entry: String): Pair<KeyGesture, KeyTask>? {
            val parts = entry.split("=")
            val gesture = KeyGesture.entries.find { it.key == parts[0] } ?: return null
            val action = KeyAction.entries.find { it.key == parts.getOrNull(1) } ?: return null
            return gesture to KeyTask(action, parts.getOrNull(2))
        }
    }
}
