package com.turtlenook.app.ui.child

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.navigation.AppState
import com.turtlenook.app.ui.theme.ChildTheme

/**
 * A picture bedtime routine: the same short steps in the same order every night.
 * Always in the dim palette. No stars, points or praise: a step is simply done.
 */
@Composable
fun BedtimeScreen(container: AppContainer, state: AppState.Ready, onExit: () -> Unit) {
    val child = state.child
    LaunchedEffect(child.id) { container.routineRepository.ensureDefaults(child.id) }
    val all by remember(child.id) { container.routineRepository.observe(child.id) }.collectAsState(initial = null)
    val steps = all?.filter { it.enabled }
    var current by rememberSaveable { mutableIntStateOf(0) }

    ChildTheme(CalmPalette.LOW_LIGHT) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Bedtime", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    FilledTonalButton(onClick = onExit, modifier = Modifier.heightIn(min = 56.dp)) { Text("Close") }
                }
                if (steps == null) return@Column
                if (steps.isEmpty()) {
                    Text("A grown-up can set up the bedtime steps.", style = MaterialTheme.typography.titleMedium)
                    return@Column
                }
                val finished = current >= steps.size
                if (finished) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EmojiIcon("🌙", size = 120)
                        Text("Goodnight, ${child.nickname}.", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    }
                    return@Column
                }
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(steps, key = { _, s -> s.id }) { i, s ->
                        val isNow = i == current
                        val done = i < current
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isNow) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (done) 0.55f else 1f)
                                .semantics {
                                    contentDescription = "Step ${i + 1}: ${s.title}" +
                                        when { done -> ", done"; isNow -> ", now"; else -> "" }
                                },
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                EmojiIcon(s.emoji, size = if (isNow) 56 else 34)
                                Text(
                                    s.title,
                                    style = if (isNow) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 16.dp),
                                )
                                if (done) Text("✓", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (current > 0) {
                        FilledTonalButton(
                            onClick = { current-- },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 64.dp),
                        ) { Text("Back a step") }
                    }
                    Button(
                        onClick = { current++ },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp),
                    ) { Text("Done: ${steps[current].title}", maxLines = 1) }
                }
                if (state.sensory.readAloud) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { container.speaker.speak(steps[current].title) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) { Text("🔊  Read to me") }
                }
            }
        }
    }
}
