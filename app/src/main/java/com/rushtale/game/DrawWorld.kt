package com.rushtale.game

import android.graphics.Canvas
import kotlin.math.*

// World rendering: tiles, text blocks, water, scene, tutorial hints.

fun Draw.drawTileArt(canvas: Canvas, g: Game, code: Int, x: Float, y: Float, h: Int, grassTop: Boolean, active: Boolean) {
    val T = Tiles.T.toFloat()
    when (code) {
        Tiles.GRASS, Tiles.DIRT -> {
            fill.color = color("#8a5a34")
            canvas.drawRect(x, y, x + T, y + T, fill)
            fill.color = color("#6f4527")
            if (h % 3 == 0) canvas.drawRect(x + 4 + (h ushr 4) % 14, y + 12 + (h ushr 9) % 10, x + 10 + (h ushr 4) % 14, y + 16 + (h ushr 9) % 10, fill)
            if (h % 5 == 1) canvas.drawRect(x + 4 + (h ushr 7) % 16, y + 6 + (h ushr 12) % 8, x + 8 + (h ushr 7) % 16, y + 10 + (h ushr 12) % 8, fill)
            if (code == Tiles.GRASS && grassTop) {
                fill.color = color("#58b947")
                canvas.drawRect(x, y, x + T, y + 10, fill)
                fill.color = color("#3f8f35")
                canvas.drawRect(x, y + 6, x + T, y + 10, fill)
                if (h % 2 == 0) canvas.drawRect(x + (h ushr 5) % 20, y + 10, x + 8 + (h ushr 5) % 20, y + 14, fill)
                fill.color = color("#7fd86a")
                canvas.drawRect(x + 2 + (h ushr 3) % 16, y + 2, x + 6 + (h ushr 3) % 16, y + 6, fill)
            }
        }
        Tiles.ROCK -> {
            fill.color = color("#8b9099")
            canvas.drawRect(x, y, x + T, y + T, fill)
            fill.color = color("#a9afb8")
            canvas.drawRect(x + 3 + (h ushr 3) % 12, y + 3 + (h ushr 8) % 6, x + 13 + (h ushr 3) % 12, y + 7 + (h ushr 8) % 6, fill)
            canvas.drawRect(x + 4 + (h ushr 5) % 12, y + 18 + (h ushr 11) % 6, x + 13 + (h ushr 5) % 12, y + 22 + (h ushr 11) % 6, fill)
            fill.color = color("#6a7079")
            canvas.drawRect(x, y + 14, x + T, y + 16, fill)
            canvas.drawRect(x + (if (h % 2 == 1) 10 else 20).toFloat(), y, x + (if (h % 2 == 1) 12 else 22).toFloat(), y + 14, fill)
            canvas.drawRect(x + (if (h % 2 == 1) 20 else 10).toFloat(), y + 16, x + (if (h % 2 == 1) 22 else 12).toFloat(), y + 30, fill)
        }
        Tiles.CAVE -> {
            fill.color = color("#3b2a36")
            canvas.drawRect(x, y, x + T, y + T, fill)
            fill.color = color("#523a4d")
            canvas.drawRect(x + (h ushr 3) % 22, y + (h ushr 8) % 22, x + 5 + (h ushr 3) % 22, y + 4 + (h ushr 8) % 22, fill)
            canvas.drawRect(x + (h ushr 6) % 22, y + (h ushr 11) % 22, x + 4 + (h ushr 6) % 22, y + 4 + (h ushr 11) % 22, fill)
            fill.color = color("#2a1d27")
            canvas.drawRect(x + (h ushr 4) % 20, y + (h ushr 9) % 20, x + 7 + (h ushr 4) % 20, y + 5 + (h ushr 9) % 20, fill)
        }
        Tiles.SAND -> {
            fill.color = color(listOf("#e8cc82", "#e4c77a", "#ecd28b")[h % 3])
            canvas.drawRect(x, y, x + T, y + T, fill)
            fill.color = color("#c9a85a")
            for (i in 0 until 4) {
                val px = x + 1 + ((h ushr (i * 3)) % 26); val py = y + 3 + ((h ushr (i * 3 + 5)) % 22)
                canvas.drawRect(px, py, px + 2, py + 2, fill)
            }
            fill.color = color("#f6e5ae")
            for (i in 0 until 3) {
                val px = x + 2 + ((h ushr (i * 4 + 1)) % 25); val py = y + 2 + ((h ushr (i * 4 + 7)) % 25)
                canvas.drawRect(px, py, px + 2, py + 2, fill)
            }
        }
        Tiles.WOOD -> {
            fill.color = color("#9a6335")
            canvas.drawRect(x, y, x + T, y + T, fill)
            fill.color = color("#704323")
            canvas.drawRect(x + 3, y, x + 6, y + T, fill)
            canvas.drawRect(x + 22, y, x + 25, y + T, fill)
            fill.color = color("#bd874d")
            canvas.drawRect(x + 8, y + 2, x + 11, y + T - 4, fill)
            canvas.drawRect(x + 16, y + 2, x + 18, y + T - 4, fill)
            strokeP.strokeWidth = 2f; strokeP.color = color("#633b22")
            canvas.drawOval(x + 11, y + 9, x + 19, y + 21, strokeP)
        }
        Tiles.LEAF -> {
            fill.color = color("#28783a")
            canvas.drawRect(x, y, x + T, y + T, fill)
            fill.color = color("#43a94a")
            canvas.drawRect(x + 2, y + 2, x + 28, y + 28, fill)
            fill.color = color("#72cf58")
            canvas.drawRect(x + 4, y + 3, x + 12, y + 10, fill)
            canvas.drawRect(x + 18, y + 12, x + 26, y + 20, fill)
            canvas.drawRect(x + 7, y + 21, x + 14, y + 27, fill)
            fill.color = color("#236b32")
            canvas.drawRect(x, y + 25, x + T, y + T, fill)
            canvas.drawRect(x + 25, y, x + T, y + T, fill)
        }
        Tiles.SPIKE -> {
            fill.color = color("#5b6272")
            canvas.drawRect(x, y + 26, x + T, y + 30, fill)
            for (i in 0 until 3) {
                val bx = x + i * 10
                fill.color = color("#d5dbe6")
                val tri = android.graphics.Path()
                tri.moveTo(bx, y + 26); tri.lineTo(bx + 5, y + 8); tri.lineTo(bx + 10, y + 26); tri.close()
                canvas.drawPath(tri, fill)
                fill.color = color("#9aa3b5")
                val tri2 = android.graphics.Path()
                tri2.moveTo(bx + 5, y + 8); tri2.lineTo(bx + 10, y + 26); tri2.lineTo(bx + 5, y + 26); tri2.close()
                canvas.drawPath(tri2, fill)
            }
        }
        Tiles.FINISH, Tiles.CHECK -> {
            fill.color = color("#8b9099"); canvas.drawRect(x + 3, y + T - 4, x + 12, y + T, fill)
            fill.color = color("#6b4b2a"); canvas.drawRect(x + 6, y + 2, x + 9, y + T - 2, fill)
            fill.color = color("#e0b92e"); canvas.drawRect(x + 5, y, x + 10, y + 4, fill)
            if (code == Tiles.FINISH) {
                for (i in 0 until 4) for (j in 0 until 3) {
                    fill.color = if ((i + j) % 2 == 1) color("#ffffff") else color("#111111")
                    canvas.drawRect(x + 9 + i * 5, y + 4 + j * 5, x + 14 + i * 5, y + 9 + j * 5, fill)
                }
            } else {
                val up = active
                val fy = if (up) y + 4 else y + 15
                val wave = if (up) sin(g.nowMs / 180.0).toFloat() * 1.5f else 0f
                fill.color = if (up) color("#3fb950") else color("#b7bcc7")
                val flag = android.graphics.Path()
                flag.moveTo(x + 9, fy); flag.lineTo(x + 24, fy + 6 + wave); flag.lineTo(x + 9, fy + 12); flag.close()
                canvas.drawPath(flag, fill)
            }
        }
        Tiles.BRWLER -> drawBrwler(canvas, x + 2, y + T - 26, 1, 0f, false)
        Tiles.ARCHER -> drawArcher(canvas, x + 4, y + T - 32, 1, 0f, 0f, false, 0f, false)
    }
}

fun Draw.drawWorld(canvas: Canvas, g: Game, showMarkers: Boolean) {
    val lv = g.level ?: return
    fill.color = color("#8fd3ff")
    canvas.drawRect(0f, 0f, W, H, fill)
    val rx = g.camX.roundToInt().toFloat(); val ry = g.camY.roundToInt().toFloat()
    val c0 = max(0, floor(rx / Tiles.T).toInt()); val c1 = min(lv.cols - 1, floor((rx + W) / Tiles.T).toInt())
    val r0 = max(0, floor(ry / Tiles.T).toInt()); val r1 = min(lv.rows - 1, floor((ry + H) / Tiles.T).toInt())
    canvas.save()
    canvas.translate(-rx, -ry)
    for (r in r0..r1) for (c in c0..c1) {
        val code = lv.tiles[r * lv.cols + c].toInt() and 0xFF
        if (code == 0 || code == Tiles.WATER || ((code == Tiles.BRWLER || code == Tiles.ARCHER) && !showMarkers)) continue
        val tileOpacity = lv.tileProps[r * lv.cols + c]?.opacity?.toFloat() ?: 1f
        val playing = g.screen == "play" || g.screen == "win"
        val cp = g.checkpoint
        canvas.save()
        canvas.saveLayerAlpha(c * Tiles.T.toFloat(), r * Tiles.T.toFloat(), (c + 1) * Tiles.T.toFloat(), (r + 1) * Tiles.T.toFloat(), (tileOpacity * 255).toInt())
        drawTileArt(canvas, g, code, c * Tiles.T.toFloat(), r * Tiles.T.toFloat(), tileHash(c, r) and 0x7FFFFFFF,
            grassTop = !lv.isSolidTile(lv.code(c, r - 1)),
            active = playing && cp != null && cp.first == c && cp.second == r)
        canvas.restore()
    }
    for (t in lv.texts) {
        if ((t.c + t.w) * Tiles.T < rx || t.c * Tiles.T > rx + W || (t.r + t.h) * Tiles.T < ry || t.r * Tiles.T > ry + H) continue
        drawTextBlock(canvas, g, t, g.screen == "editor" && g.typing && t === g.selText)
    }
    canvas.restore()
}

fun Draw.drawTextBlock(canvas: Canvas, g: Game, t: TextBlock, caret: Boolean) {
    val x = t.c * Tiles.T.toFloat(); val y = t.r * Tiles.T.toFloat()
    val w = t.w * Tiles.T.toFloat(); val h = t.h * Tiles.T.toFloat()
    canvas.save()
    fill.alpha = (t.opacity * 255).toInt().coerceIn(0, 255)
    val bgc: String? = t.bg
    if (bgc != null) {
        fill.color = color(bgc)
        canvas.drawRect(x, y, x + w, y + h, fill)
        strokeP.strokeWidth = 2f; strokeP.color = (0x80 shl 24)
        canvas.drawRect(x + 1, y + 1, x + w - 1, y + h - 1, strokeP)
    }
    canvas.clipRect(x, y, x + w, y + h)
    textP.textSize = t.size.toFloat()
    textP.typeface = font(t.font)
    textP.textAlign = when (t.align) { "left" -> Paint2.left; "right" -> Paint2.right; else -> Paint2.center }
    val pad = 6f; val lh = t.size * 1.3f
    val caretSuffix = if (caret && (g.nowMs / 500) % 2 == 0L) "|" else ""
    val lines = wrapTextLines(t.text + caretSuffix, w - pad * 2, t.size.toFloat(), t.font)
    var ty = y + max(pad, (h - lines.size * lh) / 2) + lh / 2
    val tx = when (t.align) { "left" -> x + pad; "right" -> x + w - pad; else -> x + w / 2 }
    for (line in lines) {
        if (t.outline) {
            strokeP.strokeWidth = max(2f, t.size / 5f)
            strokeP.color = android.graphics.Color.BLACK
            canvas.drawText(line, tx, ty, strokeP)
        }
        fill.color = color(t.color)
        canvas.drawText(line, tx, ty, textP)
        ty += lh
    }
    fill.alpha = 255
    canvas.restore()
}

private object Paint2 {
    val left = android.graphics.Paint.Align.LEFT
    val right = android.graphics.Paint.Align.RIGHT
    val center = android.graphics.Paint.Align.CENTER
}

fun Draw.wrapTextLines(str: String, maxW: Float, size: Float, fontType: String): List<String> {
    val out = mutableListOf<String>()
    textP.textSize = size
    textP.typeface = font(fontType)
    for (para in str.split("\n")) {
        var line = ""
        for (word in para.split(" ")) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (line.isEmpty() || textP.measureText(test) <= maxW) line = test
            else { out.add(line); line = word }
        }
        out.add(line)
    }
    return out
}

// Water is drawn after the characters so you can see them through it
fun Draw.drawWater(canvas: Canvas, g: Game) {
    val lv = g.level ?: return
    val rx = g.camX.roundToInt().toFloat(); val ry = g.camY.roundToInt().toFloat()
    val c0 = max(0, floor(rx / Tiles.T).toInt()); val c1 = min(lv.cols - 1, floor((rx + W) / Tiles.T).toInt())
    val r0 = max(0, floor(ry / Tiles.T).toInt()); val r1 = min(lv.rows - 1, floor((ry + H) / Tiles.T).toInt())
    val time = g.nowMs / 1000f
    canvas.save()
    canvas.translate(-rx, -ry)
    for (r in r0..r1) for (c in c0..c1) {
        if (lv.code(c, r) == Tiles.WATER) drawWaterTile(canvas, c * Tiles.T.toFloat(), r * Tiles.T.toFloat(), lv.code(c, r - 1) != Tiles.WATER, time)
    }
    canvas.restore()
}

val TUTORIAL_HINTS = listOf(
    Triple(150f, 235f, listOf("Move: Arrow keys or A / D", "Jump: W, Up or Space")),
    Triple(285f, 330f, listOf("Spikes send you back", "Jump over them!")),
    Triple(465f, 330f, listOf("Checkpoint flag:", "you restart from here")),
    Triple(700f, 250f, listOf("Hold a direction", "for a few seconds to sprint")),
    Triple(860f, 330f, listOf("Reach the flag", "to finish")),
)

fun Draw.drawTutorialHints(canvas: Canvas, g: Game) {
    canvas.save()
    canvas.translate(-g.camX.roundToInt().toFloat(), -g.camY.roundToInt().toFloat())
    for ((cx, cy, lines) in TUTORIAL_HINTS) {
        var wMax = 0f
        for (l in lines) wMax = max(wMax, measure(l, 14f))
        val w = wMax + 24; val h = lines.size * 20 + 14
        fill.color = (0xE0 shl 24) or 0xFFFFFF
        canvas.drawRect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, fill)
        strokeP.strokeWidth = 2f; strokeP.color = android.graphics.Color.BLACK
        canvas.drawRect(cx - w / 2 + 1, cy - h / 2 + 1, cx + w / 2 - 1, cy + h / 2 - 1, strokeP)
        lines.forEachIndexed { i, l -> text(canvas, l, cx, cy - h / 2 + 17 + i * 20, 14f, color("#1b2233")) }
    }
    canvas.restore()
}

fun Draw.drawScene(canvas: Canvas, g: Game) {
    drawWorld(canvas, g, false)
    if (g.level === g.tutorialLevel) drawTutorialHints(canvas, g)
    val rx = g.camX.roundToInt().toFloat(); val ry = g.camY.roundToInt().toFloat()
    for (e in g.enemies) {
        if (e.kind == "archer") drawArcher(canvas, e.x - rx, e.y - ry, e.dir, e.t, e.aim, e.dead, e.tilt, abs(e.walk) > 1)
        else drawBrwler(canvas, e.x - rx, e.y - ry, e.dir, e.t, e.dead)
    }
    val p = g.player
    if (p != null && !(p.invuln > 0 && (p.invuln * 10).toInt() % 2 == 0)) {
        drawChar(canvas, g, p.x - rx, p.y - ry, 1f, p.face, abs(p.vx), !p.onGround, p.phase, p.t)
    }
    canvas.save()
    canvas.translate(-rx, -ry)
    for (a in g.arrows) drawArrow(canvas, a)
    canvas.restore()
    drawWater(canvas, g)
}
