package com.example.myapplication.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 피그마 UI 설계서(SCR-001 ~ SCR-004)와 일치하는 경량 벡터 아이콘 모음.
 * 외부 아이콘 확장 라이브러리 의존성 없이 오프라인 환경에서도 안정적으로 렌더링됩니다.
 */
object AppIcons {

    val Cube: ImageVector by lazy {
        vectorIcon("Cube") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(20f, 7.5f)
                verticalLineTo(16.5f)
                lineTo(12f, 21f)
                lineTo(4f, 16.5f)
                verticalLineTo(7.5f)
                close()
                moveTo(4f, 7.5f)
                lineTo(12f, 12f)
                lineTo(20f, 7.5f)
                moveTo(12f, 12f)
                verticalLineTo(21f)
            }
        }
    }

    val Layers: ImageVector by lazy {
        vectorIcon("Layers") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(21f, 8f)
                lineTo(12f, 13f)
                lineTo(3f, 8f)
                close()
                moveTo(3f, 12.5f)
                lineTo(12f, 17.5f)
                lineTo(21f, 12.5f)
                moveTo(3f, 16.5f)
                lineTo(12f, 21.5f)
                lineTo(21f, 16.5f)
            }
        }
    }

    val Clipboard: ImageVector by lazy {
        vectorIcon("Clipboard") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 4f)
                horizontalLineTo(15f)
                verticalLineTo(7f)
                horizontalLineTo(9f)
                close()
                moveTo(9f, 5.5f)
                horizontalLineTo(6.5f)
                curveTo(5.67f, 5.5f, 5f, 6.17f, 5f, 7f)
                verticalLineTo(19.5f)
                curveTo(5f, 20.33f, 5.67f, 21f, 6.5f, 21f)
                horizontalLineTo(17.5f)
                curveTo(18.33f, 21f, 19f, 20.33f, 19f, 19.5f)
                verticalLineTo(7f)
                curveTo(19f, 6.17f, 18.33f, 5.5f, 17.5f, 5.5f)
                horizontalLineTo(15f)
                moveTo(8.5f, 11.5f)
                horizontalLineTo(15.5f)
                moveTo(8.5f, 15.5f)
                horizontalLineTo(13.5f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        vectorIcon("Camera") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 8f)
                curveTo(4f, 6.9f, 4.9f, 6f, 6f, 6f)
                horizontalLineTo(8.5f)
                lineTo(10f, 4f)
                horizontalLineTo(14f)
                lineTo(15.5f, 6f)
                horizontalLineTo(18f)
                curveTo(19.1f, 6f, 20f, 6.9f, 20f, 8f)
                verticalLineTo(18f)
                curveTo(20f, 19.1f, 19.1f, 20f, 18f, 20f)
                horizontalLineTo(6f)
                curveTo(4.9f, 20f, 4f, 19.1f, 4f, 18f)
                close()
                moveTo(15.5f, 13f)
                arcTo(3.5f, 3.5f, 0f, true, true, 8.5f, 13f)
                arcTo(3.5f, 3.5f, 0f, true, true, 15.5f, 13f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        vectorIcon("Clock") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                moveTo(12f, 7f)
                verticalLineTo(12f)
                lineTo(15.5f, 14f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        vectorIcon("Shield") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.5f)
                curveTo(19f, 16f, 16f, 19.8f, 12f, 21f)
                curveTo(8f, 19.8f, 5f, 16f, 5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(9.5f, 12f)
                lineTo(11.2f, 13.7f)
                lineTo(14.8f, 10f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        vectorIcon("Globe") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                moveTo(3.5f, 12f)
                horizontalLineTo(20.5f)
                moveTo(12f, 3f)
                curveTo(14.5f, 5.7f, 15.8f, 8.8f, 15.8f, 12f)
                curveTo(15.8f, 15.2f, 14.5f, 18.3f, 12f, 21f)
                curveTo(9.5f, 18.3f, 8.2f, 15.2f, 8.2f, 12f)
                curveTo(8.2f, 8.8f, 9.5f, 5.7f, 12f, 3f)
                close()
            }
        }
    }

    val Ruler: ImageVector by lazy {
        vectorIcon("Ruler") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.5f, 3.5f)
                lineTo(20.5f, 7.5f)
                lineTo(7.5f, 20.5f)
                lineTo(3.5f, 16.5f)
                close()
                moveTo(13.5f, 6.5f)
                lineTo(15.5f, 8.5f)
                moveTo(10.5f, 9.5f)
                lineTo(12.5f, 11.5f)
                moveTo(7.5f, 12.5f)
                lineTo(9.5f, 14.5f)
            }
        }
    }

    val Vibration: ImageVector by lazy {
        vectorIcon("Vibration") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 5f)
                horizontalLineTo(16f)
                verticalLineTo(19f)
                horizontalLineTo(8f)
                close()
                moveTo(4.5f, 8f)
                verticalLineTo(16f)
                moveTo(2f, 10f)
                verticalLineTo(14f)
                moveTo(19.5f, 8f)
                verticalLineTo(16f)
                moveTo(22f, 10f)
                verticalLineTo(14f)
            }
        }
    }

    val SpeedGauge: ImageVector by lazy {
        vectorIcon("SpeedGauge") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 17f)
                arcTo(8.5f, 8.5f, 0f, true, true, 19.5f, 17f)
                moveTo(12f, 14f)
                lineTo(16f, 9.5f)
                moveTo(13.2f, 14.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 10.8f, 14.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 13.2f, 14.5f)
            }
        }
    }

    val InfoCircle: ImageVector by lazy {
        vectorIcon("InfoCircle") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                moveTo(12f, 11f)
                verticalLineTo(16f)
                moveTo(12f, 8f)
                verticalLineTo(8.3f)
            }
        }
    }

    val BarChart: ImageVector by lazy {
        vectorIcon("BarChart") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 19f)
                horizontalLineTo(20f)
                moveTo(7f, 16f)
                verticalLineTo(11f)
                moveTo(12f, 16f)
                verticalLineTo(6f)
                moveTo(17f, 16f)
                verticalLineTo(9f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        vectorIcon("ChevronRight") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        vectorIcon("ChevronLeft") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 6f)
                lineTo(9f, 12f)
                lineTo(15f, 18f)
            }
        }
    }

    val Desk: ImageVector by lazy {
        vectorIcon("Desk") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7f)
                horizontalLineTo(21f)
                verticalLineTo(9.8f)
                horizontalLineTo(3f)
                close()
                moveTo(4.5f, 9.8f)
                verticalLineTo(19f)
                moveTo(14.5f, 9.8f)
                verticalLineTo(16f)
                horizontalLineTo(19.5f)
                verticalLineTo(19f)
                moveTo(19.5f, 9.8f)
                verticalLineTo(16f)
                moveTo(16.2f, 12.9f)
                horizontalLineTo(17.8f)
            }
        }
    }

    val Drawer: ImageVector by lazy {
        vectorIcon("Drawer") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 4f)
                horizontalLineTo(19f)
                verticalLineTo(19f)
                horizontalLineTo(5f)
                close()
                moveTo(5f, 9f)
                horizontalLineTo(19f)
                moveTo(5f, 14f)
                horizontalLineTo(19f)
                moveTo(10.5f, 6.5f)
                horizontalLineTo(13.5f)
                moveTo(10.5f, 11.5f)
                horizontalLineTo(13.5f)
                moveTo(10.5f, 16.5f)
                horizontalLineTo(13.5f)
                moveTo(6.5f, 19f)
                verticalLineTo(21f)
                moveTo(17.5f, 19f)
                verticalLineTo(21f)
            }
        }
    }

    val Fridge: ImageVector by lazy {
        vectorIcon("Fridge") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 3.5f)
                horizontalLineTo(17.5f)
                verticalLineTo(19.5f)
                horizontalLineTo(6.5f)
                close()
                moveTo(6.5f, 9.5f)
                horizontalLineTo(17.5f)
                moveTo(9f, 5.5f)
                verticalLineTo(7.5f)
                moveTo(9f, 11.8f)
                verticalLineTo(15.5f)
                moveTo(8f, 19.5f)
                verticalLineTo(21f)
                moveTo(16f, 19.5f)
                verticalLineTo(21f)
            }
        }
    }

    val Bed: ImageVector by lazy {
        vectorIcon("Bed") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                verticalLineTo(18f)
                moveTo(4f, 12f)
                horizontalLineTo(20f)
                verticalLineTo(18f)
                moveTo(4f, 15f)
                horizontalLineTo(20f)
                moveTo(6f, 12f)
                verticalLineTo(9.5f)
                horizontalLineTo(10.5f)
                verticalLineTo(12f)
            }
        }
    }

    val Wardrobe: ImageVector by lazy {
        vectorIcon("Wardrobe") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 3.5f)
                horizontalLineTo(19f)
                verticalLineTo(20.5f)
                horizontalLineTo(5f)
                close()
                moveTo(12f, 3.5f)
                verticalLineTo(20.5f)
                moveTo(9.8f, 10.5f)
                verticalLineTo(13.5f)
                moveTo(14.2f, 10.5f)
                verticalLineTo(13.5f)
            }
        }
    }

    val DiningTable: ImageVector by lazy {
        vectorIcon("DiningTable") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 8.5f)
                horizontalLineTo(21f)
                verticalLineTo(11f)
                horizontalLineTo(3f)
                close()
                moveTo(5.5f, 11f)
                verticalLineTo(19f)
                moveTo(18.5f, 11f)
                verticalLineTo(19f)
            }
        }
    }

    private inline fun vectorIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
