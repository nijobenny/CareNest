package com.nijobenny.carenest.ui.theme

enum class ThemeMode { System, Light, Dark }

/** Accent palettes the user can pick in Settings. Colours are ARGB longs. */
enum class AccentTheme(val title: String, val primary: Long, val secondary: Long, val tertiary: Long) {
    Rose("Rose", 0xFFE11D48, 0xFFFB7185, 0xFFBE185D),
    Emerald("Emerald", 0xFF059669, 0xFF34D399, 0xFF047857),
    Saffron("Saffron", 0xFFEA580C, 0xFFFB923C, 0xFFC2410C),
    Lavender("Lavender", 0xFF7C3AED, 0xFFA78BFA, 0xFF6D28D9),
    Ocean("Ocean", 0xFF0284C7, 0xFF38BDF8, 0xFF0369A1),
}
