package com.akshay.musicplayer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.MusicLanguage
import com.akshay.musicplayer.domain.models.SupportedLanguages
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale

@Composable
fun LanguageBadge(
    script: String,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    size: Dp = 26.dp,
    fontSize: TextUnit = 12.sp,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val colorScheme = MaterialTheme.colorScheme
    val onAccent = if (accentColor == colorScheme.primary) colorScheme.onPrimary else colorScheme.onPrimaryContainer
    Box(
        modifier = modifier
            .size(size)
            .clip(ExpressiveSquircleShape)
            .background(
                if (isSelected) accentColor
                else colorScheme.primaryContainer
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = script,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = ActiveAppFontFamily,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold
            ),
            color = if (isSelected) onAccent else colorScheme.onPrimaryContainer,
            maxLines = 1
        )
    }
}

private fun isAutoLanguage(name: String): Boolean {
    val trimmed = name.trim()
    return trimmed.isBlank() ||
        trimmed.equals("Auto", ignoreCase = true) ||
        trimmed.equals("Default", ignoreCase = true)
}

private fun normalizeDraftLanguages(rawLanguages: Set<String>): Set<String> {
    val specific = linkedSetOf<String>()
    val seenLower = mutableSetOf<String>()
    for (entry in rawLanguages) {
        for (part in entry.split(",")) {
            val trimmed = part.trim()
            if (isAutoLanguage(trimmed)) continue
            val canonical = SupportedLanguages.ALL.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.code.equals(trimmed, ignoreCase = true)
            }?.name ?: trimmed
            if (seenLower.add(canonical.lowercase())) {
                specific.add(canonical)
            }
        }
    }
    return if (specific.isEmpty()) setOf("Auto") else specific
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectorBottomSheet(
    selectedLanguage: String,
    isDarkMode: Boolean = true,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    selectedLanguages: Set<String> = setOf(selectedLanguage),
    onApplyLanguages: ((Set<String>) -> Unit)? = null
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val colorScheme = MaterialTheme.colorScheme
    val accentColor = colorScheme.primary
    val onAccent = colorScheme.onPrimary

    val sheetBg = colorScheme.surfaceContainerLow
    val cardBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSub = colorScheme.onSurfaceVariant
    val closeBtnBg = colorScheme.surfaceContainerHighest

    var searchQuery by remember { mutableStateOf("") }
    var selectedSet by remember(selectedLanguages, selectedLanguage) {
        mutableStateOf(normalizeDraftLanguages(selectedLanguages))
    }

    val isAutoSelected = remember(selectedSet) {
        selectedSet.isEmpty() || (selectedSet.size == 1 && isAutoLanguage(selectedSet.first()))
    }
    val selectedSpecificCount = remember(selectedSet, isAutoSelected) {
        if (isAutoSelected) 0 else selectedSet.size
    }
    val summaryText = remember(isAutoSelected, selectedSpecificCount, selectedSet) {
        when {
            isAutoSelected -> "Auto"
            selectedSpecificCount == 1 -> "1 language selected (${selectedSet.first()})"
            else -> "$selectedSpecificCount languages selected"
        }
    }

    fun toggleDraftLanguage(languageName: String) {
        if (isAutoLanguage(languageName)) {
            selectedSet = setOf("Auto")
            return
        }
        val currentSpecific = if (isAutoSelected) {
            linkedSetOf()
        } else {
            selectedSet.filterNot { isAutoLanguage(it) }.toMutableSet()
        }
        val existing = currentSpecific.firstOrNull { it.equals(languageName, ignoreCase = true) }
        if (existing != null) {
            currentSpecific.remove(existing)
        } else {
            currentSpecific.add(languageName)
        }
        selectedSet = if (currentSpecific.isEmpty()) setOf("Auto") else currentSpecific.toSet()
    }

    fun applySelection() {
        val finalSelection = if (isAutoSelected) setOf("Auto") else selectedSet
        if (onApplyLanguages != null) {
            onApplyLanguages(finalSelection)
        } else {
            onLanguageSelected(finalSelection.joinToString(", "))
        }
        onDismiss()
    }

    val filteredLanguages = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            SupportedLanguages.ALL
        } else {
            val q = searchQuery.trim().lowercase()
            SupportedLanguages.ALL.filter {
                it.name.lowercase().contains(q) ||
                    it.nativeName.lowercase().contains(q) ||
                    it.sampleArtists.lowercase().contains(q) ||
                    it.nativeScript.lowercase().contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Translate,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = ExpressiveCookie9Shape,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column {
                        Text(
                            text = "Music & Content Languages",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isAutoSelected) colorScheme.surfaceContainerHighest else colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = summaryText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isAutoSelected) textSub else colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                ExpressiveIconBadge(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    containerColor = closeBtnBg,
                    contentColor = textPrimary,
                    shape = ExpressiveSquircleShape,
                    size = 38.dp,
                    iconSize = 18.dp,
                    onClick = onDismiss
                )
            }

            // Borderless Tonal Search Filter Box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search language (e.g. Telugu, Hindi, Tamil...)",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 13.sp
                        ),
                        color = textSub
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = textSub,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = ActiveAppFontFamily
                ),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = cardBg,
                    unfocusedContainerColor = cardBg,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary,
                    cursorColor = accentColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )

            // Segmented Multi-Select Languages List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp),
                verticalArrangement = Arrangement.spacedBy(2.5.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                itemsIndexed(filteredLanguages, key = { _, lang -> lang.code }) { index, lang: MusicLanguage ->
                    val isSelected = if (isAutoLanguage(lang.name)) {
                        isAutoSelected
                    } else {
                        !isAutoSelected && selectedSet.any { it.equals(lang.name, ignoreCase = true) }
                    }
                    val itemShape = expressiveSegmentedShape(index, filteredLanguages.size)
                    val itemBg by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.primaryContainer.copy(alpha = 0.65f) else cardBg,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "ItemBg"
                    )
                    val interaction = remember { MutableInteractionSource() }
                    val isPressed by interaction.collectIsPressedAsState()

                    Surface(
                        shape = itemShape,
                        color = itemBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .expressivePressScale(pressed = isPressed, pressedScale = 0.985f)
                            .toggleable(
                                value = isSelected,
                                role = Role.Checkbox,
                                interactionSource = interaction,
                                indication = ripple(),
                                onValueChange = { toggleDraftLanguage(lang.name) }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                LanguageBadge(
                                    script = lang.nativeScript,
                                    size = 42.dp,
                                    fontSize = 17.sp,
                                    isSelected = isSelected,
                                    accentColor = accentColor
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = lang.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = ActiveAppFontFamily,
                                                fontSize = 15.sp,
                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                                            ),
                                            color = textPrimary
                                        )
                                        Text(
                                            text = "(${lang.nativeName})",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = ActiveAppFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = if (isSelected) colorScheme.onPrimaryContainer else textSub,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (lang.sampleArtists.isNotBlank()) {
                                        Text(
                                            text = lang.sampleArtists,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = ActiveAppFontFamily,
                                                fontSize = 11.sp
                                            ),
                                            color = textSub,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }

                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = accentColor,
                                    checkmarkColor = onAccent,
                                    uncheckedColor = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }
                }

                if (filteredLanguages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ExpressiveIconBadge(
                                    imageVector = Icons.Default.SearchOff,
                                    contentDescription = null,
                                    containerColor = colorScheme.primaryContainer,
                                    contentColor = colorScheme.onPrimaryContainer,
                                    shape = ExpressiveSoftBurstShape,
                                    size = 56.dp,
                                    iconSize = 26.dp
                                )
                                Text(
                                    text = "No languages matching \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = textSub
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar: Reset to Auto + Apply / Done Pill CTA
            HorizontalDivider(
                color = colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 1.dp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = { selectedSet = setOf("Auto") },
                    enabled = !isAutoSelected,
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reset to Auto",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }

                Button(
                    onClick = { applySelection() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (isAutoSelected) "Done" else "Apply ($selectedSpecificCount)",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
