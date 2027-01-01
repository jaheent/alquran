package com.quran.space.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Al-Quran permanent icon standard — Sculpted Minimalist:
 * - 24x24 normalized grid
 * - Bold 2.0.dp optical stroke, StrokeCap.Round, StrokeJoin.Round
 * - Open breathing gaps and minimal dot/circle accents
 */
object AlQuranIcons {

    private fun Stroke(px: Float) = Stroke(width = px, cap = StrokeCap.Round, join = StrokeJoin.Round)

    @Composable
    fun Back(tint: Color, modifier: Modifier = Modifier, size: Dp = 19.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(2.0.dp.toPx())
            val p = Path().apply {
                moveTo(14.5f * s, 6f * s)
                lineTo(8.5f * s, 12f * s)
                lineTo(14.5f * s, 18f * s)
            }
            drawPath(p, tint, style = st)
            drawCircle(tint, radius = 1.2f * s, center = Offset(16.8f * s, 12f * s))
        }
    }

    @Composable
    fun Search(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(2.0.dp.toPx())
            drawArc(
                color = tint,
                startAngle = 15f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(4.8f * s, 4.8f * s),
                size = Size(12f * s, 12f * s),
                style = st,
            )
            drawLine(tint, Offset(15.8f * s, 15.8f * s), Offset(19.6f * s, 19.6f * s), strokeWidth = 2.0.dp.toPx(), cap = StrokeCap.Round)
        }
    }

    @Composable
    fun Settings(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val sw = 1.85.dp.toPx()
            val dotR = 2.25f * s
            drawLine(tint, Offset(5f * s, 7.5f * s), Offset(19f * s, 7.5f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawCircle(tint, radius = dotR, center = Offset(14.5f * s, 7.5f * s))
            drawLine(tint, Offset(5f * s, 12f * s), Offset(19f * s, 12f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawCircle(tint, radius = dotR, center = Offset(8.8f * s, 12f * s))
            drawLine(tint, Offset(5f * s, 16.5f * s), Offset(19f * s, 16.5f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawCircle(tint, radius = dotR, center = Offset(13.5f * s, 16.5f * s))
        }
    }

    @Composable
    fun MushafBook(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(1.95.dp.toPx())
            val left = Path().apply {
                moveTo(4.5f * s, 6.8f * s)
                lineTo(9.2f * s, 6.8f * s)
                quadraticTo(12f * s, 6.8f * s, 12f * s, 9.6f * s)
                lineTo(12f * s, 18.2f * s)
            }
            val right = Path().apply {
                moveTo(19.5f * s, 6.8f * s)
                lineTo(14.8f * s, 6.8f * s)
                quadraticTo(12f * s, 6.8f * s, 12f * s, 9.6f * s)
            }
            drawPath(left, tint, style = st)
            drawPath(right, tint, style = st)
            drawLine(tint, Offset(4.5f * s, 6.8f * s), Offset(4.5f * s, 17.2f * s), strokeWidth = 1.95.dp.toPx(), cap = StrokeCap.Round)
            drawLine(tint, Offset(19.5f * s, 6.8f * s), Offset(19.5f * s, 17.2f * s), strokeWidth = 1.95.dp.toPx(), cap = StrokeCap.Round)
        }
    }

    @Composable
    fun ReadMode(active: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val sw = 2.0.dp.toPx()
            if (active) {
                drawLine(tint, Offset(6.5f * s, 6.5f * s), Offset(17.5f * s, 6.5f * s), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint.copy(alpha = 0.72f), Offset(6.5f * s, 11.2f * s), Offset(13.5f * s, 11.2f * s), strokeWidth = sw, cap = StrokeCap.Round)
                val aPath = Path().apply {
                    moveTo(6.5f * s, 16.8f * s)
                    lineTo(9.5f * s, 12.2f * s)
                    lineTo(12.5f * s, 16.8f * s)
                }
                drawPath(aPath, tint, style = Stroke(1.85.dp.toPx()))
                drawLine(tint, Offset(15.5f * s, 15.5f * s), Offset(19.5f * s, 15.5f * s), strokeWidth = sw, cap = StrokeCap.Round)
            } else {
                drawLine(tint, Offset(6f * s, 6.2f * s), Offset(18f * s, 6.2f * s), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(6f * s, 10.2f * s), Offset(18f * s, 10.2f * s), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(6f * s, 14.2f * s), Offset(18f * s, 14.2f * s), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint.copy(alpha = 0.62f), Offset(9f * s, 18.2f * s), Offset(15f * s, 18.2f * s), strokeWidth = sw, cap = StrokeCap.Round)
            }
        }
    }

    @Composable
    fun ChevronVertical(expanded: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(2.0.dp.toPx())
            val p = Path().apply {
                if (expanded) {
                    moveTo(6.5f * s, 14.5f * s)
                    lineTo(12f * s, 9f * s)
                    lineTo(17.5f * s, 14.5f * s)
                } else {
                    moveTo(6.5f * s, 9.5f * s)
                    lineTo(12f * s, 15f * s)
                    lineTo(17.5f * s, 9.5f * s)
                }
            }
            drawPath(p, tint, style = st)
        }
    }

    @Composable
    fun Delete(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(1.9.dp.toPx())
            drawLine(tint, Offset(5.5f * s, 7f * s), Offset(18.5f * s, 7f * s), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Round)
            drawLine(tint, Offset(10.5f * s, 4.5f * s), Offset(13.5f * s, 4.5f * s), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Round)
            val body = Path().apply {
                moveTo(8f * s, 7f * s)
                lineTo(8f * s, 18f * s)
                quadraticTo(8f * s, 19.5f * s, 9.5f * s, 19.5f * s)
                lineTo(14.5f * s, 19.5f * s)
                quadraticTo(16f * s, 19.5f * s, 16f * s, 18f * s)
                lineTo(16f * s, 7f * s)
            }
            drawPath(body, tint, style = st)
        }
    }

    @Composable
    fun Check(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(2.1.dp.toPx())
            val p = Path().apply {
                moveTo(5.5f * s, 12.8f * s)
                lineTo(10f * s, 17.2f * s)
                lineTo(18.5f * s, 7.4f * s)
            }
            drawPath(p, tint, style = st)
        }
    }

    @Composable
    fun ExpandCollapse(expand: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val stroke = 1.85.dp.toPx()
            drawLine(tint, Offset(w * 0.12f, cy), Offset(w * 0.88f, cy), strokeWidth = stroke, cap = StrokeCap.Round)
            if (expand) {
                drawLine(tint, Offset(cx, cy - h * 0.15f), Offset(cx, h * 0.08f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx - w * 0.18f, h * 0.24f), Offset(cx, h * 0.08f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + w * 0.18f, h * 0.24f), Offset(cx, h * 0.08f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx, cy + h * 0.15f), Offset(cx, h * 0.92f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx - w * 0.18f, h * 0.76f), Offset(cx, h * 0.92f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + w * 0.18f, h * 0.76f), Offset(cx, h * 0.92f), strokeWidth = stroke, cap = StrokeCap.Round)
            } else {
                drawLine(tint, Offset(cx, h * 0.08f), Offset(cx, cy - h * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx - w * 0.18f, cy - h * 0.30f), Offset(cx, cy - h * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + w * 0.18f, cy - h * 0.30f), Offset(cx, cy - h * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx, h * 0.92f), Offset(cx, cy + h * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx - w * 0.18f, cy + h * 0.30f), Offset(cx, cy + h * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + w * 0.18f, cy + h * 0.30f), Offset(cx, cy + h * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
        }
    }

    @Composable
    fun Mail(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(2.0.dp.toPx())
            val box = Path().apply {
                moveTo(5f * s, 7f * s)
                lineTo(19f * s, 7f * s)
                quadraticTo(20.2f * s, 7f * s, 20.2f * s, 8.2f * s)
                lineTo(20.2f * s, 15.8f * s)
                quadraticTo(20.2f * s, 17f * s, 19f * s, 17f * s)
                lineTo(5f * s, 17f * s)
                quadraticTo(3.8f * s, 17f * s, 3.8f * s, 15.8f * s)
                lineTo(3.8f * s, 8.2f * s)
                quadraticTo(3.8f * s, 7f * s, 5f * s, 7f * s)
            }
            drawPath(box, tint, style = st)
            val flap = Path().apply {
                moveTo(5.2f * s, 8.8f * s)
                lineTo(12f * s, 13.4f * s)
                lineTo(18.8f * s, 8.8f * s)
            }
            drawPath(flap, tint, style = st)
        }
    }

    @Composable
    fun Telegram(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(2.0.dp.toPx())
            val plane = Path().apply {
                moveTo(20.2f * s, 4.8f * s)
                lineTo(3.6f * s, 11.4f * s)
                lineTo(9.4f * s, 13.4f * s)
                lineTo(15.2f * s, 18.8f * s)
                close()
            }
            drawPath(plane, tint, style = st)
            drawLine(
                tint,
                Offset(9.4f * s, 13.4f * s),
                Offset(20.2f * s, 4.8f * s),
                strokeWidth = 1.85.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(tint, radius = 1.0f * s, center = Offset(9.4f * s, 17.6f * s))
        }
    }

    /**
     * Sculpted minimalist Light / Dark toggle icon.
     * Light: solid disc + 4 crisp spaced cardinal strokes (never reads as a gear).
     * Dark: bold crescent arc + single star dot.
     */
    @Composable
    fun ThemeToggle(isLight: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val sw = 2.0.dp.toPx()
            val st = Stroke(sw)
            if (isLight) {
                // Solid sun disc with wide breathing gap to 4 cardinal rays
                drawCircle(tint, radius = 3.9f * s, center = Offset(12f * s, 12f * s))
                drawLine(tint, Offset(12f * s, 3.2f * s), Offset(12f * s, 5.4f * s), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * s, 18.6f * s), Offset(12f * s, 20.8f * s), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(3.2f * s, 12f * s), Offset(5.4f * s, 12f * s), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(18.6f * s, 12f * s), Offset(20.8f * s, 12f * s), strokeWidth = sw, cap = StrokeCap.Round)
            } else {
                val moon = Path().apply {
                    moveTo(15.6f * s, 4.8f * s)
                    cubicTo(10.8f * s, 5.6f * s, 7.6f * s, 9.8f * s, 8.4f * s, 14.5f * s)
                    cubicTo(9.1f * s, 18.6f * s, 12.8f * s, 20.8f * s, 16.9f * s, 19.8f * s)
                    cubicTo(17.9f * s, 19.6f * s, 18.8f * s, 19.1f * s, 19.6f * s, 18.4f * s)
                    cubicTo(14.5f * s, 18.5f * s, 11.2f * s, 14.6f * s, 12.3f * s, 9.8f * s)
                    cubicTo(12.9f * s, 7.5f * s, 14.1f * s, 5.9f * s, 15.6f * s, 4.8f * s)
                    close()
                }
                drawPath(moon, tint, style = st)
                drawCircle(tint, radius = 1.25f * s, center = Offset(18.4f * s, 7.0f * s))
            }
        }
    }

    /** Qalam & Mīzān X close/clear icon: 4 lifted strokes balanced by a single center nuqṭah. */
    @Composable
    fun Close(tint: Color, modifier: Modifier = Modifier, size: Dp = 15.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val sw = 2.0.dp.toPx()
            drawLine(tint, Offset(6.8f * s, 6.8f * s), Offset(9.7f * s, 9.7f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(17.2f * s, 6.8f * s), Offset(14.3f * s, 9.7f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(6.8f * s, 17.2f * s), Offset(9.7f * s, 14.3f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(17.2f * s, 17.2f * s), Offset(14.3f * s, 14.3f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawCircle(tint, radius = 1.35f * s, center = Offset(12f * s, 12f * s))
        }
    }

    @Composable
    fun Play(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(2.0.dp.toPx())
            val p = Path().apply {
                moveTo(8f * s, 5.5f * s)
                lineTo(18.5f * s, 12f * s)
                lineTo(8f * s, 18.5f * s)
                close()
            }
            drawPath(p, tint, style = st)
        }
    }

    @Composable
    fun Pause(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val sw = 2.4.dp.toPx()
            drawLine(tint, Offset(9f * s, 6f * s), Offset(9f * s, 18f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(15f * s, 6f * s), Offset(15f * s, 18f * s), strokeWidth = sw, cap = StrokeCap.Round)
        }
    }

    @Composable
    fun SkipNext(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(2.0.dp.toPx())
            val p = Path().apply {
                moveTo(6.5f * s, 6.5f * s)
                lineTo(14.5f * s, 12f * s)
                lineTo(6.5f * s, 17.5f * s)
                close()
            }
            drawPath(p, tint, style = st)
            drawLine(tint, Offset(17.5f * s, 6.5f * s), Offset(17.5f * s, 17.5f * s), strokeWidth = 2.0.dp.toPx(), cap = StrokeCap.Round)
        }
    }

    @Composable
    fun SkipPrev(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(2.0.dp.toPx())
            val p = Path().apply {
                moveTo(17.5f * s, 6.5f * s)
                lineTo(9.5f * s, 12f * s)
                lineTo(17.5f * s, 17.5f * s)
                close()
            }
            drawPath(p, tint, style = st)
            drawLine(tint, Offset(6.5f * s, 6.5f * s), Offset(6.5f * s, 17.5f * s), strokeWidth = 2.0.dp.toPx(), cap = StrokeCap.Round)
        }
    }

    @Composable
    fun Repeat(tint: Color, repeatOne: Boolean = false, modifier: Modifier = Modifier, size: Dp = 16.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(1.9.dp.toPx())
            val top = Path().apply {
                moveTo(5f * s, 10f * s)
                quadraticTo(5f * s, 6.5f * s, 8.5f * s, 6.5f * s)
                lineTo(17.5f * s, 6.5f * s)
                lineTo(15f * s, 4f * s)
            }
            val bottom = Path().apply {
                moveTo(19f * s, 14f * s)
                quadraticTo(19f * s, 17.5f * s, 15.5f * s, 17.5f * s)
                lineTo(6.5f * s, 17.5f * s)
                lineTo(9f * s, 20f * s)
            }
            drawPath(top, tint, style = st)
            drawPath(bottom, tint, style = st)
            if (repeatOne) {
                drawCircle(tint, radius = 1.4f * s, center = Offset(12f * s, 12f * s))
            }
        }
    }

    @Composable
    fun Download(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val st = Stroke(1.95.dp.toPx())
            drawLine(tint, Offset(12f * s, 5f * s), Offset(12f * s, 14.5f * s), strokeWidth = 1.95.dp.toPx(), cap = StrokeCap.Round)
            val arrow = Path().apply {
                moveTo(8f * s, 11f * s)
                lineTo(12f * s, 15f * s)
                lineTo(16f * s, 11f * s)
            }
            drawPath(arrow, tint, style = st)
            drawLine(tint, Offset(6f * s, 19f * s), Offset(18f * s, 19f * s), strokeWidth = 1.95.dp.toPx(), cap = StrokeCap.Round)
        }
    }

    /** Qalam & Mīzān Playlist icon: 3 staggered reed-pen lines + top-right nuqṭah. */
    @Composable
    fun Bookmark(
        filled: Boolean = false,
        tint: Color,
        modifier: Modifier = Modifier,
        size: Dp = 17.dp,
    ) {
        Canvas(modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val sw = 2.0f * s
            val path = Path().apply {
                moveTo(6.5f * s, 4.5f * s)
                lineTo(17.5f * s, 4.5f * s)
                lineTo(17.5f * s, 19.5f * s)
                lineTo(12f * s, 15.8f * s)
                lineTo(6.5f * s, 19.5f * s)
                if (filled) {
                    close()
                } else {
                    // Open lifted gap near top-left (Qalam & Mīzān signature)
                    lineTo(6.5f * s, 8.5f * s)
                }
            }
            if (filled) {
                drawPath(path, color = tint)
            } else {
                drawPath(path, color = tint, style = Stroke(sw))
                drawCircle(color = tint, radius = 1.2f * s, center = Offset(12f * s, 9.5f * s))
            }
        }
    }

    /**
     * Signature Nuqṭah Diamond anchor pin — exact calligraphic reed-pen rhombus
     * used to pin exact reading spots across Quran, Hadith, and Ponder.
     */
    @Composable
    fun NuqtahPin(
        fillColor: Color,
        ringColor: Color,
        modifier: Modifier = Modifier,
        size: Dp = 18.dp,
    ) {
        Canvas(modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = 7.2f * s
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(diamond, color = fillColor)
            drawPath(diamond, color = ringColor, style = Stroke(width = 2.0f * s))
        }
    }

    @Composable
    fun Playlist(tint: Color, modifier: Modifier = Modifier, size: Dp = 15.dp) {
        Canvas(modifier = modifier.size(size)) {
            val s = this.size.minDimension / 24f
            val sw = 2.0.dp.toPx()
            drawLine(tint, Offset(5.5f * s, 7.5f * s), Offset(15.2f * s, 7.5f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(5.5f * s, 12f * s), Offset(18.5f * s, 12f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(5.5f * s, 16.5f * s), Offset(13.2f * s, 16.5f * s), strokeWidth = sw, cap = StrokeCap.Round)
            drawCircle(tint, radius = 1.2f * s, center = Offset(18.4f * s, 7.5f * s))
        }
    }
}
