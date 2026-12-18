package com.turtlenook.app.ui.share

import com.turtlenook.app.domain.displayName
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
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

/** Preview the calm plan, then export it as a PDF to share with school or carers. */
@Composable
fun TeacherShareScreen(container: AppContainer, state: AppState.Ready, onBack: () -> Unit) {
    val child = state.child
    LaunchedEffect(child.id) { container.activityRepository.syncPlan(state.parent.id, child.id) }
    val plan by remember(child.id) { container.activityRepository.observePlan(child.id) }.collectAsState(initial = emptyList())
    var note by rememberSaveable { mutableStateOf("") }
    var includeNotes by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sections = CalmPlanContent.build(child, state.sensory, visibleActivities(plan, state.sensory), note, includeNotes)

    Scaffold(topBar = { CalmTopBar(stringResource(R.string.share_title), onBack) }) { padding ->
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
                stringResource(R.string.share_intro, displayName(child.nickname)),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(Validation.NOTE_MAX) },
                label = { Text(stringResource(R.string.share_note_label)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.sensory.parentNotes.isNotBlank()) {
                ToggleRow(stringResource(R.string.share_include_notes), stringResource(R.string.share_include_notes_sub), includeNotes) { includeNotes = it }
            }
            Text(stringResource(R.string.share_preview), style = MaterialTheme.typography.titleMedium)
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.share_plan_heading, displayName(child.nickname)), style = MaterialTheme.typography.titleLarge)
                    sections.forEach { s ->
                        Text(s.heading, style = MaterialTheme.typography.titleSmall)
                        s.lines.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
            ErrorText(error)
            Button(
                enabled = !working,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                onClick = {
                    working = true
                    error = null
                    scope.launch {
                        try {
                            val file = withContext(Dispatchers.IO) { CalmPlanPdf.create(context, child.nickname, sections) }
                            CalmPlanPdf.share(
                                context, file,
                                context.getString(R.string.share_plan_heading, displayName(child.nickname)),
                                context.getString(R.string.share_chooser_plan),
                            )
                        } catch (e: Exception) {
                            android.util.Log.e("CalmPlan", "PDF export failed", e)
                            error = context.getString(R.string.share_pdf_failed)
                        }
                        working = false
                    }
                },
            ) { Text(stringResource(if (working) R.string.share_preparing else R.string.share_create)) }
        }
    }
}
