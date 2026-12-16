package com.turtlenook.app.ui.onboarding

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
import androidx.compose.foundation.clickable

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
                "A calm, simple space to help your child name feelings and find what helps them feel " +
                    "better, set up by you around your child's own sensory needs.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Before you start, please read", style = MaterialTheme.typography.titleMedium)
                    Text(DISCLAIMER, style = MaterialTheme.typography.bodyMedium)
                    Text(PRIVACY_SUMMARY, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { agreed = !agreed },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                Text(
                    "I am the parent or legal guardian, I am setting this up for my child, and I understand " +
                        "this app is a support tool, not medical care.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(
                onClick = onContinue,
                enabled = agreed,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) { Text("Continue") }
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

    Scaffold(topBar = { CalmTopBar("Set up Parent Mode", onBack) }) { padding ->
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
                "Parent Mode is where you set up your child's profile and calming activities. " +
                    "A PIN keeps it separate from Child Mode.",
                style = MaterialTheme.typography.bodyLarge,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(Validation.PARENT_NAME_MAX + 5); nameError = null },
                label = { Text("Your first name or nickname") },
                singleLine = true,
                isError = nameError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(nameError)
            OutlinedTextField(
                value = pin,
                onValueChange = { v -> pin = v.filter { it.isDigit() }.take(Validation.PIN_MAX); pinError = null },
                label = { Text("Choose a 4–6 digit PIN") },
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
                label = { Text("Type the PIN again") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = confirmError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(confirmError)
            Text(
                "Tip: choose a PIN your child does not know. If you forget it, you can reset the app, " +
                    "which erases the data on this phone.",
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
            ) { Text(if (saving) "Saving…" else "Save and continue") }
        }
    }
}

const val DISCLAIMER =
    "This app is a supportive tool for families. It is not a medical device and does not diagnose, " +
        "treat, cure or prevent any condition. It does not replace advice or care from doctors, " +
        "psychologists, occupational therapists or other professionals. Every child is different: " +
        "choose activities that suit your child and never force any exercise. " +
        "If anyone is in danger or seriously hurt, call your local emergency number (911 in the Philippines)."

const val PRIVACY_SUMMARY =
    "Privacy: everything you enter stays on this phone. The app has no ads, no accounts in the cloud, " +
        "no chat and no public profiles, and it does not use the internet. We only ask for a nickname, " +
        "never your child's full name or photo."
