package com.turtlenook.app.ui.share

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.CalmEventEntity
import com.turtlenook.app.data.db.EmotionEntryEntity
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.calm.visibleActivities
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.SectionCard
import com.turtlenook.app.ui.navigation.AppState
import com.turtlenook.app.ui.parent.ToggleRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/** Pick a period, preview, then share a PDF of what was recorded, for the child's therapist. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TherapistReportScreen(container: AppContainer, state: AppState.Ready, onBack: () -> Unit) {
    val child = state.child
    val ranges = listOf(7, 14, 30, 90) // check-ins are kept for 90 days
    var days by rememberSaveable { mutableStateOf(30) }
    var note by rememberSaveable { mutableStateOf("") }
    var includeNotes by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(child.id) { container.activityRepository.syncPlan(state.parent.id, child.id) }
    val plan by remember(child.id) { container.activityRepository.observePlan(child.id) }.collectAsState(initial = emptyList())

    val zone = ZoneId.systemDefault()
    val to = LocalDate.now(zone)
    val from = to.minusDays(days.toLong() - 1)
    val fromMs = from.atStartOfDay(zone).toInstant().toEpochMilli()
    val toMs = to.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
    val data by produceState<Pair<List<EmotionEntryEntity>, List<CalmEventEntity>>?>(null, child.id, days) {
        value = withContext(Dispatchers.IO) {
            container.emotionRepository.between(child.id, fromMs, toMs) to
                container.calmEventRepository.between(child.id, fromMs, toMs)
        }
    }
    val sections = data?.let { (emotions, events) ->
        TherapistReportContent.build(
            child, state.sensory, emotions, events, visibleActivities(plan, state.sensory),
            from, to, note, includeNotes, zone,
        )
    }

    Scaffold(topBar = { CalmTopBar("Report for therapist", onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "A PDF of what was recorded in the app for ${child.nickname}: feelings check-ins, Calm Mode use, " +
                    "sensory settings and the current calm plan. It stays on this phone until you share it.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text("Period", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ranges.forEach { d ->
                    FilterChip(selected = d == days, onClick = { days = d }, label = { Text("Last $d days") })
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(Validation.REPORT_NOTE_MAX) },
                label = { Text("Notes for the therapist (optional)") },
                placeholder = { Text("e.g. new school term started; sleep has been harder") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.sensory.parentNotes.isNotBlank()) {
                ToggleRow("Include my sensory notes", "Your private notes from Sensory settings.", includeNotes) { includeNotes = it }
            }
            Text("Preview", style = MaterialTheme.typography.titleMedium)
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${child.nickname}: report for therapist", style = MaterialTheme.typography.titleLarge)
                    if (sections == null) {
                        Text("Loading…")
                    } else {
                        sections.forEach { s ->
                            Text(s.heading, style = MaterialTheme.typography.titleSmall)
                            s.lines.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                    Text(TherapistReportContent.FOOTER, style = MaterialTheme.typography.bodySmall)
                }
            }
            ErrorText(error)
            Button(
                enabled = !working && sections != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                onClick = {
                    val s = sections ?: return@Button
                    working = true
                    error = null
                    scope.launch {
                        try {
                            val title = "${child.nickname}: report for therapist"
                            val file = withContext(Dispatchers.IO) {
                                CalmPlanPdf.create(
                                    context, title, s, TherapistReportContent.FOOTER,
                                    "${CalmPlanPdf.fileSafe(child.nickname)}_therapist_report_$to.pdf",
                                )
                            }
                            CalmPlanPdf.share(context, file, title, "Share report")
                        } catch (e: Exception) {
                            android.util.Log.e("TherapistReport", "PDF export failed", e)
                            error = "Could not create the PDF. Please try again."
                        }
                        working = false
                    }
                },
            ) { Text(if (working) "Preparing…" else "Create PDF and share") }
        }
    }
}
