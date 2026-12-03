package com.rushtale.game

import android.graphics.Canvas
import android.graphics.DashPathEffect
import kotlin.math.*

// Editor chrome: grid, spawn marker, panels, toolbar, hint text, and the top-level draw().

fun Draw.drawSettingsPanel(canvas: Canvas, g: Game) {
    val P = Game.SETTINGS_PANEL
    val lv = g.level ?: return
    fill.color = color("#ffffff")
    canvas.drawRect(P.x, P.y, P.x + P.w, P.y + P.h, fill)
    strokeP.strokeWidth = 5f; strokeP.color = android.graphics.Color.BLACK
    canvas.drawRect(P.x + 2, P.y + 2, P.x + P.w - 2, P.y + P.h - 2, strokeP)
    outlined(canvas, "LEVEL SETTINGS", W / 2, P.y + 38, 22f, color("#e02020"), 4f)
    text(canvas, "Water causes drowning", W / 2, P.y + 76, 20f, color("#1b2233"))
    text(canvas, if (lv.drownable) "ON: air bubbles run out, then you take damage" else "OFF: you can stay underwater safely", W / 2, P.y + 166, 14f, color("#1b2233"))
    text(canvas, "Enemies to defeat before finish flag", W / 2, P.y + 216, 18f, color("#1b2233"))
    text(canvas, lv.killsRequired.toString(), W / 2, P.y + 258, 24f, color("#1b2233"))
}

fun Draw.drawPropertiesPanel(canvas: Canvas, g: Game) {
    val P = Game.PROPERTIES_PANEL
    val S = g.selectedPropertySummary()
    fill.color = color("#f4f8ed")
    canvas.drawRect(P.x, P.y, P.x + P.w, P.y + P.h, fill)
    strokeP.strokeWidth = 2f; strokeP.color = color("#245b2e")
    canvas.drawRect(P.x + 1, P.y + 1, P.x + P.w - 1, P.y + P.h - 1, strokeP)
    fill.color = color("#2e8b45")
    canvas.drawRect(P.x + 2, P.y + 2, P.x + P.w - 2, P.y + 34, fill)
    outlined(canvas, "PROPERTIES", P.x + P.w / 2, P.y + 24, 12f, color("#ffffff"), 2f)
    text(canvas, "Click or drag over tiles to select", P.x + P.w / 2, P.y + 52, 9f, color("#344238"))
    text(canvas, "${S.ids.size} selected  ·  ${S.blocks.size} blocks  ·  ${S.foes.size} enemies", P.x + P.w / 2, P.y + 69, 9f, color("#344238"))
    strokeP.color = color("#c7d2c1")
    val line = android.graphics.Path()
    line.moveTo(P.x + 12, P.y + 82); line.lineTo(P.x + P.w - 12, P.y + 82)
    canvas.drawPath(line, strokeP)
    text(canvas, "TRANSPARENCY", P.x + 14, P.y + 105, 10f, color("#245b2e"), BODY_FONT, "left")
    text(canvas, S.opacity, P.x + P.w - 14, P.y + 105, 10f, color("#1b2233"), BODY_FONT, "right")
    text(canvas, "BLOCK COLLISION", P.x + 14, P.y + 179, 10f, color("#245b2e"), BODY_FONT, "left")
    text(canvas, "ENEMY DAMAGE", P.x + 14, P.y + 224, 10f, color("#245b2e"), BODY_FONT, "left")
    text(canvas, S.damage, P.x + P.w - 14, P.y + 224, 10f, color("#1b2233"), BODY_FONT, "right")
    text(canvas, "0", P.x + 22, P.y + 276, 8f, color("#586070"), BODY_FONT, "left")
    text(canvas, "9999", P.x + P.w - 22, P.y + 276, 8f, color("#586070"), BODY_FONT, "right")
    text(canvas, "Damage dealt by selected enemies", P.x + P.w / 2, P.y + 294, 8f, color("#586070"))
}

fun Draw.drawSizePanel(canvas: Canvas, g: Game) {
    val lv = g.level ?: return
    fill.color = color("#ffffff")
    canvas.drawRect(Game.PANEL_X, Game.PANEL_Y, Game.PANEL_X + 500f, Game.PANEL_Y + 396f, fill)
    strokeP.strokeWidth = 5f; strokeP.color = android.graphics.Color.BLACK
    canvas.drawRect(Game.PANEL_X + 2.5f, Game.PANEL_Y + 2.5f, Game.PANEL_X + 497.5f, Game.PANEL_Y + 393.5f, strokeP)
    outlined(canvas, "LEVEL SIZE", W / 2, Game.PANEL_Y + 34, 22f, color("#e02020"), 4f)
    text(canvas, "${lv.cols} wide x ${lv.rows} tall (tiles)", W / 2, Game.PANEL_Y + 62, 18f, color("#1b2233"))
    text(canvas, "Change by", Game.PANEL_X + 36, 196f, 16f, color("#1b2233"), BODY_FONT, "left")
    listOf("Left", "Right", "Top", "Bottom").forEachIndexed { i, name ->
        text(canvas, name, Game.PANEL_X + 36, (252 + i * 52).toFloat(), 20f, color("#1b2233"), BODY_FONT, "left")
    }
}

fun Draw.drawTextPanel(canvas: Canvas, g: Game) {
    val P = Game.TEXT_PANEL; val t = g.selText ?: return
    fill.color = color("#ffffff")
    canvas.drawRect(P.x, P.y, P.x + P.w, P.y + P.h, fill)
    strokeP.strokeWidth = 4f; strokeP.color = android.graphics.Color.BLACK
    canvas.drawRect(P.x + 2, P.y + 2, P.x + P.w - 2, P.y + P.h - 2, strokeP)
    outlined(canvas, "TEXT BLOCK", P.x + P.w / 2, P.y + 20, 12f, color("#e02020"), 3f)
    val labels = listOf("Text", "Font", "Size", "Width", "Height", "Opacity", "Solid", "Outline", "Align", "Color", "Box")
    labels.forEachIndexed { i, v -> text(canvas, v, P.x + 14, g.textRowY(i) + 13, 13f, color("#1b2233"), BODY_FONT, "left") }
    val mid = P.x + 130 + 86
    val fontName = Game.FONTS.firstOrNull { it == t.font } ?: "sans"
    text(canvas, fontName.replaceFirstChar { it.uppercase() }, mid, g.textRowY(1) + 13, 14f, color("#1b2233"))
    text(canvas, "${t.size} px", mid, g.textRowY(2) + 13, 14f, color("#1b2233"))
    text(canvas, "${t.w} tiles", mid, g.textRowY(3) + 13, 14f, color("#1b2233"))
    text(canvas, "${t.h} tiles", mid, g.textRowY(4) + 13, 14f, color("#1b2233"))
    text(canvas, "${(t.opacity * 100).roundToInt()}%", mid, g.textRowY(5) + 13, 14f, color("#1b2233"))
}

fun Draw.drawEditor(canvas: Canvas, g: Game) {
    val lv = g.level ?: return
    drawWorld(canvas, g, true)
    drawWater(canvas, g)

    val rx = g.camX.roundToInt().toFloat(); val ry = g.camY.roundToInt().toFloat()
    strokeP.strokeWidth = 1f; strokeP.color = (0x1F shl 24)
    var x = -(((rx % Tiles.T) + Tiles.T) % Tiles.T)
    while (x <= W) {
        canvas.drawLine(x + 0.5f, Tiles.BAR.toFloat(), x + 0.5f, H, strokeP)
        x += Tiles.T
    }
    var y = -(((ry % Tiles.T) + Tiles.T) % Tiles.T)
    while (y <= H) {
        canvas.drawLine(0f, y + 0.5f, W, y + 0.5f, strokeP)
        y += Tiles.T
    }
    strokeP.strokeWidth = 3f; strokeP.color = android.graphics.Color.BLACK
    canvas.drawRect(-rx, -ry, -rx + lv.cols * Tiles.T, -ry + lv.rows * Tiles.T, strokeP)

    val sx = lv.spawnC * Tiles.T - rx; val sy = lv.spawnR * Tiles.T - ry
    canvas.save()
    canvas.saveLayerAlpha(sx - 4f, sy - 8f, sx + Tiles.T + 4f, sy + Tiles.T + 8f, 191)
    drawBaller(canvas, g.ballerStyle, sx + (Tiles.T - 20) / 2, sy + Tiles.T - 44, 1f, 1, 0f, false, 0f, 0f)
    canvas.restore()
    strokeP.strokeWidth = 2f; strokeP.color = color("#e02020")
    canvas.drawRect(sx + 1, sy + 1, sx + Tiles.T - 1, sy + Tiles.T - 1, strokeP)

    if (g.propertiesPanel) {
        strokeP.strokeWidth = 3f; strokeP.color = color("#ffe14a")
        for (idx in g.propertySelection) {
            val c = idx % lv.cols; val r = idx / lv.cols
            canvas.drawRect(c * Tiles.T - rx + 2, r * Tiles.T - ry + 2, (c + 1) * Tiles.T - rx - 2, (r + 1) * Tiles.T - ry - 2, strokeP)
        }
    }
    for (t in lv.texts) {
        val tx = t.c * Tiles.T - rx; val ty = t.r * Tiles.T - ry
        val tw = t.w * Tiles.T; val th = t.h * Tiles.T
        strokeP.pathEffect = if (t.solid) null else DashPathEffect(floatArrayOf(6f, 4f), 0f)
        strokeP.color = if (t === g.selText) color("#ffd23f") else (0xE6 shl 24) or 0x3B82F6
        strokeP.strokeWidth = if (t === g.selText) 3f else 2f
        canvas.drawRect(tx + 1, ty + 1, tx + tw - 1, ty + th - 1, strokeP)
        strokeP.pathEffect = null
    }
    val m = g.mouse
    if (m != null && m.y >= Tiles.BAR && g.hovered == null && !g.sizePanel && !g.settingsPanel && !g.propertiesPanel && !(g.selText != null && m.x >= Game.TEXT_PANEL.x && m.x <= Game.TEXT_PANEL.x + Game.TEXT_PANEL.w && m.y >= Game.TEXT_PANEL.y && m.y <= Game.TEXT_PANEL.y + Game.TEXT_PANEL.h)) {
        val (c, r) = g.cellAt(m)
        strokeP.strokeWidth = 2f; strokeP.color = android.graphics.Color.BLACK
        canvas.drawRect(c * Tiles.T - rx + 1, r * Tiles.T - ry + 1, (c + 1) * Tiles.T - rx - 1, (r + 1) * Tiles.T - ry - 1, strokeP)
    }

    fill.color = color("#ffffff")
    canvas.drawRect(0f, 0f, W, Tiles.BAR.toFloat(), fill)
    fill.color = android.graphics.Color.BLACK
    canvas.drawRect(0f, Tiles.BAR - 3f, W, Tiles.BAR.toFloat(), fill)
    if (g.paletteOpen && !g.settingsPanel && !g.sizePanel && !g.propertiesPanel) {
        fill.color = (0xFA shl 24) or 0xFFFFFF
        canvas.drawRect(Game.PICKER.x, Game.PICKER.y, Game.PICKER.x + g.pickerW, Game.PICKER.y + g.pickerH, fill)
        strokeP.strokeWidth = 3f; strokeP.color = android.graphics.Color.BLACK
        canvas.drawRect(Game.PICKER.x + 1f, Game.PICKER.y + 1f, Game.PICKER.x + g.pickerW - 1f, Game.PICKER.y + g.pickerH - 1f, strokeP)
    }
    when {
        g.settingsPanel -> drawSettingsPanel(canvas, g)
        g.propertiesPanel -> drawPropertiesPanel(canvas, g)
        g.sizePanel -> drawSizePanel(canvas, g)
        g.selText != null -> drawTextPanel(canvas, g)
    }
    for (b in g.buttons) drawButton(canvas, g, b)
    val over = g.hovered?.swatch == true
    val name = Game.PALETTE.first { it.first == (if (over) g.hovered!!.tool else g.tool) }.second
    if (!g.paletteOpen && !g.sizePanel && g.selText == null && !g.settingsPanel && !g.propertiesPanel) {
        val hint = if (g.tool == "text") "Text: tap empty space to add; tap a block to select; drag to move."
        else (if (over) "Pick: " else "Brush: ") + name + ". Tap paints, erase tool removes. Two-finger drag scrolls."
        text(canvas, hint, 12f, Tiles.BAR + 20f, 13f, color("#1b2233"), BODY_FONT, "left")
    }
}

fun Draw.drawAll(canvas: Canvas, g: Game) {
    when (g.screen) {
        "menu" -> drawMenu(canvas, g)
        "zones" -> drawZones(canvas, g)
        "levels" -> drawLevels(canvas, g)
        "bonus" -> drawBonus(canvas, g)
        "select" -> drawSelect(canvas, g)
        "editor" -> drawEditor(canvas, g)
        "win" -> drawWin(canvas, g)
        else -> drawPlay(canvas, g)
    }
    if (g.nowMs < g.noticeUntil) outlined(canvas, g.noticeText, W / 2, H - 36, 16f, color("#ffffff"), 4f)
}
