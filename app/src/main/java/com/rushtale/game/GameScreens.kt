package com.rushtale.game

import android.content.Context
import org.json.JSONObject

// Screens, input handling and persistence for Game (see Game.kt for state).

fun Game.setScreen(name: String) {
    screen = name
    hovered = null
    painting = 0; selText = null; typing = false; dragText = null
    settingsPanel = false; propertiesPanel = false; propertySelecting = false
    propertySelection.clear(); paletteOpen = false; activePropertySlider = null
    buttons = when (name) {
        "menu" -> listOf(
            Bt(W / 2 - 200, 217f, 400f, 64f, label = "Start", primary = true, size = 28, action = { setScreen("zones") }),
            Bt(W / 2 - 200, 297f, 400f, 64f, label = "Customize Character", primary = true, size = 20, action = { setScreen("select") }),
            Bt(W / 2 - 200, 377f, 400f, 64f, label = "User-made Levels", color = "#d6a7ff", primary = true, size = 20, action = { uiRequest?.invoke(UiRequest.USER_LEVELS) }),
            Bt(W / 2 - 200, 457f, 400f, 64f, label = "Level Editor", primary = true, size = 20, action = { sizePanel = false; level = editorLevel; setScreen("editor"); focusEditor() }),
            Bt(W - 24 - 150, 24f, 150f, 48f, label = "Tutorial", size = 14, color = "#8ee07a", action = { startTutorial() }),
            Bt(20f, 18f, 62f, 62f, account = true, action = { uiRequest?.invoke(UiRequest.ACCOUNT) }),
        )
        "zones" -> listOf(
            Bt(30f, 30f, 140f, 48f, label = "Back", size = 16, action = { setScreen("menu") }),
            Bt(W / 2 - 200, 230f, 400f, 72f, label = "Plains", color = "#7ee068", size = 28, action = { selectedZone = "Plains"; setScreen("levels") }),
            Bt(W - 214, 22f, 190f, 54f, label = "Bonus Levels", color = "#d6a7ff", size = 15, action = { setScreen("bonus") }),
        )
        "bonus" -> listOf(
            Bt(30f, 30f, 140f, 48f, label = "Back", size = 16, action = { setScreen("zones") }),
            Bt(W / 2 - 240, 230f, 480f, 72f, label = "Silly lil cave escape", color = "#d6a7ff", size = 20, action = {
                ctx?.let { level = LevelStore.assetLevel(it, "bonus_cave.json") }
                startGame("bonus")
            }),
        )
        "levels" -> listOf(
            Bt(30f, 30f, 140f, 48f, label = "Back", size = 16, action = { setScreen("zones") }),
            Bt(W / 2 - 200, 205f, 400f, 72f, label = "Simple Hill", color = "#7ee068", size = 24, action = {
                ctx?.let { level = LevelStore.assetLevel(it, "starter.json") }
                startGame("levels")
            }),
            Bt(W / 2 - 200, 300f, 400f, 72f, label = "Uphill madness", color = "#7ee068", size = 21, action = {
                ctx?.let { level = LevelStore.assetLevel(it, "uphill_madness.json") }
                startGame("levels")
            }),
        )
        "select" -> {
            refreshBallerCoolFaceUnlock()
            val list = mutableListOf<Bt>(Bt(30f, 30f, 140f, 48f, label = "Back", size = 16, action = { setScreen("menu") }))
            val parts = listOf("shirt", "leftArm", "rightArm", "head", "leftLeg", "rightLeg")
            parts.forEachIndexed { row, part ->
                val colors = if (part == "head") SKIN_COLORS else CLOTHING_COLORS
                colors.forEachIndexed { i, color ->
                    list.add(Bt(665f + i * 30f, 171f + row * 43f, 25f, 25f, chip = color, active = colorOf(part) == color, action = {
                        setPart(part, color); saveBallerStyle()
                    }))
                }
            }
            listOf("Smile", "Frown", "Surprised", "Cool").forEachIndexed { i, face ->
                list.add(Bt(650f + i * 70f, 454f, 64f, 30f,
                    label = when (face) { "Surprised" -> "SURPRISE"; "Cool" -> if (ballerCoolFaceUnlocked) "COOL" else "LOCKED"; else -> face.uppercase() },
                    size = 8, active = ballerStyle.face == face,
                    action = {
                        if (face == "Cool" && !ballerCoolFaceUnlocked) notify("Get one of your levels verified to unlock Cool Face!")
                        else { ballerStyle.face = face; saveBallerStyle() }
                    }))
            }
            list.add(Bt(W - 190, 30f, 160f, 48f, label = "Done", primary = true, size = 18, action = { setScreen("menu") }))
            list
        }
        "win" -> listOf(
            Bt(W / 2 - 200, 270f, 400f, 64f, label = "Play Again", primary = true, size = 24, action = { startGame(returnTo) }),
            Bt(W / 2 - 200, 350f, 400f, 64f,
                label = if (returnTo == "editor") "Back to Editor"
                else if (returnTo in listOf("userLevel", "userBeta", "userLevelTest")) "User-made Levels"
                else if (returnTo == "levels") "Levels"
                else if (returnTo == "bonus") "Bonus Levels" else "Menu",
                primary = true, size = 20,
                action = {
                    if (returnTo in listOf("userLevel", "userBeta", "userLevelTest")) { setScreen("menu"); uiRequest?.invoke(UiRequest.USER_LEVELS) } else setScreen(returnTo)
                }),
        )
        "editor" -> editorButtons()
        else -> emptyList()
    }
}

fun Game.colorOf(part: String): String = when (part) {
    "shirt" -> ballerStyle.shirt; "leftArm" -> ballerStyle.leftArm; "rightArm" -> ballerStyle.rightArm
    "head" -> ballerStyle.head; "leftLeg" -> ballerStyle.leftLeg; "rightLeg" -> ballerStyle.rightLeg
    else -> ballerStyle.shirt
}

fun Game.setPart(part: String, color: String) {
    when (part) {
        "shirt" -> ballerStyle.shirt = color
        "leftArm" -> ballerStyle.leftArm = color
        "rightArm" -> ballerStyle.rightArm = color
        "head" -> ballerStyle.head = color
        "leftLeg" -> ballerStyle.leftLeg = color
        "rightLeg" -> ballerStyle.rightLeg = color
    }
}

fun Game.onPress(code: String) {
    val confirm = code == "Enter" || code == "Space"
    when (screen) {
        "menu" -> if (confirm) setScreen("zones")
        "zones" -> {
            if (confirm) { selectedZone = "Plains"; setScreen("levels") }
            if (code == "Escape") setScreen("menu")
        }
        "levels" -> {
            if (confirm) { ctx?.let { level = LevelStore.assetLevel(it, "starter.json") }; startGame("levels") }
            if (code == "Escape") setScreen("zones")
        }
        "select" -> if (confirm || code == "Escape") setScreen("menu")
        "play" -> if (code == "Escape") setScreen(returnTo)
        "win" -> {
            if (code == "Enter") startGame(returnTo)
            if (code == "Escape") setScreen(returnTo)
        }
        "editor" -> {
            if (code == "Escape") {
                if (sizePanel) { sizePanel = false; buttons = editorButtons() }
                else if (selText != null) { selText = null; typing = false; buttons = editorButtons() }
                else { saveLevel(); setScreen("menu") }
            }
            if (code == "Delete" && selText != null) removeText(selText!!)
        }
    }
}

// ---- Pointer handling (mouse equivalents) ----
fun Game.pointerDown(p: P) {
    mouse = p
    if (screen != "editor") { clickButton(p); return }
    if (sizePanel || settingsPanel) return
    if (paletteOpen && inPicker(p)) return
    if (paletteOpen) { paletteOpen = false; buttons = editorButtons() }
    val sliderHit = buttons.firstOrNull { it.slider != null && inside(p, it) }
    if (sliderHit != null) { activePropertySlider = sliderHit; updatePropertySlider(p); return }
    val switchHit = buttons.firstOrNull { it.sw && inside(p, it) }
    if (switchHit != null) { propertySwitchHandled = true; switchHit.action(); return }
    val inTextPanel = selText != null && p.x >= TEXT_PANEL.x && p.x <= TEXT_PANEL.x + TEXT_PANEL.w && p.y >= TEXT_PANEL.y && p.y <= TEXT_PANEL.y + TEXT_PANEL.h
    if (p.y < Tiles.BAR || buttons.any { inside(p, it) } || inTextPanel) return
    if (propertiesPanel) { propertySelecting = true; togglePropertyCell(p, false); return }
    if (tool == "text") { textPointerDown(p); return }
    if (tool == "spawn") {
        val lv = level ?: return
        val (c, r) = cellAt(p)
        if (c >= 0 && c < lv.cols && r >= 0 && r < lv.rows) { lv.spawnC = c; lv.spawnR = r; saveLevel() }
        return
    }
    painting = if (tool == "erase") 2 else 1
    paintAt(p, painting == 2)
}

fun Game.pointerMove(p: P) {
    mouse = p
    hovered = buttons.firstOrNull { inside(p, it) }
    if (screen == "editor" && painting != 0 && p.y >= Tiles.BAR && !(paletteOpen && inPicker(p))) paintAt(p, painting == 2)
    if (activePropertySlider != null) updatePropertySlider(p)
    if (propertySelecting && propertiesPanel && p.y >= Tiles.BAR) togglePropertyCell(p, true)
    if (dragText != null) moveText(p)
}

fun Game.pointerUp() {
    stopPaint(); activePropertySlider = null; propertySelecting = false
    if (dragText != null) { dragText = null; saveLevel() }
}

fun Game.clickButton(p: P) {
    if (propertySwitchHandled) { propertySwitchHandled = false; return }
    buttons.firstOrNull { inside(p, it) }?.action?.invoke()
}

// ---- Persistence ----
fun Game.saveLevel() {
    val c = ctx ?: return
    val lv = level ?: return
    LevelStore.saveLevel(c, lv.toJson())
    saveAccountData()
}

fun Game.saveBallerStyle() {
    val c = ctx ?: return
    val o = JSONObject()
    for ((k, v) in ballerStyle.toMap()) o.put(k, v.toString())
    c.getSharedPreferences("rushtale", Context.MODE_PRIVATE).edit()
        .putString(LevelStore.STYLE_KEY, o.toString()).apply()
    saveAccountData()
}

fun Game.loadBallerStyle() {
    val c = ctx ?: return
    val raw = c.getSharedPreferences("rushtale", Context.MODE_PRIVATE).getString(LevelStore.STYLE_KEY, null) ?: return
    try {
        val o = JSONObject(raw)
        val m = mutableMapOf<String, Any>()
        for (k in o.keys()) m[k] = o.getString(k)
        ballerStyle.load(m)
    } catch (_: Exception) {}
    val clothing = setOf("#e02020", "#2367d1", "#2e9b49", "#f2c230", "#8b43b5", "#ffffff", "#222222", "#79502f")
    if (ballerStyle.shirt !in clothing) ballerStyle.shirt = "#e02020"
    if (ballerStyle.leftLeg !in clothing) ballerStyle.leftLeg = "#1d2433"
    if (ballerStyle.rightLeg !in clothing) ballerStyle.rightLeg = "#1d2433"
}

fun Game.refreshBallerCoolFaceUnlock() {
    FirebaseApi.hasVerifiedLevel { ok -> ballerCoolFaceUnlocked = ok }
}

fun Game.saveAccountData() {
    val c = ctx ?: return
    FirebaseApi.saveProfile(LevelStore.loadLevelJson(c), selected, ballerStyle.toMap())
}

fun Game.restoreFromCloud(editorJson: String?, sel: Int?, style: Map<String, Any>?) {
    val c = ctx ?: return
    if (editorJson != null) {
        val restored = LevelData.fromJson(editorJson)
        if (restored != null) {
            LevelStore.saveLevel(c, editorJson)
            editorLevel = restored; level = restored
        }
    }
    if (sel != null) selected = sel
    if (style != null) { ballerStyle.load(style); saveBallerStyle() }
    refreshBallerCoolFaceUnlock()
}
