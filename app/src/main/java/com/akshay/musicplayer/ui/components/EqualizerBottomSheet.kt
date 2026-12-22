package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.media.player.AudioEffectsController
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    effectsController: AudioEffectsController,
    isDarkMode: Boolean = true,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = LocalAccentColor.current
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF101014) else Color.White
    val isPureBlack = LocalIsPureBlack.current

    val sheetBg = when {
        isPureBlack -> Color(0xFF0A0A0D)
        isDarkMode -> Color(0xFF15151F)
        else -> Color(0xFFFBFBFF)
    }
    val cardBg = when {
        isPureBlack -> Color(0xFF15151B)
        isDarkMode -> Color(0xFF21212E)
        else -> Color(0xFFF0F0F6)
    }
    val textPrimary = if (isDarkMode || isPureBlack) Color.White else Color(0xFF13131A)
    val textSecondary = if (isDarkMode || isPureBlack) Color.White.copy(alpha = 0.62f) else Color(0xFF5D5D6A)
    val closeBtnBg = if (isDarkMode || isPureBlack) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(ExpressivePillShape)
                        .background(if (isDarkMode || isPureBlack) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.20f))
                )
            }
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
            // Header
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
                        containerColor = accent.copy(alpha = 0.18f),
                        contentColor = accent,
                        shape = ExpressiveClover4Shape,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column {
                        Text(
                            text = "Equalizer & DSP",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp
                        )
                        Text(
                            text = if (isBitPerfectEnabled) "Bit-Perfect Mode (DSP Bypassed)"
                            else if (isEqEnabled) "DSP Active • $presetName"
                            else "Equalizer Disabled",
                            color = if (isBitPerfectEnabled) Color(0xFFFFB74D) else textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isChecked = isEqEnabled && !isBitPerfectEnabled
                    Switch(
                        checked = isChecked,
                        onCheckedChange = { effectsController.setEqualizerEnabled(it) },
                        enabled = !isBitPerfectEnabled,
                        thumbContent = {
                            AnimatedContent(
                                targetState = isChecked,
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
                                        tint = Color.DarkGray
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

            // Borderless Bit-Perfect Notice Card
            if (isBitPerfectEnabled) {
                val warnColor = Color(0xFFFFA726)
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDarkMode || isPureBlack) Color(0xFF2B1E0D) else Color(0xFFFFF3E0)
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
                            containerColor = warnColor.copy(alpha = 0.22f),
                            contentColor = warnColor,
                            shape = ExpressiveSoftBurstShape,
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bit-Perfect DAC Mode Active",
                                color = if (isDarkMode || isPureBlack) Color(0xFFFFB74D) else Color(0xFFE65100),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "EQ and DSP effects are bypassed to send pure audio to your DAC.",
                                color = if (isDarkMode || isPureBlack) Color.White.copy(alpha = 0.78f) else Color(0xFF5D4037),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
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
                                    .background(warnColor.copy(alpha = 0.24f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Disable",
                                    color = if (isDarkMode || isPureBlack) Color(0xFFFFCA28) else Color(0xFFE65100),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // Presets Horizontal Row with Spring-Morphing Corners
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PRESETS",
                    color = textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val isSelected = presetName.equals(preset, ignoreCase = true)
                        val interaction = remember { MutableInteractionSource() }
                        val isPressed by interaction.collectIsPressedAsState()
                        val corner by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 14.dp,
                            animationSpec = ExpressiveMotion.spatialSpring(),
                            label = "eqPresetCorner_$preset"
                        )
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) accent else cardBg,
                            animationSpec = ExpressiveMotion.effectsSpring(),
                            label = "eqPresetBg_$preset"
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .expressivePressScale(pressed = isPressed)
                                .clip(RoundedCornerShape(corner))
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    enabled = !isBitPerfectEnabled
                                ) {
                                    effectsController.setEqualizerEnabled(true)
                                    effectsController.applyPreset(preset)
                                }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(corner))
                                    .background(bg)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset,
                                    color = if (isSelected) onAccent else textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Borderless Tonal Sliders Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "FREQUENCY BANDS",
                        color = textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    )

                    // Real-Time Acoustic Spline Response Curve
                    if (bandFreqs.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    when {
                                        isPureBlack -> Color(0xFF0D0D11)
                                        isDarkMode -> Color(0xFF171722)
                                        else -> Color(0xFFE5E5F0)
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val points = bandFreqs.mapIndexed { idx, _ ->
                                    val level = bandLevels.getOrNull(idx) ?: 0
                                    val totalRange = (maxLevelDb - minLevelDb).coerceAtLeast(1)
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

                                    val curveAlpha = if (isEqEnabled && !isBitPerfectEnabled) 0.36f else 0.10f
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            listOf(accent.copy(alpha = curveAlpha), Color.Transparent)
                                        )
                                    )
                                    drawPath(
                                        path = strokePath,
                                        color = if (isEqEnabled && !isBitPerfectEnabled) accent else Color.Gray.copy(alpha = 0.4f),
                                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                    }

                    // Wide, finger-friendly vertical touch faders
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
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
                                enabled = isEqEnabled && !isBitPerfectEnabled,
                                accentColor = accent,
                                isDarkMode = isDarkMode,
                                isPureBlack = isPureBlack,
                                onLevelChange = { newLevel ->
                                    effectsController.setBandLevel(index, newLevel)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Borderless Tonal Bass Boost & Studio Master Clarity Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Bass Boost
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ExpressiveIconBadge(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    containerColor = accent.copy(alpha = 0.16f),
                                    contentColor = accent,
                                    shape = ExpressiveSquircleShape,
                                    size = 36.dp,
                                    iconSize = 18.dp
                                )
                                Text(
                                    text = "Bass Boost",
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .background(accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$bassBoost%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Slider(
                            value = bassBoost.toFloat(),
                            onValueChange = { effectsController.setBassBoost(it.toInt()) },
                            valueRange = 0f..100f,
                            enabled = !isBitPerfectEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = textSecondary.copy(alpha = 0.22f)
                            )
                        )
                    }

                    // Studio Master Clarity
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                containerColor = if (isClarityEnabled) accent.copy(alpha = 0.18f) else closeBtnBg,
                                contentColor = if (isClarityEnabled) accent else textSecondary,
                                shape = ExpressiveCookie9Shape,
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                            Column {
                                Text(
                                    text = "Studio Master Clarity",
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Expands acoustic air sparkle & dynamic punch",
                                    color = textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        val isClarityChecked = isClarityEnabled && !isBitPerfectEnabled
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
                                            tint = Color.DarkGray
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
    isDarkMode: Boolean,
    isPureBlack: Boolean = false,
    onLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textPrimary = if (isDarkMode || isPureBlack) Color.White else Color(0xFF13131A)
    val textSecondary = if (isDarkMode || isPureBlack) Color.White.copy(alpha = 0.62f) else Color(0xFF5D5D6A)
    val label = if (freqHz >= 1000) {
        val k = freqHz / 1000f
        if (k == k.toInt().toFloat()) "${k.toInt()}k" else "${k}k"
    } else {
        "$freqHz"
    }

    val haptic = LocalHapticFeedback.current
    val totalRange = (maxDb - minDb).coerceAtLeast(1)
    val fraction = ((levelDb - minDb).toFloat() / totalRange).coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        // Tabular dB Pill Badge
        Box(
            modifier = Modifier
                .clip(ExpressivePillShape)
                .background(
                    if (levelDb != 0 && enabled) accentColor.copy(alpha = 0.20f)
                    else if (isPureBlack || isDarkMode) Color.White.copy(alpha = 0.08f)
                    else Color.Black.copy(alpha = 0.06f)
                )
                .padding(horizontal = 7.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (levelDb > 0) "+${levelDb}dB" else "${levelDb}dB",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = if (levelDb != 0 && enabled) accentColor else textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Borderless Tactile Vertical Fader Touch Area
        BoxWithConstraints(
            modifier = Modifier
                .height(200.dp)
                .fillMaxWidth()
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val thumbHeightPx = 34.dp.toPx()
                        val availableTravel = (size.height - thumbHeightPx).coerceAtLeast(1f)
                        val touchY = (offset.y - thumbHeightPx / 2f).coerceIn(0f, availableTravel)
                        val frac = 1f - (touchY / availableTravel)
                        val rawLevel = (minDb + frac * totalRange).roundToInt().coerceIn(minDb, maxDb)
                        val targetLevel = if (rawLevel in -1..1) 0 else rawLevel
                        if (targetLevel == 0 && levelDb != 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onLevelChange(targetLevel)
                    }
                }
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val thumbHeightPx = 34.dp.toPx()
                        val availableTravel = (size.height - thumbHeightPx).coerceAtLeast(1f)
                        val touchY = (change.position.y - thumbHeightPx / 2f).coerceIn(0f, availableTravel)
                        val frac = 1f - (touchY / availableTravel)
                        val rawLevel = (minDb + frac * totalRange).roundToInt().coerceIn(minDb, maxDb)
                        val targetLevel = if (rawLevel in -1..1) 0 else rawLevel
                        if (targetLevel == 0 && levelDb != 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onLevelChange(targetLevel)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val faderHeight = maxHeight
            val thumbHeight = 34.dp
            val travel = faderHeight - thumbHeight

            // Thick borderless capsule background track
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(faderHeight - 8.dp)
                    .clip(ExpressivePillShape)
                    .background(
                        when {
                            isPureBlack -> Color(0xFF0C0C10)
                            isDarkMode -> Color(0xFF161622)
                            else -> Color(0xFFE0E0EC)
                        }
                    )
            )

            // Center 0 dB Detent line
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(textSecondary.copy(alpha = 0.42f))
            )

            // Active Track Fill from center (0 dB) to thumb position
            val centerOffset = travel / 2f
            val thumbOffset = travel * (1f - fraction)
            if (enabled && levelDb != 0) {
                val fillTop = minOf(centerOffset, thumbOffset) + thumbHeight / 2f
                val fillHeight = if (centerOffset > thumbOffset) centerOffset - thumbOffset else thumbOffset - centerOffset
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = fillTop)
                        .width(26.dp)
                        .height(fillHeight)
                        .clip(ExpressivePillShape)
                        .background(accentColor.copy(alpha = 0.88f))
                )
            }

            // Draggable borderless tactile fader knob
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = travel * (1f - fraction))
                    .width(48.dp)
                    .height(thumbHeight)
                    .clip(ExpressiveSquircleShape)
                    .background(
                        if (enabled) {
                            when {
                                isPureBlack -> Color(0xFF282832)
                                isDarkMode -> Color(0xFF32324A)
                                else -> Color.White
                            }
                        } else {
                            when {
                                isPureBlack -> Color(0xFF1A1A20)
                                isDarkMode -> Color(0xFF20202C)
                                else -> Color(0xFFDADAE4)
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(3.dp)
                            .clip(ExpressivePillShape)
                            .background(if (enabled) accentColor else textSecondary.copy(alpha = 0.4f))
                    )
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(2.dp)
                            .clip(ExpressivePillShape)
                            .background(if (enabled) accentColor.copy(alpha = 0.55f) else textSecondary.copy(alpha = 0.25f))
                    )
                }
            }
        }

        // Tabular Frequency Label
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
