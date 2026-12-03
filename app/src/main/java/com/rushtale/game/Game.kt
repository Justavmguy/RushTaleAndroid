package com.rushtale.game

import android.content.Context
import org.json.JSONObject
import kotlin.math.*

const val W = 960f
const val H = 540f
const val GRAVITY = 1800f
const val ARROW_DAMAGE = 50
const val ARROW_SPEED = 560f
const val ARROW_GRAVITY = 900f
const val SHOOT_RANGE = 480f
const val LOB_RANGE = 360f

class Player {
    var x = 0f; var y = 0f; var w = 20f; var h = 44f
    var vx = 0f; var vy = 0f; var onGround = false; var face = 1
    var phase = 0f; var t = 0f
    var speed = 380f; var jumpV = 650f
    var hp = 100f; var maxHp = 100f
    var invuln = 0f; var air = 10f; var drownDamageTimer = 0f
}

class Enemy(val kind: String, val c: Int, val r: Int, val damage: Int) {
    var w = if (kind == "archer") 22f else 26f
    var h = if (kind == "archer") 32f else 26f
    var x = 0f; var y = 0f
    var dir = -1; var vy = 0f; var onGround = false
    var dead = false; var deadT = 0f; var t = 0f
    var cool = 1.2f; var aim = 0f; var walk = 0f; var patrol = -1
    var alert = false; var tilt = 0f
}

class Arrow(var x: Float, var y: Float, var vx: Float, var vy: Float, val g: Float, val damage: Int, var life: Float) {
    var dead = false
}

class R(val x: Float, val y: Float, val w: Float, val h: Float)

fun overlap(a: R, b: R): Boolean =
    a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y

class P(val x: Float, val y: Float)

fun inside(p: P, b: Bt): Boolean = p.x >= b.x && p.x <= b.x + b.w && p.y >= b.y && p.y <= b.y + b.h

class Bt(
    val x: Float, val y: Float, val w: Float, val h: Float,
    val label: String? = null,
    val size: Int = 26,
    val color: String? = null,
    val primary: Boolean = false,
    val active: Boolean = false,
    val account: Boolean = false,
    val paletteToggle: Boolean = false,
    val gear: Boolean = false,
    val screwdriver: Boolean = false,
    val slider: String? = null,
    val sw: Boolean = false,
    val swatch: Boolean = false,
    val tool: String? = null,
    val chip: String? = null,
    val action: () -> Unit = {},
)

class BallerStyle(
    var shirt: String = "#e02020",
    var leftArm: String = "#f5e61b",
    var rightArm: String = "#f5e61b",
    var head: String = "#f5e61b",
    var leftLeg: String = "#1d2433",
    var rightLeg: String = "#1d2433",
    var face: String = "Smile",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "shirt" to shirt, "leftArm" to leftArm, "rightArm" to rightArm,
        "head" to head, "leftLeg" to leftLeg, "rightLeg" to rightLeg, "face" to face
    )
    fun load(m: Map<String, Any>) {
        (m["shirt"] as? String)?.let { shirt = it }
        (m["leftArm"] as? String)?.let { leftArm = it }
        (m["rightArm"] as? String)?.let { rightArm = it }
        (m["head"] as? String)?.let { head = it }
        (m["leftLeg"] as? String)?.let { leftLeg = it }
        (m["rightLeg"] as? String)?.let { rightLeg = it }
        (m["face"] as? String)?.let { face = it }
    }
}

// UI overlay requests that the Compose layer observes.
enum class UiRequest { ACCOUNT, USER_LEVELS, SETTINGS }

object Game {
    const val PANEL_X = 230f; const val PANEL_Y = 96f
    val PROPERTIES_PANEL = R(W - 260f, 72f, 250f, 352f)
    val SETTINGS_PANEL = R(260f, 88f, 440f, 364f)
    val TEXT_PANEL = R(640f, 56f, 312f, 426f)
    val PICKER = R(8f, Tiles.BAR + 4f, 0f, 0f)
    const val PICKER_COLS = 4
    const val PICKER_CELL_W = 86f; const val PICKER_CELL_H = 76f; const val PICKER_PAD = 8f

    val PALETTE: List<Triple<String, String, Int>> = listOf(
        Triple("grass", "Grass", Tiles.GRASS), Triple("dirt", "Dirt", Tiles.DIRT),
        Triple("sand", "Sand", Tiles.SAND), Triple("rock", "Rock", Tiles.ROCK),
        Triple("cave", "Cave rock", Tiles.CAVE), Triple("wood", "Wood", Tiles.WOOD),
        Triple("leaf", "Leaf", Tiles.LEAF), Triple("spike", "Spike", Tiles.SPIKE),
        Triple("water", "Water", Tiles.WATER), Triple("finish", "Finish flag", Tiles.FINISH),
        Triple("checkpoint", "Checkpoint flag", Tiles.CHECK), Triple("brwler", "Brwler (enemy)", Tiles.BRWLER),
        Triple("archer", "Archer (enemy)", Tiles.ARCHER), Triple("text", "Text block", -2),
        Triple("erase", "Erase", 0), Triple("spawn", "Spawn point", -1),
    )
    fun toolCode(tool: String): Int = PALETTE.first { it.first == tool }.third
    val FONTS = listOf("pixel", "sans", "serif", "mono", "bold", "hand")
    val TEXT_COLORS = listOf("#1b2233", "#ffffff", "#e02020", "#f2c230", "#3fb950", "#3b82f6", "#8b5cf6", "#000000")
    val BOX_COLORS = listOf<String?>(null, "#ffffff", "#1b2233", "#f2c230", "#8fd3ff", "#58b947", "#e02020", "#f0c9a0")
    val TEXT_ALIGNS = listOf("left", "center", "right")
    val CLOTHING_COLORS = listOf("#e02020", "#2367d1", "#2e9b49", "#f2c230", "#8b43b5", "#ffffff", "#222222", "#79502f")
    val SKIN_COLORS = listOf("#f5e61b", "#f2c49b", "#d99a70", "#8d5524", "#d98b45")

    var ctx: Context? = null
    var level: LevelData? = null
    var editorLevel: LevelData? = null
    var tutorialLevel: LevelData? = null
    var screen = "menu"
    var selectedZone = "Plains"
    var selected = 0
    var ballerStyle = BallerStyle()
    var ballerCoolFaceUnlocked = false
    var buttons: List<Bt> = emptyList()
    var hovered: Bt? = null
    var tool = "grass"
    var painting = 0
    var mouse: P? = null
    var sizePanel = false
    var settingsPanel = false
    var propertiesPanel = false
    var propertySelecting = false
    var activePropertySlider: Bt? = null
    var propertySwitchHandled = false
    var propertySelection = mutableSetOf<Int>()
    var paletteOpen = false
    var sizeStep = 1
    var returnTo = "menu"
    var noticeText = ""
    var noticeUntil = 0L
    var enemies = mutableListOf<Enemy>()
    var enemiesKilled = 0
    var arrows = mutableListOf<Arrow>()
    var checkpoint: Pair<Int, Int>? = null
    var flash = 0f
    var runTime = 0f
    var winTime = 0f
    var player: Player? = null
    var keys = mutableMapOf<String, Boolean>()
    var selText: TextBlock? = null
    var typing = false
    var dragText: Pair<TextBlock, Pair<Int, Int>>? = null
    var nowMs = 0L
    var camX = 0f
    var camY = 0f

    // callbacks into the Compose/UI layer
    var uiRequest: ((UiRequest) -> Unit)? = null
    var onCommunityWin: (() -> Unit)? = null
    var requestTextEditing: ((TextBlock) -> Unit)? = null
    var exportHook: (() -> Unit)? = null
    var importHook: (() -> Unit)? = null

    val pickerW = PICKER_COLS * PICKER_CELL_W + PICKER_PAD * 2
    val pickerRows = (PALETTE.size + PICKER_COLS - 1) / PICKER_COLS
    val pickerH = pickerRows * PICKER_CELL_H + PICKER_PAD * 2

    fun inPicker(p: P): Boolean =
        p.x >= PICKER.x && p.x <= PICKER.x + pickerW && p.y >= PICKER.y && p.y <= PICKER.y + pickerH

    fun notify(text: String) { noticeText = text; noticeUntil = nowMs + 2200 }

    fun left() = keys["ArrowLeft"] == true || keys["KeyA"] == true || keys["TouchLeft"] == true
    fun right() = keys["ArrowRight"] == true || keys["KeyD"] == true || keys["TouchRight"] == true
    fun up() = keys["ArrowUp"] == true || keys["KeyW"] == true
    fun down() = keys["ArrowDown"] == true || keys["KeyS"] == true
    fun jump() = keys["ArrowUp"] == true || keys["KeyW"] == true || keys["Space"] == true || keys["TouchJump"] == true

    fun clampCamX(x: Float): Float {
        val lv = level ?: return 0f
        return max(0f, min(lv.cols * Tiles.T - W, x))
    }

    fun clampCamY(y: Float, editor: Boolean): Float {
        val lv = level ?: return 0f
        return max(if (editor) -Tiles.BAR.toFloat() else 0f, min(lv.rows * Tiles.T - H, y))
    }

    fun nearby(a: R): List<R> {
        val lv = level ?: return emptyList()
        val out = mutableListOf<R>()
        val c0 = floor(a.x / Tiles.T).toInt(); val c1 = floor((a.x + a.w - 0.001f) / Tiles.T).toInt()
        val r0 = floor(a.y / Tiles.T).toInt(); val r1 = floor((a.y + a.h - 0.001f) / Tiles.T).toInt()
        for (r in r0..r1) for (c in c0..c1) if (lv.solid(c, r)) out.add(R(c * Tiles.T.toFloat(), r * Tiles.T.toFloat(), Tiles.T.toFloat(), Tiles.T.toFloat()))
        return out
    }

    fun clearLine(x0: Float, y0: Float, x1: Float, y1: Float): Boolean {
        val n = max(1, ceil(hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()) / 10).toInt())
        for (i in 1 until n) {
            val x = x0 + (x1 - x0) * i / n; val y = y0 + (y1 - y0) * i / n
            if (level?.solid(floor(x / Tiles.T).toInt(), floor(y / Tiles.T).toInt()) == true) return false
        }
        return true
    }

    fun tileCode(c: Int, r: Int): Int = level?.code(c, r) ?: 0

    fun cellAt(p: P): Pair<Int, Int> {
        val lv = level ?: return 0 to 0
        return floor((p.x + camX) / Tiles.T).toInt() to floor((p.y + camY) / Tiles.T).toInt()
    }

    fun textRowY(i: Int): Float = TEXT_PANEL.y + 34 + i * 32
}
