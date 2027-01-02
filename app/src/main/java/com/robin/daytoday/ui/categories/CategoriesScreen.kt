package com.robin.daytoday.ui.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.robin.daytoday.data.Category
import com.robin.daytoday.ui.components.CategoryAvatar
import com.robin.daytoday.ui.components.EmptyState
import com.robin.daytoday.ui.components.ScreenTopBar
import com.robin.daytoday.ui.settings.CategoryEditorDialog
import com.robin.daytoday.ui.settings.MergeCategoryDialog
import com.robin.daytoday.ui.settings.SettingsViewModel
import com.robin.daytoday.util.AppStrings
import com.robin.daytoday.util.LocalStrings

/**
 * Dedicated category manager: searchable list with compact rows so the long
 * category list no longer bloats the Settings screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val categories by viewModel.categories.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var query by rememberSaveable { mutableStateOf("") }
    var showAddCategory by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deletingCategory by remember { mutableStateOf<Category?>(null) }
    var mergingCategory by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    val filtered = remember(categories, query) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            categories
        } else {
            categories.filter { it.name.contains(needle, ignoreCase = true) }
        }
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = s.tr("Categories"),
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddCategory = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = s.tr("Add category"))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(s.tr("Search categories")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = s.tr("Clear search")
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = s.categoryCount(filtered.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
            Spacer(Modifier.height(6.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        icon = Icons.Default.Search,
                        title = s.tr("No categories found"),
                        subtitle = s.tr("Try a different name.")
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.id }) { category ->
                        CategoryRow(
                            category = category,
                            s = s,
                            onClick = { editingCategory = category },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    if (showAddCategory) {
        CategoryEditorDialog(
            category = null,
            categories = categories,
            onDismiss = { showAddCategory = false },
            onSave = { name, emoji, color ->
                viewModel.addCategory(name, emoji, color)
                showAddCategory = false
            }
        )
    }

    editingCategory?.let { category ->
        CategoryEditorDialog(
            category = category,
            categories = categories,
            onDismiss = { editingCategory = null },
            onSave = { name, emoji, color ->
                viewModel.updateCategory(
                    category.copy(name = name, emoji = emoji, colorArgb = color)
                )
                editingCategory = null
            },
            onDelete = if (category.isDefault) null else ({
                editingCategory = null
                deletingCategory = category
            }),
            onMerge = if (category.isDefault) null else ({
                editingCategory = null
                mergingCategory = category
            })
        )
    }

    deletingCategory?.let { category ->
        val target = categories.firstOrNull {
            it.id != category.id && it.name.equals("Other", ignoreCase = true)
        } ?: categories.firstOrNull { it.id != category.id }
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text(s.deleteCategoryQuestion(category.name)) },
            text = {
                Text(target?.let { s.deleteCategoryWarning(category.name, it.name) } ?: "")
            },
            confirmButton = {
                TextButton(onClick = {
                    deletingCategory = null
                    viewModel.deleteCategory(category)
                }) {
                    Text(s.tr("Delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) { Text(s.tr("Cancel")) }
            }
        )
    }

    mergingCategory?.let { source ->
        MergeCategoryDialog(
            source = source,
            categories = categories,
            onDismiss = { mergingCategory = null },
            onConfirm = { target ->
                mergingCategory = null
                viewModel.mergeCategory(source, target)
            }
        )
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    s: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryAvatar(
                emoji = category.emoji,
                color = Color(category.colorArgb),
                size = 30.dp
            )
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 8.dp)
            )
            if (category.isDefault) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                ) {
                    Text(
                        text = s.tr("default"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.size(8.dp))
            }
            Icon(
                Icons.Default.Edit,
                contentDescription = s.tr("Edit"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
