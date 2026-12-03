package com.rushtale.game

import kotlin.math.*

// Physics, enemies and the fixed-step update loop.

fun Game.startTutorial() {
    tutorialLevel?.let { level = it }
    startGame("menu")
}

fun Game.startGame(from: String) {
    returnTo = if (from in listOf("editor", "levels", "bonus", "userLevel", "userBeta", "userLevelTest")) from else "menu"
    player = Player()
    enemies = makeEnemies()
    enemiesKilled = 0
    arrows = mutableListOf()
    checkpoint = null
    runTime = 0f; flash = 0f
    spawnPlayer()
    setScreen("play")
}

fun Game.newEnemy(kind: String, c: Int, r: Int): Enemy {
    val lv = level!!
    val prop = lv.tileProps[r * lv.cols + c]
    val e = Enemy(kind, c, r, prop?.damage ?: (if (kind == "archer") ARROW_DAMAGE else 100))
    e.x = c * Tiles.T + (Tiles.T - e.w) / 2
    e.y = (r + 1) * Tiles.T - e.h
    return e
}

fun Game.makeEnemies(): MutableList<Enemy> {
    val lv = level ?: return mutableListOf()
    val list = mutableListOf<Enemy>()
    for (r in 0 until lv.rows) for (c in 0 until lv.cols) {
        when (lv.code(c, r)) {
            Tiles.BRWLER -> list.add(newEnemy("brwler", c, r))
            Tiles.ARCHER -> list.add(newEnemy("archer", c, r))
        }
    }
    return list
}

fun Game.followY(): Float = clampCamY(player!!.y + player!!.h / 2 - H * 0.55f, false)

fun Game.spawnPlayer() {
    val lv = level ?: return
    val p = player ?: return
    val sp = checkpoint ?: (lv.spawnC to lv.spawnR)
    p.x = sp.first * Tiles.T + (Tiles.T - p.w) / 2
    p.y = (sp.second + 1) * Tiles.T - p.h
    p.vx = 0f; p.vy = 0f; p.air = 10f; p.drownDamageTimer = 0f
    var guard = 0
    while (nearby(R(p.x, p.y, p.w, p.h)).isNotEmpty() && guard++ < 20) p.y -= Tiles.T
    camX = clampCamX(p.x + p.w / 2 - W / 2)
    camY = followY()
}

// Back to the last checkpoint with full health
fun Game.die() {
    val p = player ?: return
    flash = 0.35f
    arrows = mutableListOf()
    p.hp = p.maxHp; p.invuln = 0f
    spawnPlayer()
}

// Take damage. Returns true if that was the end of you (you respawn).
fun Game.hurt(amount: Float): Boolean {
    val p = player ?: return false
    if (p.invuln > 0) return false
    p.hp -= amount
    if (p.hp <= 0) { die(); return true }
    flash = 0.35f
    p.invuln = 1f
    return false
}

// A lobbed shot: a launch velocity that arcs over any walls in the way and lands on (tx, ty).
fun Game.lobShot(sx: Float, sy: Float, tx: Float, ty: Float): Pair<Float, Float>? {
    val g = ARROW_GRAVITY; val dx = tx - sx; val dy = ty - sy; val dt = 1 / 120f
    for (tf in listOf(0.5f, 0.65f, 0.8f, 0.95f, 1.1f, 1.3f)) {
        val vx = dx / tf
        var vy = (dy - 0.5f * g * tf * tf) / tf
        var x = sx; var y = sy; var ok = true
        var t = 0f
        while (t < tf - 0.08f) {
            vy += g * dt; x += vx * dt; y += vy * dt
            val c = floor(x / Tiles.T).toInt()
            if (level?.solid(c, floor((y - 6) / Tiles.T).toInt()) == true ||
                level?.solid(c, floor(y / Tiles.T).toInt()) == true ||
                level?.solid(c, floor((y + 6) / Tiles.T).toInt()) == true) { ok = false; break }
            t += dt
        }
        if (ok) return vx to ((dy - 0.5f * g * tf * tf) / tf)
    }
    return null
}

// Decides what an archer does this frame: patrol, or face you, back away if you're close, and shoot
fun Game.archerAI(e: Enemy, dt: Float) {
    val p = player ?: return
    val ex = e.x + e.w / 2; val ey = e.y + e.h * 0.4f
    val px = p.x + p.w / 2; val py = p.y + p.h / 2
    val dx = px - ex; val dy = py - ey; val adx = abs(dx)
    val face = if (dx >= 0) 1 else -1
    var shot: Triple<Float, Float, Float>? = null
    if (abs(dy) < 170 && adx < SHOOT_RANGE) {
        if (clearLine(ex, ey, px, py)) {
            val vy = ((dy / max(40f, adx)).coerceIn(-0.4f, 0.4f)) * ARROW_SPEED
            shot = Triple(face * ARROW_SPEED, vy, 0f)
        } else if (adx < LOB_RANGE) {
            val lob = lobShot(ex + face * 14, ey, px, py)
            if (lob != null) shot = Triple(lob.first, lob.second, ARROW_GRAVITY)
        }
    }
    e.alert = shot != null
    if (shot != null) {
        e.dir = face
        e.tilt = atan2(-shot.second, abs(shot.first)).coerceIn(-0.6f, 1.1f)
        e.cool -= dt
        e.aim = if (e.cool < 0.55f) 1 - max(0f, e.cool) / 0.55f else 0f
        e.walk = if (e.aim == 0f && adx < 140) -face * 80f else 0f
        if (e.cool <= 0) {
            arrows.add(Arrow(ex + face * 14, ey, shot.first, shot.second, shot.third, e.damage, 3f))
            e.cool = 1.6f; e.aim = 0f
        }
    } else {
        e.cool = max(e.cool, 0.8f)
        e.aim = 0f; e.tilt = 0f
        e.walk = e.patrol * 45f
        e.dir = e.patrol
    }
}

fun Game.updateEnemy(e: Enemy, dt: Float) {
    val lv = level ?: return
    e.t += dt
    if (e.dead) { e.deadT += dt; return }
    if (e.kind == "archer") archerAI(e, dt) else e.walk = e.dir * 55f

    var blocked = false
    if (e.onGround && e.walk != 0f) {
        val fx = if (e.walk > 0) e.x + e.w + 2 else e.x - 2
        if (!lv.solid(floor(fx / Tiles.T).toInt(), floor((e.y + e.h + 2) / Tiles.T).toInt())) { e.walk = 0f; blocked = true }
    }
    e.vy += GRAVITY * dt
    val moveX = sign(e.walk)
    e.x += e.walk * dt
    val side = nearby(R(e.x, e.y, e.w, e.h))
    if (side.isNotEmpty()) { e.x = if (moveX > 0) side[0].x - e.w else side[0].x + side[0].w; blocked = true }
    e.y += e.vy * dt
    e.onGround = false
    val down = nearby(R(e.x, e.y, e.w, e.h))
    if (down.isNotEmpty()) { if (e.vy > 0) { e.y = down[0].y - e.h; e.onGround = true }; e.vy = 0f }

    if (blocked) {
        if (e.kind == "brwler") e.dir = -e.dir
        else if (!e.alert) e.patrol = -e.patrol
    }
    if (e.y > lv.rows * Tiles.T + 100) { e.dead = true; e.deadT = 1f }
}

fun Game.update(dt: Float) {
    val lv = level ?: return
    if (screen == "editor") {
        if (typing) return
        val dx = (if (right()) 1 else 0) - (if (left()) 1 else 0)
        val dy = (if (down()) 1 else 0) - (if (up()) 1 else 0)
        if (dx != 0) camX = clampCamX(camX + dx * 700 * dt)
        if (dy != 0) camY = clampCamY(camY + dy * 700 * dt, true)
        return
    }
    if (screen != "play") return
    val p = player ?: return
    runTime += dt
    flash = max(0f, flash - dt)
    p.invuln = max(0f, p.invuln - dt)

    val inWater = tileCode(floor((p.x + p.w / 2) / Tiles.T).toInt(), floor((p.y + p.h * 0.6f) / Tiles.T).toInt()) == Tiles.WATER
    if (lv.drownable && inWater) {
        p.air = max(0f, p.air - dt)
        if (p.air <= 0) {
            p.drownDamageTimer -= dt
            if (p.drownDamageTimer <= 0) { p.drownDamageTimer = 1f; hurt(10f) }
        } else p.drownDamageTimer = 0f
    } else {
        p.air = min(10f, p.air + dt * 2.5f)
        p.drownDamageTimer = 0f
    }
    val maxSpeed = p.speed * (if (inWater) 0.55f else 1f)

    val dir = (if (right()) 1 else 0) - (if (left()) 1 else 0)
    if (dir != 0) {
        val accel = if (p.vx == 0f || sign(p.vx) == dir.toFloat()) 450f else 1600f
        p.vx = max(-maxSpeed, min(maxSpeed, p.vx + dir * accel * dt))
        p.face = dir
    } else {
        val slow = (if (p.onGround) 1400f else 300f) * dt
        p.vx = if (abs(p.vx) <= slow) 0f else p.vx - sign(p.vx) * slow
    }
    if (jump() && p.onGround) { p.vy = -p.jumpV; p.onGround = false }
    else if (jump() && inWater) p.vy = max(p.vy - 2600 * dt, -240f)
    p.vy += (if (inWater) GRAVITY * 0.28f else GRAVITY) * dt
    if (inWater) {
        if (p.vy > 160) p.vy += (160 - p.vy) * min(1f, dt * 12)
        p.vy = max(-240f, p.vy)
    }

    val moveX = sign(p.vx)
    p.x += p.vx * dt
    val sideHits = nearby(R(p.x, p.y, p.w, p.h))
    for (q in sideHits) p.x = if (moveX > 0) q.x - p.w else q.x + q.w
    if (sideHits.isNotEmpty()) p.vx = 0f

    val moveY = sign(p.vy)
    p.y += p.vy * dt
    p.onGround = false
    val vertHits = nearby(R(p.x, p.y, p.w, p.h))
    for (q in vertHits) {
        if (moveY > 0) { p.y = q.y - p.h; p.onGround = true } else p.y = q.y + q.h
    }
    if (vertHits.isNotEmpty()) p.vy = 0f

    p.x = max(0f, min(lv.cols * Tiles.T - p.w, p.x))
    if (p.y > lv.rows * Tiles.T + 200) { die(); return }

    camX += (clampCamX(p.x + p.w / 2 - W / 2) - camX) * min(1f, dt * 8)
    camY += (followY() - camY) * min(1f, dt * 6)
    p.t += dt
    if (p.onGround && abs(p.vx) > 5) p.phase += dt * (7 + abs(p.vx) * 0.03f)

    val c0 = floor(p.x / Tiles.T).toInt(); val c1 = floor((p.x + p.w - 0.001f) / Tiles.T).toInt()
    val r0 = floor(p.y / Tiles.T).toInt(); val r1 = floor((p.y + p.h - 0.001f) / Tiles.T).toInt()
    for (r in r0..r1) for (c in c0..c1) {
        val k = tileCode(c, r)
        if (k == Tiles.SPIKE && (lv.tileProps[r * lv.cols + c]?.solid ?: true) &&
            overlap(R(p.x, p.y, p.w, p.h), R(c * Tiles.T + 4f, r * Tiles.T + 12f, Tiles.T - 8f, Tiles.T - 12f))
        ) { die(); return }
        if (k == Tiles.CHECK) checkpoint = c to r
        if (k == Tiles.FINISH) {
            val needed = max(0, lv.killsRequired)
            if (enemiesKilled >= needed) { winTime = runTime; setScreen("win"); return }
            notify("Defeat ${needed - enemiesKilled} more enem" + (if (needed - enemiesKilled == 1) "y" else "ies") + " to use the finish flag!")
        }
    }

    for (e in enemies) {
        updateEnemy(e, dt)
        if (e.dead || !overlap(R(p.x, p.y, p.w, p.h), R(e.x, e.y, e.w, e.h))) continue
        if (p.vy > 100 && p.y + p.h - e.y < 16) {
            e.dead = true; e.deadT = 0f
            enemiesKilled++
            p.vy = -430f; p.onGround = false
        } else { if (hurt(e.damage.toFloat())) return }
    }
    enemies.removeAll { it.dead && it.deadT > 0.5f }

    for (a in arrows) {
        a.vy += a.g * dt
        a.x += a.vx * dt; a.y += a.vy * dt; a.life -= dt
        if (a.life <= 0 || lv.solid(floor(a.x / Tiles.T).toInt(), floor(a.y / Tiles.T).toInt())) { a.dead = true; continue }
        if (overlap(R(p.x, p.y, p.w, p.h), R(a.x - 7, a.y - 2, 14f, 4f))) { a.dead = true; if (hurt(a.damage.toFloat())) return }
    }
    arrows.removeAll { it.dead }

    if (screen == "win" && returnTo in listOf("userLevelTest", "userBeta")) onCommunityWin?.invoke()
}
