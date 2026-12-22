package com.turtlenook.app.ui.parent

import com.turtlenook.app.ui.components.navBarsBottomPadding
import com.turtlenook.app.ui.components.labelRes
import com.turtlenook.app.domain.displayName
import androidx.annotation.StringRes
import com.turtlenook.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.PlanActivity
import com.turtlenook.app.data.db.SensoryPreferenceEntity
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.ActivityCategory
import com.turtlenook.app.domain.InteractiveKind
import com.turtlenook.app.domain.SensitivityLevel
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.ActivityPicture
import kotlinx.coroutines.launch

/**
 * The child's calming plan: switch activities on/off, move favourites to the top,
 * read a parent tip for each, and add your own.
 */
@Composable
fun ActivityManagerScreen(
    container: AppContainer,
    parentId: Long,
    childId: Long,
    childName: String,
    sensory: SensoryPreferenceEntity,
    onAddCustom: () -> Unit,
    onEditCustom: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val repo = container.activityRepository
    LaunchedEffect(childId) { repo.syncPlan(parentId, childId) }
    val plan by remember(childId) { repo.observePlan(childId) }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var expandedTip by remember { mutableStateOf<Long?>(null) }

    fun report(o: Outcome<*>) {
        if (o is Outcome.Error) scope.launch { snackbar.showSnackbar(o.message) }
    }

    Scaffold(
        topBar = { CalmTopBar(stringResource(R.string.acts_title, displayName(childName)), onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddCustom,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.acts_add_own)) },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(top = padding.calculateTopPadding()),
            // Room for the floating button plus the navigation bar.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navBarsBottomPadding(extra = 96.dp)),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.acts_intro, displayName(childName)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            itemsIndexed(plan, key = { _, it -> it.activity.id }) { index, item ->
                ActivityRow(
                    item = item,
                    note = sensoryNote(item, sensory),
                    showTip = expandedTip == item.activity.id,
                    canMoveUp = index > 0,
                    canMoveDown = index < plan.lastIndex,
                    onToggle = { scope.launch { report(repo.setEnabled(childId, item.activity.id, it)) } },
                    onMove = { delta ->
                        val ids = plan.map { it.activity.id }.toMutableList()
                        val target = index + delta
                        if (target in ids.indices) {
                            ids.add(target, ids.removeAt(index))
                            scope.launch { report(repo.reorder(childId, ids)) }
                        }
                    },
                    onTip = { expandedTip = if (expandedTip == item.activity.id) null else item.activity.id },
                    onEdit = if (item.activity.isBuiltIn) null else ({ onEditCustom(item.activity.id) }),
                )
            }
        }
    }
}

/** Explains when a setting elsewhere hides or affects an activity. */
@StringRes
private fun sensoryNote(item: PlanActivity, s: SensoryPreferenceEntity): Int? {
    val a = item.activity
    return when {
        a.category == ActivityCategory.BREATHING.name && !s.breathingEnabled ->
            R.string.acts_note_breathing_off
        a.interactiveKind == InteractiveKind.SOFT_SOUND.name && !s.soundsEnabled ->
            R.string.acts_note_sounds_off
        a.category == ActivityCategory.PRESSURE.name &&
            SensitivityLevel.fromKey(s.touchSensitivity) == SensitivityLevel.HIGH ->
            R.string.acts_note_touch
        a.category == ActivityCategory.MUSIC.name &&
            SensitivityLevel.fromKey(s.soundSensitivity) == SensitivityLevel.HIGH ->
            R.string.acts_note_sound
        else -> null
    }
}

@Composable
private fun ActivityRow(
    item: PlanActivity,
    @StringRes note: Int?,
    showTip: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: (Boolean) -> Unit,
    onMove: (Int) -> Unit,
    onTip: () -> Unit,
    onEdit: (() -> Unit)?,
) {
    val a = item.activity
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.enabled) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.toggleable(value = item.enabled, role = Role.Switch, onValueChange = onToggle),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActivityPicture(a, size = 40.dp, emojiSize = 30)
                Column(
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(a.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (a.isBuiltIn) stringResource(ActivityCategory.fromKey(a.category).labelRes()) else stringResource(R.string.acts_my_own),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(checked = item.enabled, onCheckedChange = null)
            }
            Text(a.childText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            if (note != null) {
                Text(stringResource(note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            if (showTip && a.parentTip.isNotBlank()) {
                Text(stringResource(R.string.acts_tip, a.parentTip), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (a.parentTip.isNotBlank()) {
                    TextButton(onClick = onTip) { Text(stringResource(if (showTip) R.string.acts_hide_tip else R.string.acts_show_tip)) }
                }
                if (onEdit != null) {
                    IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.acts_edit_cd, a.title)) }
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.acts_move_up_cd, a.title))
                    }
                    IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.acts_move_down_cd, a.title))
                    }
                }
            }
        }
    }
}
