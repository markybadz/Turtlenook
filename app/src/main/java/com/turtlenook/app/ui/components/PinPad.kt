package com.turtlenook.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Numeric keypad for the parent PIN. Dots show length only; digits are never displayed. */
@Composable
fun PinPad(
    value: String,
    maxLength: Int,
    enabled: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.semantics { contentDescription = "${value.length} digits entered" },
        ) {
            repeat(maxLength) { i ->
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(
                            if (i < value.length) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "⌫"))
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { key ->
                    when (key) {
                        "" -> Box(Modifier.size(72.dp))
                        "⌫" -> TextButton(
                            onClick = { if (value.isNotEmpty()) onChange(value.dropLast(1)) },
                            enabled = enabled,
                            modifier = Modifier.size(72.dp).semantics { contentDescription = "Delete digit" },
                        ) { Text("⌫", style = MaterialTheme.typography.headlineSmall) }
                        else -> FilledTonalButton(
                            onClick = { if (value.length < maxLength) onChange(value + key) },
                            enabled = enabled,
                            shape = CircleShape,
                            modifier = Modifier.size(72.dp),
                        ) { Text(key, style = MaterialTheme.typography.headlineSmall) }
                    }
                }
            }
        }
    }
}
