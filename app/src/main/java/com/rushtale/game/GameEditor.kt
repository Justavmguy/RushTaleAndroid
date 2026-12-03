package com.rushtale.game

import kotlin.math.*

// Editor: toolbar, panels, size panel, settings panel, properties panel and text blocks.

fun Game.focusEditor() {
    val lv = level ?: return
    camX = clampCamX(lv.spawnC * Tiles.T - W / 3)
    camY = clampCamY(lv.spawnR * Tiles.T - H * 0.6f, true)
}

fun Game.paintAt(p: P, erase: Boolean) {
    val lv = level ?: return
    val (c, r) = cellAt(p)
    if (c < 0 || c >= lv.cols || r < 0 || r >= lv.rows) return
    val code = if (erase) 0 else toolCode(tool)
    if (code < 0) return
    val index = r * lv.cols + c
    val previousCode = lv.tiles[index].toInt() and 0xFF
    if (previousCode != code) lv.tileProps.remove(index)
    lv.tiles[index] = code.toByte()
}

fun Game.stopPaint() {
    if (painting != 0) { painting = 0; saveLevel() }
}

fun Game.resizeLevel(side: String, n: Int) {
    val lv = level ?: return
    val addL = if (side == "left") n else 0; val addT = if (side == "top") n else 0
    val cols = lv.cols + (if (side == "left" || side == "right") n else 0)
    val rows = lv.rows + (if (side == "top" || side == "bottom") n else 0)
    if (cols < Tiles.MIN_COLS || rows < Tiles.MIN_ROWS) { notify("Smallest size is ${Tiles.MIN_COLS} x ${Tiles.MIN_ROWS}"); return }
    if (cols > Tiles.MAX_COLS || rows > Tiles.MAX_ROWS) { notify("Biggest size is ${Tiles.MAX_COLS} x ${Tiles.MAX_ROWS}"); return }
    val tiles = ByteArray(cols * rows)
    for (r in 0 until rows) {
        val sr = r - addT
        if (sr < 0 || sr >= lv.rows) continue
        for (c in 0 until cols) {
            val sc = c - addL
            if (sc >= 0 && sc < lv.cols) tiles[r * cols + c] = lv.tiles[sr * lv.cols + sc]
        }
    }
    val spawnC = max(0, min(cols - 1, lv.spawnC + addL))
    val spawnR = max(0, min(rows - 1, lv.spawnR + addT))
    val texts = mutableListOf<TextBlock>()
    for (t in lv.texts) {
        var tc = t.c + addL; var tr = t.r + addT; var tw = t.w; var th = t.h
        if (tc < 0) { tw += tc; tc = 0 }
        if (tr < 0) { th += tr; tr = 0 }
        tw = min(tw, cols - tc); th = min(th, rows - tr)
        if (tw > 0 && th > 0) { t.c = tc; t.r = tr; t.w = tw; t.h = th; texts.add(t) }
    }
    if (selText != null && texts.none { it === selText }) { selText = null; typing = false }
    val nl = LevelData(cols, rows, tiles, spawnC, spawnR, texts, lv.tileProps, lv.drownable, lv.killsRequired)
    nl.buildTextSolid()
    editorLevel = nl; level = nl
    camX = clampCamX(camX + addL * Tiles.T)
    camY = clampCamY(camY + addT * Tiles.T, true)
    saveLevel()
    notify("Level is now $cols x $rows tiles")
}

fun Game.togglePropertyCell(p: P, drag: Boolean) {
    val lv = level ?: return
    val (c, r) = cellAt(p)
    if (c < 0 || c >= lv.cols || r < 0 || r >= lv.rows) return
    val idx = r * lv.cols + c
    if (drag) propertySelection.add(idx)
    else if (!propertySelection.add(idx)) propertySelection.remove(idx)
    buttons = editorButtons()
}

fun Game.selectedPropertyIndices(): List<Int> = propertySelection.filter { it >= 0 && it < (level?.tiles?.size ?: 0) }

fun Game.selectedBlockIndices(): List<Int> = selectedPropertyIndices().filter {
    (level?.tiles?.get(it)?.toInt() ?: 0) in listOf(Tiles.GRASS, Tiles.DIRT, Tiles.ROCK, Tiles.CAVE, Tiles.SAND, Tiles.WOOD, Tiles.LEAF, Tiles.SPIKE)
}

fun Game.selectedEnemyIndices(): List<Int> = selectedPropertyIndices().filter {
    (level?.tiles?.get(it)?.toInt() ?: 0) in listOf(Tiles.BRWLER, Tiles.ARCHER)
}

fun Game.setSelectedOpacity(value: Double) {
    val lv = level ?: return
    val ids = selectedBlockIndices()
    if (ids.isEmpty()) { notify("Select one or more blocks first."); return }
    for (i in ids) lv.tileProps.getOrPut(i) { TileProps() }.opacity = value.coerceIn(0.0, 1.0)
    saveLevel()
}

fun Game.setSelectedDamage(value: Int) {
    val lv = level ?: return
    val ids = selectedEnemyIndices()
    if (ids.isEmpty()) { notify("Select a Brwler or Archer first."); return }
    for (i in ids) lv.tileProps.getOrPut(i) { TileProps() }.damage = value.coerceIn(0, 9999)
    saveLevel()
}

fun Game.setSelectedCollision(value: Boolean) {
    val lv = level ?: return
    val ids = selectedBlockIndices()
    if (ids.isEmpty()) { notify("Select one or more blocks first."); return }
    for (i in ids) lv.tileProps.getOrPut(i) { TileProps() }.solid = value
    saveLevel(); buttons = editorButtons()
}

fun Game.propertySliderValue(b: Bt, p: P): Double {
    val t = ((p.x - b.x) / b.w).coerceIn(0f, 1f)
    return if (b.slider == "opacity") t.toDouble() else (t * 9999).roundToInt().toDouble()
}

fun Game.updatePropertySlider(p: P) {
    val b = activePropertySlider ?: return
    val v = propertySliderValue(b, p)
    if (b.slider == "opacity") setSelectedOpacity(v) else setSelectedDamage(v.roundToInt())
}

class PropSummary(val ids: List<Int> = emptyList(), val blocks: List<Int> = emptyList(), val foes: List<Int> = emptyList(), val opacity: String = "—", val collision: String = "—", val damage: String = "—")

fun Game.selectedPropertySummary(): PropSummary {
    val lv = level ?: return PropSummary()
    val ids = selectedPropertyIndices()
    val blocks = selectedBlockIndices(); val foes = selectedEnemyIndices()
    var opacity = "—"; var collision = "—"; var damage = "—"
    if (blocks.isNotEmpty()) {
        val vals = blocks.map { lv.tileProps[it]?.opacity ?: 1.0 }
        opacity = if (vals.all { it == vals[0] }) "${(vals[0] * 100).roundToInt()}%" else "Mixed"
        val cs = blocks.map { lv.tileProps[it]?.solid ?: true }
        collision = if (cs.all { it == cs[0] }) (if (cs[0]) "ON" else "OFF") else "Mixed"
    }
    if (foes.isNotEmpty()) {
        val vals = foes.map { lv.tileProps[it]?.damage ?: (if ((lv.tiles[it].toInt() and 0xFF) == Tiles.ARCHER) ARROW_DAMAGE else 100) }
        damage = if (vals.all { it == vals[0] }) vals[0].toString() else "Mixed"
    }
    return PropSummary(ids, blocks, foes, opacity, collision, damage)
}

fun Game.editorButtons(): List<Bt> {
    val list = mutableListOf<Bt>()
    list.add(Bt(10f, 6f, 44f, 40f, paletteToggle = true, action = { paletteOpen = !paletteOpen; buttons = editorButtons() }))
    var x = 66f
    val items: List<Pair<String, () -> Unit>> = listOf(
        "Test" to { sizePanel = false; paletteOpen = false; saveLevel(); startGame("editor") },
        "Size" to { sizePanel = !sizePanel; paletteOpen = false; buttons = editorButtons() },
        "Export" to { exportHook?.invoke() },
        "Import" to { importHook?.invoke() },
        "Menu" to { sizePanel = false; paletteOpen = false; saveLevel(); setScreen("menu") },
    )
    for ((label, action) in items) {
        val w = label.length * 12f + 24f
        list.add(Bt(x, 6f, w, 40f, label = label, size = 12, color = if (label == "Test") "#8ee07a" else null, active = label == "Size" && sizePanel, action = action))
        x += w + 8f
    }
    list.add(Bt(x, 6f, 42f, 40f, gear = true, active = settingsPanel, action = {
        settingsPanel = !settingsPanel; propertiesPanel = false; propertySelection.clear(); sizePanel = false; paletteOpen = false; selText = null; typing = false; buttons = editorButtons()
    }))
    x += 50f
    list.add(Bt(x, 6f, 48f, 40f, screwdriver = true, active = propertiesPanel, action = {
        propertiesPanel = !propertiesPanel; settingsPanel = false; sizePanel = false; paletteOpen = false; selText = null; typing = false; propertySelection.clear(); buttons = editorButtons()
    }))
    if (paletteOpen) {
        PALETTE.forEachIndexed { i, entry ->
            val col = i % PICKER_COLS; val row = i / PICKER_COLS
            list.add(Bt(PICKER.x + PICKER_PAD + col * PICKER_CELL_W + 4, PICKER.y + PICKER_PAD + row * PICKER_CELL_H + 3, PICKER_CELL_W - 8, PICKER_CELL_H - 6, swatch = true, tool = entry.first, action = {
                tool = entry.first; paletteOpen = false; if (entry.first != "text") { selText = null; typing = false }; buttons = editorButtons()
            }))
        }
    }
    val lv = level
    if (settingsPanel && lv != null) {
        list.add(Bt(W / 2 - 90, SETTINGS_PANEL.y + 112, 180f, 42f, label = if (lv.drownable) "ON" else "OFF", size = 18, active = lv.drownable, action = {
            lv.drownable = !lv.drownable; editorLevel?.drownable = lv.drownable; saveLevel(); buttons = editorButtons()
        }))
        list.add(Bt(W / 2 - 130, SETTINGS_PANEL.y + 236, 48f, 42f, label = "−", size = 24, action = {
            lv.killsRequired = max(0, lv.killsRequired - 1); editorLevel?.killsRequired = lv.killsRequired; saveLevel(); buttons = editorButtons()
        }))
        list.add(Bt(W / 2 + 82, SETTINGS_PANEL.y + 236, 48f, 42f, label = "+", size = 24, action = {
            lv.killsRequired = min(999, lv.killsRequired + 1); editorLevel?.killsRequired = lv.killsRequired; saveLevel(); buttons = editorButtons()
        }))
        list.add(Bt(W / 2 - 80, SETTINGS_PANEL.y + SETTINGS_PANEL.h - 58, 160f, 40f, label = "Done", size = 16, primary = true, action = { settingsPanel = false; buttons = editorButtons(); saveLevel() }))
    }
    if (propertiesPanel) {
        val Pr = PROPERTIES_PANEL
        list.add(Bt(Pr.x + 22, Pr.y + 120, Pr.w - 44, 12f, slider = "opacity", action = {}))
        list.add(Bt(Pr.x + 22, Pr.y + 252, Pr.w - 44, 12f, slider = "damage", action = {}))
        val S = selectedPropertySummary()
        list.add(Bt(Pr.x + Pr.w - 66, Pr.y + 166, 46f, 24f, label = "", size = 10, sw = true, active = S.collision == "ON", action = { setSelectedCollision(S.collision != "ON") }))
        list.add(Bt(Pr.x + Pr.w / 2 - 42, Pr.y + Pr.h - 40, 84f, 26f, label = "Done", size = 11, primary = true, action = { propertiesPanel = false; propertySelection.clear(); buttons = editorButtons(); saveLevel() }))
    }
    if (sizePanel) {
        listOf(1, 5, 20).forEachIndexed { i, v ->
            list.add(Bt(PANEL_X + 150 + i * 80, 178f, 70f, 36f, label = v.toString(), size = 14, active = sizeStep == v, action = { sizeStep = v; buttons = editorButtons() }))
        }
        listOf("left", "right", "top", "bottom").forEachIndexed { i, side ->
            val y = 232f + i * 52
            list.add(Bt(PANEL_X + 260, y, 90f, 40f, label = "-", size = 22, action = { resizeLevel(side, -sizeStep) }))
            list.add(Bt(PANEL_X + 360, y, 90f, 40f, label = "+", size = 22, action = { resizeLevel(side, sizeStep) }))
        }
        list.add(Bt(W / 2 - 100, 442f, 200f, 40f, label = "Done", size = 16, primary = true, action = { sizePanel = false; buttons = editorButtons() }))
    }
    if (selText != null && !sizePanel && !settingsPanel) addTextPanelButtons(list)
    return list
}

fun Game.addTextPanelButtons(list: MutableList<Bt>) {
    val t = selText ?: return
    val Pr = TEXT_PANEL; val X = Pr.x + 130
    fun set(patch: TextBlock.() -> Unit): () -> Unit = { t.patch(); afterTextEdit() }
    fun step(i: Int, key: String, d: Int, lo: Int, hi: Int) {
        list.add(Bt(X, textRowY(i), 40f, 26f, label = "-", size = 16, action = {
            when (key) {
                "size" -> t.size = min(hi, max(lo, t.size - d))
                "w" -> t.w = min(hi, max(lo, t.w - d))
                "h" -> t.h = min(hi, max(lo, t.h - d))
            }
            afterTextEdit()
        }))
        list.add(Bt(X + 132, textRowY(i), 40f, 26f, label = "+", size = 16, action = {
            when (key) {
                "size" -> t.size = min(hi, max(lo, t.size + d))
                "w" -> t.w = min(hi, max(lo, t.w + d))
                "h" -> t.h = min(hi, max(lo, t.h + d))
            }
            afterTextEdit()
        }))
    }
    list.add(Bt(X, textRowY(0), 172f, 26f, label = if (typing) "Done typing" else "Edit text", size = 10, active = typing, action = {
        if (!typing) requestTextEditing?.invoke(t) else { typing = false; buttons = editorButtons(); saveLevel() }
    }))
    val fi = FONTS.indexOf(t.font).coerceAtLeast(0)
    list.add(Bt(X, textRowY(1), 40f, 26f, label = "<", size = 16, action = set { font = FONTS[(fi + FONTS.size - 1) % FONTS.size] }))
    list.add(Bt(X + 132, textRowY(1), 40f, 26f, label = ">", size = 16, action = set { font = FONTS[(fi + 1) % FONTS.size] }))
    step(2, "size", 2, 8, 72); step(3, "w", 1, 1, min(40, level?.cols ?: 40)); step(4, "h", 1, 1, min(20, level?.rows ?: 20))
    list.add(Bt(X, textRowY(5), 172f, 26f, label = "Opacity ${(t.opacity * 100).roundToInt()}%", size = 10, action = {
        t.opacity = if (t.opacity <= 0.2) 1.0 else ((t.opacity - 0.2) * 10).roundToInt() / 10.0; afterTextEdit()
    }))
    list.add(Bt(X, textRowY(6), 172f, 26f, label = "Solid: " + if (t.solid) "On" else "Off", size = 10, active = t.solid, action = set { solid = !solid }))
    list.add(Bt(X, textRowY(7), 172f, 26f, label = "Outline: " + if (t.outline) "On" else "Off", size = 10, active = t.outline, action = set { outline = !outline }))
    TEXT_ALIGNS.forEachIndexed { i, a ->
        list.add(Bt(X + i * 59f, textRowY(8), 54f, 26f, label = a.take(1), size = 10, active = t.align == a, action = set { align = a }))
    }
    TEXT_COLORS.forEachIndexed { i, c ->
        list.add(Bt(X - 2 + i * 22f, textRowY(9), 20f, 26f, chip = c, active = t.color == c, action = set { color = c }))
    }
    BOX_COLORS.forEachIndexed { i, c ->
        list.add(Bt(X - 2 + i * 22f, textRowY(10), 20f, 26f, chip = c ?: "", active = t.bg == c, action = set { bg = c }))
    }
    list.add(Bt(Pr.x + 14, textRowY(11), Pr.w - 28, 26f, label = "Delete block", size = 10, color = "#f4a3a3", action = { removeText(t) }))
}

fun Game.newText(c: Int, r: Int): TextBlock {
    val lv = level!!
    val t = TextBlock(c, r)
    t.w = min(5, lv.cols - c); t.h = min(2, lv.rows - r)
    return t
}

fun Game.afterTextEdit() {
    level?.buildTextSolid(); saveLevel(); buttons = editorButtons()
}

fun Game.removeText(t: TextBlock) {
    val lv = level ?: return
    lv.texts.remove(t)
    if (selText === t) { selText = null; typing = false }
    dragText = null
    afterTextEdit()
}

fun Game.textPointerDown(p: P) {
    val lv = level ?: return
    val (c, r) = cellAt(p)
    if (c < 0 || c >= lv.cols || r < 0 || r >= lv.rows) return
    val hit = lv.textAt(c, r)
    typing = false; sizePanel = false
    if (hit != null) {
        selText = hit; dragText = hit to (c - hit.c to r - hit.r)
    } else {
        val t = newText(c, r)
        lv.texts.add(t); selText = t; lv.buildTextSolid(); saveLevel()
    }
    buttons = editorButtons()
}

fun Game.moveText(p: P) {
    val lv = level ?: return
    val d = dragText ?: return
    val (c, r) = cellAt(p)
    d.first.c = max(0, min(lv.cols - d.first.w, c - d.second.first))
    d.first.r = max(0, min(lv.rows - d.first.h, r - d.second.second))
    lv.buildTextSolid()
}
