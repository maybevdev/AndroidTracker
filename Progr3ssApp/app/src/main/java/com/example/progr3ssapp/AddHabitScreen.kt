package com.example.progr3ssapp

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.progr3ssapp.network.models.HabitCategoryDto

@Composable
fun AddHabitScreen(
    onHabitSaved: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddHabitViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            Toast.makeText(context, "Habit created!", Toast.LENGTH_SHORT).show()
            onHabitSaved()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            "New habit",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = uiState.name,
            onValueChange = viewModel::onNameChange,
            label = { Text("Habit name") },
            placeholder = { Text("e.g. Morning run") },
            enabled = !uiState.isSaving,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = uiState.description,
            onValueChange = viewModel::onDescriptionChange,
            label = { Text("Description (optional)") },
            placeholder = { Text("Why does this habit matter to you?") },
            enabled = !uiState.isSaving,
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = uiState.goal,
            onValueChange = viewModel::onGoalChange,
            label = { Text("Goal") },
            placeholder = { Text("e.g. Run 10 times in 2 weeks") },
            enabled = !uiState.isSaving,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))

        Text("Category", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        when {
            uiState.isLoadingCategories -> {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            }
            uiState.categories.isEmpty() -> {
                Text(
                    "Couldn't load the categories.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = viewModel::loadCategories) { Text("Try again") }
            }
            else -> {
                CategoryPicker(
                    categories = uiState.categories,
                    selectedId = uiState.selectedCategoryId,
                    onSelect = viewModel::onCategorySelected,
                    enabled = !uiState.isSaving
                )
            }
        }

        // Errors (e.g. "Choose a category") show here, above the buttons
        uiState.error?.let { message ->
            Spacer(Modifier.height(16.dp))
            Text(message, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !uiState.isSaving,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = viewModel::save,
                enabled = !uiState.isSaving && !uiState.isLoadingCategories,
                modifier = Modifier.weight(1f)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Create")
                }
            }
        }
    }
}

// Shows the categories as tiles, two per row
@Composable
private fun CategoryPicker(
    categories: List<HabitCategoryDto>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { category ->
                    CategoryTile(
                        category = category,
                        selected = category.id == selectedId,
                        onClick = { onSelect(category.id) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f)
                    )
                }
                // With an odd number of categories, keep the last tile half-width
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: HabitCategoryDto,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(2.dp, colors.secondary) else null,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(categoryEmoji(category.name), fontSize = 20.sp)
            Spacer(Modifier.width(8.dp))
            Text(category.name, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// The backend's category icons are SVG files, so we show a matching emoji instead.
// Other screens (Home, Profile) will reuse this too.
fun categoryEmoji(categoryName: String?): String = when (categoryName?.lowercase()) {
    "exercise" -> "🏋️"
    "reading" -> "📖"
    "study" -> "💻"
    "hydration" -> "💧"
    "writing" -> "✏️"
    "running" -> "🏃"
    else -> "⭐"
}