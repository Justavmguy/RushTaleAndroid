package com.rushtale.game

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Firebase access over REST, using the same project as the web game
// (accounts are username@rushtale.firebaseapp.com; data lives in Firestore).

class ProfileData(val username: String, val pfp: String, val gameData: Map<String, Any>?)

object FirebaseApi {
    const val API_KEY = "AIzaSyCzmQ9D5SWDW-HjCpHEGfRWX5pVYWuKO7M"
    const val PROJECT_ID = "rushtale"
    const val OWNER_ADMIN_UID = "ikAh0Kc0yMeV5q6DmOgaiMEkKQ93"
    const val BASE = "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)/documents"

    var idToken: String? = null
    var refreshToken: String? = null
    var uid: String? = null
    var profile: ProfileData? = null
    var pfpBitmap: Bitmap? = null
    var isBusy = false

    private val main = Handler(Looper.getMainLooper())
    fun onMain(f: () -> Unit) { main.post(f) }

    val signedIn: Boolean get() = idToken != null
    val isAdmin: Boolean get() = uid == OWNER_ADMIN_UID
    val username: String? get() = profile?.username

    fun emailFor(name: String) = "${name.lowercase(Locale.ROOT)}@rushtale.firebaseapp.com"

    fun saveTokens(ctx: android.content.Context) {
        ctx.getSharedPreferences("rushtale", android.content.Context.MODE_PRIVATE).edit()
            .putString("fb.idToken", idToken).putString("fb.refreshToken", refreshToken)
            .putString("fb.uid", uid).apply()
    }

    fun loadSession(ctx: android.content.Context, onReady: () -> Unit) {
        val prefs = ctx.getSharedPreferences("rushtale", android.content.Context.MODE_PRIVATE)
        refreshToken = prefs.getString("fb.refreshToken", null)
        uid = prefs.getString("fb.uid", null)
        idToken = prefs.getString("fb.idToken", null)
        if (refreshToken == null) { onReady(); return }
        // validate/refresh the token, then load the profile
        refresh({ loadProfile { onReady() } }, { _ -> signOutLocal(ctx); onReady() })
    }

    private fun refresh(onOk: () -> Unit, onFail: (String) -> Unit) {
        bg({
            val body = "grant_type=refresh_token&refresh_token=$refreshToken"
            val json = httpJson("https://securetoken.googleapis.com/v1/token?key=$API_KEY", "POST", body, "application/x-www-form-urlencoded")
            json ?: return@bg null
            if (json.has("error")) return@bg null
            JSONObject().put("idToken", json.getString("id_token"))
                .put("refreshToken", json.getString("refresh_token"))
                .put("localId", json.getString("user_id"))
        }).invoke { result ->
            if (result == null) onFail("refresh failed")
            else {
                idToken = result.getString("idToken")
                refreshToken = result.getString("refreshToken")
                uid = result.getString("localId")
                onOk()
            }
        }
    }

    fun signOutLocal(ctx: android.content.Context) {
        idToken = null; refreshToken = null; uid = null; profile = null; pfpBitmap = null
        ctx.getSharedPreferences("rushtale", android.content.Context.MODE_PRIVATE).edit()
            .remove("fb.idToken").remove("fb.refreshToken").remove("fb.uid").apply()
        onMain { notifySignedOut() }
    }

    private fun notifySignedOut() {
        onUserChanged(null, null)
    }

    // called after auth state changes to hand the profile to the game
    fun onUserChanged(userUid: String?, profileData: ProfileData?) {
        if (userUid == null) {
            Game.restoreFromCloud(null, null, null)
        } else {
            val gd = profileData?.gameData
            Game.restoreFromCloud(gd?.get("editor") as? String, (gd?.get("selected") as? Number)?.toInt(), gd?.get("ballerStyle") as? Map<String, Any>)
        }
    }

    fun createAccount(ctx: android.content.Context, name: String, password: String, profileFields: JSONObject, onDone: (String?) -> Unit) {
        bg({
            val body = JSONObject().put("email", emailFor(name)).put("password", password).put("returnSecureToken", true)
            val json = httpJson("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$API_KEY", "POST", body.toString(), "application/json")
                ?: return@bg JSONObject().put("__error", "Could not reach the network.")
            if (json.has("error")) {
                val msg = json.optJSONObject("error")?.optJSONArray("message")?.optString(0) ?: json.optString("error")
                return@bg JSONObject().put("__error", when {
                    msg.contains("EMAIL_EXISTS") -> "That username is already taken. Try signing in instead."
                    msg.contains("WEAK_PASSWORD") -> "Password must be at least 6 characters."
                    else -> msg
                })
            }
            json.put("__name", name)
        }).invoke { result ->
            if (result == null || result.has("__error")) {
                onDone(result?.optString("__error") ?: "Please try again.")
            } else {
                idToken = result.getString("idToken")
                refreshToken = result.getString("refreshToken")
                uid = result.getString("localId")
                saveTokens(ctx)
                setDoc("users/$uid", profileFields) { err ->
                    if (err != null) onDone(err)
                    else { loadProfile(onDone) }
                }
            }
        }
    }

    fun signIn(ctx: android.content.Context, name: String, password: String, onDone: (String?) -> Unit) {
        bg({
            val body = JSONObject().put("email", emailFor(name)).put("password", password).put("returnSecureToken", true)
            val json = httpJson("https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=$API_KEY", "POST", body.toString(), "application/json")
                ?: return@bg JSONObject().put("__error", "Could not reach the network.")
            if (json.has("error")) {
                val msg = json.optJSONObject("error")?.optJSONArray("message")?.optString(0) ?: json.optString("error")
                return@bg JSONObject().put("__error", when {
                    msg.contains("EMAIL_NOT_FOUND") || msg.contains("INVALID_PASSWORD") || msg.contains("INVALID_LOGIN_CREDENTIALS") ->
                        "Invalid username or password."
                    msg.contains("OPERATION_NOT_ALLOWED") ->
                        "Email/Password sign-in is not enabled for this Firebase project."
                    else -> msg
                })
            }
            json.put("__name", name)
        }).invoke { result ->
            if (result == null || result.has("__error")) onDone(result?.optString("__error") ?: "Please try again.")
            else {
                idToken = result.getString("idToken")
                refreshToken = result.getString("refreshToken")
                uid = result.getString("localId")
                saveTokens(ctx)
                loadProfile(onDone)
            }
        }
    }

    fun signOut(ctx: android.content.Context, onDone: (String?) -> Unit) {
        signOutLocal(ctx)
        onDone(null)
    }

    fun loadProfile(onDone: (String?) -> Unit) {
        val u = uid ?: return
        bg({
            val json = httpJson("$BASE/users/$u", "GET", null, null) ?: return@bg null
            val fields = json.optJSONObject("fields")
            val username = fields?.optJSONObject("username")?.optString("stringValue") ?: (u + "@rushtale")
            val pfp = fields?.optJSONObject("pfp")?.optString("stringValue") ?: ""
            val gameData = fields?.optJSONObject("gameData")?.let { fromValue(it) as? Map<String, Any> }
            JSONObject().put("username", username).put("pfp", pfp).put("gameData", JSONObject(gameData ?: emptyMap<String, Any>()))
        }).invoke { result ->
            if (result != null) {
                profile = ProfileData(result.getString("username"), result.optString("pfp"), jsonToMap(result.optJSONObject("gameData")))
                pfpBitmap = decodeDataUrl(profile?.pfp)
                ensureUsername(profile!!.username)
                onMain { onUserChanged(uid, profile) }
            }
            onDone(null)
        }
    }

    fun ensureUsername(name: String) {
        val u = uid ?: return
        val key = name.trim().lowercase(Locale.ROOT)
        getDoc("usernames/$key") { existing ->
            if (existing == null) {
                setDoc("usernames/$key", JSONObject().put("uid", u).put("username", name)) { }
            }
        }
    }

    fun saveProfile(editorJson: String?, selected: Int, style: Map<String, Any>) {
        val u = uid ?: return
        val gameData = JSONObject()
        if (editorJson != null) gameData.put("editor", editorJson)
        gameData.put("selected", selected)
        gameData.put("ballerStyle", JSONObject(style.mapValues { it.value.toString() }))
        setDocMask("users/$u", JSONObject().put("gameData", gameData), listOf("gameData")) { }
    }

    // ---- Friends ----
    fun sendFriendRequest(name: String, onDone: (String?) -> Unit) {
        val u = uid ?: return onDone("Sign in first.")
        val key = name.trim().lowercase(Locale.ROOT)
        getDoc("usernames/$key") { found ->
            if (found == null) return@getDoc onDone("No player has that username.")
            val targetUid = found.optJSONObject("fields")?.optJSONObject("uid")?.optString("stringValue") ?: return@getDoc onDone("No player has that username.")
            val targetName = found.optJSONObject("fields")?.optJSONObject("username")?.optString("stringValue") ?: key
            if (targetUid == u) return@getDoc onDone("You cannot friend request yourself.")
            val pair = listOf(u, targetUid).sorted().joinToString("_")
            getDoc("friendships/$pair") { friendship ->
                if (friendship != null) return@getDoc onDone("You are already friends.")
                val requestId = "${u}_$targetUid"
                getDoc("friendRequests/$requestId") { existing ->
                    if (existing != null) return@getDoc onDone("You already sent this request.")
                    setDoc("friendRequests/$requestId", JSONObject()
                        .put("fromUid", u).put("toUid", targetUid)
                        .put("fromName", username ?: u)
                        .put("toName", targetName)
                        .put("status", "pending")
                        .put("createdAt", nowSeconds())) { err -> onDone(err) }
                }
            }
        }
    }

    fun getFriendData(onDone: (FriendData) -> Unit) {
        val u = uid ?: return onDone(FriendData())
        val inc = mutableListOf<JSONObject>(); val out = mutableListOf<JSONObject>(); val fr = mutableListOf<JSONObject>()
        var pending = 3
        fun done() { if (--pending == 0) onMain { onDone(FriendData(inc, out, fr)) } }
        runQuery("friendRequests", listOf(("toUid" to u), ("status" to "pending"))) { docs -> docs?.let { inc.addAll(it) }; done() }
        runQuery("friendRequests", listOf(("fromUid" to u), ("status" to "pending"))) { docs -> docs?.let { out.addAll(it) }; done() }
        runQuery("friendships", listOf(("members" to u))) { docs -> docs?.let { fr.addAll(it) }; done() }
    }

    class FriendData(val incoming: List<JSONObject> = emptyList(), val outgoing: List<JSONObject> = emptyList(), val friends: List<JSONObject> = emptyList())

    fun acceptFriendRequest(request: JSONObject, onDone: (String?) -> Unit) {
        val u = uid ?: return onDone("Sign in first.")
        val fromUid = request.optString("fromUid"); val toUid = request.optString("toUid")
        if (toUid != u) return onDone("That request is not for this account.")
        val pair = listOf(fromUid, toUid).sorted().joinToString("_")
        val names = JSONObject().put(fromUid, request.optString("fromName")).put(toUid, username ?: u)
        setDoc("friendships/$pair", JSONObject()
            .put("members", JSONArray().put(fromUid).put(toUid))
            .put("fromUid", fromUid).put("toUid", toUid)
            .put("names", names).put("createdAt", nowSeconds())) { err ->
            if (err != null) onDone(err)
            else deleteDoc("friendRequests/${request.optString("__id")}") { onDone(null) }
        }
    }

    fun declineFriendRequest(request: JSONObject, onDone: (String?) -> Unit) =
        deleteDoc("friendRequests/${request.optString("__id")}", onDone)

    fun cancelFriendRequest(request: JSONObject, onDone: (String?) -> Unit) =
        deleteDoc("friendRequests/${request.optString("__id")}", onDone)

    // ---- User levels ----
    fun listUserLevels(status: String, onDone: (String?, List<JSONObject>) -> Unit) {
        if (!signedIn) return onDone("Sign in to browse user-made levels.", emptyList())
        bg {
            val json = httpJson("$BASE/userLevels?pageSize=300", "GET", null, null) ?: return@bg emptyList<JSONObject>()
            val docs = json.optJSONArray("documents") ?: return@bg emptyList<JSONObject>()
            val out = mutableListOf<JSONObject>()
            for (i in 0 until docs.length()) {
                val d = docs.getJSONObject(i)
                val item = docToItem(d)
                if (item.optString("status") == status) out.add(item)
            }
            out.sortedByDescending { it.optLong("createdAtSec") }
        }.invoke { result -> onMain { onDone(null, result ?: emptyList()) } }
    }

    fun docToItem(d: JSONObject): JSONObject {
        val fields = d.optJSONObject("fields") ?: JSONObject()
        val item = JSONObject()
        for (k in fields.keys()) {
            val v = fields.opt(k) ?: continue
            when {
                v is JSONObject && v.has("stringValue") -> item.put(k, v.optString("stringValue"))
                v is JSONObject && v.has("integerValue") -> item.put(k, v.optLong("integerValue"))
                v is JSONObject && v.has("doubleValue") -> item.put(k, v.optDouble("doubleValue"))
                v is JSONObject && v.has("booleanValue") -> item.put(k, v.optBoolean("booleanValue"))
                v is JSONObject && v.has("mapValue") -> item.put(k, fromValue(v.optJSONObject("mapValue") ?: JSONObject()))
            }
        }
        item.put("__id", d.optString("name").substringAfterLast('/'))
        val createdAt = fields.optJSONObject("createdAt")
        val sec = when {
            createdAt?.has("timestampValue") == true -> parseTsSeconds(createdAt.optString("timestampValue"))
            createdAt?.has("integerValue") == true -> createdAt.optLong("integerValue")
            else -> 0L
        }
        item.put("createdAtSec", sec)
        return item
    }

    fun parseTsSeconds(ts: String): Long = try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        sdf.parse(ts.take(19))?.time?.div(1000) ?: 0L
    } catch (e: Exception) { 0L }

    fun hasVerifiedLevel(onDone: (Boolean) -> Unit) {
        val u = uid ?: return onDone(false)
        listUserLevels("published") { _, items ->
            onDone(items.any { it.optString("authorUid") == u && it.optBoolean("verified") })
        }
    }

    fun listPendingReviews(onDone: (String?, List<JSONObject>) -> Unit) {
        if (!isAdmin) return onDone("Only the Owner account can review levels.", emptyList())
        listUserLevels("published") { err, items ->
            onDone(err, items.filter { !it.optBoolean("verified") })
        }
    }

    fun approveLevel(levelId: String, onDone: (String?) -> Unit) {
        if (!isAdmin) return onDone("Only the Owner account can approve levels.")
        setDocMask("userLevels/$levelId", JSONObject()
            .put("verified", true)
            .put("verifiedBy", username ?: "Owner")
            .put("verifiedByUid", uid ?: "")
            .put("verifiedAt", nowSeconds()),
            listOf("verified", "verifiedBy", "verifiedByUid", "verifiedAt"), onDone)
    }

    fun submitUserLevel(data: JSONObject, status: String, onDone: (String?) -> Unit) {
        val u = uid ?: return onDone("Sign in before publishing a level.")
        data.put("status", status).put("verified", false)
            .put("authorUid", u).put("author", username ?: u)
            .put("createdAt", nowSeconds())
        postDoc("userLevels", data) { id -> onDone(id) }
    }

    // Publishes a beaten beta: assigns the next level number. Optimistic counter (retry on conflict).
    fun publishVerifiedBeta(levelId: String, onDone: (String?) -> Unit) {
        val u = uid ?: return onDone("Sign in to publish a beta level.")
        getDoc("userLevels/$levelId") { beta ->
            if (beta == null) return@getDoc onDone("That beta level no longer exists.")
            val fields = beta.optJSONObject("fields") ?: return@getDoc onDone("That beta level no longer exists.")
            if (fields.optJSONObject("status")?.optString("stringValue") != "beta") return@getDoc onDone("This level has already been published.")
            if (fields.optJSONObject("authorUid")?.optString("stringValue") == u) return@getDoc onDone("The creator cannot beat and publish their own beta. Ask another player to beat it.")
            nextLevelNumber { assigned ->
                if (assigned == null) return@nextLevelNumber onDone("Could not assign a level id.")
                setDocMask("userLevels/$levelId", JSONObject()
                    .put("status", "published").put("levelNumber", assigned)
                    .put("verified", false)
                    .put("publishedBy", username ?: u).put("publishedByUid", u)
                    .put("publishedAt", nowSeconds()),
                    listOf("status", "levelNumber", "verified", "publishedBy", "publishedByUid", "publishedAt")) { err ->
                    onDone(err ?: assigned)
                }
            }
        }
    }

    fun publishBeatenLevel(data: JSONObject, onDone: (String?) -> Unit) {
        val u = uid ?: return onDone("Sign in before publishing a level.")
        nextLevelNumber { assigned ->
            if (assigned == null) return@nextLevelNumber onDone("Could not assign a level id.")
            data.put("status", "published").put("levelNumber", assigned).put("verified", false)
                .put("authorUid", u).put("author", username ?: u).put("createdAt", nowSeconds())
            setDoc("userLevels/level-$assigned", data) { err -> onDone(err ?: assigned) }
        }
    }

    private fun nextLevelNumber(onDone: (String?) -> Unit) {
        bg {
            val json = httpJson("$BASE/meta/userLevelCounter", "GET", null, null)
            val next = json?.optJSONObject("fields")?.optJSONObject("nextId")?.optLong("integerValue")?.coerceAtLeast(4) ?: 4
            setDoc("meta/userLevelCounter", JSONObject().put("nextId", next + 1)) { }
            next
        }.invoke { next -> onMain { onDone(String.format("%02d", next ?: 4)) } }
    }

    fun nowSeconds(): Long = System.currentTimeMillis() / 1000

    // ---- HTTP helpers (run on background threads) ----
    fun <T> bg(f: () -> T): Pending<T> {
        val p = Pending(f)
        return p
    }

    class Pending<T>(val f: () -> T) {
        fun invoke(onDone: (T?) -> Unit) {
            Thread {
                val r = try { f() } catch (_: Exception) { null }
                onDone(r)
            }.start()
        }
    }

    fun onMainSafe(f: () -> Unit) { main.post(f) }

    fun httpAny(url: String, method: String, body: String?, contentType: String?): Any? {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            if (idToken != null && url.startsWith(BASE)) conn.setRequestProperty("Authorization", "Bearer $idToken")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", contentType ?: "application/json")
                conn.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            conn.disconnect()
            if (text.isEmpty()) null
            else if (text.startsWith("[")) org.json.JSONTokener(text).nextValue()
            else JSONObject(text)
        } catch (e: Exception) { null }
    }

    fun httpJson(url: String, method: String, body: String?, contentType: String?): JSONObject? {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            if (idToken != null && url.startsWith(BASE)) conn.setRequestProperty("Authorization", "Bearer $idToken")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", contentType ?: "application/json")
                conn.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            conn.disconnect()
            if (text.isEmpty()) null else JSONObject(text)
        } catch (e: Exception) { null }
    }

    // ---- Firestore value helpers ----
    fun toValue(v: Any): JSONObject = when (v) {
        is String -> JSONObject().put("stringValue", v)
        is Int -> JSONObject().put("integerValue", v)
        is Long -> JSONObject().put("integerValue", v)
        is Double -> JSONObject().put("doubleValue", v)
        is Boolean -> JSONObject().put("booleanValue", v)
        is Map<*, *> -> JSONObject().put("mapValue", JSONObject().put("fields", toFields(v as Map<String, Any>)))
        else -> JSONObject().put("stringValue", v.toString())
    }

    fun toFields(map: Map<String, Any>): JSONObject {
        val o = JSONObject()
        for ((k, v) in map) o.put(k, toValue(v))
        return o
    }

    fun fromValue(v: JSONObject): Any = when {
        v.has("stringValue") -> v.optString("stringValue")
        v.has("integerValue") -> v.optLong("integerValue")
        v.has("doubleValue") -> v.optDouble("doubleValue")
        v.has("booleanValue") -> v.optBoolean("booleanValue")
        v.has("mapValue") -> jsonToMap(v.optJSONObject("mapValue")?.optJSONObject("fields") ?: JSONObject())
        v.has("arrayValue") -> {
            val arr = mutableListOf<Any>()
            val vals = v.optJSONObject("arrayValue")?.optJSONArray("values")
            if (vals != null) for (i in 0 until vals.length()) arr.add(fromValue(vals.getJSONObject(i)))
            arr
        }
        else -> v.toString()
    }

    fun jsonToMap(o: JSONObject?): Map<String, Any> {
        val m = mutableMapOf<String, Any>()
        if (o != null) for (k in o.keys()) m[k] = fromValue(o.opt(k) as? JSONObject ?: JSONObject())
        return m
    }

    fun getDoc(path: String, onDone: (JSONObject?) -> Unit) {
        bg { httpJson("$BASE/$path", "GET", null, null) }.invoke { r -> onMain { onDone(r) } }
    }

    fun setDoc(path: String, fields: JSONObject, onDone: (String?) -> Unit) {
        bg {
            val body = JSONObject().put("fields", fields)
            val r = httpJson("$BASE/$path", "PATCH", body.toString(), "application/json")
            if (r != null && !r.has("error")) null else r?.optJSONObject("error")?.optString("message") ?: "Could not reach the network."
        }.invoke { r -> onMain { onDone(r) } }
    }

    fun setDocMask(path: String, fields: JSONObject, mask: List<String>, onDone: (String?) -> Unit) {
        bg {
            val body = JSONObject().put("fields", fields)
            val maskQ = mask.joinToString("&") { "updateMask.fieldPaths=$it" }
            val r = httpJson("$BASE/$path?$maskQ", "PATCH", body.toString(), "application/json")
            if (r != null && !r.has("error")) null else r?.optJSONObject("error")?.optString("message") ?: "Could not reach the network."
        }.invoke { r -> onMain { onDone(r) } }
    }

    fun postDoc(collection: String, fields: JSONObject, onDone: (String?) -> Unit) {
        bg {
            val body = JSONObject().put("fields", fields)
            val r = httpJson("$BASE/$collection", "POST", body.toString(), "application/json")
            if (r != null && !r.has("error")) r.optString("name").substringAfterLast('/') ?: ""
            else r?.optJSONObject("error")?.optString("message") ?: "Could not reach the network."
        }.invoke { r -> onMain { onDone(r) } }
    }

    fun deleteDoc(path: String, onDone: (String?) -> Unit) {
        bg {
            val r = httpJson("$BASE/$path", "DELETE", null, null)
            if (r != null && !r.has("error")) null else r?.optJSONObject("error")?.optString("message") ?: "Could not reach the network."
        }.invoke { r -> onMain { onDone(r) } }
    }

    // Simple equality queries; array-contains for "members" is approximated client-side when needed.
    fun runQuery(collection: String, filters: List<Pair<String, Any>>, onDone: (List<JSONObject>?) -> Unit) {
        bg {
            val arr = JSONArray()
            val membersContains = filters.any { it.first == "members" && it.second is String }
            for ((field, value) in filters) {
                if (field == "members" && value is String) continue
                arr.put(JSONObject().put("fieldFilter", JSONObject()
                    .put("field", JSONObject().put("fieldPath", field))
                    .put("op", "EQUAL")
                    .put("value", toValue(value))))
            }
            val body = JSONObject().put("structuredQuery", JSONObject()
                .put("from", JSONArray().put(JSONObject().put("collectionId", collection)))
                .put("where", JSONObject().put("compositeFilter", JSONObject()
                    .put("op", "AND").put("filters", arr))))
            val r = httpAny("$BASE:runQuery", "POST", body.toString(), "application/json")
                ?: return@bg null
            val docs = mutableListOf<JSONObject>()
            if (r is JSONArray) {
                for (i in 0 until r.length()) {
                    val doc = r.optJSONObject(i)?.optJSONObject("document") ?: continue
                    docs.add(doc)
                }
            }
            if (membersContains) {
                docs.removeAll { d ->
                    val members = d.optJSONObject("fields")?.optJSONObject("members")
                    val list = members?.optJSONObject("arrayValue")?.optJSONArray("values")
                    list == null || (0 until list.length()).none { list.getJSONObject(i0(it)).optString("stringValue") == (filters.first { it.first == "members" }.second as String) }
                }
            }
            docs.map { docToItem(it) }
        }.invoke { r -> onMain { onDone(r) } }
    }

    private fun i0(i: Int) = i

    fun decodeDataUrl(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrEmpty() || !dataUrl.startsWith("data:image")) return null
        return try {
            val b64 = dataUrl.substringAfter("base64,")
            val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) { null }
    }

    fun bitmapToDataUrl(bmp: Bitmap): String {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 62, out)
        return "data:image/jpeg;base64," + android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
    }
}
