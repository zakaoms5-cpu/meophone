package com.neondialer.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.neonDataStore: DataStore<Preferences> by preferencesDataStore(name = "neondialer_settings")

enum class UiStyle { GLASS, NEON, EXPRESSIVE }
enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AccentPalette(val group: UiStyle, val lightHex: Long, val darkHex: Long) {
    IOS_BLUE(UiStyle.GLASS, 0xFF007AFF, 0xFF0A84FF),
    INDIGO(UiStyle.GLASS, 0xFF5856D6, 0xFF7D7AFF),
    PURPLE(UiStyle.GLASS, 0xFFAF52DE, 0xFFBF5AF2),
    PINK(UiStyle.GLASS, 0xFFFF2D55, 0xFFFF375F),
    ORANGE(UiStyle.GLASS, 0xFFE67E00, 0xFFFF9F0A),
    GREEN(UiStyle.GLASS, 0xFF1FA346, 0xFF30D158),
    TEAL(UiStyle.GLASS, 0xFF0A9AB5, 0xFF64D2FF),
    NEON_CYAN(UiStyle.NEON, 0xFF00B8D9, 0xFF52E5FF),
    NEON_MAGENTA(UiStyle.NEON, 0xFFD81B9E, 0xFFFF4FD8),
    NEON_LIME(UiStyle.NEON, 0xFF6EA800, 0xFFB6FF3B),
    NEON_AMBER(UiStyle.NEON, 0xFFD98A00, 0xFFFFC23D),
    NEON_VIOLET(UiStyle.NEON, 0xFF7C4DFF, 0xFFA77BFF)
}

enum class ListBg {
    DEFAULT,
    LIGHT_GREY,
    BEIGE,
    MINT,
    SKY,
    LAVENDER,
    PINK,
    GRAPHITE,
    AMOLED,
    GLASS,
    PREMIUM_GLASS
}

enum class BlurMode { AUTO, OFF }

enum class KeypadSkin {
    IOS,
    PIXEL,
    HUAWEI,
    NOTHING,
    CLASSIC,
    PREMIUM_GLASS
}

enum class KeypadFont {
    AUTO,
    VAZIRMATN,
    SYSTEM,
    ROUNDED,
    THIN,
    MONO,
    DOT,
    CUSTOM
}

enum class CallButtonStyle {
    IOS26,
    CLASSIC,
    HARMONY,
    NOTHING,
    PREMIUM_GLASS
}

enum class AnswerStyle {
    IOS,
    PIXEL,
    HUAWEI,
    ASUS,
    HONOR,
    NOTHING
}

enum class CallBackground {
    MATTE,
    BLURRED_PHOTO,
    WALLPAPER
}

enum class IncomingStyle {
    FULL_SCREEN,
    BANNER
}

enum class ButtonShape {
    ROUND,
    SQUIRCLE
}

enum class ButtonFill {
    GLASS,
    SOLID
}

enum class CallControlButton {
    MUTE,
    KEYPAD,
    AUDIO,
    HOLD,
    ADD_CALL,
    MERGE,
    MESSAGE
}

enum class CalendarMode {
    AUTO,
    GREGORIAN,
    JALALI
}

enum class DefaultTabPref {
    FAVORITES,
    RECENTS,
    CONTACTS,
    KEYPAD
}

enum class SwipeAction {
    NONE,
    CALL,
    MESSAGE,
    WHATSAPP,
    DELETE,
    BLOCK
}

enum class AppLanguage(val tag: String, val displayName: String, val isRtl: Boolean) {
    ENGLISH("en", "English", false),
    ARABIC("ar", "العربية", true),
    PERSIAN("fa", "فارسی", true),
    GERMAN("de", "Deutsch", false),
    FRENCH("fr", "Français", false),
    HINDI("hi", "हिन्दी", false),
    CHINESE("zh", "中文", false),
    KOREAN("ko", "한국어", false),
    JAPANESE("ja", "日本語", false),
    URDU("ur", "اردو", true),
    PASHTO("ps", "پښتو", true)
}

enum class LauncherIcon(val aliasName: String) {
    GLASS_WHITE("com.neondialer.app.IconGlassWhite"),
    NEON("com.neondialer.app.IconNeon"),
    BUBBLE("com.neondialer.app.IconBubble"),
    MATERIAL("com.neondialer.app.IconMaterial"),
    GLASS_BLACK("com.neondialer.app.IconGlassBlack"),
    SUNSET("com.neondialer.app.IconSunset"),
    DOT_MATRIX("com.neondialer.app.IconDotMatrix")
}

data class AppSettings(
    val uiStyle: UiStyle = UiStyle.GLASS,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accent: AccentPalette = AccentPalette.IOS_BLUE,
    val listBg: ListBg = ListBg.PREMIUM_GLASS,
    val blurMode: BlurMode = BlurMode.AUTO,
    val keypadSkin: KeypadSkin = KeypadSkin.IOS,
    val keypadScale: Float = 1.0f,
    val keypadFont: KeypadFont = KeypadFont.AUTO,
    val customFontPath: String? = null,
    val keypadHaptics: Boolean = true,
    val keypadTones: Boolean = true,
    val callButtonStyle: CallButtonStyle = CallButtonStyle.IOS26,
    val buttonShape: ButtonShape = ButtonShape.ROUND,
    val buttonFill: ButtonFill = ButtonFill.GLASS,
    val answerStyle: AnswerStyle = AnswerStyle.IOS,
    val callBackground: CallBackground = CallBackground.BLURRED_PHOTO,
    val callBlur: Float = 26f,
    val callButtons: List<CallControlButton> = listOf(
        CallControlButton.MUTE,
        CallControlButton.KEYPAD,
        CallControlButton.AUDIO,
        CallControlButton.HOLD,
        CallControlButton.ADD_CALL,
        CallControlButton.MESSAGE
    ),
    val incomingStyle: IncomingStyle = IncomingStyle.FULL_SCREEN,
    val swipeStart: SwipeAction = SwipeAction.MESSAGE,
    val swipeEnd: SwipeAction = SwipeAction.DELETE,
    val flashAlert: Boolean = false,
    val recordingEnabled: Boolean = false,
    val autoRecord: Boolean = false,
    val recordingConsentAccepted: Boolean = false,
    val preferredSimId: String? = null,
    val defaultTab: DefaultTabPref = DefaultTabPref.RECENTS,
    val fontScale: Float = 1.0f,
    val calendarMode: CalendarMode = CalendarMode.AUTO,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val launcherIcon: LauncherIcon = LauncherIcon.GLASS_WHITE,
    val wallpaperPath: String? = null,
    val inCallWallpaperPath: String? = null
)

object AppSettingsStore {
    private object Keys {
        val UI_STYLE = stringPreferencesKey("ui_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
        val LIST_BG = stringPreferencesKey("list_bg")
        val BLUR_MODE = stringPreferencesKey("blur_mode")
        val KEYPAD_SKIN = stringPreferencesKey("keypad_skin")
        val KEYPAD_SCALE = floatPreferencesKey("keypad_scale")
        val KEYPAD_FONT = stringPreferencesKey("keypad_font")
        val CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
        val KEYPAD_HAPTICS = booleanPreferencesKey("keypad_haptics")
        val KEYPAD_TONES = booleanPreferencesKey("keypad_tones")
        val CALL_BUTTON_STYLE = stringPreferencesKey("call_button_style")
        val BUTTON_SHAPE = stringPreferencesKey("button_shape")
        val BUTTON_FILL = stringPreferencesKey("button_fill")
        val ANSWER_STYLE = stringPreferencesKey("answer_style")
        val CALL_BACKGROUND = stringPreferencesKey("call_background")
        val CALL_BLUR = floatPreferencesKey("call_blur")
        val CALL_BUTTONS = stringPreferencesKey("call_buttons")
        val INCOMING_STYLE = stringPreferencesKey("incoming_style")
        val SWIPE_START = stringPreferencesKey("swipe_start")
        val SWIPE_END = stringPreferencesKey("swipe_end")
        val FLASH_ALERT = booleanPreferencesKey("flash_alert")
        val RECORDING_ENABLED = booleanPreferencesKey("recording_enabled")
        val AUTO_RECORD = booleanPreferencesKey("auto_record")
        val RECORDING_CONSENT = booleanPreferencesKey("recording_consent")
        val PREFERRED_SIM_ID = stringPreferencesKey("preferred_sim_id")
        val DEFAULT_TAB = stringPreferencesKey("default_tab")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val CALENDAR_MODE = stringPreferencesKey("calendar_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val LAUNCHER_ICON = stringPreferencesKey("launcher_icon")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val INCALL_WALLPAPER_PATH = stringPreferencesKey("incall_wallpaper_path")
    }

    @Volatile
    private var appContext: Context? = null

    private val fallbackFlow = MutableStateFlow(AppSettings())

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun observe(context: Context = requireNotNull(appContext)): Flow<AppSettings> =
        context.neonDataStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(androidx.datastore.preferences.core.emptyPreferences())
                } else {
                    throw error
                }
            }
            .map { prefs ->
                AppSettings(
                    uiStyle = prefs[Keys.UI_STYLE].enumOrDefault(UiStyle.GLASS),
                    themeMode = prefs[Keys.THEME_MODE].enumOrDefault(ThemeMode.LIGHT),
                    accent = prefs[Keys.ACCENT].enumOrDefault(AccentPalette.IOS_BLUE),
                    listBg = prefs[Keys.LIST_BG].enumOrDefault(ListBg.PREMIUM_GLASS),
                    blurMode = prefs[Keys.BLUR_MODE].enumOrDefault(BlurMode.AUTO),
                    keypadSkin = prefs[Keys.KEYPAD_SKIN].enumOrDefault(KeypadSkin.IOS),
                    keypadScale = (prefs[Keys.KEYPAD_SCALE] ?: 1.0f).coerceIn(0.8f, 1.3f),
                    keypadFont = prefs[Keys.KEYPAD_FONT].enumOrDefault(KeypadFont.AUTO),
                    customFontPath = prefs[Keys.CUSTOM_FONT_PATH],
                    keypadHaptics = prefs[Keys.KEYPAD_HAPTICS] ?: true,
                    keypadTones = prefs[Keys.KEYPAD_TONES] ?: true,
                    callButtonStyle = prefs[Keys.CALL_BUTTON_STYLE].enumOrDefault(CallButtonStyle.IOS26),
                    buttonShape = prefs[Keys.BUTTON_SHAPE].enumOrDefault(ButtonShape.ROUND),
                    buttonFill = prefs[Keys.BUTTON_FILL].enumOrDefault(ButtonFill.GLASS),
                    answerStyle = prefs[Keys.ANSWER_STYLE].enumOrDefault(AnswerStyle.IOS),
                    callBackground = prefs[Keys.CALL_BACKGROUND].enumOrDefault(CallBackground.BLURRED_PHOTO),
                    callBlur = (prefs[Keys.CALL_BLUR] ?: 26f).coerceIn(0f, 48f),
                    callButtons = prefs[Keys.CALL_BUTTONS]
                        ?.split(",")
                        ?.mapNotNull { name -> runCatching { CallControlButton.valueOf(name) }.getOrNull() }
                        ?.takeIf { it.isNotEmpty() }
                        ?: listOf(
                            CallControlButton.MUTE,
                            CallControlButton.KEYPAD,
                            CallControlButton.AUDIO,
                            CallControlButton.HOLD,
                            CallControlButton.ADD_CALL,
                            CallControlButton.MESSAGE
                        ),
                    incomingStyle = prefs[Keys.INCOMING_STYLE].enumOrDefault(IncomingStyle.FULL_SCREEN),
                    swipeStart = prefs[Keys.SWIPE_START].enumOrDefault(SwipeAction.MESSAGE),
                    swipeEnd = prefs[Keys.SWIPE_END].enumOrDefault(SwipeAction.DELETE),
                    flashAlert = prefs[Keys.FLASH_ALERT] ?: false,
                    recordingEnabled = prefs[Keys.RECORDING_ENABLED] ?: false,
                    autoRecord = prefs[Keys.AUTO_RECORD] ?: false,
                    recordingConsentAccepted = prefs[Keys.RECORDING_CONSENT] ?: false,
                    preferredSimId = prefs[Keys.PREFERRED_SIM_ID],
                    defaultTab = prefs[Keys.DEFAULT_TAB].enumOrDefault(DefaultTabPref.RECENTS),
                    fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
                    calendarMode = prefs[Keys.CALENDAR_MODE].enumOrDefault(CalendarMode.AUTO),
                    language = prefs[Keys.LANGUAGE].enumOrDefault(AppLanguage.ENGLISH),
                    launcherIcon = prefs[Keys.LAUNCHER_ICON].enumOrDefault(LauncherIcon.GLASS_WHITE),
                    wallpaperPath = prefs[Keys.WALLPAPER_PATH],
                    inCallWallpaperPath = prefs[Keys.INCALL_WALLPAPER_PATH]
                ).also { fallbackFlow.value = it }
            }

    val currentSnapshot: StateFlow<AppSettings> = fallbackFlow

    suspend fun update(context: Context, transform: (AppSettings) -> AppSettings) {
        val current = fallbackFlow.value
        val updated = transform(current)
        fallbackFlow.value = updated
        context.neonDataStore.edit { prefs ->
            prefs[Keys.UI_STYLE] = updated.uiStyle.name
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.ACCENT] = updated.accent.name
            prefs[Keys.LIST_BG] = updated.listBg.name
            prefs[Keys.BLUR_MODE] = updated.blurMode.name
            prefs[Keys.KEYPAD_SKIN] = updated.keypadSkin.name
            prefs[Keys.KEYPAD_SCALE] = updated.keypadScale.coerceIn(0.8f, 1.3f)
            prefs[Keys.KEYPAD_FONT] = updated.keypadFont.name
            if (updated.customFontPath != null) prefs[Keys.CUSTOM_FONT_PATH] = updated.customFontPath
            else prefs.remove(Keys.CUSTOM_FONT_PATH)
            prefs[Keys.KEYPAD_HAPTICS] = updated.keypadHaptics
            prefs[Keys.KEYPAD_TONES] = updated.keypadTones
            prefs[Keys.CALL_BUTTON_STYLE] = updated.callButtonStyle.name
            prefs[Keys.BUTTON_SHAPE] = updated.buttonShape.name
            prefs[Keys.BUTTON_FILL] = updated.buttonFill.name
            prefs[Keys.ANSWER_STYLE] = updated.answerStyle.name
            prefs[Keys.CALL_BACKGROUND] = updated.callBackground.name
            prefs[Keys.CALL_BLUR] = updated.callBlur.coerceIn(0f, 48f)
            prefs[Keys.CALL_BUTTONS] = updated.callButtons.joinToString(",") { it.name }
            prefs[Keys.INCOMING_STYLE] = updated.incomingStyle.name
            prefs[Keys.SWIPE_START] = updated.swipeStart.name
            prefs[Keys.SWIPE_END] = updated.swipeEnd.name
            prefs[Keys.FLASH_ALERT] = updated.flashAlert
            prefs[Keys.RECORDING_ENABLED] = updated.recordingEnabled
            prefs[Keys.AUTO_RECORD] = updated.autoRecord
            prefs[Keys.RECORDING_CONSENT] = updated.recordingConsentAccepted
            if (updated.preferredSimId != null) prefs[Keys.PREFERRED_SIM_ID] = updated.preferredSimId
            else prefs.remove(Keys.PREFERRED_SIM_ID)
            prefs[Keys.DEFAULT_TAB] = updated.defaultTab.name
            prefs[Keys.FONT_SCALE] = updated.fontScale.coerceIn(0.85f, 1.25f)
            prefs[Keys.CALENDAR_MODE] = updated.calendarMode.name
            prefs[Keys.LANGUAGE] = updated.language.name
            prefs[Keys.LAUNCHER_ICON] = updated.launcherIcon.name
            if (updated.wallpaperPath != null) prefs[Keys.WALLPAPER_PATH] = updated.wallpaperPath
            else prefs.remove(Keys.WALLPAPER_PATH)
            if (updated.inCallWallpaperPath != null) prefs[Keys.INCALL_WALLPAPER_PATH] = updated.inCallWallpaperPath
            else prefs.remove(Keys.INCALL_WALLPAPER_PATH)
        }
    }

    private inline fun <reified T : Enum<T>> String?.enumOrDefault(default: T): T {
        if (this == null) return default
        return runCatching { enumValueOf<T>(this) }.getOrDefault(default)
    }
}
