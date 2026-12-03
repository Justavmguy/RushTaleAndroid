package com.rushtale.game

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// Compose overlays replacing the web game's DOM dialogs.

@Composable
fun AccountDialog(ctx: Context, onClose: () -> Unit) {
    var mode by remember { mutableStateOf(if (FirebaseApi.signedIn) "signed" else "signup") }
    var username by remember { mutableStateOf(if (FirebaseApi.signedIn) FirebaseApi.username ?: "" else "") }
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showFriends by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.9f).padding(16.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(4.dp, Color.Black)
        ) {
            if (showFriends) {
                FriendsDialogBody(ctx, onBack = { showFriends = false })
            } else {
                Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        when (mode) {
                            "signed" -> "Player account"
                            "signup" -> "Create account"
                            else -> "Sign in"
                        },
                        fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when (mode) {
                            "signed" -> "Signed in as ${FirebaseApi.username}. Your game data syncs to your account."
                            "signup" -> "Create a username and password. Use at least 6 characters for the password."
                            else -> "Enter your username and password."
                        },
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    if (mode != "signed") {
                        OutlinedTextField(
                            value = username, onValueChange = { username = it },
                            label = { Text("Username") }, singleLine = true,
                            enabled = !busy, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = password, onValueChange = { password = it },
                            label = { Text("Password") }, singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            enabled = !busy, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val name = username.trim()
                                if (!Regex("^[a-zA-Z0-9_-]{3,20}$").matches(name)) { status = "Username must be 3–20 characters using letters, numbers, _ or -."; return@Button }
                                if (password.length < 6) { status = "Password must be at least 6 characters."; return@Button }
                                busy = true; status = "Please wait…"
                                if (mode == "signup") {
                                    val editorJson = LevelStore.loadLevelJson(ctx)
                                    val profileFields = org.json.JSONObject()
                                        .put("username", name)
                                        .put("pfp", "")
                                        .put("gameData", org.json.JSONObject().put("editor", editorJson ?: "").put("selected", Game.selected))
                                    FirebaseApi.createAccount(ctx, name, password, profileFields) { err ->
                                        busy = false
                                        if (err != null) status = err
                                        else { Game.saveAccountData(); onClose() }
                                    }
                                } else {
                                    FirebaseApi.signIn(ctx, name, password) { err ->
                                        busy = false
                                        if (err != null) status = err else onClose()
                                    }
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (mode == "signup") "Create account" else "Sign in") }
                        TextButton(onClick = { mode = if (mode == "signup") "signin" else "signup"; status = "" }) {
                            Text(if (mode == "signup") "Sign in instead" else "Create account instead")
                        }
                    } else {
                        Button(onClick = {
                            Game.saveAccountData()
                            FirebaseApi.signOut(ctx) {
                                username = ""; mode = "signin"; onClose()
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { showFriends = true }, modifier = Modifier.fillMaxWidth()) { Text("Friends") }
                    }
                    if (status.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(status, color = Color.Red, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { Game.saveAccountData(); onClose() }, modifier = Modifier.align(Alignment.End)) { Text("Close") }
                }
            }
        }
    }
}

@Composable
fun FriendsDialogBody(ctx: Context, onBack: () -> Unit) {
    var data by remember { mutableStateOf(FirebaseApi.FriendData()) }
    var status by remember { mutableStateOf("Loading friends…") }
    var search by remember { mutableStateOf("") }

    fun refresh() {
        status = "Loading friends…"
        FirebaseApi.getFriendData { d ->
            data = d
            status = "Requests and friends are saved to your account."
        }
    }
    LaunchedEffect(Unit) { refresh() }

    Column(Modifier.padding(20.dp)) {
        Text("Friends", fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row {
            OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Username") }, modifier = Modifier.weight(1f), singleLine = true)
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                if (search.isBlank()) { status = "Enter a username first."; return@Button }
                FirebaseApi.sendFriendRequest(search.trim()) { err ->
                    status = err ?: "Friend request sent!"
                    if (err == null) search = ""
                    refresh()
                }
            }) { Text("Send") }
        }
        Spacer(Modifier.height(8.dp))
        Text(status, fontSize = 12.sp, color = Color.DarkGray)
        LazyColumn(Modifier.height(320.dp)) {
            if (data.incoming.isEmpty()) item { Text("No incoming requests.", fontSize = 13.sp) }
            items(data.incoming) { r ->
                FriendRow("${r.optString("fromName")}", "Accept", "Decline", {
                    FirebaseApi.acceptFriendRequest(r) { refresh() }
                }, {
                    FirebaseApi.declineFriendRequest(r) { refresh() }
                })
            }
            if (data.outgoing.isEmpty()) item { Text("No sent requests.", fontSize = 13.sp) }
            items(data.outgoing) { r ->
                FriendRow("${r.optString("toName")} (pending)", "Cancel", null, {
                    FirebaseApi.cancelFriendRequest(r) { refresh() }
                }, null)
            }
            if (data.friends.isEmpty()) item { Text("No friends yet.", fontSize = 13.sp) }
            items(data.friends) { f ->
                val members = f.optJSONObject("names")
                var name = "Rush Tale player"
                if (members != null) {
                    val keys = members.keys()
                    for (k in keys) if (k != FirebaseApi.uid) name = members.optString(k)
                }
                FriendRow(name, null, null, null, null)
            }
        }
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.End)) { Text("Back") }
    }
}

@Composable
fun FriendRow(label: String, btn1: String?, btn2: String?, on1: (() -> Unit)?, on2: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (btn1 != null && on1 != null) TextButton(onClick = on1) { Text(btn1) }
        if (btn2 != null && on2 != null) TextButton(onClick = on2) { Text(btn2) }
    }
}

@Composable
fun UserLevelsDialog(ctx: Context, onClose: () -> Unit) {
    var tab by remember { mutableStateOf("published") }
    var items by remember { mutableStateOf<List<org.json.JSONObject>>(emptyList()) }
    var status by remember { mutableStateOf("Loading…") }
    var showForm by remember { mutableStateOf(false) }
    var publishResult by remember { mutableStateOf<String?>(null) }

    fun load() {
        if (!FirebaseApi.signedIn) { status = "Sign in to use User-made levels."; items = emptyList(); return }
        status = "Loading…"
        if (tab == "admin") {
            FirebaseApi.listPendingReviews { err, list -> status = err ?: (if (list.isEmpty()) "No levels are waiting for review." else "Review published levels below."); items = list }
        } else {
            FirebaseApi.listUserLevels(tab) { err, list ->
                status = err ?: (if (list.isEmpty()) (if (tab == "beta") "No beta levels yet." else "No published user-made levels yet.") else "")
                items = list
            }
        }
    }
    LaunchedEffect(tab) { load() }

    fun play(item: org.json.JSONObject, from: String) {
        val parsed = LevelData.fromJson(item.optString("levelJson"))
        if (parsed == null) { status = "This level file is invalid."; return }
        activeCommunityLevel = item
        Game.level = parsed
        onClose()
        Game.startGame(from)
    }

    Game.onCommunityWin = {
        val item = activeCommunityLevel
        if (Game.returnTo == "userLevelTest" && pendingUserPublish != null) {
            val data = pendingUserPublish!!
            pendingUserPublish = null
            FirebaseApi.publishBeatenLevel(data) { id -> Game.notify(if (id != null) "Published! Your level is ID $id." else "Could not publish this level.") }
        } else if (Game.returnTo == "userBeta" && item != null && item.optString("status") == "beta") {
            activeCommunityLevel = null
            FirebaseApi.publishVerifiedBeta(item.optString("__id")) { id ->
                Game.notify(if (id != null) "Beta beaten and published as ID $id! It still needs Owner approval for a Verified tag." else "Could not publish this level.")
            }
        }
    }

    if (showForm) {
        PublishFormBody(
            onSubmit = { data, verified ->
                if (!verified) {
                    FirebaseApi.submitUserLevel(data, "beta") { err ->
                        showForm = false
                        publishResult = err ?: "Your level is now in the Beta section!"
                        tab = "beta"; load()
                    }
                } else {
                    pendingUserPublish = data
                    Game.level = Game.editorLevel
                    showForm = false
                    onClose()
                    Game.startGame("userLevelTest")
                    Game.notify("Beat your level to publish it!")
                }
            },
            onCancel = { showForm = false }
        )
        return
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).padding(12.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(4.dp, Color.Black)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("User-made Levels", fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("published" to "Published", "beta" to "Beta", "publish" to "Publish").forEach { (id, label) ->
                        if (id == "admin" && !FirebaseApi.isAdmin) return@forEach
                        FilterChip(selected = tab == id, onClick = { if (id == "publish") { if (!FirebaseApi.signedIn) { status = "Sign in first to publish a level." } else showForm = true } else { tab = id; showForm = false } }, label = { Text(label, fontSize = 12.sp) })
                    }
                    if (FirebaseApi.isAdmin) FilterChip(selected = tab == "admin", onClick = { tab = "admin"; showForm = false }, label = { Text("Admin", fontSize = 12.sp) })
                }
                if (publishResult != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(publishResult!!, color = Color(0xFF176B32), fontSize = 12.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(status, fontSize = 12.sp, color = Color.DarkGray)
                Spacer(Modifier.height(6.dp))
                LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 320.dp)) {
                    items(items) { item ->
                        val verified = item.optBoolean("verified")
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).background(Color(0xFFF4F6F0), RoundedCornerShape(8.dp)).padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    (if (item.optString("levelNumber").isNotEmpty()) "ID ${item.optString("levelNumber")}" else "BETA") +
                                        " · " + item.optString("name", "Untitled"),
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 14.sp
                                )
                                if (tab == "published") {
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (verified) "✓ Verified" else "Not verified", fontSize = 10.sp, color = if (verified) Color(0xFF176B32) else Color.Gray)
                                }
                            }
                            Text(item.optString("description", "No description"), fontSize = 12.sp)
                            Text("by ${item.optString("author", "Unknown")}", fontSize = 11.sp, color = Color(0xFF727B6D))
                            Row {
                                Button(onClick = {
                                    when {
                                        tab == "admin" -> play(item, "userBeta")
                                        else -> play(item, if (item.optString("status") == "beta") "userBeta" else "userLevel")
                                    }
                                }) { Text(if (tab == "admin") "Play" else "Play", fontSize = 12.sp) }
                                if (tab == "admin") {
                                    Spacer(Modifier.width(8.dp))
                                    Button(onClick = {
                                        FirebaseApi.approveLevel(item.optString("__id")) { load() }
                                    }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF378B43))) { Text("Approve", fontSize = 12.sp) }
                                }
                            }
                        }
                    }
                }
                TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text("Close") }
            }
        }
    }
}

var activeCommunityLevel: org.json.JSONObject? = null
var pendingUserPublish: org.json.JSONObject? = null

@Composable
fun PublishFormBody(onSubmit: (org.json.JSONObject, Boolean) -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var iconUrl by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val bmp = android.provider.MediaStore.Images.Media.getBitmap(Game.ctx!!.contentResolver, uri)
                val scaled = Bitmap.createScaledBitmap(bmp, 96, 96, true)
                iconUrl = FirebaseApi.bitmapToDataUrl(scaled)
                status = "Icon ready!"
            } catch (e: Exception) { status = "That image could not be opened." }
        }
    }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.9f).padding(16.dp),
            shape = RoundedCornerShape(14.dp), color = Color.White,
            border = androidx.compose.foundation.BorderStroke(4.dp, Color.Black)
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("Publish level", fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Level name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(onClick = { picker.launch("image/*") }) { Text("Choose level icon") }
                if (iconUrl.isNotEmpty()) Text("Icon ready!", fontSize = 12.sp, color = Color(0xFF176B32))
                if (status.isNotEmpty()) Text(status, fontSize = 12.sp, color = Color.Red)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (name.isBlank()) { status = "Give your level a name first."; return@Button }
                        if (iconUrl.isEmpty()) { status = "Choose a PNG or JPG level icon first."; return@Button }
                        val data = org.json.JSONObject()
                            .put("name", name.trim())
                            .put("description", description.trim())
                            .put("iconUrl", iconUrl)
                            .put("levelJson", Game.level?.toJson() ?: "")
                        onSubmit(data, false)
                    }) { Text("Submit to Beta") }
                    Button(onClick = {
                        if (name.isBlank()) { status = "Give your level a name first."; return@Button }
                        if (iconUrl.isEmpty()) { status = "Choose a PNG or JPG level icon first."; return@Button }
                        val data = org.json.JSONObject()
                            .put("name", name.trim())
                            .put("description", description.trim())
                            .put("iconUrl", iconUrl)
                            .put("levelJson", Game.level?.toJson() ?: "")
                        onSubmit(data, true)
                    }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF378B43))) { Text("Verified run") }
                    TextButton(onClick = onCancel) { Text("Cancel") }
                }
            }
        }
    }
}

@Composable
fun TextEditDialog(t: TextBlock, onDone: () -> Unit) {
    var text by remember { mutableStateOf(t.text) }
    Dialog(onDismissRequest = onDone) {
        Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(3.dp, Color.Black)) {
            Column(Modifier.padding(20.dp)) {
                Text("Edit text block", fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = text, onValueChange = { text = it.take(400) }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDone) { Text("Cancel") }
                    Button(onClick = { t.text = text; onDone() }) { Text("OK") }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(ctx: Context, onDismiss: () -> Unit) {
    var musicOn by remember { mutableStateOf(Music.isOn) }
    var volume by remember { mutableStateOf(Music.currentVolume) }
    var hasCustom by remember { mutableStateOf(Music.hasCustom) }
    var status by remember { mutableStateOf("") }
    var editorJson by remember { mutableStateOf<String?>(null) }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                val loaded = text?.let { LevelData.fromJson(it) }
                if (loaded != null) {
                    Game.editorLevel = loaded; Game.level = loaded
                    LevelStore.saveLevel(ctx, loaded.toJson())
                    Game.focusEditor()
                    Game.notify("Level imported")
                    onDismiss()
                } else status = "Couldn't read that file"
            } catch (e: Exception) { status = "Couldn't read that file" }
        }
    }

    val exportSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri)?.write((editorJson ?: Game.level?.toJson() ?: "").toByteArray())
                Game.notify("Level exported")
            } catch (e: Exception) { status = "Could not export the level" }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(4.dp, Color.Black)) {
            Column(Modifier.padding(20.dp)) {
                Text("Settings", fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Background music", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Button(onClick = { musicOn = !musicOn; Music.setOn(musicOn, ctx) }) {
                        Text(if (musicOn) "♫ Music: ON" else "♫ Music: OFF")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Volume", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("$volume%")
                }
                Slider(value = volume.toFloat(), onValueChange = { volume = it.toInt(); Music.setVolume(volume, ctx) }, valueRange = 0f..100f)
                Spacer(Modifier.height(12.dp))
                Text("Custom music", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
                    if (uri != null) {
                        Music.setCustom(ctx, uri)
                        hasCustom = Music.hasCustom
                        status = "Custom music set."
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { musicPicker.launch("audio/*") }) { Text("Choose file") }
                    if (hasCustom) Button(onClick = { Music.restoreOriginal(ctx); hasCustom = false }) { Text("Use original") }
                }
                Spacer(Modifier.height(16.dp))
                Text("Level file", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { editorJson = Game.level?.toJson(); exportSaver.launch("rush-tale-level.json") }) { Text("Export") }
                    Button(onClick = { importPicker.launch("application/json") }) { Text("Import") }
                }
                if (status.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(status, color = Color.Red, fontSize = 12.sp)
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done") }
            }
        }
    }
}
