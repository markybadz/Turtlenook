package com.turtlenook.app.ui.parent

import com.turtlenook.app.ui.components.BulletList
import androidx.compose.ui.platform.LocalContext
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.turtlenook.app.AppContainer
import com.turtlenook.app.R
import com.turtlenook.app.BuildConfigInfo
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.SectionCard
import kotlinx.coroutines.launch

private data class GuideSection(@StringRes val title: Int, @ArrayRes val points: Int)

/*
 * Safety-first guidance for a hard moment. General, non-clinical, written in our own words.
 * It never tells parents to force breathing, talking, eye contact or touch.
 * The text lives in strings_parent.xml.
 */
private val SafetyGuide = listOf(
    GuideSection(R.string.guide_danger_title, R.array.guide_danger_points),
    GuideSection(R.string.guide_during_title, R.array.guide_during_points),
    GuideSection(R.string.guide_after_title, R.array.guide_after_points),
    GuideSection(R.string.guide_help_title, R.array.guide_help_points),
)

@Composable
fun SafetyScreen(onBack: () -> Unit) {
    Scaffold(topBar = { CalmTopBar(stringResource(R.string.guide_title), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SafetyGuide.forEach { section ->
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(section.title), style = MaterialTheme.typography.titleMedium)
                        BulletList(stringArrayResource(section.points))
                    }
                }
            }
            Text(
                stringResource(R.string.guide_footer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(topBar = { CalmTopBar(stringResource(R.string.about_title), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.about_version, stringResource(R.string.app_name), BuildConfigInfo.VERSION), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.promise))
                    Text(stringResource(R.string.tagline))
                    Text(stringResource(R.string.about_what))
                }
            }
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.about_important), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.disclaimer))
                }
            }
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.privacy_summary))
                    BulletList(stringArrayResource(R.array.about_privacy_points))
                }
            }
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.about_approach), style = MaterialTheme.typography.titleMedium)
                    BulletList(stringArrayResource(R.array.about_approach_points))
                }
            }
        }
    }
}

@Composable
fun ParentSettingsScreen(container: AppContainer, onBack: () -> Unit, onErased: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showErase by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val res = LocalContext.current.resources

    Scaffold(topBar = { CalmTopBar(stringResource(R.string.settings_title), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.settings_change_pin), style = MaterialTheme.typography.titleMedium)
            listOf(
                Triple(stringResource(R.string.settings_current_pin), current) { v: String -> current = v },
                Triple(stringResource(R.string.settings_new_pin), newPin) { v: String -> newPin = v },
                Triple(stringResource(R.string.settings_new_pin_again), confirm) { v: String -> confirm = v },
            ).forEach { (label, value, set) ->
                OutlinedTextField(
                    value = value,
                    onValueChange = { v -> set(v.filter { it.isDigit() }.take(Validation.PIN_MAX)); error = null; message = null },
                    label = { Text(label) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ErrorText(error)
            if (message != null) Text(message!!, color = MaterialTheme.colorScheme.primary)
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                onClick = {
                    val e = Validation.pinError(newPin) ?: Validation.pinConfirmError(newPin, confirm)
                    if (e != null) {
                        error = e; return@Button
                    }
                    scope.launch {
                        when (val r = container.parentRepository.changePin(current, newPin)) {
                            is Outcome.Ok -> {
                                message = res.getString(R.string.settings_pin_changed); current = ""; newPin = ""; confirm = ""
                            }
                            is Outcome.Error -> error = r.message
                        }
                    }
                },
            ) { Text(stringResource(R.string.settings_change_pin)) }

            Text(stringResource(R.string.settings_erase), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            Text(
                stringResource(R.string.settings_erase_sub),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = { showErase = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_erase), color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (showErase) {
        EraseAllDialog(
            title = stringResource(R.string.settings_erase_title),
            body = stringResource(R.string.settings_erase_body),
            onDismiss = { showErase = false },
            onConfirm = {
                scope.launch {
                    if (container.dataEraser.eraseAll() is Outcome.Ok) onErased()
                    showErase = false
                }
            },
        )
    }
}
