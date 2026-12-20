package com.turtlenook.app.ui.parent

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import com.turtlenook.app.R
import androidx.compose.ui.res.stringResource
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
    val res = LocalContext.current.resources
    val locked = lockout.isLocked(now)

    // Tick once a second while locked so the countdown updates.
    LaunchedEffect(locked) {
        while (lockout.isLocked(System.currentTimeMillis())) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
        now = System.currentTimeMillis()
    }

    Scaffold(topBar = { CalmTopBar(stringResource(R.string.pin_title), onBack) }) { padding ->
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
            Text(stringResource(R.string.pin_prompt), style = MaterialTheme.typography.titleLarge)
            PinPad(value = pin, maxLength = Validation.PIN_MAX, enabled = !locked && !checking, onChange = { pin = it; error = null })
            if (locked) {
                val secs = lockout.secondsLeft(now)
                val wait = if (secs >= 120) {
                    val mins = ((secs + 59) / 60).toInt()
                    pluralStringResource(R.plurals.minutes, mins, mins)
                } else {
                    pluralStringResource(R.plurals.seconds, secs.toInt(), secs.toInt())
                }
                Text(stringResource(R.string.pin_wait, wait), color = MaterialTheme.colorScheme.error)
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
                            val left = lockout.attemptsLeft()
                            error = if (nowLocked) null else res.getString(
                                R.string.pin_wrong,
                                res.getQuantityString(R.plurals.tries, left, left),
                            )
                            now = t
                        }
                        pin = ""
                        checking = false
                    }
                },
            ) { Text(stringResource(R.string.pin_unlock)) }
            TextButton(onClick = { showReset = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.pin_forgot))
            }
        }
    }

    if (showReset) {
        EraseAllDialog(
            title = stringResource(R.string.reset_title),
            body = stringResource(R.string.reset_body),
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
    val keyword = stringResource(R.string.erase_keyword)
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
                    label = { Text(stringResource(R.string.erase_type_label, keyword)) },
                    singleLine = true,
                )
                if (secondsLeft > 0) {
                    Text(
                        stringResource(R.string.erase_wait, secondsLeft),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = secondsLeft <= 0 && typed.trim().equals(keyword, ignoreCase = true), onClick = onConfirm) {
                Text(stringResource(R.string.erase_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
