package com.rushtale.game

import android.graphics.Canvas
import android.graphics.DashPathEffect
import kotlin.math.*

// Menus, buttons, panels, HUD and editor chrome.

fun Draw.drawButton(canvas: Canvas, g: Game, b: Bt) {
    if (b.paletteToggle) return drawGrassPaletteButton(canvas, g, b)
    if (b.gear) return drawGearButton(canvas, b)
    if (b.screwdriver) return drawScrewdriverButton(canvas, b)
    if (b.slider != null) return drawPropertySlider(canvas, g, b)
    if (b.sw) return drawPropertySwitch(canvas, g, b)
    if (b.swatch) return drawSwatch(canvas, g, b)
    if (b.chip != null) {
        fill.color = if (b.chip!!.isEmpty()) color("#ffffff") else color(b.chip)
        canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, fill)
        if (b.chip!!.isEmpty()) {
            strokeP.strokeWidth = 2f; strokeP.color = color("#e02020")
            val line = android.graphics.Path()
            line.moveTo(b.x + 3, b.y + b.h - 3); line.lineTo(b.x + b.w - 3, b.y + 3)
            canvas.drawPath(line, strokeP)
        }
        strokeP.strokeWidth = if (b.active) 4f else 2f
        strokeP.color = if (b.active) color("#ffd23f") else android.graphics.Color.BLACK
        canvas.drawRect(b.x + 1, b.y + 1, b.x + b.w - 1, b.y + b.h - 1, strokeP)
        return
    }
    val hot = g.hovered === b
    fill.color = when {
        b.color != null -> if (hot) color("#a8f095") else color(b.color)
        b.primary || b.active -> if (hot) color("#ffe45c") else color("#ffd23f")
        else -> if (hot) color("#e3e8f3") else color("#cfd6e6")
    }
    canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, fill)
    strokeP.strokeWidth = 4f
    strokeP.color = android.graphics.Color.BLACK
    canvas.drawRect(b.x + 2, b.y + 2, b.x + b.w - 2, b.y + b.h - 2, strokeP)
    val lineW = max(2f, ((b.size) / 6f).roundToInt().toFloat())
    outlined(canvas, (b.label ?: "").uppercase(), b.x + b.w / 2, b.y + b.h / 2 + 2, b.size.toFloat(), color("#ffffff"), lineW)
}

fun Draw.drawGrassPaletteButton(canvas: Canvas, g: Game, b: Bt) {
    val hot = g.hovered === b
    fill.color = if (g.paletteOpen) color("#ffd23f") else if (hot) color("#e3e8f3") else color("#cfd6e6")
    canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, fill)
    val ix = b.x + 5; val iy = b.y + 5
    fill.color = color("#8b5a2b"); canvas.drawRect(ix, iy + 8, ix + 30, iy + 30, fill)
    fill.color = color("#3f9d35"); canvas.drawRect(ix, iy + 3, ix + 30, iy + 12, fill)
    fill.color = color("#70c94d"); canvas.drawRect(ix, iy + 3, ix + 30, iy + 6, fill)
    fill.color = color("#2d762b"); canvas.drawRect(ix, iy + 10, ix + 30, iy + 13, fill)
    strokeP.strokeWidth = 2f; strokeP.color = android.graphics.Color.BLACK
    canvas.drawRect(ix + 1, iy + 1, ix + 29, iy + 29, strokeP)
    fill.color = color("#1b2233")
    val tri = android.graphics.Path()
    tri.moveTo(b.x + 35, b.y + 17); tri.lineTo(b.x + 40, b.y + 17); tri.lineTo(b.x + 37.5f, b.y + 21); tri.close()
    canvas.drawPath(tri, fill)
    strokeP.strokeWidth = 3f; strokeP.color = android.graphics.Color.BLACK
    canvas.drawRect(b.x + 1, b.y + 1, b.x + b.w - 1, b.y + b.h - 1, strokeP)
}

fun Draw.drawScrewdriverButton(canvas: Canvas, b: Bt) {
    val hot = g3(b)
    val cx = b.x + b.w / 2; val cy = b.y + b.h / 2
    fill.color = if (b.active) color("#b9f28b") else if (hot) color("#d8f4c7") else color("#c8e9b5")
    canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, fill)
    strokeP.strokeWidth = 3f; strokeP.color = color("#173d20")
    canvas.drawRect(b.x + 2, b.y + 2, b.x + b.w - 2, b.y + b.h - 2, strokeP)
    canvas.save()
    canvas.translate(cx, cy); canvas.rotate(-45f)
    fill.color = color("#aeb9bd"); canvas.drawRect(-2f, -17f, 2f, 2f, fill)
    fill.color = color("#e7eef0"); canvas.drawRect(-1f, -16f, 0f, 0f, fill)
    fill.color = color("#66747a"); canvas.drawRect(-3f, -19f, 3f, -16f, fill)
    canvas.drawRect(-2f, 2f, 2f, 9f, fill)
    fill.color = color("#145b2b"); canvas.drawRect(-6f, 7f, 6f, 24f, fill)
    fill.color = color("#32a852"); canvas.drawRect(-5f, 8f, 5f, 22f, fill)
    fill.color = color("#75d66b"); canvas.drawRect(-3f, 9f, 0f, 19f, fill)
    fill.color = color("#1c7838"); canvas.drawRect(-5f, 20f, 5f, 23f, fill)
    fill.color = color("#0e4922"); canvas.drawRect(-6f, 7f, -4f, 24f, fill); canvas.drawRect(4f, 7f, 6f, 24f, fill)
    canvas.restore()
}

private fun g3(b: Bt) = false // hover highlight is only meaningful for the pointer mouse

fun Draw.drawGearButton(canvas: Canvas, b: Bt) {
    val cx = b.x + b.w / 2; val cy = b.y + b.h / 2
    fill.color = if (b.active) color("#ffd23f") else color("#cfd6e6")
    canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, fill)
    strokeP.strokeWidth = 4f; strokeP.color = android.graphics.Color.BLACK
    canvas.drawRect(b.x + 2, b.y + 2, b.x + b.w - 2, b.y + b.h - 2, strokeP)
    canvas.save()
    canvas.translate(cx, cy)
    fill.color = color("#1b2233")
    for (i in 0 until 8) {
        canvas.save(); canvas.rotate(i * 45f)
        canvas.drawRect(-3f, -15f, 3f, -8f, fill)
        canvas.restore()
    }
    canvas.drawCircle(0f, 0f, 11f, fill)
    fill.color = color("#cfd6e6")
    canvas.drawCircle(0f, 0f, 4f, fill)
    canvas.restore()
}

fun Draw.drawPropertySlider(canvas: Canvas, g: Game, b: Bt) {
    val S = g.selectedPropertySummary()
    val v = if (b.slider == "opacity") (if (S.opacity == "Mixed") 0.5 else S.opacity.removeSuffix("%").toIntOrNull()?.div(100.0) ?: 0.5)
    else (if (S.damage == "Mixed") 0.5 else (S.damage.toIntOrNull()?.div(9999.0) ?: 0.5))
    val cy = b.y + b.h / 2
    fill.color = color("#c8d4c3"); canvas.drawRect(b.x, cy - 3, b.x + b.w, cy + 3, fill)
    fill.color = color("#388b43"); canvas.drawRect(b.x, cy - 3, b.x + b.w * v.toFloat(), cy + 3, fill)
    strokeP.strokeWidth = 1.5f; strokeP.color = color("#244d2a")
    canvas.drawRect(b.x, cy - 3, b.x + b.w, cy + 3, strokeP)
    canvas.drawCircle(b.x + b.w * v.toFloat(), cy, 7f, fill)
    fill.color = color("#f4fff0"); canvas.drawCircle(b.x + b.w * v.toFloat(), cy, 7f, fill)
    strokeP.color = android.graphics.Color.BLACK
    canvas.drawCircle(b.x + b.w * v.toFloat(), cy, 7f, strokeP)
}

fun Draw.drawPropertySwitch(canvas: Canvas, g: Game, b: Bt) {
    fill.color = if (b.active) color("#328b45") else color("#9aa39a")
    canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, fill)
    strokeP.strokeWidth = 1f; strokeP.color = color("#294a2d")
    canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, strokeP)
    fill.color = color("#ffffff")
    canvas.drawCircle(if (b.active) b.x + b.w - 12 else b.x + 12, b.y + b.h / 2, 9f, fill)
    strokeP.color = android.graphics.Color.BLACK
    canvas.drawCircle(if (b.active) b.x + b.w - 12 else b.x + 12, b.y + b.h / 2, 9f, strokeP)
    text(canvas, if (b.active) "ON" else "OFF", b.x - 18, b.y + 17, 9f, color("#26382a"), BODY_FONT, "right")
}

fun Draw.drawSwatch(canvas: Canvas, g: Game, b: Bt) {
    val on = g.tool == b.tool
    val hot = g.hovered === b
    fill.color = if (on) color("#ffd23f") else if (hot) color("#e3e8f3") else color("#cfd6e6")
    canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, fill)
    val code = Game.toolCode(b.tool ?: "")
    val iconSize = 42f
    val ix = b.x + (b.w - iconSize) / 2; val iy = b.y + 4
    canvas.save()
    canvas.translate(ix + iconSize / 2, iy + iconSize / 2)
    val sc = iconSize / Tiles.T
    canvas.scale(sc, sc)
    canvas.translate(-Tiles.T / 2f, -Tiles.T / 2f)
    canvas.clipRect(0f, 0f, Tiles.T.toFloat(), Tiles.T.toFloat())
    if (code > 0) {
        if (code > Tiles.CAVE) { fill.color = color("#8fd3ff"); canvas.drawRect(0f, 0f, Tiles.T.toFloat(), Tiles.T.toFloat(), fill) }
        if (code == Tiles.WATER) drawWaterTile(canvas, 0f, 0f, true, 0f)
        else drawTileArt(canvas, g, code, 0f, 0f, 7, grassTop = true, active = false)
    } else if (b.tool == "text") {
        fill.color = color("#ffffff"); canvas.drawRect(0f, 0f, Tiles.T.toFloat(), Tiles.T.toFloat(), fill)
        fill.color = color("#1b2233")
        textP.textSize = 17f; textP.typeface = TypefaceProvider.bold
        canvas.drawText("Aa", Tiles.T / 2f, Tiles.T / 2f, textP)
        strokeP.strokeWidth = 1.5f; strokeP.color = color("#3b82f6")
        strokeP.pathEffect = DashPathEffect(floatArrayOf(3f, 2f), 0f)
        canvas.drawRect(2f, 2f, Tiles.T - 2f, Tiles.T - 2f, strokeP)
        strokeP.pathEffect = null
    } else if (b.tool == "erase") {
        fill.color = color("#f1f1f1"); canvas.drawRect(0f, 0f, Tiles.T.toFloat(), Tiles.T.toFloat(), fill)
        strokeP.strokeWidth = 3f; strokeP.color = color("#e02020")
        val x = android.graphics.Path()
        x.moveTo(7f, 7f); x.lineTo(23f, 23f); x.moveTo(23f, 7f); x.lineTo(7f, 23f)
        canvas.drawPath(x, strokeP)
    } else {
        fill.color = color("#8fd3ff"); canvas.drawRect(0f, 0f, Tiles.T.toFloat(), Tiles.T.toFloat(), fill)
        canvas.save()
        canvas.translate((Tiles.T - 13) / 2f, 1f)
        canvas.scale(0.65f, 0.65f)
        drawBaller(canvas, g.ballerStyle, 0f, 0f, 1f, 1, 0f, false, 0f, 0f)
        canvas.restore()
    }
    canvas.restore()
    val label = Game.PALETTE.first { it.first == b.tool }.second
    textP.textSize = 11f; textP.typeface = font(BODY_FONT)
    textP.textAlign = android.graphics.Paint.Align.CENTER
    fill.color = color("#1b2233")
    canvas.save(); canvas.clipRect(b.x, b.y + b.h - 20, b.x + b.w, b.y + b.h)
    canvas.drawText(label, b.x + b.w / 2, b.y + b.h - 11f, textP)
    canvas.restore()
    strokeP.strokeWidth = if (on) 4f else 2f
    strokeP.color = android.graphics.Color.BLACK
    canvas.drawRect(b.x + 1, b.y + 1, b.x + b.w - 1, b.y + b.h - 1, strokeP)
}

object TypefaceProvider {
    var bold: android.graphics.Typeface = android.graphics.Typeface.DEFAULT_BOLD
}

fun Draw.drawMenu(canvas: Canvas, g: Game) {
    fill.color = color("#ffffff")
    canvas.drawRect(0f, 0f, W, H, fill)
    outlined(canvas, "RUSH TALE", W / 2f, 132f, 64f, color("#e02020"), 6f)
    for (b in g.buttons) if (!b.account) drawButton(canvas, g, b)
    val a = FirebaseApi.profile
    canvas.save()
    canvas.drawCircle(51f, 49f, 29f, fill.also { it.color = color("#eeeeee") })
    strokeP.strokeWidth = 4f; strokeP.color = color("#222222")
    canvas.drawCircle(51f, 49f, 29f, strokeP)
    canvas.clipRect(22f, 20f, 80f, 78f)
    val pfp = FirebaseApi.pfpBitmap
    if (a != null && pfp != null) {
        canvas.drawBitmap(pfp, null, android.graphics.RectF(22f, 20f, 80f, 78f), null)
    } else {
        fill.color = color("#555555")
        canvas.drawCircle(51f, 39f, 10f, fill)
        canvas.drawArc(android.graphics.RectF(33f, 48f, 69f, 84f), 180f, 180f, true, fill)
    }
    canvas.restore()
    textP.textAlign = android.graphics.Paint.Align.LEFT
    fill.color = color("#222222")
    textP.textSize = 11f; textP.typeface = font(BODY_FONT)
    canvas.drawText(a?.username ?: "Account", 88f, 53f, textP)
    textP.textAlign = android.graphics.Paint.Align.CENTER
}

fun Draw.drawZones(canvas: Canvas, g: Game) {
    fill.color = color("#ffffff")
    canvas.drawRect(0f, 0f, W, H, fill)
    outlined(canvas, "SELECT ZONE", W / 2f, 120f, 36f, color("#e02020"), 6f)
    for (b in g.buttons) drawButton(canvas, g, b)
}

fun Draw.drawLevels(canvas: Canvas, g: Game) {
    fill.color = color("#ffffff")
    canvas.drawRect(0f, 0f, W, H, fill)
    outlined(canvas, g.selectedZone.uppercase() + " LEVELS", W / 2f, 120f, 34f, color(if (g.selectedZone == "Plains") "#58b947" else "#e02020"), 6f)
    for (b in g.buttons) drawButton(canvas, g, b)
}

fun Draw.drawBonus(canvas: Canvas, g: Game) {
    fill.color = color("#ffffff")
    canvas.drawRect(0f, 0f, W, H, fill)
    outlined(canvas, "BONUS LEVELS", W / 2f, 120f, 36f, color("#a66ad6"), 6f)
    for (b in g.buttons) drawButton(canvas, g, b)
}

fun Draw.drawSelect(canvas: Canvas, g: Game) {
    fill.color = color("#ffffff")
    canvas.drawRect(0f, 0f, W, H, fill)
    outlined(canvas, "CUSTOMIZE CHARACTER", W / 2f, 60f, 30f, color("#e02020"), 6f)
    text(canvas, "BALLER", 250f, 132f, 19f, color("#202020"), PIXEL_FONT)
    drawBallerFront(canvas, g.ballerStyle, 250f, 205f, 1.28f)
    text(canvas, "PREVIEW", 250f, 390f, 13f, color("#555555"))
    fill.color = color("#f4f4f4")
    canvas.drawRect(465f, 112f, 930f, 502f, fill)
    strokeP.strokeWidth = 2f; strokeP.color = color("#222222")
    canvas.drawRect(465f, 112f, 930f, 502f, strokeP)
    text(canvas, "CUSTOMIZE COLOURS", 697f, 140f, 14f, color("#222222"), PIXEL_FONT)
    val labels = listOf("SHIRT" to 184, "LEFT ARM" to 227, "RIGHT ARM" to 270, "HEAD" to 313, "LEFT LEG" to 356, "RIGHT LEG" to 399)
    for ((label, y) in labels) text(canvas, label, 490f, y.toFloat(), 10f, color("#222222"), PIXEL_FONT, "left")
    text(canvas, "FACE", 490f, 468f, 10f, color("#222222"), PIXEL_FONT, "left")
    if (!g.ballerCoolFaceUnlocked) text(canvas, "UNLOCK: GET ONE OF YOUR LEVELS VERIFIED", 790f, 493f, 7f, color("#7a3b16"), PIXEL_FONT)
    for (b in g.buttons) drawButton(canvas, g, b)
}

fun Draw.drawHud(canvas: Canvas, g: Game) {
    val p = g.player ?: return
    val lv = g.level ?: return
    val x = 20f; val y = 40f; val w = 180f; val h = 16f; val bx = x + 34
    outlined(canvas, "HP", x + 12, y + h / 2 + 1, 12f, color("#ffffff"), 3f)
    fill.color = android.graphics.Color.BLACK
    canvas.drawRect(bx - 3, y - 3, bx + w + 3, y + h + 3, fill)
    fill.color = color("#5a1414")
    canvas.drawRect(bx, y, bx + w, y + h, fill)
    val frac = max(0f, p.hp / p.maxHp)
    fill.color = color(if (frac > 0.5f) "#3fb950" else if (frac > 0.25f) "#f2c230" else "#e02020")
    canvas.drawRect(bx, y, bx + w * frac, y + h, fill)
    fill.color = (0x47 shl 24) or 0xFFFFFF
    canvas.drawRect(bx, y, bx + w * frac, y + 4, fill)
    outlined(canvas, max(0f, p.hp).roundToInt().toString(), bx + w / 2, y + h / 2 + 1, 10f, color("#ffffff"), 3f)
    val underwater = g.tileCode(((p.x + p.w / 2) / Tiles.T).toInt(), ((p.y + p.h * 0.6f) / Tiles.T).toInt()) == Tiles.WATER
    if (lv.drownable && underwater) {
        val count = 10; val startX = W - 20 - count * 19; val air = p.air.coerceIn(0f, 10f)
        outlined(canvas, "AIR", startX - 28, y + 8, 11f, color("#ffffff"), 3f)
        for (i in 0 until count) {
            val cx = startX + i * 19 + 7; val cy = y + 8
            val full = air >= i + 1; val partial = air > i && air < i + 1
            fill.color = if (full || partial) color("#5edbff") else (0xB8 shl 24) or 0x0C2337
            strokeP.strokeWidth = 1.8f; strokeP.color = color("#e8f8ff")
            val bubble = android.graphics.Path()
            bubble.moveTo(cx, cy + 7)
            bubble.cubicTo(cx - 1, cy + 4, cx - 6, cy + 1, cx - 5, cy - 3)
            bubble.cubicTo(cx - 4, cy - 9, cx + 4, cy - 9, cx + 5, cy - 3)
            bubble.cubicTo(cx + 6, cy + 1, cx + 1, cy + 4, cx, cy + 7)
            bubble.close()
            canvas.drawPath(bubble, fill)
            canvas.drawPath(bubble, strokeP)
            if (partial) {
                fill.alpha = ((air - i) * 255).toInt()
                fill.color = color("#173b54")
                canvas.drawPath(bubble, fill)
                fill.alpha = 255
            }
        }
    }
}

fun Draw.drawPlay(canvas: Canvas, g: Game) {
    drawScene(canvas, g)
    if (g.flash > 0) {
        fill.alpha = (min(0.5, g.flash * 1.5) * 255).toInt()
        fill.color = color("#e02020")
        canvas.drawRect(0f, 0f, W, H, fill)
        fill.alpha = 255
    }
    val backText = if (g.returnTo == "editor") "Back: back to editor" else if (g.returnTo == "levels") "Back: levels" else "Back: menu"
    text(canvas, backText, 20f, 24f, 14f, color("#1b2233"), BODY_FONT, "left")
    drawHud(canvas, g)
    drawTouchControls(canvas, g)
}

// On-screen controls for touch play (drawn translucent so they don't spoil the look)
fun Draw.drawTouchControls(canvas: Canvas, g: Game) {
    if (g.screen != "play") return
    fill.alpha = 70
    fill.color = android.graphics.Color.WHITE
    strokeP.strokeWidth = 2f; strokeP.color = (0x60 shl 24)
    canvas.drawCircle(90f, H - 90f, 62f, fill); canvas.drawCircle(90f, H - 90f, 62f, strokeP)
    canvas.drawCircle(230f, H - 90f, 62f, fill); canvas.drawCircle(230f, H - 90f, 62f, strokeP)
    canvas.drawCircle(W - 90f, H - 90f, 70f, fill); canvas.drawCircle(W - 90f, H - 90f, 70f, strokeP)
    fill.alpha = 255
    fill.color = (0x90 shl 24) or 0x222222
    val tri = android.graphics.Path()
    tri.moveTo(70f, H - 120f); tri.lineTo(70f, H - 60f); tri.lineTo(40f, H - 90f); tri.close()
    canvas.drawPath(tri, fill)
    val tri2 = android.graphics.Path()
    tri2.moveTo(250f, H - 120f); tri2.lineTo(250f, H - 60f); tri2.lineTo(280f, H - 90f); tri2.close()
    canvas.drawPath(tri2, fill)
    textP.textSize = 26f; textP.typeface = font(PIXEL_FONT)
    fill.color = (0x90 shl 24) or 0x222222
    canvas.drawText("JUMP", W - 90f, H - 80f, textP)
}

fun Draw.drawWin(canvas: Canvas, g: Game) {
    drawScene(canvas, g)
    fill.color = (0xD9 shl 24) or 0xFFFFFF
    canvas.drawRect(0f, 0f, W, H, fill)
    outlined(canvas, if (g.level === g.tutorialLevel) "TUTORIAL DONE!" else "LEVEL COMPLETE!", W / 2f, 150f, 44f, color("#e02020"), 6f)
    outlined(canvas, "TIME " + String.format("%.1f", g.winTime) + "S", W / 2f, 220f, 24f, color("#ffffff"), 5f)
    for (b in g.buttons) drawButton(canvas, g, b)
}
