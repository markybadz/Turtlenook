package com.turtlenook.app.ui.child

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turtlenook.app.domain.Emotion
import com.turtlenook.app.ui.components.BigTile
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.FeelingFace
import com.turtlenook.app.ui.navigation.AppState

/**
 * Child Mode home. One prominent CALM button, two secondary tiles, and a small,
 * low-contrast grown-ups button (PIN-protected) in the corner. Nothing else.
 */
@Composable
fun ChildHomeScreen(
    state: AppState.Ready,
    onCalm: () -> Unit,
    onFeelings: () -> Unit,
    onMyCalmThings: () -> Unit,
    onParent: () -> Unit,
    onMeltdownGuide: () -> Unit,
    onBedtime: () -> Unit,
    onNeeds: () -> Unit,
    onWait: () -> Unit,
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                EmojiIcon(state.child.avatarKey, size = 40)
                Text(
                    "Hi, ${state.child.nickname}",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                )
                // Read-only guidance, so no PIN: a parent needs it fast during a hard moment.
                TextButton(onClick = onMeltdownGuide) { Text("🛟 Help", style = MaterialTheme.typography.labelLarge) }
                TextButton(onClick = onParent) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Grown-ups", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.size(8.dp))
            // The flagship one-tap button.
            Button(
                onClick = onCalm,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .aspectRatio(1f)
                    .semantics { contentDescription = "Calm Mode. Tap to open a quiet, calming space." },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EmojiIcon("🌿", size = 56)
                    Text("CALM", fontSize = 40.sp, style = MaterialTheme.typography.displaySmall)
                }
            }
            Text(
                "Tap when feelings get big",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BigTile(
                    label = "How I feel",
                    modifier = Modifier.weight(1f),
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onFeelings,
                ) {
                    Box(Modifier.size(52.dp)) { FeelingFace(Emotion.HAPPY, Modifier.fillMaxSize()) }
                }
                BigTile(
                    label = "My calm things",
                    modifier = Modifier.weight(1f),
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onMyCalmThings,
                ) { EmojiIcon("🧸", size = 44) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BigTile(
                    label = "I need…",
                    modifier = Modifier.weight(1f),
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onNeeds,
                ) { EmojiIcon("🙋", size = 44) }
                BigTile(
                    label = "Wait time",
                    modifier = Modifier.weight(1f),
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onWait,
                ) { EmojiIcon("⏳", size = 44) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BigTile(
                    label = "Bedtime",
                    modifier = Modifier.weight(1f),
                    container = MaterialTheme.colorScheme.surfaceVariant,
                    content = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onBedtime,
                ) { EmojiIcon("🌙", size = 44) }
            }
        }
    }
}
