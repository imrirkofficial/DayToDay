package com.robin.daytoday.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.robin.daytoday.data.Category
import com.robin.daytoday.util.LocalStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
    category: Category?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, colorArgb: Int) -> Unit,
    onDelete: (() -> Unit)? = null,
    onMerge: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    var name by remember(category) { mutableStateOf(category?.name ?: "") }
    var emoji by remember(category) { mutableStateOf(category?.emoji ?: "") }
    var color by remember(category) {
        mutableStateOf(category?.colorArgb ?: CategoryPalette.random())
    }
    var error by remember(category) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.tr(if (category == null) "New category" else "Edit category")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40); error = null },
                    label = { Text(s.tr("Name")) },
                    isError = error != null,
                    singleLine = true
                )
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it.take(8) },
                    label = { Text(s.tr("Emoji (optional)")) },
                    singleLine = true
                )

                Text(
                    s.tr("Color"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryPalette.forEach { argb ->
                        val selected = argb == color
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { color = argb },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (Color(argb).luminance() > 0.55f) Color.Black
                                    else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (category != null && !category.isDefault) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        onDelete?.let {
                            TextButton(onClick = it) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    s.tr("Delete"),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        onMerge?.let {
                            TextButton(onClick = it) {
                                Icon(Icons.Default.CallMerge, contentDescription = null)
                                Text(s.tr("Merge"))
                            }
                        }
                    }
                }

                error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmed = name.trim()
                val duplicate = categories.any {
                    it.id != category?.id && it.name.trim().equals(trimmed, ignoreCase = true)
                }
                when {
                    trimmed.isEmpty() -> error = s.tr("Category name is required")
                    duplicate -> error = s.tr("A category with this name already exists")
                    else -> onSave(trimmed, emoji.trim().ifBlank { "\u2022" }, color)
                }
            }) { Text(s.tr("Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
        }
    )
}

@Composable
fun MergeCategoryDialog(
    source: Category,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onConfirm: (Category) -> Unit
) {
    val s = LocalStrings.current
    val targets = remember(categories, source.id) {
        categories.filter { it.id != source.id }
    }
    var targetId by remember(source.id) { mutableStateOf<Long?>(null) }
    val selected = targets.firstOrNull { it.id == targetId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.mergeIntoTitle(source.name)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                targets.forEach { target ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { targetId = target.id }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = targetId == target.id,
                            onClick = { targetId = target.id }
                        )
                        Text(
                            "${target.emoji}  ${target.name}",
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { selected?.let(onConfirm) },
                enabled = selected != null
            ) { Text(s.tr("Merge")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
        }
    )
}
