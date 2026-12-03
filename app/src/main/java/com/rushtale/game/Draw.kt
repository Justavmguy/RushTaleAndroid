package com.rushtale.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import kotlin.math.*

// All rendering uses Android graphics in the 960x540 game coordinate space.
object Draw {
    var pixelTf: Typeface? = null

    val fill = Paint().apply { style = Paint.Style.FILL }
    val strokeP = Paint().apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
    val textP = Paint().apply { style = Paint.Style.FILL; textAlign = Paint.Align.CENTER }

    fun color(hex: String): Int {
        var s = hex
        if (s.length == 4 && s.startsWith("#")) s = "#" + s[1] + s[1] + s[2] + s[2] + s[3] + s[3]
        return try { android.graphics.Color.parseColor(s) } catch (e: Exception) { -0x1000000 }
    }

    fun shadeColor(hex: String, amount: Int): Int {
        val n = color(hex)
        val r = ((n shr 16) and 0xFF).coerceIn(0, 255).plus(amount).coerceIn(0, 255)
        val g = ((n shr 8) and 0xFF).plus(amount).coerceIn(0, 255)
        val b = (n and 0xFF).plus(amount).coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun font(type: String): Typeface = when (type) {
        "pixel" -> pixelTf ?: Typeface.MONOSPACE
        "sans" -> Typeface.SANS_SERIF
        "serif" -> Typeface.SERIF
        "mono" -> Typeface.MONOSPACE
        "bold" -> Typeface.DEFAULT_BOLD
        "hand" -> Typeface.create("cursive", Typeface.NORMAL)
        else -> Typeface.SANS_SERIF
    }

    const val BODY_FONT = "sans"
    const val PIXEL_FONT = "pixel"

    fun text(canvas: Canvas, str: String, x: Float, y: Float, size: Float, colorI: Int, fontType: String = BODY_FONT, align: String = "center") {
        textP.textSize = size
        textP.typeface = font(fontType)
        textP.color = colorI
        textP.textAlign = when (align) { "left" -> Paint.Align.LEFT; "right" -> Paint.Align.RIGHT; else -> Paint.Align.CENTER }
        canvas.drawText(str, x, y, textP)
    }

    fun outlined(canvas: Canvas, str: String, x: Float, y: Float, size: Float, fillI: Int, line: Float = 6f) {
        textP.textSize = size
        textP.typeface = font(PIXEL_FONT)
        textP.textAlign = Paint.Align.CENTER
        strokeP.strokeJoin = Paint.Join.ROUND
        strokeP.strokeWidth = line
        strokeP.color = android.graphics.Color.BLACK
        strokeP.style = Paint.Style.STROKE
        canvas.drawText(str, x, y, strokeP)
        textP.color = fillI
        canvas.drawText(str, x, y, textP)
    }

    fun measure(str: String, size: Float, fontType: String = BODY_FONT): Float {
        textP.textSize = size
        textP.typeface = font(fontType)
        return textP.measureText(str)
    }

    fun tileHash(c: Int, r: Int): Int = ((c * 73856093) xor (r * 19349663)) * 2654435761.toInt()

    // ---- Characters ----
    fun drawBaller(canvas: Canvas, st: BallerStyle, x: Float, y: Float, scale: Float, face: Int, speed: Float, air: Boolean, phase: Float, t: Float) {
        val SHIRT = color(st.shirt); val HEAD = color(st.head)
        val LEFT_ARM = color(st.leftArm); val RIGHT_ARM = color(st.rightArm)
        val LEFT_LEG = color(st.leftLeg); val RIGHT_LEG = color(st.rightLeg)
        val INK = color("#1b1b1b")
        val move = min(1f, speed / 60f)
        val sprint = ((speed - 180f) / 120f).coerceIn(0f, 1f)
        val sn = sin(phase)
        val LEG = 16f; val ARM = 14f

        var leg0: Float; var leg1: Float; var arm0: Float; var arm1: Float; var lean: Float
        if (air) {
            val sway = sin(t * 12) * 0.1f
            leg0 = 0.7f; leg1 = -0.5f
            arm0 = -2.1f + sway; arm1 = -1.8f - sway
            lean = 0.08f + sprint * 0.2f
        } else {
            val A = (0.55f + (0.9f - 0.55f) * sprint) * move
            val AA = (0.5f + (1.0f - 0.5f) * sprint) * move
            leg0 = A * sn; leg1 = -A * sn
            arm0 = -AA * sn; arm1 = AA * sn
            lean = (0.04f + (0.38f - 0.04f) * sprint) * move
        }
        val breathe = if (air || move > 0) 0f else sin(t * 2.5f) * 0.35f
        val hipY = -(if (air) LEG else max(LEG * cos(leg0), LEG * cos(leg1)))

        fun limb(px: Float, py: Float, a: Float, len: Float, w: Float, fillI: Int) {
            canvas.save()
            canvas.translate(px, py); canvas.rotate(-a)
            fill.color = fillI
            canvas.drawRect(-w / 2, 0f, w / 2, len, fill)
            canvas.drawCircle(0f, 0f, w / 2, fill)
            canvas.restore()
        }
        fun upper(fn: () -> Unit) {
            canvas.save()
            canvas.translate(0f, -breathe); canvas.rotate(lean)
            fn(); canvas.restore()
        }

        canvas.save()
        canvas.translate(x + 20f * scale / 2, y + 44f * scale)
        canvas.scale(if (face > 0) scale else -scale, scale)
        canvas.translate(0f, hipY)

        upper { limb(0f, -13f, arm1, ARM, 5f, RIGHT_ARM) }
        limb(0f, -1f, leg1, LEG, 6f, RIGHT_LEG)
        limb(0f, -1f, leg0, LEG, 6f, LEFT_LEG)

        upper {
            fill.color = SHIRT
            canvas.drawRect(-5f, -16f, 5f, 0f, fill)
            fill.color = HEAD
            val path = Path()
            path.moveTo(-3.5f, -28f)
            path.arcTo(android.graphics.RectF(3.5f, -30.5f, 8.5f, -25.5f), -90f, 90f)
            path.arcTo(android.graphics.RectF(3.5f, -18.5f, 8.5f, -13.5f), 0f, 90f)
            path.arcTo(android.graphics.RectF(-8.5f, -18.5f, -3.5f, -13.5f), 90f, 90f)
            path.arcTo(android.graphics.RectF(-8.5f, -30.5f, -3.5f, -25.5f), 180f, 90f)
            path.close()
            canvas.drawPath(path, fill)
            fill.color = INK
            canvas.drawRect(2.6f, -23.6f, 4.4f, -21f, fill)
            if (st.face == "Cool") {
                canvas.drawRect(-1.2f, -24.2f, 0.9f, -22f, fill)
                canvas.drawRect(-5.6f, -24.8f, -1.1f, -20.4f, fill)
                canvas.drawRect(1.1f, -24.8f, 5.6f, -20.4f, fill)
                canvas.drawRect(-1.1f, -23.4f, 1.1f, -22.3f, fill)
                val p2 = Path(); p2.moveTo(1.8f, -19.2f); p2.quadTo(4.2f, -17.1f, 5.4f, -19.2f)
                strokeP.strokeWidth = 0.8f; strokeP.color = INK; canvas.drawPath(p2, strokeP)
            } else if (st.face == "Surprised") {
                canvas.drawCircle(3.5f, -18.8f, 1.8f, fill)
            } else {
                val p2 = Path(); p2.moveTo(1.8f, -19.2f)
                p2.quadTo(3.6f, if (st.face == "Frown") -22.2f else -16.2f, 5.4f, -19.2f)
                strokeP.strokeWidth = 0.8f; strokeP.color = INK; canvas.drawPath(p2, strokeP)
            }
        }

        upper { limb(0f, -13f, arm0, ARM, 5f, LEFT_ARM) }
        canvas.restore()
    }

    // Front-facing Baller for the customize screen
    fun drawBallerFront(canvas: Canvas, st: BallerStyle, cx: Float, top: Float, scale: Float) {
        canvas.save(); canvas.translate(cx, top); canvas.scale(scale, scale)
        val shirt = color(st.shirt); val leftArm = color(st.leftArm); val rightArm = color(st.rightArm)
        val head = color(st.head); val leftLeg = color(st.leftLeg); val rightLeg = color(st.rightLeg)
        val ink = color("#171717")

        fun roundRect(x: Float, y: Float, w: Float, h: Float, r: Float, fillI: Int) {
            fill.color = fillI
            canvas.drawRoundRect(x, y, x + w, y + h, r, r, fill)
        }
        roundRect(-20f, 70f, 19f, 52f, 4f, ink); roundRect(1f, 70f, 19f, 52f, 4f, ink)
        roundRect(-18f, 72f, 15f, 47f, 3f, leftLeg); roundRect(3f, 72f, 15f, 47f, 3f, rightLeg)
        roundRect(-20f, 68f, 40f, 8f, 2f, ink); roundRect(-18f, 69f, 36f, 5f, 1f, color("#222222"))
        roundRect(-39f, 20f, 19f, 62f, 8f, ink); roundRect(20f, 20f, 19f, 62f, 8f, ink)
        roundRect(-37f, 22f, 15f, 58f, 7f, leftArm); roundRect(22f, 22f, 15f, 58f, 7f, rightArm)
        roundRect(-25f, 20f, 10f, 17f, 4f, shirt); roundRect(15f, 20f, 10f, 17f, 4f, shirt)
        roundRect(-26f, 15f, 52f, 65f, 5f, ink)
        roundRect(-23f, 18f, 46f, 59f, 3f, shirt)
        roundRect(-22f, -39f, 44f, 51f, 7f, ink)
        roundRect(-19f, -36f, 38f, 45f, 5f, head)
        fill.color = ink
        canvas.drawCircle(-8f, -18f, 2.8f, fill); canvas.drawCircle(8f, -18f, 2.8f, fill)
        strokeP.strokeWidth = 2.5f; strokeP.color = ink
        val path = Path()
        if (st.face == "Cool") {
            roundRect(-15f, -24f, 14f, 11f, 3f, ink); roundRect(1f, -24f, 14f, 11f, 3f, ink)
            fill.color = color("#8ed8ff")
            canvas.drawRect(-12f, -22f, -5f, -20f, fill); canvas.drawRect(4f, -22f, 11f, -20f, fill)
            fill.color = ink
            canvas.drawRect(-2f, -20f, 2f, -18f, fill)
            path.moveTo(-5f, -5f); path.quadTo(2f, -1f, 8f, -7f)
            canvas.drawPath(path, strokeP)
        } else if (st.face == "Surprised") {
            canvas.drawOval(-3.5f, -7.5f, 3.5f, 1.5f, strokeP)
        } else if (st.face == "Frown") {
            path.moveTo(-7f, -4f); path.quadTo(0f, -11f, 7f, -4f); canvas.drawPath(path, strokeP)
        } else {
            path.moveTo(-7f, -7f); path.quadTo(0f, 1f, 7f, -7f); canvas.drawPath(path, strokeP)
        }
        canvas.restore()
    }

    fun drawChar(canvas: Canvas, g: Game, x: Float, y: Float, scale: Float, face: Int, speed: Float, air: Boolean, phase: Float, t: Float) {
        drawBaller(canvas, g.ballerStyle, x, y, scale, face, speed, air, phase, t)
    }

    // Brwler: a grumpy purple brute. (x, y) is the top-left of its 26x26 hitbox.
    fun drawBrwler(canvas: Canvas, x: Float, y: Float, dir: Int, t: Float, dead: Boolean) {
        canvas.save()
        canvas.translate(x + 13, y + 26)
        canvas.scale(if (dir > 0) 1f else -1f, if (dead) 0.3f else 1f)
        val step = if (dead) 0f else sin(t * 12)
        fill.color = color("#2a1a3d")
        canvas.drawRect(-10f, -4f - max(0f, step) * 3, -2f, -max(0f, step) * 3, fill)
        canvas.drawRect(2f, -4f - max(0f, -step) * 3, 10f, -max(0f, -step) * 3, fill)
        fill.color = color("#7b4bb5"); canvas.drawRect(-13f, -24f, 13f, -4f, fill)
        fill.color = color("#5c3590"); canvas.drawRect(-13f, -7f, 13f, -4f, fill)
        fill.color = color("#f08a2c")
        canvas.drawCircle(-14f, -12f, 4.5f, fill)
        canvas.drawCircle(14f, -12f, 4.5f, fill)
        fill.color = color("#ffffff")
        canvas.drawRect(-9f, -20f, -2f, -14f, fill); canvas.drawRect(2f, -20f, 9f, -14f, fill)
        fill.color = color("#111111")
        canvas.drawRect(-5f, -18f, -2f, -14f, fill); canvas.drawRect(6f, -18f, 9f, -14f, fill)
        strokeP.strokeWidth = 2f; strokeP.color = color("#111111")
        val brows = Path()
        brows.moveTo(-10f, -24f); brows.lineTo(-2f, -20.5f)
        brows.moveTo(10f, -24f); brows.lineTo(2f, -20.5f)
        canvas.drawPath(brows, strokeP)
        fill.color = color("#111111"); canvas.drawRect(-6f, -11f, 6f, -8f, fill)
        fill.color = color("#ffffff"); canvas.drawRect(-5f, -11f, -2f, -9f, fill); canvas.drawRect(2f, -11f, 5f, -9f, fill)
        canvas.restore()
    }

    // Archer: a hooded bowman. (x, y) is the top-left of its 22x32 hitbox.
    fun drawArcher(canvas: Canvas, x: Float, y: Float, dir: Int, t: Float, aim: Float, dead: Boolean, tilt: Float, moving: Boolean) {
        canvas.save()
        canvas.translate(x + 11, y + 32)
        canvas.scale(if (dir > 0) 1f else -1f, if (dead) 0.3f else 1f)
        val step = if (moving && !dead) sin(t * 10) else 0f
        fill.color = color("#46301f")
        canvas.drawRect(-7f, -5f - max(0f, step) * 3, -1f, -max(0f, step) * 3, fill)
        canvas.drawRect(1f, -5f - max(0f, -step) * 3, 7f, -max(0f, -step) * 3, fill)
        fill.color = color("#6b4a2a"); canvas.drawRect(-12f, -25f, -7f, -10f, fill)
        fill.color = color("#d9d2c0"); canvas.drawRect(-11f, -28f, -10f, -24f, fill); canvas.drawRect(-9f, -27f, -8f, -24f, fill)
        fill.color = color("#2f6b3a"); canvas.drawRect(-7f, -22f, 7f, -5f, fill)
        fill.color = color("#6b4a2a"); canvas.drawRect(-7f, -12f, 7f, -10f, fill)
        fill.color = color("#f0c9a0"); canvas.drawRect(-2f, -30f, 6f, -22f, fill)
        fill.color = color("#1b1b1b"); canvas.drawRect(3f, -27f, 5f, -25f, fill)
        fill.color = color("#22552d")
        val hood = Path()
        hood.moveTo(-7f, -29f); hood.lineTo(0f, -39f); hood.lineTo(7f, -29f); hood.lineTo(7f, -31f); hood.close()
        canvas.drawPath(hood, fill)
        canvas.drawRect(-7f, -30f, -2f, -20f, fill)
        canvas.save()
        canvas.translate(2f, -18f); canvas.rotate(-tilt); canvas.translate(-2f, 18f)
        fill.color = color("#2f6b3a"); canvas.drawRect(0f, -20f, 10f, -17f, fill)
        fill.color = color("#f0c9a0"); canvas.drawRect(9f, -21f, 12f, -17f, fill)
        strokeP.strokeWidth = 2.5f; strokeP.color = color("#8a5a2b")
        val bow = Path(); bow.arcTo(android.graphics.RectF(-9f, -29f, 13f, -7f), -57.3f, 114.6f)
        canvas.drawPath(bow, strokeP)
        val pull = 7.9f - 9 * aim
        strokeP.strokeWidth = 1f; strokeP.color = color("#e8e2d0")
        val str = Path(); str.moveTo(7.9f, -27.3f); str.lineTo(pull, -18f); str.lineTo(7.9f, -8.7f)
        canvas.drawPath(str, strokeP)
        if (aim > 0.02f) {
            fill.color = color("#cfc7b3"); canvas.drawRect(pull, -18.8f, 20 - pull, -17.2f, fill)
            fill.color = color("#9aa3b5")
            val tip = Path(); tip.moveTo(20f, -21f); tip.lineTo(25f, -18f); tip.lineTo(20f, -15f); tip.close()
            canvas.drawPath(tip, fill)
            fill.color = color("#d94a4a"); canvas.drawRect(pull, -20f, pull + 3, -16f, fill)
        }
        canvas.restore()
        canvas.restore()
    }

    fun drawArrow(canvas: Canvas, a: Arrow) {
        canvas.save()
        canvas.translate(a.x, a.y)
        canvas.rotate(atan2(a.vy, a.vx) * 180f / PI.toFloat())
        fill.color = color("#cfc7b3"); canvas.drawRect(-9f, -1f, 6f, 1f, fill)
        fill.color = color("#9aa3b5")
        val tip = Path(); tip.moveTo(6f, -3.5f); tip.lineTo(12f, 0f); tip.lineTo(6f, 3.5f); tip.close()
        canvas.drawPath(tip, fill)
        fill.color = color("#d94a4a"); canvas.drawRect(-10f, -3f, -6f, 3f, fill)
        canvas.restore()
    }

    fun drawWaterTile(canvas: Canvas, x: Float, y: Float, surface: Boolean, time: Float) {
        val old = fill.alpha
        fill.color = color("#2878dc"); fill.alpha = 128
        canvas.drawRect(x, y, x + Tiles.T, y + Tiles.T, fill)
        fill.alpha = old
        if (surface) {
            fill.color = color("#c8ebff"); fill.alpha = 230
            var k = 0
            while (k < Tiles.T) {
                canvas.drawRect(x + k, y + 1 + sin((x + k) * 0.25f + time * 3) * 1.5f, x + k + 5, y + 4 + sin((x + k) * 0.25f + time * 3) * 1.5f, fill)
                k += 5
            }
            fill.alpha = old
        }
    }
}
