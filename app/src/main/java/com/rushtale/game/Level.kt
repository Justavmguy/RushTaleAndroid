package com.rushtale.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object Tiles {
    const val EMPTY = 0; const val GRASS = 1; const val DIRT = 2; const val ROCK = 3; const val CAVE = 4
    const val SPIKE = 5; const val WATER = 6; const val FINISH = 7; const val CHECK = 8; const val BRWLER = 9
    const val ARCHER = 10; const val SAND = 11; const val WOOD = 12; const val LEAF = 13
    const val LETTERS = ".#drc^~FCBAswl"
    const val MIN_COLS = 32; const val MAX_COLS = 400
    const val MIN_ROWS = 18; const val MAX_ROWS = 120
    const val T = 30
    const val BAR = 52
}

class TileProps(var opacity: Double = 1.0, var solid: Boolean? = null, var damage: Int? = null)

class TextBlock(
    var c: Int, var r: Int,
    var w: Int = 5, var h: Int = 2,
    var text: String = "Text",
    var font: String = "sans",
    var size: Int = 18,
    var color: String = "#1b2233",
    var opacity: Double = 1.0,
    var solid: Boolean = false,
    var outline: Boolean = false,
    var align: String = "center",
    var bg: String? = null,
)

class LevelData(
    val cols: Int,
    val rows: Int,
    val tiles: ByteArray,
    var spawnC: Int,
    var spawnR: Int,
    var texts: MutableList<TextBlock> = mutableListOf(),
    var tileProps: MutableMap<Int, TileProps> = mutableMapOf(),
    var drownable: Boolean = false,
    var killsRequired: Int = 0,
) {
    var tsolid: ByteArray = ByteArray(0)

    fun code(c: Int, r: Int): Int =
        if (c in 0 until cols && r in 0 until rows) tiles[r * cols + c].toInt() and 0xFF else 0

    fun prop(index: Int): TileProps? = tileProps[index]

    fun isSolidTile(k: Int): Boolean =
        (k in Tiles.GRASS..Tiles.CAVE) || k == Tiles.SAND || k == Tiles.WOOD || k == Tiles.LEAF

    fun solid(c: Int, r: Int): Boolean {
        if (c < 0 || c >= cols) return true
        val k = code(c, r)
        if (isSolidTile(k)) {
            val p = tileProps[r * cols + c]
            return p?.solid ?: true
        }
        return r in 0 until rows && tsolid.getOrNull(r * cols + c)?.toInt() == 1
    }

    fun filled(c: Int, r: Int): Boolean =
        c < 0 || c >= cols || r >= rows || isSolidTile(code(c, r))

    fun buildTextSolid() {
        tsolid = ByteArray(cols * rows)
        for (t in texts) {
            if (!t.solid) continue
            for (r in t.r until minOf(t.r + t.h, rows)) {
                for (c in t.c until minOf(t.c + t.w, cols)) tsolid[r * cols + c] = 1
            }
        }
    }

    fun textAt(c: Int, r: Int): TextBlock? {
        for (i in texts.indices.reversed()) {
            val t = texts[i]
            if (c >= t.c && c < t.c + t.w && r >= t.r && r < t.r + t.h) return t
        }
        return null
    }

    fun toJson(): String {
        val map = JSONArray()
        for (r in 0 until rows) {
            val sb = StringBuilder(cols)
            for (c in 0 until cols) sb.append(Tiles.LETTERS[tiles[r * cols + c].toInt() and 0xFF])
            map.put(sb.toString())
        }
        val d = JSONObject()
        d.put("game", "rush-tale"); d.put("version", 1)
        d.put("cols", cols); d.put("rows", rows)
        d.put("spawn", JSONObject().put("c", spawnC).put("r", spawnR))
        d.put("map", map)
        d.put("drownable", drownable)
        d.put("killsRequired", maxOf(0, killsRequired))
        if (texts.isNotEmpty()) {
            val arr = JSONArray()
            for (t in texts) {
                val o = JSONObject()
                o.put("c", t.c); o.put("r", t.r); o.put("w", t.w); o.put("h", t.h)
                o.put("text", t.text); o.put("font", t.font); o.put("size", t.size)
                o.put("color", t.color); o.put("opacity", t.opacity); o.put("solid", t.solid)
                o.put("outline", t.outline); o.put("align", t.align)
                if (t.bg != null) o.put("bg", t.bg)
                arr.put(o)
            }
            d.put("texts", arr)
        }
        if (tileProps.isNotEmpty()) {
            val o = JSONObject()
            for ((k, v) in tileProps) {
                val p = JSONObject()
                p.put("opacity", v.opacity)
                if (v.solid != null) p.put("solid", v.solid)
                if (v.damage != null) p.put("damage", v.damage)
                o.put(k.toString(), p)
            }
            d.put("tileProps", o)
        }
        return d.toString()
    }

    companion object {
        fun fromJson(text: String): LevelData? {
            val d = try { JSONObject(text) } catch (e: Exception) { return null }
            val map = d.optJSONArray("map") ?: return null
            if (map.length() == 0 || map.opt(0) !is String) return null
            val rows = map.length()
            val cols = map.getString(0).length
            if (rows < Tiles.MIN_ROWS || rows > Tiles.MAX_ROWS || cols < Tiles.MIN_COLS || cols > Tiles.MAX_COLS) return null
            val tiles = ByteArray(cols * rows)
            for (r in 0 until rows) {
                val row = map.optString(r)
                if (row.length != cols) return null
                for (c in 0 until cols) {
                    val k = Tiles.LETTERS.indexOf(row[c])
                    if (k < 0) return null
                    tiles[r * cols + c] = k.toByte()
                }
            }
            val sp = d.optJSONObject("spawn")
            val ok = sp != null && sp.optInt("c", -1) >= 0 && sp.optInt("c") < cols && sp.optInt("r", -1) >= 0 && sp.optInt("r") < rows
            val texts = mutableListOf<TextBlock>()
            val tarr = d.optJSONArray("texts")
            if (tarr != null) {
                for (i in 0 until tarr.length()) {
                    val t = cleanText(tarr.optJSONObject(i) ?: continue, cols, rows) ?: continue
                    texts.add(t)
                    if (texts.size >= 300) break
                }
            }
            val props = mutableMapOf<Int, TileProps>()
            val tp = d.optJSONObject("tileProps")
            if (tp != null) {
                for (key in tp.keys()) {
                    val i = key.toIntOrNull() ?: continue
                    val v = tp.optJSONObject(key) ?: continue
                    if (i in 0 until cols * rows) {
                        props[i] = TileProps(
                            opacity = if (v.optDouble("opacity", 1.0).isFinite()) v.optDouble("opacity", 1.0).coerceIn(0.0, 1.0) else 1.0,
                            solid = if (v.has("solid")) v.optBoolean("solid") else null,
                            damage = if (v.has("damage")) v.optInt("damage").coerceIn(0, 9999) else null,
                        )
                    }
                }
            }
            val lv = LevelData(
                cols, rows, tiles,
                spawnC = if (ok) sp!!.getInt("c") else 2,
                spawnR = if (ok) sp!!.getInt("r") else maxOf(0, rows - 3),
                texts = texts,
                tileProps = props,
                drownable = d.optBoolean("drownable", false),
                killsRequired = if (!d.isNull("killsRequired")) d.optInt("killsRequired", 0).coerceIn(0, 999) else 0,
            )
            lv.buildTextSolid()
            return lv
        }

        fun cleanText(t: JSONObject, cols: Int, rows: Int): TextBlock? {
            fun int(v: Double?, lo: Int, hi: Int, d: Int) = if (v != null && v.isFinite()) v.roundToInt().coerceIn(lo, hi) else d
            fun hex(v: String?, d: String?): String? = if (v != null && Regex("^#[0-9a-fA-F]{6}$").matches(v)) v else d
            val c = int(t.optDouble("c", 0.0), 0, cols - 1, 0)
            val r = int(t.optDouble("r", 0.0), 0, rows - 1, 0)
            val fonts = setOf("pixel", "sans", "serif", "mono", "bold", "hand")
            val aligns = setOf("left", "center", "right")
            val bgRaw = if (t.isNull("bg") || !t.has("bg")) null else t.optString("bg")
            return TextBlock(
                c = c, r = r,
                w = minOf(int(t.optDouble("w", 5.0), 1, 40, 5), cols - c),
                h = minOf(int(t.optDouble("h", 2.0), 1, 20, 2), rows - r),
                text = t.optString("text", "").take(400),
                font = if (t.optString("font") in fonts) t.getString("font") else "sans",
                size = int(t.optDouble("size", 18.0), 8, 72, 18),
                color = hex(t.optString("color"), "#1b2233")!!,
                opacity = t.optDouble("opacity", 1.0).let { if (it.isFinite()) it.coerceIn(0.1, 1.0) else 1.0 },
                solid = t.optBoolean("solid", false),
                outline = t.optBoolean("outline", false),
                align = if (t.optString("align") in aligns) t.getString("align") else "center",
                bg = hex(bgRaw, null),
            )
        }

        private fun Double.roundToInt(): Int = kotlin.math.round(this).toInt()
    }
}

object LevelStore {
    const val SAVE_KEY = "rushtale.level.v2"
    const val STYLE_KEY = "rushtale.ballerStyle.v1"

    fun saveLevel(ctx: Context, json: String) {
        ctx.getSharedPreferences("rushtale", Context.MODE_PRIVATE).edit().putString(SAVE_KEY, json).apply()
    }

    fun loadLevelJson(ctx: Context): String? =
        ctx.getSharedPreferences("rushtale", Context.MODE_PRIVATE).getString(SAVE_KEY, null)

    fun assetLevel(ctx: Context, name: String): LevelData {
        val text = ctx.assets.open("levels/$name").bufferedReader().use { it.readText() }
        return LevelData.fromJson(text)!!
    }
}
