package com.turtlenook.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.stringResource
import com.turtlenook.app.R

/** Animal avatars a child can pick. Stored as the emoji itself. No photos are ever collected. */
val Avatars = listOf("🐢", "🐱", "🐶", "🦊", "🐼", "🐰", "🦉", "🐳", "🦕", "🐝", "🐧", "🦁")

/** Emoji choices for parent-created activities. */
val ActivityEmojis = listOf(
    "⭐", "🧸", "🎧", "🛌", "🧩", "🎨", "📚", "🎵", "🚗", "🦖", "🌳", "🪀",
    "🧃", "🛁", "🚶", "🧱", "🫧", "🌙", "🐾", "💛",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalmTopBar(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            }
        },
        actions = { actions() },
    )
}

/** Big, rounded, high-touch-target tile used across Child Mode. Minimum 96dp tall. */
@Composable
fun BigTile(
    label: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val still = rememberReduceMotion(false)
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !still) 0.96f else 1f,
        animationSpec = tween(150),
        label = "tilePress",
    )
    Card(
        modifier = modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .heightIn(min = 96.dp)
            .semantics(mergeDescendants = true) { contentDescription = label },
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        interactionSource = interaction,
        onClick = onClick,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            icon()
            Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun EmojiIcon(emoji: String, size: Int = 44) {
    Text(emoji, fontSize = size.sp, modifier = Modifier.clearAndSetSemantics { })
}

/** An activity's picture: the family's own photo when there is one, otherwise its emoji. */
@Composable
fun ActivityPicture(activity: com.turtlenook.app.data.db.CalmingActivityEntity, size: androidx.compose.ui.unit.Dp, emojiSize: Int) {
    val photo = activity.photoUri
    if (photo != null) {
        UriImage(photo, Modifier.size(size).clip(RoundedCornerShape(size / 6))) { EmojiIcon(activity.emoji, emojiSize) }
    } else {
        EmojiIcon(activity.emoji, emojiSize)
    }
}

@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(Modifier.padding(16.dp)) { content() }
    }
}

/** A selectable row of options (radio-like), large enough for easy tapping. */
@Composable
fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            val isSel = option == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.RadioButton) { onSelect(option) }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.RadioButton(selected = isSel, onClick = { onSelect(option) })
                Text(label(option), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
fun ErrorText(message: String?) {
    if (message != null) {
        Text(
            message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** A simple bulleted list. Each line reads on its own with TalkBack. */
@Composable
fun BulletList(items: Array<String>, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEach { Text("•  $it", style = style) }
    }
}
