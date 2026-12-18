package com.turtlenook.app.ui.onboarding

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.turtlenook.app.AppContainer
import com.turtlenook.app.R
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.SectionCard
import kotlinx.coroutines.launch

/** Shown once. Explains what Turtlenook is and is not, and asks for the parent's agreement. */
@Composable
fun WelcomeScreen(onContinue: () -> Unit) {
    var agreed by rememberSaveable { mutableStateOf(false) }
    Scaffold { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmojiIcon("🐢", size = 64)
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
            Text(
                stringResource(R.string.promise),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.tagline),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.welcome_intro),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.welcome_read_first), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.disclaimer), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.privacy_summary), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    // One TalkBack stop that reads the sentence and says "checkbox, ticked/not ticked".
                    .toggleable(value = agreed, role = Role.Checkbox, onValueChange = { agreed = it }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = agreed, onCheckedChange = null)
                Text(
                    stringResource(R.string.welcome_consent),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(
                onClick = onContinue,
                enabled = agreed,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.action_continue)) }
        }
    }
}

/** Parent registration (local only): a first name and a PIN that guards Parent Mode. */
@Composable
fun ParentSetupScreen(container: AppContainer, onDone: () -> Unit, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var pinError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmError by rememberSaveable { mutableStateOf<String?>(null) }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(topBar = { CalmTopBar(stringResource(R.string.setup_title), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.setup_intro),
                style = MaterialTheme.typography.bodyLarge,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(Validation.PARENT_NAME_MAX + 5); nameError = null },
                label = { Text(stringResource(R.string.setup_name_label)) },
                singleLine = true,
                isError = nameError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(nameError)
            OutlinedTextField(
                value = pin,
                onValueChange = { v -> pin = v.filter { it.isDigit() }.take(Validation.PIN_MAX); pinError = null },
                label = { Text(stringResource(R.string.setup_pin_label)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = pinError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(pinError)
            OutlinedTextField(
                value = confirm,
                onValueChange = { v -> confirm = v.filter { it.isDigit() }.take(Validation.PIN_MAX); confirmError = null },
                label = { Text(stringResource(R.string.setup_pin_again)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = confirmError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(confirmError)
            Text(
                stringResource(R.string.setup_pin_tip),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ErrorText(formError)
            Spacer(Modifier.height(8.dp))
            Button(
                enabled = !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                onClick = {
                    nameError = Validation.parentNameError(name)
                    pinError = Validation.pinError(pin)
                    confirmError = if (pinError == null) Validation.pinConfirmError(pin, confirm) else null
                    if (nameError != null || pinError != null || confirmError != null) return@Button
                    saving = true
                    scope.launch {
                        when (val r = container.parentRepository.register(name, pin)) {
                            is Outcome.Ok -> onDone()
                            is Outcome.Error -> formError = r.message
                        }
                        saving = false
                    }
                },
            ) { Text(stringResource(if (saving) R.string.action_saving else R.string.action_save_continue)) }
        }
    }
}
