package com.turtlenook.app.ui.parent

import com.turtlenook.app.domain.displayName
import com.turtlenook.app.ui.components.navBarsBottomPadding
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.PaddingValues
import com.turtlenook.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.navigation.AppState

data class ParentMenuItem(val emoji: String, val title: String, val subtitle: String, val onClick: () -> Unit)

@Composable
fun ParentHomeScreen(
    state: AppState.Ready,
    onSelectChild: (Long) -> Unit,
    onAddChild: () -> Unit,
    onEditChild: () -> Unit,
    onSensory: () -> Unit,
    onActivities: () -> Unit,
    onCheckInForChild: () -> Unit,
    onHistory: () -> Unit,
    onSafety: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit,
    onBedtime: () -> Unit,
    onNeeds: () -> Unit,
    onFirstThen: () -> Unit,
    onEpisodes: () -> Unit,
    onAbout: () -> Unit,
    onSettings: () -> Unit,
    onExit: () -> Unit,
) {
    val child = state.child
    val name = displayName(child.nickname)
    val menu = listOf(
        ParentMenuItem("🛟", stringResource(R.string.menu_meltdown), stringResource(R.string.menu_meltdown_sub), onSafety),
        ParentMenuItem("🧒", stringResource(R.string.menu_profile, name), stringResource(R.string.menu_profile_sub), onEditChild),
        ParentMenuItem("🎛️", stringResource(R.string.menu_sensory), stringResource(R.string.menu_sensory_sub), onSensory),
        ParentMenuItem("🧰", stringResource(R.string.menu_activities), stringResource(R.string.menu_activities_sub), onActivities),
        ParentMenuItem("🙋", stringResource(R.string.menu_needs), stringResource(R.string.menu_needs_sub, name), onNeeds),
        ParentMenuItem("➡️", stringResource(R.string.menu_firstthen), stringResource(R.string.menu_firstthen_sub, name), onFirstThen),
        ParentMenuItem("📓", stringResource(R.string.menu_episodes), stringResource(R.string.menu_episodes_sub), onEpisodes),
        ParentMenuItem("🌙", stringResource(R.string.menu_bedtime), stringResource(R.string.menu_bedtime_sub), onBedtime),
        ParentMenuItem("🙂", stringResource(R.string.menu_checkin, name), stringResource(R.string.menu_checkin_sub), onCheckInForChild),
        ParentMenuItem("📅", stringResource(R.string.menu_history), stringResource(R.string.menu_history_sub), onHistory),
        ParentMenuItem("🏫", stringResource(R.string.menu_share), stringResource(R.string.menu_share_sub, name), onShare),
        ParentMenuItem("📋", stringResource(R.string.menu_report), stringResource(R.string.menu_report_sub), onReport),
        ParentMenuItem("ℹ️", stringResource(R.string.menu_about), stringResource(R.string.menu_about_sub), onAbout),
        ParentMenuItem("⚙️", stringResource(R.string.menu_settings), stringResource(R.string.menu_settings_sub), onSettings),
    )
    Scaffold(topBar = { CalmTopBar(stringResource(R.string.parent_title), onBack = onExit) }) { padding ->
        LazyColumn(
            Modifier.padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarsBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.parent_hello, state.parent.displayName), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.promise),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(R.string.parent_choose_child), style = MaterialTheme.typography.bodyMedium)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.children, key = { it.id }) { c ->
                        val selected = c.id == child.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectChild(c.id) },
                            label = { Text("${c.avatarKey}  ${displayName(c.nickname)}") },
                            // Tick as well as colour shows which child is chosen.
                            leadingIcon = if (selected) ({ Icon(Icons.Filled.Check, contentDescription = null) }) else null,
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onAddChild,
                            label = { Text(stringResource(R.string.parent_add_child)) },
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
            items(menu) { m ->
                Card(
                    onClick = m.onClick,
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        EmojiIcon(m.emoji, size = 30)
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(m.title, style = MaterialTheme.typography.titleMedium)
                            Text(m.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.parent_back_to_child)) }
            }
        }
    }
}
