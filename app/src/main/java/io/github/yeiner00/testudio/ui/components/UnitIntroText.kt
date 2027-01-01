package io.github.yeiner00.testudio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.yeiner00.testudio.ui.theme.InkPrimary
import io.github.yeiner00.testudio.ui.theme.InkSecondary

/**
 * A unit introduction: one idea per line in the deck file. Several lines read as a list of
 * key ideas; a single line reads as a paragraph.
 */
@Composable
fun UnitIntroText(intro: String, modifier: Modifier = Modifier) {
    val lines = remember(intro) {
        intro.lines().map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotEmpty() }
    }
    if (lines.size <= 1) {
        Text(
            text = lines.firstOrNull().orEmpty(),
            style = MaterialTheme.typography.bodyLarge,
            color = InkPrimary,
            modifier = modifier
        )
        return
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        lines.forEach { line ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkSecondary
                )
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
