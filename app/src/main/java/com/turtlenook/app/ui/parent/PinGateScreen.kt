package com.turtlenook.app.ui.parent

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.PinLockout
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.PinPad
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Keeps children out of Parent Mode. Wrong guesses are rate-limited by [PinLockout]. */
@Composable
fun PinGateScreen(container: AppContainer, onUnlocked: () -> Unit, onBack: () -> Unit, onErased: () -> Unit) {
    val lockout = remember { PinLockout(initial = container.pinLockoutStore.load()) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showReset by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val locked = lockout.isLocked(now)

    // Tick once a second while locked so the countdown updates.
    LaunchedEffect(locked) {
        while (lockout.isLocked(System.currentTimeMillis())) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
        now = System.currentTimeMillis()
    }

    Scaffold(topBar = { CalmTopBar("Grown-ups only", onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Enter your parent PIN", style = MaterialTheme.typography.titleLarge)
            PinPad(value = pin, maxLength = Validation.PIN_MAX, enabled = !locked && !checking, onChange = { pin = it; error = null })
            if (locked) {
                val secs = lockout.secondsLeft(now)
                val wait = if (secs >= 120) "${(secs + 59) / 60} minutes" else "$secs seconds"
                Text("Too many tries. Please wait $wait.", color = MaterialTheme.colorScheme.error)
            }
            ErrorText(error)
            Button(
                enabled = pin.length >= Validation.PIN_MIN && !locked && !checking,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                onClick = {
                    checking = true
                    scope.launch {
                        val ok = container.parentRepository.verifyPin(pin)
                        val t = System.currentTimeMillis()
                        if (ok) {
                            lockout.reset()
                            container.pinLockoutStore.save(lockout.state)
                            onUnlocked()
                        } else {
                            val nowLocked = lockout.recordFailure(t)
                            container.pinLockoutStore.save(lockout.state)
                            error = if (nowLocked) null else "That PIN is not right. ${lockout.attemptsLeft()} tries left."
                            now = t
                        }
                        pin = ""
                        checking = false
                    }
                },
            ) { Text("Unlock") }
            TextButton(onClick = { showReset = true }) { Text("Forgot PIN?") }
        }
    }

    if (showReset) {
        EraseAllDialog(
            title = "Reset the app?",
            body = "For your child's privacy, the PIN cannot be recovered. Resetting erases ALL data on this " +
                "phone (profiles, settings and feelings history) so you can start again.",
            // Anyone can open this without the PIN, so make a curious child wait before erasing is possible.
            waitSeconds = FORGOT_PIN_WAIT_SECONDS,
            onDismiss = { showReset = false },
            onConfirm = {
                scope.launch {
                    if (container.dataEraser.eraseAll() is Outcome.Ok) onErased()
                    showReset = false
                }
            },
        )
    }
}

/** How long "Forgot PIN?" makes you wait before the erase button works. */
private const val FORGOT_PIN_WAIT_SECONDS = 15

/**
 * Two-step confirmation: the parent must type ERASE. Prevents accidental taps by a child.
 * With [waitSeconds] > 0 the erase button also stays off for that long, with a visible countdown.
 */
@Composable
fun EraseAllDialog(title: String, body: String, onDismiss: () -> Unit, onConfirm: () -> Unit, waitSeconds: Int = 0) {
    var typed by remember { mutableStateOf("") }
    var secondsLeft by remember { mutableIntStateOf(waitSeconds) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1_000)
            secondsLeft--
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(body)
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it.take(10) },
                    label = { Text("Type ERASE to confirm") },
                    singleLine = true,
                )
                if (secondsLeft > 0) {
                    Text(
                        "For safety, you can erase in $secondsLeft seconds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = secondsLeft <= 0 && typed.trim().equals("ERASE", ignoreCase = true), onClick = onConfirm) {
                Text("Erase everything", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
