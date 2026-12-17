package com.ken.meeqat.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.glance.appwidget.updateAll
import com.ken.meeqat.domain.model.AppThemeOption
import com.ken.meeqat.domain.model.TasbihBeadStyle
import com.ken.meeqat.ui.tasbih.IMAM_ASPECT
import com.ken.meeqat.ui.tasbih.glassBeadSet
import com.ken.meeqat.ui.tasbih.renderGlassBead
import com.ken.meeqat.ui.theme.MeeqatPalette
import com.ken.meeqat.ui.theme.MeeqatPalettes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** How far above the image centre the tasbih ring sits, as a fraction of the image size. */
internal const val TASBIH_RING_CENTER_SHIFT = 0.04f

/**
 * Small bitmaps for the widgets. Widget bitmaps travel to the launcher with every update, so they
 * are kept small; the glass itself is drawn from shape drawables.
 */
object WidgetGlassRenderer {

    /**
     * Recently drawn bitmaps. A widget is composed once per size the launcher shows it at, and
     * every update re-runs that. Handing back the same Bitmap object means each picture is drawn
     * once and sent to the launcher once per update (RemoteViews shares identical bitmaps), which
     * keeps updates well under the Binder size limit. Cached bitmaps are never changed or recycled.
     */
    private val recentBitmaps = object : LinkedHashMap<Any, Bitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Any, Bitmap>?): Boolean = size > 16
    }

    /** Returns the bitmap cached under [key], drawing it with [draw] the first time. */
    internal fun cached(key: Any, draw: () -> Bitmap): Bitmap {
        synchronized(recentBitmaps) { recentBitmaps[key]?.let { return it } }
        val fresh = draw()
        synchronized(recentBitmaps) { return recentBitmaps.getOrPut(key) { fresh } }
    }

    fun resolvePalette(context: Context, option: AppThemeOption): MeeqatPalette {
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val systemDark = uiMode == Configuration.UI_MODE_NIGHT_YES
        return MeeqatPalettes.resolve(option, systemDark)
    }

    /** A soft diagonal wash through the theme's three tones, stretched over the glass. */
    fun renderToneWash(palette: MeeqatPalette, alpha: Float): Bitmap {
        val w = 72
        val h = 36
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val tones = palette.tones.map { it.copy(alpha = alpha).toArgb() }.toIntArray()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), tones, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        val bloom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.88f,
                h * 0.12f,
                w * 0.5f,
                intArrayOf(Color.White.copy(alpha = alpha * 0.9f).toArgb(), 0x00FFFFFF),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bloom)
        return bitmap
    }

    /** Tonight's moon: the lit part in the theme's warm accent, the rest a faint disc. */
    fun renderMoonPhaseBitmap(
        fraction: Double,
        isWaxing: Boolean,
        palette: MeeqatPalette,
        sizePx: Int = 120
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val r = sizePx / 2f - 6f

        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                r + 6f,
                intArrayOf(palette.ramadanAccent.copy(alpha = 0.30f).toArgb(), 0x00000000),
                floatArrayOf(0.7f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r + 6f, glow)

        val unlit = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (palette.isDark) 0x33FFFFFF else 0x2E475569
        }
        canvas.drawCircle(cx, cy, r, unlit)

        val f = fraction.coerceIn(0.0, 1.0).toFloat()
        if (f > 0.01f) {
            val steps = 32
            val tx = (1f - 2f * f) * r
            val dir = if (isWaxing) 1f else -1f
            val litPath = Path().apply {
                for (i in 0..steps) {
                    val t = (-PI / 2.0 + PI * i / steps).toFloat()
                    val x = cx + dir * r * cos(t)
                    val y = cy + r * sin(t)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                for (i in steps downTo 0) {
                    val t = (-PI / 2.0 + PI * i / steps).toFloat()
                    lineTo(cx + dir * tx * cos(t), cy + r * sin(t))
                }
                close()
            }
            val lit = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx - r * 0.3f,
                    cy - r * 0.3f,
                    r * 1.6f,
                    intArrayOf(
                        Color.White.copy(alpha = 0.95f).toArgb(),
                        palette.ramadanAccent.toArgb()
                    ),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            val clip = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clip)
            canvas.drawPath(litPath, lit)
            canvas.restore()
        }

        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = palette.glassBorderStart.toArgb()
        }
        canvas.drawCircle(cx, cy, r, rim)
        return bitmap
    }

    fun renderSunIconBitmap(palette: MeeqatPalette, sizePx: Int = 96): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val coreR = sizePx * 0.22f
        val innerRayR = sizePx * 0.32f
        val outerRayR = sizePx * 0.44f

        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - coreR * 0.3f,
                cy - coreR * 0.3f,
                coreR * 1.4f,
                intArrayOf(Color.White.copy(alpha = 0.95f).toArgb(), palette.warningAccent.toArgb()),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, coreR, core)
        val rays = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.warningAccent.toArgb()
            strokeWidth = sizePx * 0.06f
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 8) {
            val angle = i * PI / 4.0
            canvas.drawLine(
                (cx + innerRayR * cos(angle)).toFloat(),
                (cy + innerRayR * sin(angle)).toFloat(),
                (cx + outerRayR * cos(angle)).toFloat(),
                (cy + outerRayR * sin(angle)).toFloat(),
                rays
            )
        }
        return bitmap
    }

    /** The streak flower, in the theme's third tone like the one on Home. */
    fun renderFlowerBitmap(palette: MeeqatPalette, sizePx: Int = 96): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val petalOffset = sizePx * 0.22f
        val petalRadius = sizePx * 0.175f

        for (i in 0 until 6) {
            val angle = i * PI / 3.0
            val px = cx + petalOffset * cos(angle).toFloat()
            val py = cy + petalOffset * sin(angle).toFloat()
            val petal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    px - petalRadius * 0.3f,
                    py - petalRadius * 0.3f,
                    petalRadius * 1.5f,
                    intArrayOf(
                        lighten(palette.accentTertiary, 0.35f).toArgb(),
                        palette.accentTertiary.toArgb()
                    ),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(px, py, petalRadius, petal)
        }
        val center = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.White.copy(alpha = 0.92f).toArgb() }
        canvas.drawCircle(cx, cy, sizePx * 0.135f, center)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() }
        canvas.drawCircle(cx, cy, sizePx * 0.06f, dot)
        return bitmap
    }

    /**
     * A small tasbih loop for the widget: shaded beads on a cord, the imam bead and tassel at the
     * bottom, with room in the middle for the count.
     */
    fun renderTasbihRingBitmap(
        palette: MeeqatPalette,
        beadStyle: TasbihBeadStyle,
        sizePx: Int = 200
    ): Bitmap {
        val beadSet = glassBeadSet(beadStyle, palette)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = sizePx.toFloat()
        val cx = s / 2f
        // Slightly above the middle, leaving room for the tassel (see TASBIH_RING_CENTER_SHIFT).
        val cy = s * (0.5f - TASBIH_RING_CENTER_SHIFT)
        val ringR = s * 0.335f
        val beads = 24
        // The imam bead takes the place of about two beads at the bottom.
        val slot = (2f * PI.toFloat()) / (beads + 2.2f)
        val beadR = ringR * slot * 0.46f

        val cord = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = beadR * 0.16f
            color = beadSet.cord.toArgb()
        }
        canvas.drawCircle(cx, cy, ringR, cord)

        // Tassel below the imam bead
        val imamR = beadR * 1.45f
        val imamY = cy + ringR
        val stemTop = imamY + imamR * 0.55f
        val stemBottom = stemTop + beadR * 1.0f
        val tasselLength = s - stemBottom - 3f
        val thread = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = beadR * 0.16f
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                0f, stemBottom, 0f, stemBottom + tasselLength,
                beadSet.tassel.toArgb(), beadSet.tasselShade.toArgb(), Shader.TileMode.CLAMP
            )
        }
        for (t in 0 until 11) {
            val f = t / 10f - 0.5f
            val angle = f * 0.55f
            val len = tasselLength * (1f - 0.08f * kotlin.math.abs(sin(t * 1.7f)))
            canvas.drawLine(
                cx + f * beadR * 0.8f,
                stemBottom,
                cx + sin(angle) * len,
                stemBottom + cos(angle) * len,
                thread
            )
        }
        val metalArgb = beadSet.metal.toArgb()
        val metal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - beadR * 0.4f, 0f, cx + beadR * 0.4f, 0f,
                intArrayOf(darken(metalArgb, 0.35f), lighten(metalArgb, 0.5f), metalArgb, darken(metalArgb, 0.35f)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(
            RectF(cx - beadR * 0.4f, stemTop, cx + beadR * 0.4f, stemBottom + beadR * 0.2f),
            beadR * 0.15f,
            beadR * 0.15f,
            metal
        )

        // Shadows first, then the beads
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
        val angles = (0 until beads).map { i -> (PI / 2.0).toFloat() + slot * (1.6f + i) }
        val positions = angles.map { angle -> Pair(cx + ringR * cos(angle), cy + ringR * sin(angle)) }
        positions.forEach { (x, y) -> drawShadow(canvas, shadow, x, y, beadR, beadSet.shadowAlpha) }
        drawShadow(canvas, shadow, cx, imamY, imamR, beadSet.shadowAlpha)
        // The same oval gemstone beads as in the app: each its own stone, lying along the cord,
        // lit from the top left. (The beads are a bit longer along the cord than beadR suggests.)
        val pixelDensity = Density(1f)
        val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val beadLength = beadR * 2.2f
        positions.forEachIndexed { i, (x, y) ->
            val tangentDegrees = Math.toDegrees(angles[i].toDouble()).toFloat() + 90f
            val sprite = renderGlassBead(
                pixelDensity,
                beadLength,
                beadSet.tint,
                seed = i + 1,
                angleDegrees = tangentDegrees
            ).asAndroidBitmap()
            canvas.drawBitmap(sprite, x - sprite.width / 2f, y - sprite.height / 2f, spritePaint)
        }
        val imamSprite = renderGlassBead(
            pixelDensity,
            imamR * 2f,
            beadSet.tint,
            seed = 101,
            angleDegrees = 90f,
            aspect = IMAM_ASPECT
        ).asAndroidBitmap()
        canvas.drawBitmap(imamSprite, cx - imamSprite.width / 2f, imamY - imamSprite.height / 2f, spritePaint)
        return bitmap
    }

    private fun drawShadow(canvas: Canvas, paint: Paint, x: Float, y: Float, r: Float, alpha: Float) {
        val sx = x + r * 0.2f
        val sy = y + r * 0.32f
        paint.shader = RadialGradient(
            sx,
            sy,
            r * 1.25f,
            intArrayOf(Color.Black.copy(alpha = alpha).toArgb(), 0x00000000),
            floatArrayOf(0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(sx, sy, r * 1.25f, paint)
    }

    private fun lighten(color: Color, amount: Float): Color = Color(
        red = color.red + (1f - color.red) * amount,
        green = color.green + (1f - color.green) * amount,
        blue = color.blue + (1f - color.blue) * amount,
        alpha = color.alpha
    )

    private fun lighten(argb: Int, amount: Float): Int = lighten(Color(argb), amount).toArgb()

    private fun darken(argb: Int, amount: Float): Int {
        val c = Color(argb)
        return Color(
            red = c.red * (1f - amount),
            green = c.green * (1f - amount),
            blue = c.blue * (1f - amount),
            alpha = c.alpha
        ).toArgb()
    }
}

object MeeqatWidgetUpdater {
    suspend fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        WidgetRefreshSignal.bump()
        runCatching { PrayerTimesWidget().updateAll(appContext) }
        runCatching { MoonSunWidget().updateAll(appContext) }
        runCatching { StreakGlanceWidget().updateAll(appContext) }
        runCatching { TasbihGlanceWidget().updateAll(appContext) }
    }

    suspend fun updatePrayerAndStreakWidgets(context: Context) {
        val appContext = context.applicationContext
        WidgetRefreshSignal.bump()
        runCatching { PrayerTimesWidget().updateAll(appContext) }
        runCatching { StreakGlanceWidget().updateAll(appContext) }
    }

    suspend fun updateTasbihWidget(context: Context) {
        val appContext = context.applicationContext
        WidgetRefreshSignal.bump()
        runCatching { TasbihGlanceWidget().updateAll(appContext) }
    }
}
