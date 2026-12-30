package com.chjulian.journal.feature.habits.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.usecase.SaveHabitUseCase

private val PickerOptionShape = RoundedCornerShape(16.dp)
private val ShapeOptionCardShape = RoundedCornerShape(18.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HabitEditorSheet(
    editingHabit: Habit?,
    isDark: Boolean,
    onSave: (
        name: String,
        description: String,
        direction: HabitDirection,
        type: HabitType,
        targetCount: Int,
        unit: String,
        scheduledDays: Set<Int>,
        shapeToken: ProfileAvatarShape,
        colorSeedArgb: Long,
        iconKey: HabitIconKey,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftName by remember(editingHabit?.id) { mutableStateOf(editingHabit?.name.orEmpty()) }
    var draftDescription by remember(editingHabit?.id) {
        mutableStateOf(editingHabit?.description.orEmpty())
    }
    var draftDirection by remember(editingHabit?.id) {
        mutableStateOf(editingHabit?.direction ?: HabitDirection.BUILD)
    }
    var draftType by remember(editingHabit?.id) {
        mutableStateOf(editingHabit?.type ?: HabitType.BINARY)
    }
    var draftTargetText by remember(editingHabit?.id) {
        mutableStateOf((editingHabit?.targetCount ?: 10).coerceAtLeast(1).toString())
    }
    var draftUnit by remember(editingHabit?.id) { mutableStateOf(editingHabit?.unit.orEmpty()) }
    var draftDays by remember(editingHabit?.id) {
        mutableStateOf(editingHabit?.scheduledDays ?: Habit.ALL_WEEK_DAYS)
    }
    var draftShape by remember(editingHabit?.id) {
        mutableStateOf(editingHabit?.shapeToken ?: ProfileAvatarShape.CLOVER_4)
    }
    var draftColorSeed by remember(editingHabit?.id) {
        mutableStateOf(editingHabit?.colorSeedArgb ?: CuratedHabitColorSeeds.first().first)
    }
    var draftIconKey by remember(editingHabit?.id) {
        mutableStateOf(editingHabit?.iconKey ?: HabitIconKey.CHECK_CIRCLE)
    }

    val parsedTarget = draftTargetText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val canSave = draftName.trim().isNotEmpty() && draftDays.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = if (editingHabit != null) "Editar hábito" else "Nuevo hábito",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            HabitLivePreview(
                name = draftName,
                direction = draftDirection,
                type = draftType,
                targetCount = parsedTarget,
                unit = draftUnit,
                shapeToken = draftShape,
                colorSeedArgb = draftColorSeed,
                iconKey = draftIconKey,
                isDark = isDark,
            )

            HabitTextFields(
                name = draftName,
                description = draftDescription,
                onNameChange = { draftName = it.take(SaveHabitUseCase.MAX_NAME_LENGTH) },
                onDescriptionChange = {
                    draftDescription = it.take(SaveHabitUseCase.MAX_DESCRIPTION_LENGTH)
                },
            )

            HabitDirectionSelector(
                selectedDirection = draftDirection,
                onSelectDirection = { draftDirection = it },
            )

            HabitTypeSelector(
                selectedType = draftType,
                onSelectType = { draftType = it },
            )

            AnimatedVisibility(visible = draftType == HabitType.QUANTITATIVE) {
                QuantitativeGoalFields(
                    isQuit = draftDirection == HabitDirection.QUIT,
                    targetText = draftTargetText,
                    unit = draftUnit,
                    onTargetTextChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        draftTargetText = digits
                    },
                    onStepDown = {
                        val next = (parsedTarget - 1).coerceAtLeast(1)
                        draftTargetText = next.toString()
                    },
                    onStepUp = {
                        val next = (parsedTarget + 1).coerceAtMost(9999)
                        draftTargetText = next.toString()
                    },
                    onUnitChange = { draftUnit = it.take(SaveHabitUseCase.MAX_UNIT_LENGTH) },
                )
            }

            ScheduledDaysPicker(
                selectedDays = draftDays,
                onToggleDay = { day ->
                    draftDays = if (day in draftDays) {
                        draftDays - day
                    } else {
                        draftDays + day
                    }
                },
            )

            HabitIconPickerRow(
                selectedIcon = draftIconKey,
                onSelectIcon = { draftIconKey = it },
            )

            HabitShapePickerRow(
                selectedShape = draftShape,
                onSelectShape = { draftShape = it },
            )

            HabitColorPickerRow(
                selectedColorSeed = draftColorSeed,
                isDark = isDark,
                onSelectColor = { draftColorSeed = it },
            )

            Button(
                onClick = {
                    onSave(
                        draftName,
                        draftDescription,
                        draftDirection,
                        draftType,
                        if (draftType == HabitType.BINARY) 1 else parsedTarget,
                        if (draftType == HabitType.BINARY) "" else draftUnit,
                        draftDays,
                        draftShape,
                        draftColorSeed,
                        draftIconKey,
                    )
                },
                enabled = canSave,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Guardar",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun HabitLivePreview(
    name: String,
    direction: HabitDirection,
    type: HabitType,
    targetCount: Int,
    unit: String,
    shapeToken: ProfileAvatarShape,
    colorSeedArgb: Long,
    iconKey: HabitIconKey,
    isDark: Boolean,
) {
    val seeded = remember(colorSeedArgb, isDark) {
        buildSeededColorScheme(seedColor = Color(colorSeedArgb), darkTheme = isDark)
    }
    val previewTitle = name.trim().ifEmpty { "Nombre de tu hábito" }
    val previewSubtitle = when {
        type == HabitType.QUANTITATIVE && direction == HabitDirection.QUIT -> {
            val unitText = if (unit.isNotBlank()) " ${unit.trim()}" else ""
            "Límite máx.: $targetCount$unitText"
        }
        type == HabitType.QUANTITATIVE -> {
            val unitText = if (unit.isNotBlank()) " ${unit.trim()}" else ""
            "Meta diaria: $targetCount$unitText"
        }
        direction == HabitDirection.QUIT -> "Meta diaria: Día sin caer"
        else -> "Meta diaria: Sí / No"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = seeded.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.72f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = shapeToken.toExpressiveShapeToken().toMaterialShape(),
                color = seeded.primary,
                contentColor = seeded.onPrimary,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconKey.toImageVector(),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = previewTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = seeded.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = previewSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = seeded.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HabitTextFields(
    name: String,
    description: String,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Nombre") },
            placeholder = { Text("Ej. Leer, Meditar, Tomar agua") },
            singleLine = true,
            supportingText = {
                Text("${name.length} / ${SaveHabitUseCase.MAX_NAME_LENGTH}")
            },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = { Text("Descripción (opcional)") },
            placeholder = { Text("Un pequeño recordatorio o intención") },
            maxLines = 2,
            supportingText = {
                Text("${description.length} / ${SaveHabitUseCase.MAX_DESCRIPTION_LENGTH}")
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HabitDirectionSelector(
    selectedDirection: HabitDirection,
    onSelectDirection: (HabitDirection) -> Unit,
) {
    val options = remember { listOf(HabitDirection.BUILD, HabitDirection.QUIT) }
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = if (selectedDirection == HabitDirection.QUIT) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        checkedContentColor = if (selectedDirection == HabitDirection.QUIT) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Enfoque",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, direction ->
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                }
                ToggleButton(
                    checked = selectedDirection == direction,
                    onCheckedChange = { checked -> if (checked) onSelectDirection(direction) },
                    shapes = shapes,
                    colors = colors,
                    contentPadding = PaddingValues(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = direction.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HabitTypeSelector(
    selectedType: HabitType,
    onSelectType: (HabitType) -> Unit,
) {
    val options = remember { listOf(HabitType.BINARY, HabitType.QUANTITATIVE) }
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Tipo de hábito",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, type ->
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                }
                ToggleButton(
                    checked = selectedType == type,
                    onCheckedChange = { checked -> if (checked) onSelectType(type) },
                    shapes = shapes,
                    colors = colors,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuantitativeGoalFields(
    isQuit: Boolean,
    targetText: String,
    unit: String,
    onTargetTextChange: (String) -> Unit,
    onStepDown: () -> Unit,
    onStepUp: () -> Unit,
    onUnitChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = onStepDown,
            shape = CircleShape,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = if (isQuit) "Disminuir límite" else "Disminuir meta",
                modifier = Modifier.size(18.dp),
            )
        }

        OutlinedTextField(
            value = targetText,
            onValueChange = onTargetTextChange,
            label = { Text(if (isQuit) "Límite máx." else "Meta") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )

        FilledTonalIconButton(
            onClick = onStepUp,
            shape = CircleShape,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Aumentar meta",
                modifier = Modifier.size(18.dp),
            )
        }

        OutlinedTextField(
            value = unit,
            onValueChange = onUnitChange,
            label = { Text("Unidad") },
            placeholder = { Text("min") },
            singleLine = true,
            modifier = Modifier.weight(1.1f),
        )
    }
}

@Composable
private fun ScheduledDaysPicker(
    selectedDays: Set<Int>,
    onToggleDay: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Días programados",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HabitWeekdays.forEach { (day, label) ->
                val selected = day in selectedDays
                FilterChip(
                    selected = selected,
                    onClick = { onToggleDay(day) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (selectedDays.isEmpty()) {
            Text(
                text = "Selecciona al menos un día a la semana.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun HabitIconPickerRow(
    selectedIcon: HabitIconKey,
    onSelectIcon: (HabitIconKey) -> Unit,
) {
    val icons = remember { HabitIconKey.entries }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Icono",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(
                items = icons,
                key = { it.name },
                contentType = { "habit_icon_option" },
            ) { iconKey ->
                val selected = selectedIcon == iconKey
                Surface(
                    shape = PickerOptionShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    border = if (selected) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(PickerOptionShape)
                        .clickable { onSelectIcon(iconKey) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = iconKey.toImageVector(),
                            contentDescription = iconKey.label,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitShapePickerRow(
    selectedShape: ProfileAvatarShape,
    onSelectShape: (ProfileAvatarShape) -> Unit,
) {
    val shapes = remember { ProfileAvatarShape.entries }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Forma",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(
                items = shapes,
                key = { it.name },
                contentType = { "habit_shape_option" },
            ) { option ->
                val selected = selectedShape == option
                Surface(
                    shape = ShapeOptionCardShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (selected) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .width(74.dp)
                        .clip(ShapeOptionCardShape)
                        .clickable { onSelectShape(option) },
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = option.toExpressiveShapeToken().toMaterialShape(),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                            },
                            modifier = Modifier.size(30.dp),
                        ) {}
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitColorPickerRow(
    selectedColorSeed: Long,
    isDark: Boolean,
    onSelectColor: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Color",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(
                items = CuratedHabitColorSeeds,
                key = { it.first },
                contentType = { "habit_color_option" },
            ) { (seedArgb, label) ->
                val selected = selectedColorSeed == seedArgb
                val swatchScheme = remember(seedArgb, isDark) {
                    buildSeededColorScheme(seedColor = Color(seedArgb), darkTheme = isDark)
                }
                Surface(
                    shape = CircleShape,
                    color = if (selected) swatchScheme.primary else Color(seedArgb),
                    border = if (selected) {
                        BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable { onSelectColor(seedArgb) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = label,
                                tint = swatchScheme.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
