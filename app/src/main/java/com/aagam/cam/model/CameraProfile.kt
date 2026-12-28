package com.aagam.cam.model

import androidx.compose.ui.graphics.Color

enum class AspectRatioOption(
    val label: String,
    val ratio: Float,
) {
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_3_2("3:2", 3f / 2f),
    RATIO_1_1("1:1", 1f),
    RATIO_16_9("16:9", 16f / 9f),
}

enum class FlashModeOption(val label: String) {
    OFF("OFF"),
    AUTO("AUTO"),
    ON("ON"),
}

enum class TimerOption(val label: String, val seconds: Int) {
    OFF("OFF", 0),
    THREE_SEC("3s", 3),
    TEN_SEC("10s", 10),
}

enum class DateStampStyle(val label: String, val pattern: String) {
    OFF("Off", ""),
    CLASSIC_LCD("LCD '26", "''yy MM dd"),
    DIGICAM_DOT("2026.12", "yyyy.MM.dd"),
    FILM_TEXT("DEC 28", "MMM dd ''yy"),
}

enum class PrintFrameStyle(val label: String) {
    NONE("Off"),
    WHITE("White"),
    BLACK("Black"),
    GOLD("Gold"),
    SAKURA_RED("Sakura"),
    ROUND("Round"),
}

enum class LightLeakStyle(val label: String) {
    NONE("Off"),
    WARM_EDGE("Warm"),
    AMBER_STREAK("Amber"),
    CRIMSON_BURN("Crimson"),
}

enum class CameraCategory(val label: String) {
    DIGICAM("Digicam"),
    SPECIAL("Special"),
    FILM("Film"),
}

data class CameraProfile(
    val id: String,
    val name: String,
    val era: String,
    val category: CameraCategory,
    val subtitle: String,
    val badgeColor: Color,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val tintGreen: Float,
    val fade: Float,
    val defaultGrain: Float,
    val defaultVignette: Float,
    val defaultBloom: Float = 0.20f,
    val defaultChromaticAberration: Float = 0.15f,
    val scanlines: Boolean = false,
    val monochrome: Boolean = false,
)

data class FilterSettings(
    val intensity: Float = 1.0f,
    val grain: Float = 0.25f,
    val warmth: Float = 0.0f,
    val vignette: Float = 0.28f,
    val bloom: Float = 0.20f,
    val halation: Float = 0.0f,
    val haze: Float = 0.0f,
    val chromaticAberration: Float = 0.15f,
    val fisheye: Boolean = false,
    val kiraSparkle: Boolean = false,
    val digicamCrunch: Boolean = false,
    val stickerBorder: Boolean = false,
    val lightLeakStyle: LightLeakStyle = LightLeakStyle.NONE,
    val dateStampStyle: DateStampStyle = DateStampStyle.CLASSIC_LCD,
    val printFrameStyle: PrintFrameStyle = PrintFrameStyle.NONE,
)

private fun digicam(
    id: String,
    name: String,
    era: String,
    subtitle: String,
    badgeHex: Long,
    contrast: Float = 1.12f,
    saturation: Float = 1.14f,
    warmth: Float = -0.05f,
    tintGreen: Float = 0.02f,
    fade: Float = 0.02f,
    grain: Float = 0.17f,
    vignette: Float = 0.22f,
    bloom: Float = 0.22f,
    chroma: Float = 0.16f,
) = CameraProfile(
    id = id,
    name = name,
    era = era,
    category = CameraCategory.DIGICAM,
    subtitle = subtitle,
    badgeColor = Color(badgeHex),
    contrast = contrast,
    saturation = saturation,
    warmth = warmth,
    tintGreen = tintGreen,
    fade = fade,
    defaultGrain = grain,
    defaultVignette = vignette,
    defaultBloom = bloom,
    defaultChromaticAberration = chroma,
)

private fun film(
    id: String,
    name: String,
    era: String,
    subtitle: String,
    badgeHex: Long,
    contrast: Float = 1.10f,
    saturation: Float = 1.06f,
    warmth: Float = 0.12f,
    tintGreen: Float = 0.02f,
    fade: Float = 0.08f,
    grain: Float = 0.34f,
    vignette: Float = 0.32f,
    bloom: Float = 0.26f,
    chroma: Float = 0.14f,
    monochrome: Boolean = false,
) = CameraProfile(
    id = id,
    name = name,
    era = era,
    category = CameraCategory.FILM,
    subtitle = subtitle,
    badgeColor = Color(badgeHex),
    contrast = contrast,
    saturation = saturation,
    warmth = warmth,
    tintGreen = tintGreen,
    fade = fade,
    defaultGrain = grain,
    defaultVignette = vignette,
    defaultBloom = bloom,
    defaultChromaticAberration = chroma,
    monochrome = monochrome,
)

private fun special(
    id: String,
    name: String,
    era: String,
    subtitle: String,
    badgeHex: Long,
    contrast: Float = 1.04f,
    saturation: Float = 1.02f,
    warmth: Float = 0.0f,
    tintGreen: Float = 0.03f,
    fade: Float = 0.08f,
    grain: Float = 0.26f,
    vignette: Float = 0.28f,
    bloom: Float = 0.34f,
    chroma: Float = 0.22f,
    scanlines: Boolean = false,
) = CameraProfile(
    id = id,
    name = name,
    era = era,
    category = CameraCategory.SPECIAL,
    subtitle = subtitle,
    badgeColor = Color(badgeHex),
    contrast = contrast,
    saturation = saturation,
    warmth = warmth,
    tintGreen = tintGreen,
    fade = fade,
    defaultGrain = grain,
    defaultVignette = vignette,
    defaultBloom = bloom,
    defaultChromaticAberration = chroma,
    scanlines = scanlines,
)

object CameraProfiles {
    val all: List<CameraProfile> = listOf(
        // Digicams & Compact CCDs
        digicam("z30", "Z30", "2004", "Classic balanced CCD everyday tone", 0xFF38BDF8, 1.12f, 1.14f, -0.04f, 0.02f, 0.02f),
        digicam("z50", "Z50", "2005", "Crisp highlights & cool shadow depth", 0xFF0EA5E9, 1.15f, 1.16f, -0.08f, 0.03f, 0.01f),
        digicam("sony_cybershot", "Sony Cyber-shot", "2006", "Super HAD CCD cool blues & punchy flash", 0xFF60A5FA, 1.15f, 1.18f, -0.10f, 0.02f, 0.01f, 0.15f, 0.24f, 0.28f, 0.22f),
        digicam("ccd_2003", "CCD '03", "2003", "Crisp early-2000s digital sensor", 0xFF38BDF8, 1.12f, 1.14f, -0.06f, 0.03f, 0.02f, 0.18f, 0.22f, 0.22f, 0.18f),
        digicam("ixus_210", "IXUS 210", "2010", "Clear daylight skin tones & soft blue sky", 0xFF93C5FD, 1.10f, 1.12f, 0.04f, 0.02f, 0.02f, 0.14f, 0.18f, 0.24f, 0.14f),
        digicam("ixus_95", "IXUS 95", "2009", "Warm indoor flash & smooth midtones", 0xFFFCD34D, 1.09f, 1.12f, 0.08f, 0.01f, 0.03f),
        digicam("ixus_70", "IXUS 70", "2007", "Punchy street contrast & metallic tint", 0xFF7DD3FC, 1.16f, 1.10f, -0.04f, 0.02f, 0.01f),
        digicam("a620", "A620", "2005", "Neutral compact CCD with crisp micro-contrast", 0xFF67E8F9, 1.14f, 1.08f, -0.04f, 0.03f, 0.01f, 0.16f, 0.22f, 0.20f, 0.16f),
        digicam("a2300", "A2300", "2012", "Clean bright compact digicam color", 0xFFA5B4FC, 1.06f, 1.10f, 0.02f, 0.01f, 0.01f),
        digicam("a40", "A40", "2002", "Early 2MP CCD warmth & soft edges", 0xFFFDBA74, 1.08f, 1.06f, 0.10f, 0.03f, 0.04f, 0.24f, 0.28f, 0.26f, 0.22f),
        digicam("ixy_200", "IXY 200", "2004", "Warm golden skin tones & soft glow", 0xFFFBBF24, 1.06f, 1.12f, 0.14f, 0.01f, 0.04f, 0.16f, 0.20f, 0.34f, 0.12f),
        digicam("m532", "M532", "2007", "Rich Kodak CCD blues & warm reds", 0xFFFB7185, 1.14f, 1.24f, 0.06f, -0.02f, 0.03f, 0.22f, 0.26f, 0.24f, 0.16f),
        digicam("sl400", "SL400", "2004", "Slim titanium CCD cool-amber balance", 0xFFC4B5FD, 1.13f, 1.14f, -0.03f, 0.02f, 0.02f),
        digicam("u300", "U300", "2003", "Weatherproof pocket CCD cool cyan", 0xFF2DD4BF, 1.14f, 1.16f, -0.09f, 0.05f, 0.02f),
        digicam("u400", "U400", "2004", "Crisp twilight flash & deep blues", 0xFF818CF8, 1.16f, 1.18f, -0.07f, 0.03f, 0.01f),
        digicam("u7040", "U7040", "2010", "Vivid travel compact saturation", 0xFF38BDF8, 1.12f, 1.20f, 0.03f, 0.01f, 0.01f),
        digicam("cx733", "CX733", "2005", "EasyShare warm greens & soft highlights", 0xFF86EFAC, 1.08f, 1.15f, 0.06f, 0.04f, 0.03f),
        digicam("dc210", "DC210", "1998", "Vintage 1MP digital texture", 0xFFFDE047, 1.10f, 1.04f, 0.09f, 0.05f, 0.06f, 0.30f, 0.32f, 0.24f, 0.26f),
        digicam("f410", "F410", "2003", "SuperCCD honeyed skin tones", 0xFF6EE7B7, 1.07f, 1.16f, 0.05f, 0.04f, 0.03f),
        digicam("f71", "F71", "2005", "Cool film-like digital pastel", 0xFF5EEAD4, 1.05f, 1.08f, -0.06f, 0.05f, 0.05f),
        digicam("fe402", "FE402", "2009", "Soft portrait digicam contrast", 0xFFF9A8D4, 1.04f, 1.10f, 0.04f, 0.02f, 0.03f),
        digicam("lx5", "LX5", "2010", "Leica-lens crisp monochrome & rich color", 0xFFE5E7EB, 1.18f, 1.12f, -0.02f, 0.01f, 0.01f),
        digicam("c123", "C123", "2008", "Casual warm sunlit compact", 0xFFFED7AA, 1.08f, 1.14f, 0.09f, 0.02f, 0.03f),
        digicam("gr", "GR", "2006", "High-contrast street snap CCD", 0xFFD4D4D8, 1.22f, 1.06f, -0.04f, 0.02f, 0.01f, 0.22f, 0.28f),
        digicam("grf", "GRF", "2013", "Positive-film rich street color", 0xFFA3E635, 1.20f, 1.22f, -0.02f, 0.03f, 0.02f, 0.20f, 0.26f),
        digicam("h10", "H10", "2008", "Telephoto digicam crisp clarity", 0xFF60A5FA, 1.14f, 1.14f, -0.05f, 0.01f, 0.01f),
        digicam("i10", "I10", "2010", "Pocket retro warm-pastel", 0xFFFDA4AF, 1.05f, 1.10f, 0.08f, 0.02f, 0.04f),
        digicam("n23", "N23", "2006", "Cool night-flash compact", 0xFF93C5FD, 1.16f, 1.12f, -0.10f, 0.04f, 0.02f),
        digicam("t90", "T90", "2009", "Sleek Cyber-shot night & party tone", 0xFF3B82F6, 1.15f, 1.18f, -0.08f, 0.03f, 0.01f),
        digicam("wg1", "WG1", "2011", "Outdoor adventure vivid contrast", 0xFF34D399, 1.14f, 1.20f, 0.02f, 0.04f, 0.01f),
        digicam("xg", "XG", "2004", "Subtle cyan-slate compact tone", 0xFF7DD3FC, 1.11f, 1.08f, -0.07f, 0.04f, 0.03f),
        digicam("zr1500", "ZR1500", "2014", "Selfie-ready bright skin glow", 0xFFFBCFE8, 1.02f, 1.10f, 0.07f, 0.01f, 0.04f, 0.12f, 0.16f, 0.32f),
        digicam("xs10", "XS10", "2011", "Clean daylight compact", 0xFFBAE6FD, 1.08f, 1.12f, 0.0f, 0.02f, 0.02f),
        digicam("xs3", "XS3", "2006", "Punchy retro flash contrast", 0xFFFDE68A, 1.14f, 1.16f, 0.04f, 0.02f, 0.02f),

        // Film & Disposable
        film("f100", "F100", "1999", "Fuji-inspired emerald greens & clean skin", 0xFF4ADE80, 1.10f, 1.12f, -0.02f, 0.08f, 0.06f, 0.30f, 0.28f),
        film("dispo_f", "DISPO F", "1997", "Disposable Fuji emerald shadows & flash", 0xFF22C55E, 1.12f, 1.10f, -0.02f, 0.10f, 0.07f, 0.34f, 0.34f),
        film("dispo_k", "DISPO K", "1998", "Disposable Kodak warm amber grain", 0xFFF59E0B, 1.10f, 1.12f, 0.16f, -0.02f, 0.08f, 0.36f, 0.34f),
        film("gold", "GOLD", "2001", "Golden-hour 200ASA warm nostalgia", 0xFFFBBF24, 1.08f, 1.14f, 0.20f, -0.01f, 0.07f, 0.32f, 0.30f),
        film("t35", "T35", "1986", "Half-frame 35mm vintage contrast", 0xFFFB923C, 1.14f, 1.04f, 0.12f, 0.02f, 0.09f, 0.40f, 0.36f),
        film("rfc", "RFC", "1994", "Rich cinema negative shadows", 0xFFEA580C, 1.12f, 1.08f, 0.10f, 0.03f, 0.08f, 0.34f, 0.32f),
        film("disposable_35", "35mm Flash", "1999", "Warm lifted blacks & Kodak amber", 0xFFF59E0B, 1.08f, 1.08f, 0.18f, -0.02f, 0.08f, 0.36f, 0.35f),
        film("bw_400", "B&W 400", "1989", "High-contrast silver halide", 0xFFE5E7EB, 1.26f, 0.0f, 0.02f, 0.0f, 0.06f, 0.42f, 0.36f, 0.16f, 0.0f, true),

        // Instant, Camcorder & Special
        special("sx70", "SX-70", "1972", "Instant film warmth & dreamy faded highlights", 0xFFFDA4AF, 0.98f, 0.96f, 0.16f, 0.05f, 0.14f, 0.28f, 0.30f, 0.38f, 0.12f),
        special("inst", "INST", "2008", "Crisp mini instant pastel contrast", 0xFFF472B6, 1.04f, 1.02f, 0.06f, 0.04f, 0.10f, 0.22f, 0.24f, 0.32f),
        special("inst_w", "INST W", "2012", "Wide instant warm cream highlights", 0xFFFBCFE8, 1.00f, 0.98f, 0.10f, 0.03f, 0.12f, 0.22f, 0.22f, 0.34f),
        special("y2k_cyber", "Y2K Cyber", "2000", "Cool cyan highlights & punchy flash", 0xFF34D399, 1.18f, 1.22f, -0.14f, 0.07f, 0.0f, 0.20f, 0.30f, 0.26f, 0.28f),
        special("2000s", "2000S", "2000", "Millennium dream-bloom highlights", 0xFFC084FC, 1.04f, 1.12f, 0.04f, 0.04f, 0.06f, 0.20f, 0.24f, 0.48f, 0.24f),
        special("blue", "BLUE", "2002", "Deep cobalt-blue moody night tint", 0xFF3B82F6, 1.14f, 1.08f, -0.24f, 0.02f, 0.04f, 0.24f, 0.32f),
        special("sipic", "SIPIC", "2005", "Dreamy soft-glow portrait aura", 0xFFE879F9, 1.02f, 1.10f, 0.08f, 0.02f, 0.06f, 0.18f, 0.22f, 0.44f),
        special("dcr", "DCR", "2001", "MiniDV camcorder scanline & tape look", 0xFFA78BFA, 0.98f, 0.88f, -0.04f, 0.04f, 0.12f, 0.40f, 0.36f, 0.30f, 0.34f, scanlines = true),
        special("hdc", "HDC", "2007", "HDV early digital camcorder contrast", 0xFF818CF8, 1.08f, 1.06f, -0.06f, 0.03f, 0.05f, 0.24f, 0.26f, 0.26f, 0.20f, scanlines = true),
        special("mg330", "MG330", "2006", "Everio retro HDD camcorder tone", 0xFF94A3B8, 1.02f, 0.94f, 0.04f, 0.04f, 0.08f, 0.34f, 0.30f, 0.26f, 0.26f, scanlines = true),
        special("nx", "NX", "2010", "Crisp cinema-cam muted teal", 0xFF2DD4BF, 1.10f, 0.96f, -0.08f, 0.06f, 0.04f),
        special("v2014", "2014", "2014", "2014-era warm-lomo smartphone vibe", 0xFFFB7185, 1.12f, 1.16f, 0.10f, 0.01f, 0.08f, 0.22f, 0.34f),
        special("instant_800", "Instant", "1995", "Soft pastel fade & creamy highlights", 0xFFF472B6, 0.96f, 0.92f, 0.12f, 0.04f, 0.14f, 0.26f, 0.25f, 0.36f, 0.10f),
        special("vhs_98", "VHS '98", "1998", "Muted retro camcorder & scanlines", 0xFFA78BFA, 0.92f, 0.80f, 0.08f, 0.05f, 0.16f, 0.48f, 0.40f, 0.32f, 0.40f, scanlines = true),
        special("original", "Original", "RAW", "Clean neutral sensor with zero tint", 0xFFE4E4E7, 1.0f, 1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
    )
}
