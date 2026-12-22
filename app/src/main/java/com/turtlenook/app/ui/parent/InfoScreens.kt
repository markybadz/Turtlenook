package com.turtlenook.app.ui.parent

import com.turtlenook.app.ui.components.BulletList
import androidx.compose.ui.platform.LocalContext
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

internal data class GuideSection(val title: String, val points: List<String>)

/*
 * Safety-first guidance for a hard moment. General, non-clinical, written in our own words.
 * It never tells parents to force breathing, talking, eye contact or touch, and never suggests
 * ignoring, time-out, rewards or taking things away.
 *
 * Arranged as the phases parents usually see: before, building up, the peak (meltdown or
 * shutdown), recovery, and later. Informed by common caregiver guidance on meltdown cycles,
 * meltdown vs shutdown, and things that tend to make a meltdown bigger.
 */
internal val SafetyGuide = listOf(
    GuideSection(
        "If someone is in danger right now",
        listOf(
            "Call your local emergency number. In the Philippines dial 911. (US/Canada 911, UK 999, Australia 000.)",
            "Move objects that could hurt your child or others, or move other people away.",
            "Stay nearby and keep your child within sight if it is safe to do so.",
        ),
    ),
    GuideSection(
        "Quick reminders for the hard moment",
        listOf(
            "Safety first. Then calm yourself before you try to calm your child.",
            "Fewer words. Quiet voice. One short phrase at a time.",
            "Less noise, less light, fewer people.",
            "Offer, don't demand. Show a picture or hold out the comfort thing.",
            "Don't argue, bargain, raise your voice or hold your child.",
            "No lessons now. Talk about it later, if at all.",
            "It's not bad behaviour. Your child is overwhelmed, and it will pass.",
        ),
    ),
    GuideSection(
        "Meltdown or shutdown?",
        listOf(
            "Both mean your child has reached their limit. Neither is a choice.",
            "A meltdown shows on the outside: shouting, crying, kicking, hitting or biting, or hurting themselves.",
            "A shutdown happens on the inside: going quiet, not answering, hiding, lying down or being unable to move. It is easy to miss and needs the same care.",
        ),
    ),
    GuideSection(
        "1. On calm days",
        listOf(
            "Practise calming activities together when your child is calm, so they are familiar later.",
            "Make the day predictable: picture schedules, timers and a warning before changes.",
            "Small changes can feel very big to an autistic child. Prepare for them like big ones.",
            "Keep the quiet place set up and always allowed.",
        ),
    ),
    GuideSection(
        "2. When feelings are building",
        listOf(
            "Watch for early signs: fidgeting, getting louder or quieter, refusing, pacing.",
            "Offer a break or a choice of calming activity. Hold up the picture rather than explaining.",
            "Lower noise and light, and move somewhere quieter if your child is willing.",
            "Give one short, simple direction at a time. Say what to do (\"Stay by me\") rather than what not to do.",
        ),
    ),
    GuideSection(
        "3. During a meltdown or shutdown",
        listOf(
            "Keep yourself calm and slow. Your calm helps more than words.",
            "Use very few words. Short, quiet phrases like \"You're safe. I'm here.\" are enough.",
            "Name the feeling kindly: \"You're really upset. I'm here.\"",
            "Lower the input: dim lights, turn off TV or music, reduce people and noise.",
            "Give space. Don't insist on eye contact, talking, breathing exercises or touch.",
            "Offer, don't demand: hold out headphones, a comfort object or the quiet place, and let your child choose.",
            "Keep a neutral face and voice. Use your own calming: slow breaths, relaxed shoulders, \"I've got through this before.\"",
            "A meltdown is not bad behaviour or a choice. It is a sign your child is overwhelmed.",
        ),
    ),
    GuideSection(
        "Things that can make it bigger",
        listOf(
            "Raising your voice or using physical force.",
            "Long or multi-step instructions, questions, or bargaining in the moment.",
            "Cornering your child, physically or with words.",
            "Needing to have the last word.",
        ),
    ),
    GuideSection(
        "4. Recovery",
        listOf(
            "Allow rest. Recovery can take a while; quiet time, a drink or a snack can help.",
            "Keep demands low. This is not the time for lessons or talking it through.",
            "Reconnect gently. There is no need to talk about it straight away.",
        ),
    ),
    GuideSection(
        "5. Later, when everyone is calm",
        listOf(
            "Notice what happened before (place, time, people, noise, hunger, tiredness, changes in routine). Spotting patterns helps you plan.",
            "Think about which calming activities helped, and adjust your child's list.",
            "Never punish or shame a child for a meltdown or shutdown.",
        ),
    ),
    GuideSection(
        "Stimming is okay",
        listOf(
            "Rocking, flapping, spinning or humming are ways many autistic children calm and regulate themselves.",
            "There is no need to stop a stim. Only if a stim causes harm, gently offer a safer one that gives a similar feeling.",
        ),
    ),
    GuideSection(
        "When to seek professional help",
        listOf(
            "If episodes involve self-injury or aggression, become more frequent or intense, or you are worried, talk to your child's doctor, developmental paediatrician, psychologist or occupational therapist.",
            "Look after yourself too. Caring through hard moments is tiring; lean on others, and look for a parent support group.",
            "Share this guide, or the calm plan, with everyone who cares for your child so they respond the same way.",
        ),
    ),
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
                        Text(section.title, style = MaterialTheme.typography.titleMedium)
                        BulletList(section.points.toTypedArray())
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
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.about_music), style = MaterialTheme.typography.titleMedium)
                    BulletList(stringArrayResource(R.array.about_music_points))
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
