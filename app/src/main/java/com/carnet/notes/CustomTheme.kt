package com.carnet.notes

import org.json.JSONObject

enum class BgMode { COLOR, GRADIENT, IMAGE }
enum class CardMode { COLOR, IMAGE }
enum class FontChoice { SERIF, SANS, CURSIVE, MONO }

/** Tous les réglages du style « Personnalisé ». Les couleurs sont des entiers ARGB. */
data class CustomTheme(
    // fond de la page
    val bgMode: BgMode = BgMode.COLOR,
    val bgColor1: Int = 0xFFF2EFE9.toInt(),
    val bgColor2: Int = 0xFFD9E3EE.toInt(),
    val bgDim: Float = 0f,
    // cartes
    val cardMode: CardMode = CardMode.COLOR,
    val cardColor: Int = 0xFFFFFFFF.toInt(),
    val cardAlpha: Float = 1f,
    val cardDim: Float = 0.35f,
    val cornerDp: Float = 14f,
    val borderDp: Float = 0f,
    val borderColor: Int = 0xFF9AA5A1.toInt(),
    val shadow: Boolean = true,
    val tilt: Boolean = false,
    // texte
    val textColor: Int = 0xFF222222.toInt(),
    val font: FontChoice = FontChoice.SANS,
    val bold: Boolean = true,
    val upper: Boolean = false,
    val spacing: Float = 0f,
    val glow: Boolean = false,
) {
    fun toJson(): String = JSONObject().apply {
        put("bgMode", bgMode.name)
        put("bgColor1", bgColor1)
        put("bgColor2", bgColor2)
        put("bgDim", bgDim.toDouble())
        put("cardMode", cardMode.name)
        put("cardColor", cardColor)
        put("cardAlpha", cardAlpha.toDouble())
        put("cardDim", cardDim.toDouble())
        put("cornerDp", cornerDp.toDouble())
        put("borderDp", borderDp.toDouble())
        put("borderColor", borderColor)
        put("shadow", shadow)
        put("tilt", tilt)
        put("textColor", textColor)
        put("font", font.name)
        put("bold", bold)
        put("upper", upper)
        put("spacing", spacing.toDouble())
        put("glow", glow)
    }.toString()

    companion object {
        private inline fun <reified T : Enum<T>> enumOr(name: String, default: T): T =
            runCatching { enumValueOf<T>(name) }.getOrDefault(default)

        fun fromJson(json: String): CustomTheme = runCatching {
            val o = JSONObject(json)
            val d = CustomTheme()
            CustomTheme(
                bgMode = enumOr(o.optString("bgMode"), d.bgMode),
                bgColor1 = o.optInt("bgColor1", d.bgColor1),
                bgColor2 = o.optInt("bgColor2", d.bgColor2),
                bgDim = o.optDouble("bgDim", d.bgDim.toDouble()).toFloat(),
                cardMode = enumOr(o.optString("cardMode"), d.cardMode),
                cardColor = o.optInt("cardColor", d.cardColor),
                cardAlpha = o.optDouble("cardAlpha", d.cardAlpha.toDouble()).toFloat(),
                cardDim = o.optDouble("cardDim", d.cardDim.toDouble()).toFloat(),
                cornerDp = o.optDouble("cornerDp", d.cornerDp.toDouble()).toFloat(),
                borderDp = o.optDouble("borderDp", d.borderDp.toDouble()).toFloat(),
                borderColor = o.optInt("borderColor", d.borderColor),
                shadow = o.optBoolean("shadow", d.shadow),
                tilt = o.optBoolean("tilt", d.tilt),
                textColor = o.optInt("textColor", d.textColor),
                font = enumOr(o.optString("font"), d.font),
                bold = o.optBoolean("bold", d.bold),
                upper = o.optBoolean("upper", d.upper),
                spacing = o.optDouble("spacing", d.spacing.toDouble()).toFloat(),
                glow = o.optBoolean("glow", d.glow),
            )
        }.getOrDefault(CustomTheme())
    }
}
