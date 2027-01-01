package com.foliopress.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.app.domain.IssueCategory
import com.foliopress.app.domain.IssueSeverity
import com.foliopress.app.domain.ManuscriptAnalysis
import com.foliopress.app.domain.ProofreadIssue
import java.util.Locale
import kotlin.math.roundToInt

private val ProofreadHeroShape = RoundedCornerShape(22.dp)

@Composable
fun ProofreadScreen(
    state: FolioUiState,
    onSelectCategory: (IssueCategory?) -> Unit,
    onApplyFix: (ProofreadIssue) -> Unit,
    onIgnoreIssue: (ProofreadIssue) -> Unit,
    onFixAll: (IssueCategory?) -> Unit,
    onGoToStudio: () -> Unit,
    onGoToPreview: () -> Unit
) {
    val project = state.activeProject
    if (project == null) {
        EmptyManuscriptPlaceholder(
            title = "No manuscript open",
            subtitle = "Import or select a manuscript in Books to check spelling, spacing, and typography.",
            onAction = onGoToStudio,
            icon = Icons.Rounded.Spellcheck
        )
        return
    }

    val analysis = state.analysis
    val filteredIssues = remember(analysis.issues, state.selectedIssueCategory) {
        if (state.selectedIssueCategory == null) {
            analysis.issues
        } else {
            analysis.issues.filter { it.category == state.selectedIssueCategory }
        }
    }
    var showInsights by rememberSaveable { mutableStateOf(false) }

    val activeCategories = remember(analysis.categoryCounts, state.selectedIssueCategory) {
        IssueCategory.entries.filter { cat ->
            (analysis.categoryCounts[cat] ?: 0) > 0 || state.selectedIssueCategory == cat
        }
    }
    val affectedChapters = remember(filteredIssues) { countAffectedChapters(filteredIssues) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Health Hero Card + Collapsible Insights
        item(key = "proofread_hero") {
            ProofreadHealthHeroCard(
                analysis = analysis,
                fixedIssueCount = project.fixedIssueCount,
                selectedCategory = state.selectedIssueCategory,
                filteredIssueCount = filteredIssues.size,
                showInsights = showInsights,
                onToggleInsights = { showInsights = !showInsights },
                onFixAll = { onFixAll(state.selectedIssueCategory) },
                onGoToPreview = onGoToPreview
            )
        }

        // Category Filter Rail
        if (activeCategories.isNotEmpty()) {
            item(key = "category_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModernPillChip(
                        label = "All · ${analysis.issues.size}",
                        selected = state.selectedIssueCategory == null,
                        onClick = { onSelectCategory(null) }
                    )
                    activeCategories.forEach { cat ->
                        val count = analysis.categoryCounts[cat] ?: 0
                        ModernPillChip(
                            label = "${shortCategoryLabel(cat)} · $count",
                            selected = state.selectedIssueCategory == cat,
                            onClick = { onSelectCategory(cat) }
                        )
                    }
                }
            }
        }

        // Clean State or Suggestions Feed
        if (filteredIssues.isEmpty()) {
            item(key = "clean_state") {
                ProofreadCleanStateCard(
                    hasRemainingInOtherCategories = analysis.issues.isNotEmpty(),
                    selectedCategory = state.selectedIssueCategory,
                    remainingCount = analysis.issues.size,
                    fixedIssueCount = project.fixedIssueCount,
                    onShowAll = { onSelectCategory(null) },
                    onGoToPreview = onGoToPreview
                )
            }
        } else {
            item(key = "suggestions_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = state.selectedIssueCategory?.let { shortCategoryLabel(it) } ?: "Suggestions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            shape = ModernPillShape,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = "${filteredIssues.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = if (affectedChapters == 1) "1 chapter" else "$affectedChapters chapters",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(filteredIssues, key = { it.id }) { issue ->
                ProofreadIssueCard(
                    issue = issue,
                    onApplyFix = { onApplyFix(issue) },
                    onIgnore = { onIgnoreIssue(issue) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun ProofreadHealthHeroCard(
    analysis: ManuscriptAnalysis,
    fixedIssueCount: Int,
    selectedCategory: IssueCategory?,
    filteredIssueCount: Int,
    showInsights: Boolean,
    onToggleInsights: () -> Unit,
    onFixAll: () -> Unit,
    onGoToPreview: () -> Unit
) {
    val isClean = analysis.issues.isEmpty()
    val statusAccent = if (isClean) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = ProofreadHeroShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ReadinessScoreRing(
                        score = analysis.readinessScore,
                        isClean = isClean
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(statusAccent)
                                )
                                Text(
                                    text = if (isClean) "READY TO PUBLISH" else "EDITORIAL REVIEW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.7.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = statusAccent
                                )
                            }

                            if (fixedIssueCount > 0) {
                                Surface(
                                    shape = ModernPillShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Text(
                                        text = "$fixedIssueCount fixed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = when {
                                isClean -> "Manuscript looks crisp"
                                analysis.issues.size == 1 -> "1 suggestion found"
                                else -> "${analysis.issues.size} suggestions found"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = "${formatCompactWordCount(analysis.wordCount)} words · ${analysis.chapterCount} ch · ~${analysis.estimatedReadingMinutes} min read",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (filteredIssueCount > 0) {
                    Button(
                        onClick = onFixAll,
                        modifier = Modifier.fillMaxWidth(),
                        shape = ModernPillShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedCategory == null) {
                                if (analysis.issues.size == 1) "Fix suggestion" else "Fix all ${analysis.issues.size} suggestions"
                            } else {
                                "Fix $filteredIssueCount in ${shortCategoryLabel(selectedCategory)}"
                            }
                        )
                    }
                } else if (isClean) {
                    Button(
                        onClick = onGoToPreview,
                        modifier = Modifier.fillMaxWidth(),
                        shape = ModernPillShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text("Continue to export")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            ModernHairline(modifier = Modifier.padding(horizontal = 18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleInsights)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Readability & editorial insights",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!showInsights) {
                        Text(
                            text = readabilityDescriptor(analysis.fleschReadingEase),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (showInsights) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showInsights) "Hide insights" else "Show insights",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showInsights,
                enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(130))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = ModernInnerShape,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InlineMetricFigure(
                                label = readabilityDescriptor(analysis.fleschReadingEase),
                                value = "${analysis.fleschReadingEase.roundToInt()}/100",
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 0.75.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            InlineMetricFigure(
                                label = "Grade level",
                                value = String.format(Locale.US, "%.1f", analysis.gradeLevel),
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 0.75.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            InlineMetricFigure(
                                label = "Avg. sentence",
                                value = String.format(Locale.US, "%.1f w", analysis.averageSentenceWords),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = "${analysis.sentenceCount} sentences · ${analysis.paragraphCount} paragraphs · ~${analysis.estimatedPrintPages} print pages",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (analysis.styleNotes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            analysis.styleNotes.forEach { note ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f))
                                    )
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessScoreRing(
    score: Int,
    isClean: Boolean,
    modifier: Modifier = Modifier
) {
    val clamped = score.coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = tween(durationMillis = 480),
        label = "readiness_ring_progress"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val activeColor = if (isClean) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier.size(70.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 18.sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "READY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    letterSpacing = 0.6.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InlineMetricFigure(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProofreadCleanStateCard(
    hasRemainingInOtherCategories: Boolean,
    selectedCategory: IssueCategory?,
    remainingCount: Int,
    fixedIssueCount: Int,
    onShowAll: () -> Unit,
    onGoToPreview: () -> Unit
) {
    Surface(
        shape = ModernCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = if (!hasRemainingInOtherCategories) {
                    "No issues remaining"
                } else {
                    "Clear in ${selectedCategory?.let(::shortCategoryLabel) ?: "category"}"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (!hasRemainingInOtherCategories) {
                    if (fixedIssueCount > 0) {
                        "$fixedIssueCount fixes applied. Your manuscript is ready for Kindle and print export."
                    } else {
                        "No spelling, spacing, or typography issues found across your manuscript."
                    }
                } else {
                    val noun = if (remainingCount == 1) "suggestion remains" else "suggestions remain"
                    "$remainingCount $noun in other categories."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (hasRemainingInOtherCategories) {
                FilledTonalButton(
                    onClick = onShowAll,
                    shape = ModernPillShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 11.dp)
                ) {
                    Text("Show all suggestions")
                }
            } else {
                Button(
                    onClick = onGoToPreview,
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 11.dp)
                ) {
                    Text("Continue to export")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProofreadIssueCard(
    issue: ProofreadIssue,
    onApplyFix: () -> Unit,
    onIgnore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val errorColor = MaterialTheme.colorScheme.error
    val fixColor = MaterialTheme.colorScheme.tertiary
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val severityDotColor = when (issue.severity) {
        IssueSeverity.HIGH -> errorColor
        IssueSeverity.MEDIUM -> MaterialTheme.colorScheme.onSurface
        IssueSeverity.LOW -> mutedColor
    }
    val isSpacingIssue = issue.category == IssueCategory.SPACING
    val visibleOriginal = formatVisibleDiffText(issue.originalText, isSpacingIssue)
    val visibleReplacement = formatVisibleDiffText(issue.replacementText, isSpacingIssue)

    Surface(
        modifier = modifier,
        shape = ModernCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top location + category badge row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${issue.chapterTitle} · ¶${issue.blockIndex + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )

                Surface(
                    shape = ModernPillShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.5.dp)
                                .clip(CircleShape)
                                .background(severityDotColor)
                        )
                        Text(
                            text = shortCategoryLabel(issue.category),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Issue title + explanation
            if (issue.title.isNotBlank() || issue.explanation.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (issue.title.isNotBlank()) {
                        Text(
                            text = issue.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (issue.explanation.isNotBlank()) {
                        Text(
                            text = issue.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Recessed inline diff box
            Surface(
                shape = ModernInnerShape,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                val snippet = buildAnnotatedString {
                    if (issue.contextBefore.isNotEmpty()) {
                        withStyle(SpanStyle(color = mutedColor)) {
                            append("…")
                            append(issue.contextBefore)
                        }
                    }
                    withStyle(
                        SpanStyle(
                            color = errorColor,
                            background = errorColor.copy(alpha = 0.10f),
                            textDecoration = TextDecoration.LineThrough,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(visibleOriginal)
                    }
                    withStyle(SpanStyle(color = mutedColor)) {
                        append(" → ")
                    }
                    if (visibleReplacement.isEmpty()) {
                        withStyle(
                            SpanStyle(
                                color = fixColor,
                                background = fixColor.copy(alpha = 0.11f),
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append("remove")
                        }
                    } else {
                        withStyle(
                            SpanStyle(
                                color = fixColor,
                                background = fixColor.copy(alpha = 0.11f),
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append(visibleReplacement)
                        }
                    }
                    if (issue.contextAfter.isNotEmpty()) {
                        withStyle(SpanStyle(color = mutedColor)) {
                            append(issue.contextAfter)
                            append("…")
                        }
                    }
                }
                Text(
                    text = snippet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                )
            }

            // Grounded card actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onIgnore,
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Ignore",
                        color = mutedColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onApplyFix,
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Apply fix")
                }
            }
        }
    }
}

@Composable
fun EmptyManuscriptPlaceholder(
    title: String,
    subtitle: String,
    onAction: () -> Unit,
    icon: ImageVector = Icons.AutoMirrored.Rounded.MenuBook
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = ProofreadHeroShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                FilledTonalButton(
                    onClick = onAction,
                    shape = ModernPillShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 11.dp)
                ) {
                    Text("Go to Books")
                }
            }
        }
    }
}

internal fun shortCategoryLabel(category: IssueCategory): String = when (category) {
    IssueCategory.TYPO -> "Spelling"
    IssueCategory.SPACING -> "Spacing"
    IssueCategory.PUNCTUATION -> "Typography"
    IssueCategory.GRAMMAR -> "Grammar"
    IssueCategory.REPEATED -> "Repeated"
}

internal fun readabilityDescriptor(fleschScore: Float): String = when {
    fleschScore >= 80f -> "Very easy"
    fleschScore >= 65f -> "Clear"
    fleschScore >= 50f -> "Standard"
    fleschScore >= 30f -> "Dense"
    else -> "Academic"
}

internal fun formatVisibleDiffText(text: String, isSpacingIssue: Boolean): String {
    if (text.isEmpty()) return ""
    return if (isSpacingIssue || text.isBlank()) {
        text.replace(" ", "·")
    } else {
        text
    }
}

internal fun countAffectedChapters(issues: List<ProofreadIssue>): Int =
    issues.map { it.chapterId }.distinct().size
