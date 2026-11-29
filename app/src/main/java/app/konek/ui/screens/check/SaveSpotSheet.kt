package app.konek.ui.screens.check

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.konek.domain.CheckEvaluation
import app.konek.ui.components.GradeChip
import app.konek.ui.components.KonekPill
import app.konek.ui.components.KonekPrimaryButton
import app.konek.ui.components.KonekSecondaryButton
import app.konek.ui.components.KonekTextButton
import app.konek.ui.theme.KonekShape
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.metaLine
import app.konek.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SaveSpotBottomSheet(
    evaluation: CheckEvaluation,
    existingBuildings: List<String>,
    defaultBuilding: String,
    onDismiss: () -> Unit,
    onSave: (buildingName: String, spotName: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KonekTheme.colors.surface,
        contentColor = KonekTheme.colors.ink,
        scrimColor = KonekTheme.colors.scrim,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = KonekTheme.colors.outline) }
    ) {
        SaveSpotSheetContent(
            evaluation = evaluation,
            existingBuildings = existingBuildings,
            defaultBuilding = defaultBuilding,
            onDismiss = onDismiss,
            onSave = onSave,
            modifier = Modifier.verticalScroll(rememberScrollState())
        )
    }
}

/** Body of the Save spot sheet (rendered directly in snapshot tests). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SaveSpotSheetContent(
    evaluation: CheckEvaluation,
    existingBuildings: List<String>,
    defaultBuilding: String,
    onDismiss: () -> Unit,
    onSave: (buildingName: String, spotName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val starterSuggestions = remember { listOf("Home", "School", "Dorm", "Cafe") }
    val initialBuildings = remember(existingBuildings) {
        val saved = existingBuildings
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        saved.ifEmpty { starterSuggestions }
    }
    var buildingList by remember(initialBuildings) { mutableStateOf(initialBuildings) }
    var selectedBuilding by rememberSaveable {
        mutableStateOf(
            buildingList.firstOrNull { it.equals(defaultBuilding, ignoreCase = true) }
                ?: buildingList.firstOrNull()
                ?: "Home"
        )
    }
    var showNewBuildingInput by remember { mutableStateOf(false) }
    var newBuildingText by remember { mutableStateOf("") }
    var spotName by rememberSaveable { mutableStateOf("") }

    val addBuilding = {
        val trimmed = newBuildingText.trim()
        if (trimmed.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (buildingList.none { it.equals(trimmed, ignoreCase = true) }) {
                buildingList = buildingList + trimmed
            }
            selectedBuilding = trimmed
            newBuildingText = ""
            showNewBuildingInput = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = KonekSpace.gutter)
            .padding(bottom = KonekSpace.lg)
    ) {
        Text(
            text = "Save this spot",
            style = MaterialTheme.typography.headlineSmall,
            color = KonekTheme.colors.ink
        )
        Spacer(Modifier.height(KonekSpace.sm))
        GradeChip(
            grade = evaluation.pickedGrade,
            label = verdictSentence(evaluation.pickedActivity, evaluation.pickedGrade)
        )
        Spacer(Modifier.height(KonekSpace.xs))
        Text(
            text = metaLine(
                "Score ${evaluation.overallScore}",
                evaluation.networkSnapshot.transportLabel(),
                evaluation.timestampLabel
            ),
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = KonekTheme.colors.muted
        )

        Spacer(Modifier.height(KonekSpace.xl))
        FieldLabel("Building or place")
        Spacer(Modifier.height(KonekSpace.xs))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)) {
            buildingList.forEach { building ->
                val isSelected = building.equals(selectedBuilding, ignoreCase = true)
                KonekPill(
                    text = building,
                    container = if (isSelected) KonekTheme.colors.primaryField else KonekTheme.colors.surfaceHigh,
                    content = if (isSelected) KonekTheme.colors.onPrimaryField else KonekTheme.colors.ink,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedBuilding = building
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
            KonekPill(
                text = "New building",
                icon = Icons.Rounded.Add,
                container = KonekTheme.colors.surfaceHigh,
                content = KonekTheme.colors.ink,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showNewBuildingInput = !showNewBuildingInput
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            )
        }

        AnimatedVisibility(visible = showNewBuildingInput) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = KonekSpace.sm),
                horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KonekTextField(
                    value = newBuildingText,
                    onValueChange = { newBuildingText = it },
                    placeholder = "e.g. Science Building",
                    modifier = Modifier.weight(1f)
                )
                KonekSecondaryButton(text = "Add", onClick = addBuilding)
            }
        }

        Spacer(Modifier.height(KonekSpace.lg))
        FieldLabel("Spot name")
        Spacer(Modifier.height(KonekSpace.sm))
        KonekTextField(
            value = spotName,
            onValueChange = { spotName = it },
            placeholder = "e.g. 2nd floor study desk",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(KonekSpace.xl))
        KonekPrimaryButton(
            text = "Save spot",
            onClick = { onSave(selectedBuilding, spotName) },
            enabled = spotName.trim().isNotEmpty() && selectedBuilding.trim().isNotEmpty(),
            strongHaptic = true,
            modifier = Modifier.fillMaxWidth()
        )
        KonekTextButton(
            text = "Cancel",
            onClick = onDismiss,
            color = KonekTheme.colors.muted,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleSmall, color = KonekTheme.colors.ink)
}

/** Filled tonal text field: surfaceHigh container, no outline or indicator, Tile corners. */
@Composable
private fun KonekTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val c = KonekTheme.colors
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        singleLine = true,
        shape = KonekShape.Tile,
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.surfaceHigh,
            unfocusedContainerColor = c.surfaceHigh,
            disabledContainerColor = c.surfaceHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTextColor = c.ink,
            unfocusedTextColor = c.ink,
            focusedPlaceholderColor = c.muted,
            unfocusedPlaceholderColor = c.muted,
            cursorColor = c.primary
        ),
        modifier = modifier.heightIn(min = 56.dp)
    )
}
