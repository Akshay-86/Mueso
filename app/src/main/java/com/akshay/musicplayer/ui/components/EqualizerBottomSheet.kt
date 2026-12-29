package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.media.player.AudioEffectsController
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    effectsController: AudioEffectsController,
    isDarkMode: Boolean = true,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val colorScheme = MaterialTheme.colorScheme
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary

    val sheetBg = colorScheme.surfaceContainerLow
    val cardBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val closeBtnBg = colorScheme.surfaceContainerHighest

    val isEqEnabled by effectsController.isEnabled.collectAsState()
    val presetName by effectsController.presetName.collectAsState()
    val bandFreqs by effectsController.bandFrequencies.collectAsState()
    val bandLevels by effectsController.bandLevels.collectAsState()
    val minLevelDb by effectsController.minLevelDb.collectAsState()
    val maxLevelDb by effectsController.maxLevelDb.collectAsState()
    val bassBoost by effectsController.bassBoostStrength.collectAsState()
    val isClarityEnabled by effectsController.isClarityEnabled.collectAsState()
    val isBitPerfectEnabled by effectsController.isBitPerfectEnabled.collectAsState()

    val presets = listOf("Flat", "Bass Boost", "Rock", "Pop", "Vocal", "Acoustic", "EDM")
    val haptic = LocalHapticFeedback.current
    val activeEq = isEqEnabled && !isBitPerfectEnabled
    val canReset = activeEq && (!presetName.equals("Flat", ignoreCase = true) || bandLevels.any { it != 0 })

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
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // M3E Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        containerColor = if (activeEq) colorScheme.primaryContainer else closeBtnBg,
                        contentColor = if (activeEq) colorScheme.onPrimaryContainer else textSecondary,
                        shape = ExpressiveClover4Shape,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column {
                        Text(
                            text = "Equalizer & DSP",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = textPrimary
                        )
                        Text(
                            text = when {
                                isBitPerfectEnabled -> "Bit-Perfect DAC • DSP Bypassed"
                                isEqEnabled -> "DSP Active • $presetName"
                                else -> "Equalizer Off"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = when {
                                isBitPerfectEnabled -> colorScheme.tertiary
                                isEqEnabled -> accent
                                else -> textSecondary
                            }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimatedVisibility(
                        visible = canReset,
                        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f),
                        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f)
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset to Flat",
                            containerColor = colorScheme.secondaryContainer,
                            contentColor = colorScheme.onSecondaryContainer,
                            shape = ExpressiveSquircleShape,
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                effectsController.applyPreset("Flat")
                            }
                        )
                    }

                    Switch(
                        checked = activeEq,
                        onCheckedChange = { effectsController.setEqualizerEnabled(it) },
                        enabled = !isBitPerfectEnabled,
                        thumbContent = {
                            AnimatedContent(
                                targetState = activeEq,
                                transitionSpec = {
                                    (scaleIn(initialScale = 0.5f, animationSpec = ExpressiveMotion.spatialSpring()) + fadeIn(tween(120)))
                                        .togetherWith(scaleOut(targetScale = 0.5f, animationSpec = tween(120)) + fadeOut(tween(90)))
                                },
                                label = "EqSwitchThumbAnim"
                            ) { checkedState ->
                                if (checkedState) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                        tint = accent
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                        tint = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = onAccent,
                            checkedTrackColor = accent
                        )
                    )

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
            }

            // Bit-Perfect DAC Notice Card
            if (isBitPerfectEnabled) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = colorScheme.tertiaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.Hearing,
                            contentDescription = null,
                            containerColor = colorScheme.tertiary,
                            contentColor = colorScheme.onTertiary,
                            shape = ExpressiveSoftBurstShape,
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bit-Perfect DAC Mode Active",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "EQ and DSP effects are bypassed to send pure audio to your DAC.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                ),
                                color = colorScheme.onTertiaryContainer.copy(alpha = 0.82f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(ExpressivePillShape)
                                .clickable { effectsController.setBitPerfectEnabled(false) }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .background(colorScheme.onTertiaryContainer.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Disable",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // M3E Preset Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PRESETS",
                        color = textSecondary,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    )
                    if (presetName.equals("Custom", ignoreCase = true) && activeEq) {
                        Box(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(colorScheme.secondaryContainer)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Custom Curve",
                                color = colorScheme.onSecondaryContainer,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val isSelected = presetName.equals(preset, ignoreCase = true)
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = {
                                if (!isBitPerfectEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    effectsController.setEqualizerEnabled(true)
                                    effectsController.applyPreset(preset)
                                }
                            },
                            enabled = !isBitPerfectEnabled,
                            modifier = Modifier.heightIn(min = 42.dp),
                            colors = ToggleButtonDefaults.colors(
                                containerColor = cardBg,
                                contentColor = textPrimary,
                                checkedContainerColor = accent,
                                checkedContentColor = onAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = preset,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Tall Precision Frequency Bands Card
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FREQUENCY BANDS",
                            color = textSecondary,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(colorScheme.surfaceContainerHighest)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${minLevelDb} to +${maxLevelDb} dB",
                                style = tabularTextStyle(
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                ),
                                color = textSecondary
                            )
                        }
                    }

                    // Real-Time Acoustic Spline Response Curve
                    if (bandFreqs.isNotEmpty()) {
                        val baselineColor = textSecondary.copy(alpha = 0.25f)
                        val curveColor = if (activeEq) accent else textSecondary.copy(alpha = 0.45f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colorScheme.surfaceContainerLowest)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val zeroY = h / 2f

                                // Subtle 0 dB dashed baseline
                                drawLine(
                                    color = baselineColor,
                                    start = Offset(0f, zeroY),
                                    end = Offset(w, zeroY),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                )

                                val totalRange = (maxLevelDb - minLevelDb).coerceAtLeast(1)
                                val points = bandFreqs.mapIndexed { idx, _ ->
                                    val level = bandLevels.getOrNull(idx) ?: 0
                                    val frac = ((level - minLevelDb).toFloat() / totalRange).coerceIn(0f, 1f)
                                    val x = if (bandFreqs.size > 1) idx * (w / (bandFreqs.size - 1)) else w / 2f
                                    val y = h - (frac * h)
                                    Offset(x, y)
                                }

                                if (points.size >= 2) {
                                    val strokePath = Path()
                                    val fillPath = Path()
                                    strokePath.moveTo(points.first().x, points.first().y)
                                    fillPath.moveTo(points.first().x, h)
                                    fillPath.lineTo(points.first().x, points.first().y)

                                    for (i in 0 until points.size - 1) {
                                        val p0 = points[i]
                                        val p1 = points[i + 1]
                                        val cx = (p0.x + p1.x) / 2f
                                        strokePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                                        fillPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                                    }

                                    fillPath.lineTo(points.last().x, h)
                                    fillPath.close()

                                    val curveAlpha = if (activeEq) 0.34f else 0.10f
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            listOf(accent.copy(alpha = curveAlpha), Color.Transparent)
                                        )
                                    )
                                    drawPath(
                                        path = strokePath,
                                        color = curveColor,
                                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    points.forEach { pt ->
                                        drawCircle(
                                            color = curveColor,
                                            radius = 3.dp.toPx(),
                                            center = pt
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tall Precision Vertical EQ Faders + dB Scale Ruler
                    val faderTrackHeight = 264.dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left dB reference ruler aligned with the fader track
                        Column(
                            modifier = Modifier
                                .padding(top = 30.dp, bottom = 26.dp, end = 4.dp)
                                .height(faderTrackHeight),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "+$maxLevelDb",
                                style = tabularTextStyle(
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                ),
                                color = textSecondary.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "0",
                                style = tabularTextStyle(
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                ),
                                color = textSecondary.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "$minLevelDb",
                                style = tabularTextStyle(
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                ),
                                color = textSecondary.copy(alpha = 0.65f)
                            )
                        }

                        // Band faders
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bandFreqs.forEachIndexed { index, freqHz ->
                                val levelDb = bandLevels.getOrNull(index) ?: 0
                                EqualizerFaderBar(
                                    freqHz = freqHz,
                                    levelDb = levelDb,
                                    minDb = minLevelDb,
                                    maxDb = maxLevelDb,
                                    enabled = activeEq,
                                    accentColor = accent,
                                    onAccentColor = onAccent,
                                    faderHeight = faderTrackHeight,
                                    onLevelChange = { newLevel ->
                                        effectsController.setBandLevel(index, newLevel)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Sleek M3E Segmented DSP Controls
            ExpressiveSegmentedGroup {
                // 1. Bass Boost
                ExpressiveSegmentedItem(
                    index = 0,
                    count = 2,
                    containerColor = cardBg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                ExpressiveIconBadge(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    containerColor = if (bassBoost > 0 && !isBitPerfectEnabled) accent.copy(alpha = 0.16f) else closeBtnBg,
                                    contentColor = if (bassBoost > 0 && !isBitPerfectEnabled) accent else textSecondary,
                                    shape = ExpressiveSquircleShape,
                                    size = 38.dp,
                                    iconSize = 19.dp
                                )
                                Column {
                                    Text(
                                        text = "Bass Boost",
                                        color = textPrimary,
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Sub-bass low-end punch",
                                        color = textSecondary,
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .background(
                                        if (bassBoost > 0 && !isBitPerfectEnabled) colorScheme.primaryContainer
                                        else colorScheme.surfaceContainerHighest
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$bassBoost%",
                                    style = tabularTextStyle(
                                        MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = ActiveAppFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    ),
                                    color = if (bassBoost > 0 && !isBitPerfectEnabled) colorScheme.onPrimaryContainer else textSecondary
                                )
                            }
                        }

                        val bassSliderState = rememberSliderState(
                            value = bassBoost.toFloat().coerceIn(0f, 100f),
                            trackRange = 0f..100f
                        )
                        LaunchedEffect(bassBoost) {
                            if (!bassSliderState.isDragging) {
                                bassSliderState.value = bassBoost.toFloat().coerceIn(0f, 100f)
                            }
                        }
                        Slider(
                            state = bassSliderState,
                            onValueChange = { newValue ->
                                bassSliderState.value = newValue
                                effectsController.setBassBoost(newValue.toInt())
                            },
                            enabled = !isBitPerfectEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = colorScheme.surfaceContainerHighest
                            )
                        )
                    }
                }

                // 2. Studio Master Clarity
                ExpressiveSegmentedItem(
                    index = 1,
                    count = 2,
                    containerColor = cardBg
                ) {
                    val isClarityChecked = isClarityEnabled && !isBitPerfectEnabled
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                containerColor = if (isClarityChecked) accent.copy(alpha = 0.18f) else closeBtnBg,
                                contentColor = if (isClarityChecked) accent else textSecondary,
                                shape = ExpressiveCookie9Shape,
                                size = 38.dp,
                                iconSize = 19.dp
                            )
                            Column {
                                Text(
                                    text = "Studio Master Clarity",
                                    color = textPrimary,
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Expands acoustic air sparkle & dynamic punch",
                                    color = textSecondary,
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Switch(
                            checked = isClarityChecked,
                            onCheckedChange = { effectsController.setClarityEnabled(it) },
                            enabled = !isBitPerfectEnabled,
                            thumbContent = {
                                AnimatedContent(
                                    targetState = isClarityChecked,
                                    transitionSpec = {
                                        (scaleIn(initialScale = 0.5f, animationSpec = ExpressiveMotion.spatialSpring()) + fadeIn(tween(120)))
                                            .togetherWith(scaleOut(targetScale = 0.5f, animationSpec = tween(120)) + fadeOut(tween(90)))
                                    },
                                    label = "ClaritySwitchThumbAnim"
                                ) { checkedState ->
                                    if (checkedState) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                            tint = accent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                            tint = colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = onAccent,
                                checkedTrackColor = accent
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualizerFaderBar(
    freqHz: Int,
    levelDb: Int,
    minDb: Int,
    maxDb: Int,
    enabled: Boolean,
    accentColor: Color,
    onAccentColor: Color,
    faderHeight: androidx.compose.ui.unit.Dp,
    onLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val label = if (freqHz >= 1000) {
        val k = freqHz / 1000f
        if (k == k.toInt().toFloat()) "${k.toInt()}k" else "${k}k"
    } else {
        "$freqHz"
    }

    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    val currentLevelDb by rememberUpdatedState(levelDb)
    val totalRange = (maxDb - minDb).coerceAtLeast(1)
    val fraction = ((levelDb - minDb).toFloat() / totalRange).coerceIn(0f, 1f)

    val thumbHeight by animateDpAsState(
        targetValue = if (isDragging) 10.dp else 8.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "eqThumbHeight_$freqHz"
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (isDragging) 32.dp else 26.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "eqThumbWidth_$freqHz"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        // Tabular dB Pill Badge
        Box(
            modifier = Modifier
                .height(22.dp)
                .clip(ExpressivePillShape)
                .background(
                    if (levelDb != 0 && enabled) colorScheme.primaryContainer
                    else colorScheme.surfaceContainerHighest
                )
                .padding(horizontal = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (levelDb > 0) "+$levelDb" else "$levelDb",
                style = tabularTextStyle(
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                ),
                color = if (levelDb != 0 && enabled) colorScheme.onPrimaryContainer else textSecondary,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }

        // Tall, Slim-Handle Vertical Fader Touch Area
        BoxWithConstraints(
            modifier = Modifier
                .height(faderHeight)
                .fillMaxWidth()
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(
                        onDoubleTap = {
                            if (currentLevelDb != 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLevelChange(0)
                            }
                        },
                        onTap = { offset ->
                            val thumbH = 10.dp.toPx()
                            val availableTravel = (size.height - thumbH).coerceAtLeast(1f)
                            val touchY = (offset.y - thumbH / 2f).coerceIn(0f, availableTravel)
                            val frac = 1f - (touchY / availableTravel)
                            val rawLevel = (minDb + frac * totalRange).roundToInt().coerceIn(minDb, maxDb)
                            val targetLevel = if (rawLevel in -1..1) 0 else rawLevel
                            if (targetLevel == 0 && currentLevelDb != 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onLevelChange(targetLevel)
                        }
                    )
                }
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val thumbH = 10.dp.toPx()
                            val availableTravel = (size.height - thumbH).coerceAtLeast(1f)
                            val touchY = (change.position.y - thumbH / 2f).coerceIn(0f, availableTravel)
                            val frac = 1f - (touchY / availableTravel)
                            val rawLevel = (minDb + frac * totalRange).roundToInt().coerceIn(minDb, maxDb)
                            val targetLevel = if (rawLevel in -1..1) 0 else rawLevel
                            if (targetLevel == 0 && currentLevelDb != 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onLevelChange(targetLevel)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val restThumbHeight = 8.dp
            val travel = (maxHeight - restThumbHeight).coerceAtLeast(1.dp)
            val thumbOffset = travel * (1f - fraction)
            val centerOffset = travel / 2f

            // Slim precision background track
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .padding(vertical = restThumbHeight / 2f)
                    .clip(ExpressivePillShape)
                    .background(colorScheme.surfaceContainerLowest)
            )

            // Center 0 dB detent tick
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(1.5.dp)
                    .clip(CircleShape)
                    .background(textSecondary.copy(alpha = 0.42f))
            )

            // Active track fill from 0 dB center to current thumb position
            if (levelDb != 0) {
                val fillTop = minOf(centerOffset, thumbOffset) + restThumbHeight / 2f
                val fillHeight = if (centerOffset > thumbOffset) {
                    centerOffset - thumbOffset
                } else {
                    thumbOffset - centerOffset
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = fillTop)
                        .width(10.dp)
                        .height(fillHeight)
                        .clip(ExpressivePillShape)
                        .background(
                            if (enabled) accentColor.copy(alpha = 0.90f)
                            else textSecondary.copy(alpha = 0.25f)
                        )
                )
            }

            // Sleek, slim M3E pill indicator thumb
            val currentThumbOffset = (thumbOffset - (thumbHeight - restThumbHeight) / 2f).coerceIn(0.dp, maxHeight - thumbHeight)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = currentThumbOffset)
                    .width(thumbWidth)
                    .height(thumbHeight)
                    .clip(ExpressivePillShape)
                    .background(
                        if (enabled) accentColor
                        else colorScheme.surfaceContainerHighest
                    )
                    .border(
                        width = 1.dp,
                        color = colorScheme.surfaceContainerLowest,
                        shape = ExpressivePillShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(2.dp)
                        .clip(ExpressivePillShape)
                        .background(
                            if (enabled) onAccentColor.copy(alpha = 0.9f)
                            else textSecondary.copy(alpha = 0.4f)
                        )
                )
            }
        }

        // Tabular Frequency Label
        Text(
            text = label,
            style = tabularTextStyle(
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            ),
            color = if (enabled) textPrimary else textSecondary,
            maxLines = 1
        )
    }
}
