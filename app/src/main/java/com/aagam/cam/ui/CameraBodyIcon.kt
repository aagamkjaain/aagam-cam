package com.aagam.cam.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aagam.cam.R
import com.aagam.cam.model.CameraCategory
import com.aagam.cam.model.CameraProfile

@Composable
fun CameraBodyIcon(
    profile: CameraProfile,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    val drawableRes = when (profile.id) {
        "z30" -> R.drawable.cam_z30
        "z50" -> R.drawable.cam_z50
        "sony_cybershot" -> R.drawable.cam_sony_cybershot
        "ccd_2003" -> R.drawable.cam_ccd_2003
        "ixus_210" -> R.drawable.cam_ixus_210
        "ixus_95" -> R.drawable.cam_ixus_95
        "ixus_70" -> R.drawable.cam_ixus_70
        "a620" -> R.drawable.cam_a620
        "a2300" -> R.drawable.cam_a2300
        "a40" -> R.drawable.cam_a40
        "ixy_200" -> R.drawable.cam_ixy_200
        "m532" -> R.drawable.cam_m532
        "sl400" -> R.drawable.cam_sl400
        "u300" -> R.drawable.cam_u300
        "u400" -> R.drawable.cam_u400
        "u7040" -> R.drawable.cam_u7040
        "cx733" -> R.drawable.cam_cx733
        "dc210" -> R.drawable.cam_dc210
        "f410" -> R.drawable.cam_f410
        "f71" -> R.drawable.cam_f71
        "fe402" -> R.drawable.cam_fe402
        "lx5" -> R.drawable.cam_lx5
        "c123" -> R.drawable.cam_c123
        "gr" -> R.drawable.cam_gr
        "grf" -> R.drawable.cam_grf
        "h10" -> R.drawable.cam_h10
        "i10" -> R.drawable.cam_i10
        "n23" -> R.drawable.cam_n23
        "t90" -> R.drawable.cam_t90
        "wg1" -> R.drawable.cam_wg1
        "xg" -> R.drawable.cam_xg
        "zr1500" -> R.drawable.cam_zr1500
        "xs10" -> R.drawable.cam_xs10
        "xs3" -> R.drawable.cam_xs3
        "f100" -> R.drawable.cam_f100
        "dispo_f" -> R.drawable.cam_dispo_f
        "dispo_k" -> R.drawable.cam_dispo_k
        "gold" -> R.drawable.cam_gold
        "t35" -> R.drawable.cam_t35
        "rfc" -> R.drawable.cam_rfc
        "disposable_35" -> R.drawable.cam_disposable_35
        "bw_400" -> R.drawable.cam_bw_400
        "sx70" -> R.drawable.cam_sx70
        "inst" -> R.drawable.cam_inst
        "inst_w" -> R.drawable.cam_inst_w
        "y2k_cyber" -> R.drawable.cam_y2k_cyber
        "2000s" -> R.drawable.cam_2000s
        "blue" -> R.drawable.cam_blue
        "sipic" -> R.drawable.cam_sipic
        "dcr" -> R.drawable.cam_dcr
        "hdc" -> R.drawable.cam_hdc
        "mg330" -> R.drawable.cam_mg330
        "nx" -> R.drawable.cam_nx
        "v2014" -> R.drawable.cam_v2014
        "instant_800" -> R.drawable.cam_instant_800
        "vhs_98" -> R.drawable.cam_vhs_98
        "original" -> R.drawable.cam_original
        else -> null
    }
    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = profile.name,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(width = size * 1.45f, height = size),
        )
        return
    }

    val accent = profile.badgeColor
    val isCamcorder = profile.scanlines || profile.id in setOf("dcr", "hdc", "mg330", "nx", "vhs_98")
    val isInstant = profile.id in setOf("sx70", "inst", "inst_w", "instant_800")

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        when {
            isCamcorder -> {
                // MiniDV / VHS camcorder silhouette
                drawRoundRect(
                    color = Color(0xFF3A3C46),
                    topLeft = Offset(w * 0.08f, h * 0.24f),
                    size = Size(w * 0.64f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                )
                // Lens barrel on right
                drawRoundRect(
                    color = Color(0xFF23252C),
                    topLeft = Offset(w * 0.68f, h * 0.28f),
                    size = Size(w * 0.24f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                )
                // Top handle & red REC dot
                drawRoundRect(
                    color = Color(0xFF525563),
                    topLeft = Offset(w * 0.18f, h * 0.12f),
                    size = Size(w * 0.44f, h * 0.12f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                )
                drawCircle(
                    color = Color(0xFFEF4444),
                    radius = w * 0.06f,
                    center = Offset(w * 0.22f, h * 0.40f),
                )
                drawCircle(
                    color = accent,
                    radius = w * 0.11f,
                    center = Offset(w * 0.80f, h * 0.49f),
                    style = Stroke(width = w * 0.05f),
                )
            }

            isInstant -> {
                // Instant / Polaroid boxy camera
                drawRoundRect(
                    color = Color(0xFFE7E5DF),
                    topLeft = Offset(w * 0.12f, h * 0.14f),
                    size = Size(w * 0.76f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                )
                // Front print slot
                drawRect(
                    color = Color(0xFF1F2026),
                    topLeft = Offset(w * 0.22f, h * 0.70f),
                    size = Size(w * 0.56f, h * 0.09f),
                )
                // Accent stripe
                drawRect(
                    color = accent,
                    topLeft = Offset(w * 0.45f, h * 0.56f),
                    size = Size(w * 0.10f, h * 0.14f),
                )
                // Center lens
                drawCircle(
                    color = Color(0xFF18191E),
                    radius = w * 0.18f,
                    center = Offset(w * 0.50f, h * 0.40f),
                )
                drawCircle(
                    color = accent,
                    radius = w * 0.11f,
                    center = Offset(w * 0.50f, h * 0.40f),
                    style = Stroke(width = w * 0.04f),
                )
            }

            profile.category == CameraCategory.FILM -> {
                // 35mm / Disposable film camera body
                drawRoundRect(
                    color = Color(0xFF2B2D35),
                    topLeft = Offset(w * 0.08f, h * 0.22f),
                    size = Size(w * 0.84f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                )
                // Top film-stock accent band
                drawRect(
                    color = accent.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.08f, h * 0.26f),
                    size = Size(w * 0.84f, h * 0.12f),
                )
                // Viewfinder & flash
                drawRoundRect(
                    color = Color(0xFFFDE68A),
                    topLeft = Offset(w * 0.16f, h * 0.44f),
                    size = Size(w * 0.16f, h * 0.11f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
                )
                // Center lens
                drawCircle(
                    color = Color(0xFF121317),
                    radius = w * 0.20f,
                    center = Offset(w * 0.54f, h * 0.54f),
                )
                drawCircle(
                    color = accent,
                    radius = w * 0.14f,
                    center = Offset(w * 0.54f, h * 0.54f),
                    style = Stroke(width = w * 0.045f),
                )
            }

            else -> {
                // Classic brushed-metal compact Digicam CCD body
                drawRoundRect(
                    color = Color(0xFFD4D4DC),
                    topLeft = Offset(w * 0.08f, h * 0.24f),
                    size = Size(w * 0.84f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                )
                // Top shutter button
                drawRoundRect(
                    color = Color(0xFF9CA3AF),
                    topLeft = Offset(w * 0.70f, h * 0.16f),
                    size = Size(w * 0.14f, h * 0.08f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
                )
                // Flash window
                drawRoundRect(
                    color = Color(0xFFFEF08A),
                    topLeft = Offset(w * 0.16f, h * 0.32f),
                    size = Size(w * 0.16f, h * 0.10f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
                )
                // Offset CCD lens barrel
                drawCircle(
                    color = Color(0xFF1C1D24),
                    radius = w * 0.22f,
                    center = Offset(w * 0.56f, h * 0.53f),
                )
                drawCircle(
                    color = accent,
                    radius = w * 0.15f,
                    center = Offset(w * 0.56f, h * 0.53f),
                    style = Stroke(width = w * 0.045f),
                )
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.45f),
                    radius = w * 0.06f,
                    center = Offset(w * 0.52f, h * 0.49f),
                )
            }
        }
    }
}
