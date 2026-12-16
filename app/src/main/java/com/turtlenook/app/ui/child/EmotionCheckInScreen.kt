package com.turtlenook.app.ui.child

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    val scope = rememberCoroutineScope()

    fun save(emotion: Emotion) {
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
                    if (parentAssisted) "How is $childName feeling?" else "How do you feel?",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            val c = chosen
            if (saved && c != null) {
                Afterwards(c, onCalm = onCalm, onDone = onClose)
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
                    contentPadding = PaddingValues(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(Emotion.entries) { e ->
                        Card(
                            onClick = {
                                chosen = e
                                if (!parentAssisted) save(e)
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = e.tint(), contentColor = androidx.compose.ui.graphics.Color(0xFF263033)),
                            modifier = Modifier
                                .aspectRatio(1.05f)
                                .semantics(mergeDescendants = true) { contentDescription = e.childPrompt },
                        ) {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                FeelingFace(e, Modifier.size(72.dp))
                                Text(e.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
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
            Text(emotion.label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 12.dp))
        }
        Text("How big is the feeling? (optional)", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FeelingSize.entries.forEach { s ->
                FilterChip(selected = size == s, onClick = { onSize(if (size == s) null else s) }, label = { Text(s.label) })
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = onNote,
            label = { Text("Short note (optional)") },
            placeholder = { Text("e.g. after school, noisy bus") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )
        ErrorText(error)
        Button(onClick = onSave, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Save check-in") }
        OutlinedButton(onClick = onChange, modifier = Modifier.fillMaxWidth()) { Text("Pick a different feeling") }
    }
}

@Composable
private fun Afterwards(emotion: Emotion, onCalm: () -> Unit, onDone: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FeelingFace(emotion, Modifier.size(120.dp))
        Text(
            "Thank you for telling me.\nIt is okay to feel ${emotion.label.lowercase()}.",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        if (emotion.offerCalm) {
            Button(onClick = onCalm, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                Text("Find something calming", style = MaterialTheme.typography.titleMedium)
            }
        }
        OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Done") }
    }
}
