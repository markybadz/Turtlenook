package com.turtlenook.app.ui.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.EmotionEntryEntity
import com.turtlenook.app.domain.Emotion
import com.turtlenook.app.domain.FeelingSize
import com.turtlenook.app.domain.SelectedBy
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.FeelingFace
import com.turtlenook.app.ui.components.SectionCard
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date

/**
 * Daily feelings history. Shows what was chosen, with no scores, streaks or "bad day" labels.
 * Every feeling is treated as information, not as a mark against the child.
 */
@Composable
fun FeelingsHistoryScreen(container: AppContainer, childId: Long, childName: String, onBack: () -> Unit) {
    val entries by remember(childId) { container.emotionRepository.observeLastDays(childId, 14) }
        .collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val zone = ZoneId.systemDefault()
    val byDay = entries.groupBy { Instant.ofEpochMilli(it.createdAt).atZone(zone).toLocalDate() }
    val today = LocalDate.now(zone)
    val dayFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)

    Scaffold(
        topBar = { CalmTopBar("$childName's feelings", onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "All feelings are okay. This list helps you notice patterns, like times of day or " +
                        "situations that are harder. Check-ins older than ${com.turtlenook.app.data.repository.EmotionRepository.RETENTION_DAYS} days are removed automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (entries.isEmpty()) {
                item { SectionCard { Text("No check-ins in the last 14 days yet.") } }
            }
            byDay.forEach { (day, list) ->
                item(key = day.toString()) {
                    SectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val heading = when (day) {
                                today -> "Today"
                                today.minusDays(1) -> "Yesterday"
                                else -> day.format(dayFmt)
                            }
                            Text(heading, style = MaterialTheme.typography.titleMedium)
                            DaySummary(list)
                            list.forEach { e ->
                                EntryRow(e) {
                                    scope.launch {
                                        container.emotionRepository.delete(childId, e.id)
                                        // A mistaken tap is easy to undo; nothing is lost silently.
                                        val r = snackbar.showSnackbar("Check-in deleted", actionLabel = "Undo", withDismissAction = true)
                                        if (r == SnackbarResult.ActionPerformed) container.emotionRepository.restore(e)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaySummary(list: List<EmotionEntryEntity>) {
    val counts = list.mapNotNull { Emotion.fromKey(it.emotion) }.groupingBy { it }.eachCount()
    // FlowRow wraps instead of clipping when the font size is large.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        counts.entries.sortedByDescending { it.value }.forEach { (emotion, n) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                // TalkBack reads "Happy, 2 times" instead of an unnamed "times 2".
                modifier = Modifier.clearAndSetSemantics { contentDescription = "${emotion.label}, $n ${if (n == 1) "time" else "times"}" },
            ) {
                FeelingFace(emotion, Modifier.size(24.dp))
                Text(" ×$n", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun EntryRow(e: EmotionEntryEntity, onDelete: () -> Unit) {
    val emotion = Emotion.fromKey(e.emotion) ?: return
    val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(e.createdAt))
    val size = FeelingSize.fromKey(e.feelingSize)?.label
    val who = if (e.selectedBy == SelectedBy.PARENT.name) "with parent" else "by child"
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FeelingFace(emotion, Modifier.size(36.dp).clearAndSetSemantics { })
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(listOfNotNull(emotion.label, size?.lowercase()).joinToString(" · "), style = MaterialTheme.typography.bodyLarge)
            Text("$time · $who", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (e.note.isNotBlank()) Text(e.note, style = MaterialTheme.typography.bodyMedium)
        }
        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete this check-in") }
    }
}
