package com.rushtale.game

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import kotlin.math.hypot
import kotlin.math.min

var pendingTextBlock: TextBlock? = null

@Composable
fun RushTaleApp() {
    val context = LocalContext.current
    var dialogState by remember { mutableStateOf<UiRequest?>(null) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        Game.ctx = context
        Draw.pixelTf = Typeface.createFromAsset(context.assets, "font/press_start_2p.ttf")
        TypefaceProvider.bold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        Game.loadBallerStyle()
        Game.editorLevel = LevelStore.loadLevelJson(context)?.let { LevelData.fromJson(it) } ?: LevelStore.assetLevel(context, "starter.json")
        Game.level = Game.editorLevel
        Game.tutorialLevel = LevelStore.assetLevel(context, "tutorial.json")
        Game.uiRequest = { dialogState = it }
        Game.requestTextEditing = { t ->
            pendingTextBlock = t
            dialogState = UiRequest.SETTINGS
        }
        FirebaseApi.loadSession(context) { }
        Music.load(context)
        Game.setScreen("menu")
    }

    // fixed-timestep game loop driving redraws
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        var acc = 0.0
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1e9
            last = now
            Game.nowMs = now / 1_000_000
            acc += min(0.1, dt)
            while (acc >= 1 / 120.0) {
                Game.update((1 / 120.0).toFloat())
                acc -= 1 / 120.0
            }
            frameTick++
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val gesture = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val w = size.width.toFloat(); val h = size.height.toFloat()
                    val s = min(w / W, h / H)
                    fun toGame(x: Float, y: Float) = P((x - (w - W * s) / 2f) / s, (y - (h - H * s) / 2f) / s)
                    val g = toGame(down.position.x, down.position.y)
                    if (Game.screen == "play") applyPlayTouch(g, true) else Game.pointerDown(g)
                    Game.pointerMove(g)
                    var panMode = false
                    var lastPan: P? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes
                        if (changes.isEmpty()) continue
                        val anyUp = changes.any { !it.pressed }
                        if (changes.size >= 2) {
                            panMode = true
                            val cx = changes.map { it.position.x }.average().toFloat()
                            val cy = changes.map { it.position.y }.average().toFloat()
                            val gp = toGame(cx, cy)
                            val lp = lastPan
                            if (lp != null) {
                                Game.camX = Game.clampCamX(Game.camX - (gp.x - lp.x))
                                Game.camY = Game.clampCamY(Game.camY - (gp.y - lp.y), true)
                            }
                            lastPan = gp
                        } else if (!panMode) {
                            val gp = toGame(changes[0].position.x, changes[0].position.y)
                            Game.pointerMove(gp)
                        }
                        if (anyUp) {
                            if (Game.screen == "play") applyPlayTouch(g, false)
                            Game.pointerUp()
                            break
                        }
                    }
                }
            }
        Canvas(modifier = gesture) {
            frameTick
            val w = size.width; val h = size.height
            val s = min(w / W, h / H)
            val offX = (w - W * s) / 2f
            val offY = (h - H * s) / 2f
            val canvas = drawContext.canvas.nativeCanvas
            canvas.save()
            canvas.scale(s, s)
            canvas.translate(offX / s, offY / s)
            Draw.drawAll(canvas, Game)
            canvas.restore()
        }
        when (dialogState) {
            UiRequest.ACCOUNT -> AccountDialog(context) { dialogState = null }
            UiRequest.USER_LEVELS -> UserLevelsDialog(context) { dialogState = null }
            UiRequest.SETTINGS -> {
                val textBlock = pendingTextBlock
                if (textBlock != null) {
                    TextEditDialog(textBlock) {
                        pendingTextBlock = null
                        Game.typing = false
                        Game.afterTextEdit()
                        dialogState = null
                    }
                } else {
                    SettingsDialog(context) { dialogState = null }
                }
            }
            null -> {}
        }
    }
}

private fun applyPlayTouch(g: P, down: Boolean) {
    fun inCircle(cx: Float, cy: Float, r: Float) = hypot((g.x - cx).toDouble(), (g.y - cy).toDouble()) <= r
    when {
        inCircle(90f, H - 90f, 70f) -> Game.keys["TouchLeft"] = down
        inCircle(230f, H - 90f, 70f) -> Game.keys["TouchRight"] = down
        inCircle(W - 90f, H - 90f, 78f) -> Game.keys["TouchJump"] = down
    }
}
