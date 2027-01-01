package com.foliopress.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.ui.theme.GoogleSansFontFamily
import com.foliopress.app.ui.theme.LocalIsDarkTheme

val ModernPillShape = CircleShape
val ModernCardShape = RoundedCornerShape(16.dp)
val ModernInnerShape = RoundedCornerShape(12.dp)
val ModernDialogShape = RoundedCornerShape(20.dp)
val ModernSheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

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
            .padding(top = 12.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(ModernPillShape)
                .background(MaterialTheme.colorScheme.outline)
        )
    }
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

@Composable
fun TypographicBookCover(
    title: String,
    author: String,
    bookFont: BookFontFamily,
    pageRatio: Float,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val coverBg = if (isDark) Color(0xFF222228) else Color(0xFF17171B)
    val coverBorder = if (isDark) Color(0xFF3A3A44) else Color(0xFF2B2B32)
    val coverText = Color(0xFFF5F5F7)
    val coverMuted = Color(0xFFA2A2AD)
    val spineRule = Color.White.copy(alpha = 0.14f)

    val titleFont = when (bookFont) {
        BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> FontFamily.Serif
        BookFontFamily.MODERN_SANS -> GoogleSansFontFamily
        BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
    }

    val safeRatio = pageRatio.coerceIn(0.60f, 0.78f)
    val corner = if (compact) 6.dp else 9.dp

    Box(
        modifier = modifier
            .aspectRatio(safeRatio)
            .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = corner, bottomEnd = corner))
            .background(coverBg)
            .border(
                width = 0.75.dp,
                color = coverBorder,
                shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = corner, bottomEnd = corner)
            )
    ) {
        // Subtle vertical book spine crease
        Box(
            modifier = Modifier
                .padding(start = if (compact) 4.dp else 6.dp)
                .width(1.dp)
                .fillMaxHeight()
                .background(spineRule)
        )

        if (compact) {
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
                        .background(coverMuted.copy(alpha = 0.55f))
                )
                Text(
                    text = title,
                    fontFamily = titleFont,
                    fontSize = 7.sp,
                    lineHeight = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = coverText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 13.dp, end = 10.dp, top = 12.dp, bottom = 11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(1.2.dp)
                        .background(coverMuted.copy(alpha = 0.65f))
                )
                Text(
                    text = title,
                    fontFamily = titleFont,
                    fontSize = 11.sp,
                    lineHeight = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = coverText,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = author,
                    fontFamily = GoogleSansFontFamily,
                    fontSize = 7.5.sp,
                    lineHeight = 9.5.sp,
                    color = coverMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
