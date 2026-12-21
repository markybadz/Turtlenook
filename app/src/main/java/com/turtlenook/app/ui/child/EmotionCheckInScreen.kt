package com.turtlenook.app.ui.child

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import com.turtlenook.app.ui.components.gentleAppear
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import com.turtlenook.app.R
import com.turtlenook.app.domain.displayName
import com.turtlenook.app.ui.components.ListBreathingRoom
import com.turtlenook.app.ui.components.labelRes
import com.turtlenook.app.ui.components.promptRes
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.Emotion
import com.turtlenook.app.domain.FeelingSize
import com.turtlenook.app.domain.SelectedBy
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.FeelingFace
import com.turtlenook.app.ui.components.tint
import kotlinx.coroutines.launch

/**
 * Simple emotion check-in: 8 large picture cards, one tap to choose.
 * In parent-assisted mode a parent can also add "how big" and a short note.
 * After choosing, the child gets a kind response, and for harder feelings Calm Mode is
 * *offered*, never required.
 */
@Composable
fun EmotionCheckInScreen(
    container: AppContainer,
    childId: Long,
    childName: String,
    parentAssisted: Boolean,
    onCalm: () -> Unit,
    onClose: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf<Emotion?>(null) }
    var size by rememberSaveable { mutableStateOf<FeelingSize?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var saved by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    // Guards against a fast double tap saving the same feeling twice.
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val reduceMotion = com.turtlenook.app.ui.components.rememberReduceMotion(false)

    fun save(emotion: Emotion) {
        if (saving || saved) return
        saving = true
        scope.launch {
            val r = container.emotionRepository.record(
                childId = childId,
                emotion = emotion,
                size = size,
                selectedBy = if (parentAssisted) SelectedBy.PARENT else SelectedBy.CHILD,
                note = note,
            )
            when (r) {
                is Outcome.Ok -> saved = true
                is Outcome.Error -> error = r.message
            }
            saving = false
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (parentAssisted) stringResource(R.string.checkin_title_parent, displayName(childName))
                    else stringResource(R.string.checkin_title_child),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            val c = chosen
            if (saved && c != null) {
                Afterwards(c, parentAssisted, displayName(childName), onCalm = onCalm, onDone = onClose)
            } else if (parentAssisted && c != null) {
                ParentDetails(
                    emotion = c,
                    size = size,
                    note = note,
                    error = error,
                    onSize = { size = it },
                    onNote = { note = it.take(Validation.NOTE_MAX) },
                    onSave = { save(c) },
                    onChange = { chosen = null },
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(top = 12.dp, bottom = ListBreathingRoom),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(Emotion.entries) { e ->
                        val index = Emotion.entries.indexOf(e)
                        val prompt = stringResource(e.promptRes())
                        val isChosen = e == chosen
                        val chosenScale by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (isChosen && !reduceMotion) 1.05f else 1f,
                            animationSpec = androidx.compose.animation.core.tween(300),
                            label = "feelingChosen",
                        )
                        Card(
                            onClick = {
                                if (!saving) {
                                    chosen = e
                                    if (!parentAssisted) save(e)
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = e.tint(), contentColor = androidx.compose.ui.graphics.Color(0xFF263033)),
                            modifier = Modifier
                                .gentleAppear(index, reduceMotion)
                                .graphicsLayer { scaleX = chosenScale; scaleY = chosenScale }
                                .aspectRatio(1.05f)
                                .semantics(mergeDescendants = true) {
                                    contentDescription = prompt
                                    selected = isChosen
                                },
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                Column(
                                    Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    FeelingFace(e, Modifier.size(72.dp))
                                    Text(stringResource(e.labelRes()), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                                }
                                if (isChosen) {
                                    // Not colour alone: a checkmark also marks the chosen feeling.
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                ErrorText(error)
            }
        }
    }
}

@Composable
private fun ParentDetails(
    emotion: Emotion,
    size: FeelingSize?,
    note: String,
    error: String?,
    onSize: (FeelingSize?) -> Unit,
    onNote: (String) -> Unit,
    onSave: () -> Unit,
    onChange: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FeelingFace(emotion, Modifier.size(64.dp))
            Text(stringResource(emotion.labelRes()), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 12.dp))
        }
        Text(stringResource(R.string.checkin_size_question), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FeelingSize.entries.forEach { s ->
                FilterChip(selected = size == s, onClick = { onSize(if (size == s) null else s) }, label = { Text(stringResource(s.labelRes())) }, modifier = Modifier.heightIn(min = 48.dp))
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = onNote,
            label = { Text(stringResource(R.string.checkin_note_label)) },
            placeholder = { Text(stringResource(R.string.checkin_note_hint)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )
        ErrorText(error)
        Button(onClick = onSave, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.checkin_save)) }
        OutlinedButton(onClick = onChange, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.checkin_change)) }
    }
}

@Composable
private fun Afterwards(emotion: Emotion, parentAssisted: Boolean, childName: String, onCalm: () -> Unit, onDone: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FeelingFace(emotion, Modifier.size(120.dp))
        Text(
            // Assisted check-ins are read by the parent, so speak to the parent, not the child.
            if (parentAssisted) stringResource(R.string.checkin_saved_parent, childName)
            else stringResource(R.string.checkin_thanks, stringResource(emotion.labelRes()).lowercase()),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        if (emotion.offerCalm) {
            Button(onClick = onCalm, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                Text(stringResource(R.string.checkin_find_calming), style = MaterialTheme.typography.titleMedium)
            }
        }
        OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.action_done)) }
    }
}

@StringRes
private fun FeelingSize.labelRes(): Int = when (this) {
    FeelingSize.LITTLE -> R.string.feeling_size_little
    FeelingSize.MEDIUM -> R.string.feeling_size_medium
    FeelingSize.BIG -> R.string.feeling_size_big
}
