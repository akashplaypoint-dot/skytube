package com.edureminder.skytube.feature.tools

import android.app.Activity
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edureminder.skytube.core.common.Format
import com.edureminder.skytube.core.designsystem.QtIconButton
import com.edureminder.skytube.core.designsystem.QtTopBar
import com.edureminder.skytube.core.designsystem.icon.QtIcons
import com.edureminder.skytube.core.model.ContentType
import com.edureminder.skytube.core.model.DownloadTask
import com.edureminder.skytube.core.ui.EmptyBox
import com.edureminder.skytube.core.ui.LoadingBox
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun VaultScreen(onBack: () -> Unit, onOpenPlayer: () -> Unit) {
    val vm = koinViewModel<VaultViewModel>()
    val pin by vm.pin.collectAsStateWithLifecycle()
    val protection by vm.protection.collectAsStateWithLifecycle()
    val unlocked by vm.unlocked.collectAsStateWithLifecycle()
    var changing by remember { mutableStateOf(false) }
    var biometricError by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { vm.lock() } }
    Scaffold(
        topBar = {
            QtTopBar("Hidden", onBack, actions = {
                if (unlocked) TextButton(onClick = { changing = true }) { Text("Protection") }
            })
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when {
                pin == "loading" -> LoadingBox()
                protection == null || changing -> HiddenSetup(vm, onDone = { changing = false })
                !unlocked -> when (protection!!.method) {
                    HiddenAuthMethod.PIN -> {
                        val legacy = pin != "loading" && !pin.orEmpty().startsWith("PIN|")
                        PinPad(if (legacy) "Enter your PIN" else "Enter 6-digit password", digits = if (legacy) 4 else 6) { vm.tryUnlock(it) }
                    }
                    HiddenAuthMethod.PATTERN -> PatternPad("Draw your pattern") { vm.tryUnlock(it) }
                    HiddenAuthMethod.MATH -> PinPad(protection!!.question ?: "Solve the puzzle", digits = 2) { vm.tryUnlock(it) }
                    HiddenAuthMethod.BIOMETRIC -> BiometricGate(
                        onSuccess = vm::unlockBiometric,
                        onError = { biometricError = it },
                    )
                }
                else -> VaultContent(vm, onOpenPlayer)
            }
        }
    }
    biometricError?.let { message ->
        AlertDialog(onDismissRequest = { biometricError = null }, title = { Text("Biometric unlock unavailable") }, text = { Text(message) }, confirmButton = { TextButton(onClick = { biometricError = null }) { Text("OK") } })
    }
}

@Composable
private fun HiddenSetup(vm: VaultViewModel, onDone: () -> Unit) {
    var method by remember { mutableStateOf(HiddenAuthMethod.PIN) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(QtIcons.Lock, null, Modifier.size(52.dp), tint = MaterialTheme.colorScheme.primary)
        Text("Protect Hidden", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 12.dp))
        Text("Choose how private files should be unlocked.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 18.dp))
        listOf(HiddenAuthMethod.PIN, HiddenAuthMethod.PATTERN).forEach { option ->
            TextButton(onClick = { method = option }, modifier = Modifier.fillMaxWidth()) {
                Text(if (method == option) "✓  ${option.label}" else option.label)
            }
        }
        key(method) {
            when (method) {
                HiddenAuthMethod.PIN -> PinPad("Create a 6-digit password", confirmStep = true, digits = 6, fillScreen = false) {
                    vm.setProtection(method, it)
                    onDone()
                    true
                }
                HiddenAuthMethod.PATTERN -> PatternPad("Create a pattern", confirmStep = true) {
                    vm.setProtection(method, it)
                    onDone()
                    true
                }
                else -> Unit // Legacy Math/Biometric credentials remain unlockable, but cannot be newly selected.
            }
        }
    }
}

@Composable
private fun BiometricGate(
    heading: String = "Unlock Hidden with fingerprint or face",
    actionLabel: String = "Unlock",
    promptTitle: String = "Unlock Hidden",
    fillScreen: Boolean = true,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var started by remember { mutableStateOf(false) }
    Column(
        (if (fillScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(QtIcons.Lock, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        Text(heading, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
        Button(onClick = {
            if (started) return@Button
            val activity = context as? Activity
            if (Build.VERSION.SDK_INT < 28 || activity == null) { onError("This Android version does not provide biometric unlock."); return@Button }
            started = true
            val executor = activity.mainExecutor
            val prompt = android.hardware.biometrics.BiometricPrompt.Builder(activity)
                .setTitle(promptTitle)
                .setSubtitle("Use your fingerprint or face")
                .setNegativeButton("Cancel", executor) { _, _ -> started = false }
                .build()
            prompt.authenticate(CancellationSignal(), executor, object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) { onSuccess() }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) { started = false; onError(errString?.toString() ?: "Biometric authentication failed") }
            })
        }) { Text(actionLabel) }
    }
}

@Composable
private fun PatternPad(title: String, confirmStep: Boolean = false, onComplete: (String) -> Boolean) {
    var entered by remember { mutableStateOf("") }
    var first by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (confirmStep && first != null) "Confirm your pattern" else title, style = MaterialTheme.typography.titleMedium)
        Text(
            error ?: "Tap at least 4 dots in order, then continue",
            color = if (error == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(8.dp),
        )
        Text(entered.map { "●" }.joinToString(" "), fontSize = 22.sp, modifier = Modifier.padding(8.dp))
        repeat(3) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp), modifier = Modifier.padding(8.dp)) {
                repeat(3) { col ->
                    val value = (row * 3 + col + 1).toString()
                    Box(Modifier.size(68.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).combinedClickable(onClick = {
                        if (value !in entered) entered += value
                        error = null
                    }), contentAlignment = Alignment.Center) { Text(value, fontSize = 22.sp) }
                }
            }
        }
        Button(
            enabled = entered.length >= 4,
            onClick = {
                when {
                    confirmStep && first == null -> { first = entered; entered = ""; error = null }
                    confirmStep && first != entered -> { entered = ""; error = "Patterns don't match. Try again." }
                    onComplete(entered) -> { entered = ""; error = null }
                    else -> { entered = ""; error = "Wrong pattern. Try again." }
                }
            },
            modifier = Modifier.padding(top = 12.dp),
        ) {
            Text(if (!confirmStep) "Unlock" else if (first == null) "Continue" else "Confirm pattern")
        }
    }
}

@Composable
fun PinPad(title: String, confirmStep: Boolean = false, digits: Int = 6, fillScreen: Boolean = true, onComplete: (String) -> Boolean) {
    var entered by remember { mutableStateOf("") }
    var first by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    fun press(d: String) {
        if (entered.length >= digits) return
        entered += d
        error = null
        if (entered.length == digits) {
            if (confirmStep && first == null) { first = entered; entered = "" }
            else if (confirmStep && first != entered) { error = "Values don't match"; first = null; entered = "" }
            else if (!onComplete(entered)) { error = "Wrong answer"; entered = "" }
        }
    }
    Column(
        (if (fillScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(QtIcons.Lock, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Text(if (confirmStep && first != null) "Confirm 6-digit password" else title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
        Text(error ?: " ", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        Row(Modifier.padding(vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { repeat(digits) { i -> Box(Modifier.size(14.dp).clip(CircleShape).background(if (i < entered.length) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)) } }
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "<")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                row.forEach { key ->
                    Box(Modifier.size(72.dp).clip(CircleShape).background(if (key.isEmpty()) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh).combinedClickable(enabled = key.isNotEmpty(), onClick = { if (key == "<") entered = entered.dropLast(1) else press(key) }), contentAlignment = Alignment.Center) {
                        if (key == "<") Icon(QtIcons.Backspace, "Delete") else Text(key, fontSize = 26.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultContent(vm: VaultViewModel, onOpenPlayer: () -> Unit) {
    val context = LocalContext.current
    val items by vm.items.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf<DownloadTask?>(null) }
    val types = listOf(ContentType.VIDEO, ContentType.AUDIO, ContentType.IMAGE)
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab) { listOf("Video", "Music", "Photo").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
        val list = items.filter { it.type == types[tab] || (tab == 2 && it.type == ContentType.OTHER) }
        if (list.isEmpty()) EmptyBox("Keep your private files here", "Files in Hidden won't be seen in Play tab.\nUse “Move to Hidden” from a file's menu.", Modifier.fillMaxSize(), QtIcons.Lock)
        else LazyColumn(Modifier.fillMaxSize()) {
            items(list, key = { it.id }) { t ->
                Row(Modifier.fillMaxWidth().combinedClickable(onClick = { if (t.type == ContentType.VIDEO || t.type == ContentType.AUDIO) { vm.play(t); onOpenPlayer() } else menu = t }, onLongClick = { menu = t }).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TaskThumb(t, Modifier.width(110.dp).aspectRatio(16f / 9f))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(t.title, maxLines = 2, overflow = TextOverflow.Ellipsis); Text(Format.bytes(t.totalBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    QtIconButton(QtIcons.LockOpen, "Move out of Hidden", {
                        vm.unlockItems(listOf(t.id)) { moved ->
                            android.widget.Toast.makeText(context, if (moved) "Moved out of Hidden" else "Couldn't move this file out of Hidden", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    })
                }
            }
        }
    }
    menu?.let { t -> AlertDialog(onDismissRequest = { menu = null }, title = { Text(t.title, maxLines = 2) }, text = { Text("Move this file back to the Play tab, or delete it?") }, confirmButton = { TextButton(onClick = {
        vm.unlockItems(listOf(t.id)) { moved ->
            android.widget.Toast.makeText(context, if (moved) "Moved out of Hidden" else "Couldn't move this file out of Hidden", android.widget.Toast.LENGTH_SHORT).show()
        }
        menu = null
    }) { Text("Unlock") } }, dismissButton = { TextButton(onClick = { vm.delete(listOf(t.id)); menu = null }) { Icon(QtIcons.Delete, null); Text("Delete") } }) }
}
