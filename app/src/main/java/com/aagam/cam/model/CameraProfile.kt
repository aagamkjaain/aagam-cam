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

data class CameraProfile(
    val id: String,
    val name: String,
    val subtitle: String,
    val badgeColor: Color,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val tintGreen: Float,
    val fade: Float,
    val defaultGrain: Float,
    val defaultVignette: Float,
    val monochrome: Boolean = false,
)

data class FilterSettings(
    val intensity: Float = 1.0f,
    val grain: Float = 0.25f,
    val warmth: Float = 0.0f,
    val vignette: Float = 0.28f,
    val dateStampEnabled: Boolean = true,
    val printFrameEnabled: Boolean = false,
)

object CameraProfiles {
    val all: List<CameraProfile> = listOf(
        CameraProfile(
            id = "ccd_2003",
            name = "CCD '03",
            subtitle = "Crisp early-2000s digital sensor",
            badgeColor = Color(0xFF38BDF8),
            contrast = 1.12f,
            saturation = 1.14f,
            warmth = -0.06f,
            tintGreen = 0.03f,
            fade = 0.02f,
            defaultGrain = 0.18f,
            defaultVignette = 0.22f,
        ),
        CameraProfile(
            id = "sony_cybershot",
            name = "Sony Cyber-shot",
            subtitle = "Super HAD CCD cool blues & punchy flash",
            badgeColor = Color(0xFF60A5FA),
            contrast = 1.15f,
            saturation = 1.18f,
            warmth = -0.10f,
            tintGreen = 0.02f,
            fade = 0.01f,
            defaultGrain = 0.15f,
            defaultVignette = 0.24f,
        ),
        CameraProfile(
            id = "y2k_cyber",
            name = "Y2K Cyber",
            subtitle = "Cool cyan highlights & punchy flash",
            badgeColor = Color(0xFF34D399),
            contrast = 1.18f,
            saturation = 1.22f,
            warmth = -0.14f,
            tintGreen = 0.07f,
            fade = 0.0f,
            defaultGrain = 0.20f,
            defaultVignette = 0.30f,
        ),
        CameraProfile(
            id = "disposable_35",
            name = "35mm Flash",
            subtitle = "Warm lifted blacks & Kodak amber",
            badgeColor = Color(0xFFF59E0B),
            contrast = 1.08f,
            saturation = 1.08f,
            warmth = 0.18f,
            tintGreen = -0.02f,
            fade = 0.08f,
            defaultGrain = 0.36f,
            defaultVignette = 0.35f,
        ),
        CameraProfile(
            id = "instant_800",
            name = "Instant",
            subtitle = "Soft pastel fade & creamy highlights",
            badgeColor = Color(0xFFF472B6),
            contrast = 0.96f,
            saturation = 0.92f,
            warmth = 0.12f,
            tintGreen = 0.04f,
            fade = 0.14f,
            defaultGrain = 0.26f,
            defaultVignette = 0.25f,
        ),
        CameraProfile(
            id = "vhs_98",
            name = "VHS '98",
            subtitle = "Muted retro camcorder nostalgia",
            badgeColor = Color(0xFFA78BFA),
            contrast = 0.92f,
            saturation = 0.80f,
            warmth = 0.08f,
            tintGreen = 0.05f,
            fade = 0.16f,
            defaultGrain = 0.48f,
            defaultVignette = 0.40f,
        ),
        CameraProfile(
            id = "bw_400",
            name = "B&W 400",
            subtitle = "High-contrast silver halide",
            badgeColor = Color(0xFFE5E7EB),
            contrast = 1.26f,
            saturation = 0.0f,
            warmth = 0.02f,
            tintGreen = 0.0f,
            fade = 0.06f,
            defaultGrain = 0.42f,
            defaultVignette = 0.36f,
            monochrome = true,
        ),
    )
}
