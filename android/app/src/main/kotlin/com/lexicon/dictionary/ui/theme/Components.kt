package com.lexicon.dictionary.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexicon.dictionary.data.SettingsState
import com.lexicon.dictionary.data.SpeechService
import com.lexicon.dictionary.model.PartOfSpeech
import com.lexicon.dictionary.model.PronunciationAccent
import com.lexicon.dictionary.model.WordSummary

/** iOS-style floating navigation bar spacing so scrollable content peeks cleanly beneath it. */
val FloatingTabBarBottomPadding = 104.dp

@Composable
fun PosBadge(pos: PartOfSpeech, compact: Boolean = false) {
    val palette = LocalIosPalette.current
    val color = LexiconColors.posColor(pos, palette.isDark)
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = if (palette.isDark) 0.22f else 0.12f))
            .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 2.dp else 3.5.dp)
    ) {
        Text(
            text = if (compact) pos.shortLabel else pos.displayName.uppercase(),
            color = color,
            fontSize = if (compact) 11.sp else 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (compact) 0.sp else 0.6.sp
        )
    }
}

/** Single native iOS 26 Liquid Glass "Offline" pill badge. */
@Composable
fun OfflineBadge() {
    val palette = LocalIosPalette.current
    Surface(
        shape = CircleShape,
        color = palette.glassSurface,
        border = BorderStroke(0.6.dp, palette.glassBorder),
        shadowElevation = if (palette.isDark) 0.dp else 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Storage,
                contentDescription = "Offline dictionary active",
                modifier = Modifier.size(14.dp),
                tint = palette.secondaryLabel
            )
            Text(
                text = "Offline",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.secondaryLabel
            )
        }
    }
}

/** Authentic Apple UISegmentedControl lookalike. */
@Composable
fun <T> IosSegmentedControl(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalIosPalette.current
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.segmentTrack)
            .padding(2.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEach { item ->
                val isSelected = item == selected
                val bg by animateColorAsState(
                    targetValue = if (isSelected) palette.segmentThumb else Color.Transparent,
                    animationSpec = tween(durationMillis = 160),
                    label = "segBg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (isSelected && !palette.isDark) {
                                Modifier.shadow(2.dp, RoundedCornerShape(8.dp), clip = false)
                            } else Modifier
                        )
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(item)
                        }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label(item),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = palette.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AudioButton(
    word: String,
    accent: PronunciationAccent,
    speech: SpeechService,
    settings: SettingsState,
    compact: Boolean = false
) {
    val palette = LocalIosPalette.current
    val activeWord by speech.activeWord.collectAsState()
    val isSpeaking = activeWord == word
    val haptic = LocalHapticFeedback.current

    if (compact) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (isSpeaking) palette.accent
                    else palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.10f)
                )
                .clickable {
                    if (settings.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    speech.speak(word, accent, settings.speechRatePreset)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Pronounce $word",
                modifier = Modifier.size(18.dp),
                tint = if (isSpeaking) MaterialTheme.colorScheme.onPrimary else palette.accent
            )
        }
    } else {
        Surface(
            shape = CircleShape,
            color = if (isSpeaking) palette.accent
            else palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.10f),
            modifier = Modifier
                .clip(CircleShape)
                .clickable {
                    if (settings.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    speech.speak(word, accent, settings.speechRatePreset)
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = if (isSpeaking) MaterialTheme.colorScheme.onPrimary else palette.accent
                )
                Text(
                    text = if (isSpeaking) "Playing" else "Listen (${accent.raw})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isSpeaking) MaterialTheme.colorScheme.onPrimary else palette.accent
                )
            }
        }
    }
}

@Composable
fun WordRow(
    summary: WordSummary,
    settings: SettingsState,
    showMatchBadge: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalIosPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = summary.word,
                fontFamily = LexiconColors.headwordFamily(settings.useSerifHeadwords),
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                color = palette.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            PosBadge(summary.primaryPOS, compact = true)
            summary.preferredIPA(settings.accent)?.let { ipa ->
                Text(
                    text = ipa,
                    fontSize = 12.sp,
                    color = palette.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = summary.primaryDefinition,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            color = palette.secondaryLabel,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (showMatchBadge) {
            summary.matchReason?.label?.let { label ->
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = palette.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionTitle: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = LocalIosPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
            color = palette.label
        )
        if (actionTitle != null && onAction != null) {
            Text(
                text = actionTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = palette.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

/** Apple inset-grouped list card container. */
@Composable
fun LexiconCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    containerColor: Color = LocalIosPalette.current.card,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = border,
        tonalElevation = 0.dp,
        content = { Column(content = content) }
    )
}

@Composable
fun IosDivider(startIndent: Boolean = true) {
    HorizontalDivider(
        modifier = Modifier.padding(start = if (startIndent) 16.dp else 0.dp),
        thickness = 0.5.dp,
        color = LocalIosPalette.current.separator
    )
}
