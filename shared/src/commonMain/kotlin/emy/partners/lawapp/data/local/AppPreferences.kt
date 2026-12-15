package emy.partners.lawapp.data.local

enum class AppLanguage(val code: String) {
    French("fr"),
    English("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: French
    }
}

data class AppUiSettings(
    val darkMode: Boolean = false,
    val language: AppLanguage = AppLanguage.French,
    val playVideoInBackground: Boolean = false,
)

object AppPreferences {
    private const val KEY_DARK = "lawapp_dark_mode"
    private const val KEY_LANG = "lawapp_language"
    private const val KEY_VIDEO_BG = "lawapp_play_video_in_background"

    private val store: LocalStore by lazy { createLocalStore() }

    fun load(): AppUiSettings = AppUiSettings(
        darkMode = store.getString(KEY_DARK)?.toBooleanStrictOrNull() ?: false,
        language = AppLanguage.fromCode(store.getString(KEY_LANG)),
        playVideoInBackground = store.getString(KEY_VIDEO_BG)?.toBooleanStrictOrNull() ?: false,
    )

    fun save(settings: AppUiSettings) {
        store.putString(KEY_DARK, settings.darkMode.toString())
        store.putString(KEY_LANG, settings.language.code)
        store.putString(KEY_VIDEO_BG, settings.playVideoInBackground.toString())
    }

    fun update(block: (AppUiSettings) -> AppUiSettings): AppUiSettings {
        val next = block(load())
        save(next)
        return next
    }
}
