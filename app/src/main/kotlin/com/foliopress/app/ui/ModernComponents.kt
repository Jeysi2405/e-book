package com.foliopress.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.ui.theme.GoogleSansFontFamily
import com.foliopress.app.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

val ModernPillShape = CircleShape
val ModernCardShape = RoundedCornerShape(16.dp)
val ModernGroupCardShape = RoundedCornerShape(18.dp)
val ModernHeroCardShape = RoundedCornerShape(22.dp)
val ModernInnerShape = RoundedCornerShape(12.dp)
val ModernDialogShape = RoundedCornerShape(20.dp)
val ModernSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

@Composable
fun ModernHairline(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant
) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.75.dp,
        color = color
    )
}

@Composable
fun ModernDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(ModernPillShape)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernModalSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    headerBadge: String? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val scrollState = rememberScrollState()
    val headerDividerAlpha by animateFloatAsState(
        targetValue = if (scrollState.value > 2) 1f else 0.45f,
        animationSpec = tween(160),
        label = "sheet_header_divider_alpha"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
        shape = ModernSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.64f else 0.36f),
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isDark) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.75.dp)
                            .background(Color.White.copy(alpha = 0.08f))
                    )
                }
                ModernDragHandle()
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            ModernSheetHeader(
                title = title,
                subtitle = subtitle,
                icon = icon,
                destructive = destructive,
                badge = headerBadge,
                onClose = onDismiss
            )

            ModernHairline(
                modifier = Modifier
                    .padding(horizontal = if (scrollState.value > 2) 0.dp else 20.dp)
                    .alpha(headerDividerAlpha)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content
            )

            if (footer != null) {
                ModernHairline()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = footer
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun ModernConfirmationSheet(
    title: String,
    subtitle: String,
    icon: ImageVector,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelLabel: String = "Cancel",
    destructive: Boolean = true,
    confirmIcon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    ModernModalSheet(
        title = title,
        subtitle = subtitle,
        icon = icon,
        destructive = destructive,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = ModernPillShape,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(cancelLabel)
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1.35f),
                    shape = ModernPillShape,
                    colors = if (destructive) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    if (confirmIcon != null) {
                        Icon(
                            imageVector = confirmIcon,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(confirmLabel)
                }
            }
        },
        content = content
    )
}

@Composable
fun ModernSheetActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    destructive: Boolean = false,
    trailingBadge: String? = null,
    showChevron: Boolean = !destructive
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (destructive) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.11f)
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                width = 0.75.dp,
                color = if (destructive) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (destructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!trailingBadge.isNullOrBlank()) {
            Surface(
                shape = ModernPillShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (showChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ModernCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    active: Boolean = false,
    enabled: Boolean = true,
    destructive: Boolean = false
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            destructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.10f)
            active -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "modern_circle_btn_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = when {
            destructive && enabled -> MaterialTheme.colorScheme.error
            active -> MaterialTheme.colorScheme.onPrimary
            enabled -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        },
        label = "modern_circle_btn_fg"
    )
    val borderColor = when {
        destructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
        active -> Color.Transparent
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = if (active) null else BorderStroke(0.75.dp, borderColor),
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

internal fun presetTrimAspectRatio(preset: PublishingPreset): Float = when (preset) {
    PublishingPreset.KINDLE_KDP_EBOOK -> 0.68f
    PublishingPreset.KDP_PRINT_6X9 -> 6.0f / 9.0f
    PublishingPreset.KDP_PRINT_5X8 -> 5.0f / 8.0f
    PublishingPreset.KDP_PRINT_5_5X8_5 -> 5.5f / 8.5f
    PublishingPreset.STANDARD_MANUSCRIPT -> 8.5f / 11.0f
    PublishingPreset.STANDARD_EBOOK_A5 -> 5.83f / 8.27f
}

@Composable
fun PresetTrimGlyph(
    preset: PublishingPreset,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val isReflowable = preset == PublishingPreset.KINDLE_KDP_EBOOK ||
        preset == PublishingPreset.STANDARD_EBOOK_A5
    val ratio = presetTrimAspectRatio(preset).coerceIn(0.60f, 0.80f)
    val pageHeight = 36.dp
    val pageWidth = pageHeight * ratio
    val pageBg = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val lineColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = modifier.size(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(if (isReflowable) 6.dp else 3.dp),
            color = pageBg,
            border = BorderStroke(if (selected) 0.dp else 0.9.dp, borderColor),
            modifier = Modifier
                .width(pageWidth)
                .height(pageHeight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(2.dp)
                        .clip(ModernPillShape)
                        .background(lineColor)
                )
                Spacer(modifier = Modifier.height(1.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.4.dp)
                        .clip(ModernPillShape)
                        .background(lineColor.copy(alpha = lineColor.alpha * 0.75f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(1.4.dp)
                        .clip(ModernPillShape)
                        .background(lineColor.copy(alpha = lineColor.alpha * 0.75f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (isReflowable) 0.62f else 0.94f)
                        .height(1.4.dp)
                        .clip(ModernPillShape)
                        .background(lineColor.copy(alpha = lineColor.alpha * 0.75f))
                )
                if (!isReflowable) {
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(5.dp)
                            .height(1.2.dp)
                            .clip(ModernPillShape)
                            .background(lineColor.copy(alpha = lineColor.alpha * 0.65f))
                    )
                }
            }
        }
    }
}

@Composable
fun Modifier.bringIntoViewOnFocus(
    relocateKey: Any? = null
): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isFocused, imeBottom, relocateKey) {
        if (isFocused) {
            delay(90)
            requester.bringIntoView()
        }
    }

    return this
        .bringIntoViewRequester(requester)
        .onFocusEvent { focusState ->
            val nowFocused = focusState.isFocused
            isFocused = nowFocused
            if (nowFocused) {
                coroutineScope.launch {
                    delay(110)
                    requester.bringIntoView()
                }
            }
        }
}

@Composable
fun modernOutlinedTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedLabelColor = MaterialTheme.colorScheme.onSurface,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedContainerColor = Color.Transparent
)

@Composable
fun ModernSheetHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    badge: String? = null,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) {
            Surface(
                shape = CircleShape,
                color = if (destructive) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.11f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = 0.75.dp,
                    color = if (destructive) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (destructive) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = ModernPillShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose)
                .semantics { contentDescription = "Close sheet" }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
fun ModernSheetSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 0.7.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 2.dp)
    )
}

@Composable
fun ModernSlidingSegmentedBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (RowScope.() -> Unit)? = null
) {
    val safeIndex = selectedIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    val isDark = LocalIsDarkTheme.current
    val thumbColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .clip(ModernPillShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(3.dp)
        ) {
            val count = tabs.size.coerceAtLeast(1)
            val segmentWidth = maxWidth / count
            val thumbOffset by animateDpAsState(
                targetValue = segmentWidth * safeIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "segment_thumb_offset"
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(ModernPillShape)
                    .background(thumbColor)
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = ModernPillShape
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, label ->
                    val selected = idx == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "segment_text_color"
                    )
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(ModernPillShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onSelect(idx) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = trailing
            )
        }
    }
}

@Composable
fun ModernPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "chip_fg"
    )

    Surface(
        modifier = modifier
            .clip(ModernPillShape)
            .clickable(onClick = onClick),
        shape = ModernPillShape,
        color = containerColor,
        border = if (selected) null else BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.let { base ->
                if (fontFamily != null) base.copy(fontFamily = fontFamily) else base
            },
            color = contentColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

enum class BookCoverTone {
    OBSIDIAN,
    SLATE,
    STONE,
    ALABASTER
}

enum class BookCoverSize {
    HERO,
    SHELF,
    COMPACT
}

fun bookCoverToneFor(key: String): BookCoverTone {
    val tones = BookCoverTone.entries
    val hash = abs(key.hashCode())
    return tones[hash % tones.size]
}

private data class BookCoverPalette(
    val background: Color,
    val border: Color,
    val title: Color,
    val muted: Color,
    val rule: Color,
    val spineDark: Color,
    val spineLight: Color,
    val pageEdge: Color,
    val sheenTop: Color
)

private fun resolveBookCoverPalette(tone: BookCoverTone, isDark: Boolean): BookCoverPalette =
    when (tone) {
        BookCoverTone.OBSIDIAN -> if (isDark) {
            BookCoverPalette(
                background = Color(0xFF1F2026),
                border = Color(0xFF393A45),
                title = Color(0xFFF5F5F7),
                muted = Color(0xFFA6A6B2),
                rule = Color.White.copy(alpha = 0.20f),
                spineDark = Color.Black.copy(alpha = 0.45f),
                spineLight = Color.White.copy(alpha = 0.14f),
                pageEdge = Color(0xFF3D3E48),
                sheenTop = Color.White.copy(alpha = 0.05f)
            )
        } else {
            BookCoverPalette(
                background = Color(0xFF15161A),
                border = Color(0xFF2B2C34),
                title = Color(0xFFF6F6F8),
                muted = Color(0xFFA3A3AE),
                rule = Color.White.copy(alpha = 0.20f),
                spineDark = Color.Black.copy(alpha = 0.40f),
                spineLight = Color.White.copy(alpha = 0.13f),
                pageEdge = Color(0xFFE7E5DF),
                sheenTop = Color.White.copy(alpha = 0.06f)
            )
        }

        BookCoverTone.SLATE -> if (isDark) {
            BookCoverPalette(
                background = Color(0xFF292D36),
                border = Color(0xFF424755),
                title = Color(0xFFF5F6FA),
                muted = Color(0xFFB3B8C6),
                rule = Color.White.copy(alpha = 0.22f),
                spineDark = Color.Black.copy(alpha = 0.42f),
                spineLight = Color.White.copy(alpha = 0.15f),
                pageEdge = Color(0xFF474C5A),
                sheenTop = Color.White.copy(alpha = 0.06f)
            )
        } else {
            BookCoverPalette(
                background = Color(0xFF2B2E36),
                border = Color(0xFF40444F),
                title = Color(0xFFF7F7FA),
                muted = Color(0xFFB6BAC6),
                rule = Color.White.copy(alpha = 0.22f),
                spineDark = Color.Black.copy(alpha = 0.34f),
                spineLight = Color.White.copy(alpha = 0.15f),
                pageEdge = Color(0xFFEAE8E2),
                sheenTop = Color.White.copy(alpha = 0.07f)
            )
        }

        BookCoverTone.STONE -> if (isDark) {
            BookCoverPalette(
                background = Color(0xFF2D2B27),
                border = Color(0xFF47433D),
                title = Color(0xFFF4F1EB),
                muted = Color(0xFFB5AFA5),
                rule = Color(0xFFF4F1EB).copy(alpha = 0.22f),
                spineDark = Color.Black.copy(alpha = 0.42f),
                spineLight = Color.White.copy(alpha = 0.12f),
                pageEdge = Color(0xFF4B4740),
                sheenTop = Color.White.copy(alpha = 0.05f)
            )
        } else {
            BookCoverPalette(
                background = Color(0xFFECE9E2),
                border = Color(0xFFD3CEC4),
                title = Color(0xFF18181B),
                muted = Color(0xFF636059),
                rule = Color(0xFF18181B).copy(alpha = 0.18f),
                spineDark = Color.Black.copy(alpha = 0.10f),
                spineLight = Color.White.copy(alpha = 0.60f),
                pageEdge = Color(0xFFFAF8F4),
                sheenTop = Color.White.copy(alpha = 0.28f)
            )
        }

        BookCoverTone.ALABASTER -> if (isDark) {
            BookCoverPalette(
                background = Color(0xFF191B21),
                border = Color(0xFF343844),
                title = Color(0xFFF1F2F6),
                muted = Color(0xFF9EA2B0),
                rule = Color(0xFFF1F2F6).copy(alpha = 0.20f),
                spineDark = Color.Black.copy(alpha = 0.45f),
                spineLight = Color.White.copy(alpha = 0.14f),
                pageEdge = Color(0xFF373B47),
                sheenTop = Color.White.copy(alpha = 0.05f)
            )
        } else {
            BookCoverPalette(
                background = Color(0xFFF8F8FA),
                border = Color(0xFFD5D5DE),
                title = Color(0xFF141418),
                muted = Color(0xFF656570),
                rule = Color(0xFF141418).copy(alpha = 0.18f),
                spineDark = Color.Black.copy(alpha = 0.08f),
                spineLight = Color.White.copy(alpha = 0.75f),
                pageEdge = Color(0xFFFFFFFF),
                sheenTop = Color.White.copy(alpha = 0.35f)
            )
        }
    }

@Composable
fun TypographicBookCover(
    title: String,
    author: String,
    bookFont: BookFontFamily,
    pageRatio: Float,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    sizeVariant: BookCoverSize = if (compact) BookCoverSize.COMPACT else BookCoverSize.HERO,
    tone: BookCoverTone = BookCoverTone.OBSIDIAN,
    editionLabel: String? = null
) {
    val isDark = LocalIsDarkTheme.current
    val palette = resolveBookCoverPalette(tone = tone, isDark = isDark)

    val titleFont = when (bookFont) {
        BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> FontFamily.Serif
        BookFontFamily.MODERN_SANS -> GoogleSansFontFamily
        BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
    }

    val safeRatio = pageRatio.coerceIn(0.60f, 0.78f)
    val endCorner = when (sizeVariant) {
        BookCoverSize.HERO -> 10.dp
        BookCoverSize.SHELF -> 9.dp
        BookCoverSize.COMPACT -> 6.dp
    }
    val startCorner = if (sizeVariant == BookCoverSize.COMPACT) 2.5.dp else 3.5.dp
    val coverShape = RoundedCornerShape(
        topStart = startCorner,
        bottomStart = startCorner,
        topEnd = endCorner,
        bottomEnd = endCorner
    )
    val elevation = when (sizeVariant) {
        BookCoverSize.HERO -> if (isDark) 8.dp else 10.dp
        BookCoverSize.SHELF -> if (isDark) 5.dp else 6.dp
        BookCoverSize.COMPACT -> if (isDark) 2.dp else 2.5.dp
    }
    val shadowAlpha = if (isDark) 0.45f else 0.16f

    Box(
        modifier = modifier
            .aspectRatio(safeRatio)
            .shadow(
                elevation = elevation,
                shape = coverShape,
                ambientColor = Color.Black.copy(alpha = shadowAlpha),
                spotColor = Color.Black.copy(alpha = shadowAlpha)
            )
            .clip(coverShape)
            .background(palette.background)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.sheenTop, Color.Transparent)
                )
            )
            .border(
                width = 0.75.dp,
                color = palette.border,
                shape = coverShape
            )
    ) {
        // Tactile binding spine groove + highlight
        val spineOffset = when (sizeVariant) {
            BookCoverSize.HERO -> 8.dp
            BookCoverSize.SHELF -> 6.5.dp
            BookCoverSize.COMPACT -> 4.dp
        }
        Box(
            modifier = Modifier
                .width(spineOffset)
                .fillMaxHeight()
                .background(palette.spineDark.copy(alpha = palette.spineDark.alpha * 0.45f))
        )
        Box(
            modifier = Modifier
                .padding(start = spineOffset)
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.spineDark)
        )
        Box(
            modifier = Modifier
                .padding(start = spineOffset + 1.dp)
                .width(0.75.dp)
                .fillMaxHeight()
                .background(palette.spineLight)
        )

        // Subtle recessed paper block along the right fore-edge
        if (sizeVariant != BookCoverSize.COMPACT) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(vertical = 3.dp)
                    .width(2.5.dp)
                    .fillMaxHeight()
                    .background(palette.pageEdge.copy(alpha = 0.42f))
            )
        }

        when (sizeVariant) {
            BookCoverSize.COMPACT -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 8.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(1.dp)
                            .background(palette.rule)
                    )
                    Text(
                        text = title,
                        fontFamily = titleFont,
                        fontSize = 7.sp,
                        lineHeight = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.title,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(1.dp)
                            .background(palette.rule.copy(alpha = 0.6f))
                    )
                }
            }

            BookCoverSize.SHELF -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 13.dp, end = 10.dp, top = 11.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!editionLabel.isNullOrBlank()) {
                            Text(
                                text = editionLabel.uppercase(),
                                fontFamily = GoogleSansFontFamily,
                                fontSize = 6.sp,
                                lineHeight = 7.5.sp,
                                letterSpacing = 0.9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(1.dp)
                                .background(palette.rule)
                        )
                    }
                    Text(
                        text = title,
                        fontFamily = titleFont,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.title,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.32f)
                                .height(0.75.dp)
                                .background(palette.rule)
                        )
                        Text(
                            text = author,
                            fontFamily = GoogleSansFontFamily,
                            fontSize = 7.sp,
                            lineHeight = 9.sp,
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            BookCoverSize.HERO -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 15.dp, end = 12.dp, top = 13.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (!editionLabel.isNullOrBlank()) {
                            Text(
                                text = editionLabel.uppercase(),
                                fontFamily = GoogleSansFontFamily,
                                fontSize = 6.5.sp,
                                lineHeight = 8.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(1.2.dp)
                                .background(palette.rule)
                        )
                    }
                    Text(
                        text = title,
                        fontFamily = titleFont,
                        fontSize = 12.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.title,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.36f)
                                .height(0.75.dp)
                                .background(palette.rule)
                        )
                        Text(
                            text = author,
                            fontFamily = GoogleSansFontFamily,
                            fontSize = 7.5.sp,
                            lineHeight = 9.5.sp,
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
