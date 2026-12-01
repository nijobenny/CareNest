package com.nijobenny.carenest.i18n

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The 12 most spoken languages of India. Each has a full set of [Strings]; the app switches
 * instantly without restarting, and Urdu flips the layout right-to-left.
 */
enum class AppLanguage(val code: String, val nativeName: String, val englishName: String, val glyph: String, val rtl: Boolean = false) {
    ENGLISH("en", "English", "English", "Aa"),
    HINDI("hi", "हिन्दी", "Hindi", "अ"),
    BENGALI("bn", "বাংলা", "Bengali", "অ"),
    MARATHI("mr", "मराठी", "Marathi", "म"),
    TELUGU("te", "తెలుగు", "Telugu", "అ"),
    TAMIL("ta", "தமிழ்", "Tamil", "அ"),
    GUJARATI("gu", "ગુજરાતી", "Gujarati", "અ"),
    URDU("ur", "اردو", "Urdu", "ا", rtl = true),
    KANNADA("kn", "ಕನ್ನಡ", "Kannada", "ಅ"),
    ODIA("or", "ଓଡ଼ିଆ", "Odia", "ଅ"),
    MALAYALAM("ml", "മലയാളം", "Malayalam", "അ"),
    PUNJABI("pa", "ਪੰਜਾਬੀ", "Punjabi", "ਅ"),
    ;

    val strings: Strings
        get() = when (this) {
            ENGLISH -> English
            HINDI -> Hindi
            BENGALI -> Bengali
            MARATHI -> Marathi
            TELUGU -> Telugu
            TAMIL -> Tamil
            GUJARATI -> Gujarati
            URDU -> Urdu
            KANNADA -> Kannada
            ODIA -> Odia
            MALAYALAM -> Malayalam
            PUNJABI -> Punjabi
        }
}

val LocalStrings = staticCompositionLocalOf<Strings> { English }

/** Fills {0}, {1}… placeholders, so translations can reorder arguments. */
fun String.fmt(vararg args: Any): String {
    var out = this
    args.forEachIndexed { i, a -> out = out.replace("{$i}", a.toString()) }
    return out
}
