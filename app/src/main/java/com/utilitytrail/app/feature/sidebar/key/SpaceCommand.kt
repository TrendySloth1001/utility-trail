package com.utilitytrail.app.feature.sidebar.key

/** The only things done with ADB-level access: switching one of a fixed list of apps. */
data class SpaceCommand(
    val packageName: String,
    val change: Change,
) {
    enum class Change(
        val verb: String,
    ) {
        Stop("disable-user"),
        Enable("enable"),

        /** Back to how the phone came. */
        Default("default-state"),
    }

    init {
        require(packageName in PACKAGES)
    }

    val arguments: List<String> get() = listOf("pm", change.verb, "--user", "0", packageName)

    companion object {
        /**
         * Nothing's apps behind the key. Nothing OS 5 also has com.nothing.essentialintelligence, but that is the
         * "Intelligence toolkit" with the key's own settings, so it stays.
         */
        val PACKAGES =
            listOf("com.nothing.ntessentialspace", "com.nothing.ntessentialrecorder", "com.nothing.essentialapps")
    }
}
