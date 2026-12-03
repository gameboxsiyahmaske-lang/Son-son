package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom barbershop & luxury crest vector icons for Raks Barber.
 */
object BarberIcons {

    val Crown: ImageVector by lazy {
        ImageVector.Builder(
            name = "Crown",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 18f)
                lineTo(4.5f, 8.5f)
                lineTo(8.8f, 12.5f)
                lineTo(12f, 5.5f)
                lineTo(15.2f, 12.5f)
                lineTo(19.5f, 8.5f)
                lineTo(21f, 18f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 20.5f)
                lineTo(20f, 20.5f)
            }
        }.build()
    }

    val Diamond: ImageVector by lazy {
        ImageVector.Builder(
            name = "Diamond",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 4f)
                lineTo(18f, 4f)
                lineTo(22f, 9.5f)
                lineTo(12f, 20.5f)
                lineTo(2f, 9.5f)
                close()
                moveTo(2f, 9.5f)
                lineTo(22f, 9.5f)
                moveTo(8.5f, 4f)
                lineTo(12f, 9.5f)
                lineTo(15.5f, 4f)
                moveTo(12f, 9.5f)
                lineTo(12f, 20.5f)
            }
        }.build()
    }

    val HairClipper: ImageVector by lazy {
        ImageVector.Builder(
            name = "HairClipper",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 6f)
                lineTo(17f, 6f)
                lineTo(16.2f, 9f)
                lineTo(7.8f, 9f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(8f, 3.2f)
                lineTo(8f, 5.8f)
                moveTo(10f, 3.2f)
                lineTo(10f, 5.8f)
                moveTo(12f, 3.2f)
                lineTo(12f, 5.8f)
                moveTo(14f, 3.2f)
                lineTo(14f, 5.8f)
                moveTo(16f, 3.2f)
                lineTo(16f, 5.8f)
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.8f, 9f)
                lineTo(16.2f, 9f)
                lineTo(15.2f, 18.2f)
                curveTo(15.0f, 19.6f, 13.8f, 20.5f, 12.0f, 20.5f)
                curveTo(10.2f, 20.5f, 9.0f, 19.6f, 8.8f, 18.2f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 12.5f)
                lineTo(12f, 15.5f)
                moveTo(6.5f, 8.5f)
                lineTo(6.5f, 11.5f)
                moveTo(12f, 20.5f)
                lineTo(12f, 22f)
            }
        }.build()
    }

    val StraightRazor: ImageVector by lazy {
        ImageVector.Builder(
            name = "StraightRazor",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 14.5f)
                lineTo(16.5f, 4.2f)
                curveTo(17.5f, 3.4f, 18.8f, 4.4f, 18.1f, 5.6f)
                lineTo(8.5f, 15.6f)
                curveTo(7.3f, 16.7f, 5.2f, 16.1f, 4.2f, 14.5f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.0f, 6.2f)
                lineTo(20.2f, 8.0f)
                lineTo(13.5f, 19.2f)
                curveTo(12.8f, 20.3f, 11.2f, 20.4f, 10.6f, 19.3f)
                curveTo(10.2f, 18.6f, 10.5f, 17.8f, 11.1f, 17.1f)
                lineTo(17.6f, 7.6f)
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(18.1f, 6.3f)
                lineTo(18.2f, 6.4f)
            }
        }.build()
    }

    fun iconForService(serviceId: String): ImageVector = when (serviceId) {
        "haircut" -> Icons.Rounded.ContentCut
        "beard_cut" -> StraightRazor
        "hair_beard" -> HairClipper
        "skin_care" -> Icons.Outlined.AutoAwesome
        "kids_cut" -> Icons.Outlined.ChildCare
        else -> Icons.Rounded.ContentCut
    }
}
