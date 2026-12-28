package com.rootlocalghost.tacet.core.uad.model

/**
 * Theme appearance modes supported by Tacet.
 * SYSTEM follows the OS light or dark setting.
 * BLACK forces pure #000000 AMOLED surfaces.
 */
enum class ThemeMode(val label: String, val description: String) {
    SYSTEM("System", "Follow device light or dark mode"),
    LIGHT("Light", "Bright lime canvas (#F7F9F4)"),
    DARK("Dark", "Deep forest dark mode (#0D110A)"),
    BLACK("Black", "True OLED black (#000000)"),
    ;

    companion object {
        fun fromName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

/**
 * Offline bundled font presets for Tacet.
 * No runtime Google Fonts download is used.
 */
enum class FontPreset(val label: String, val description: String) {
    GOOGLE_SANS_ROUNDED("Google Sans Rounded", "Default rounded geometric type"),
    LIME_TRIO("Editorial Lime", "Plus Jakarta Sans headings, Inter body, JetBrains Mono code"),
    SYSTEM("System Default", "Use the font set by your device"),
    ;

    companion object {
        fun fromName(raw: String?): FontPreset =
            entries.firstOrNull { it.name == raw } ?: GOOGLE_SANS_ROUNDED
    }
}
