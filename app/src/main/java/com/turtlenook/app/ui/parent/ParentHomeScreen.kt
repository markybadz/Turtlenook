package com.turtlenook.app.ui.parent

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
    onAbout: () -> Unit,
    onSettings: () -> Unit,
    onExit: () -> Unit,
) {
    val child = state.child
    val menu = listOf(
        ParentMenuItem("🛟", "Meltdown guide", "One-tap help for a hard moment, and emergencies", onSafety),
        ParentMenuItem("🧒", "${child.nickname}'s profile", "Nickname, avatar, comfort object", onEditChild),
        ParentMenuItem("🎛️", "Sensory settings", "Sound, light, motion, colours, breathing", onSensory),
        ParentMenuItem("🧰", "Calming activities", "Choose, order and add your own", onActivities),
        ParentMenuItem("🙋", "\"I need\" buttons", "Talking picture buttons for ${child.nickname}", onNeeds),
        ParentMenuItem("🌙", "Bedtime routine", "Picture steps for bedtime, and sleep tips", onBedtime),
        ParentMenuItem("🙂", "Check in for ${child.nickname}", "Help your child pick a feeling", onCheckInForChild),
        ParentMenuItem("📅", "Feelings history", "Daily check-ins from the last 14 days", onHistory),
        ParentMenuItem("🏫", "Share calm plan", "A PDF for ${child.nickname}'s teacher or carer", onShare),
        ParentMenuItem("📋", "Report for therapist", "A PDF of check-ins and Calm Mode use over a period", onReport),
        ParentMenuItem("ℹ️", "About & privacy", "What this app is and is not", onAbout),
        ParentMenuItem("⚙️", "Parent settings", "Change PIN, erase data", onSettings),
    )
    Scaffold(topBar = { CalmTopBar("Parent Mode", onBack = onExit) }) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Hello, ${state.parent.displayName}", style = MaterialTheme.typography.headlineSmall)
                Text(
                    androidx.compose.ui.res.stringResource(com.turtlenook.app.R.string.promise),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("Choose whose settings to change:", style = MaterialTheme.typography.bodyMedium)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.children, key = { it.id }) { c ->
                        FilterChip(
                            selected = c.id == child.id,
                            onClick = { onSelectChild(c.id) },
                            label = { Text("${c.avatarKey}  ${c.nickname}") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onAddChild,
                            label = { Text("Add child") },
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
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
                ) { Text("Back to Child Mode") }
            }
        }
    }
}
