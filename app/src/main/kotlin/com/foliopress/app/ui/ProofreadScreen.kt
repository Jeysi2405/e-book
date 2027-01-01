package com.foliopress.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.foliopress.app.domain.IssueCategory
import com.foliopress.app.domain.ProofreadIssue
import java.util.Locale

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
            onAction = onGoToStudio
        )
        return
    }

    val analysis = state.analysis
    val filteredIssues = if (state.selectedIssueCategory == null) {
        analysis.issues
    } else {
        analysis.issues.filter { it.category == state.selectedIssueCategory }
    }
    var showStats by rememberSaveable { mutableStateOf(false) }

    val activeCategories = IssueCategory.entries.filter { cat ->
        (analysis.categoryCounts[cat] ?: 0) > 0 || state.selectedIssueCategory == cat
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Proof Sheet Header + Inline Metrics Accordion
        item(key = "summary_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (analysis.issues.isEmpty()) {
                                "No issues · ${analysis.readinessScore}% ready"
                            } else {
                                "${analysis.issues.size} issues · ${analysis.readinessScore}% ready"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${analysis.wordCount} words  ·  ~${analysis.estimatedReadingMinutes} min read",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (filteredIssues.isNotEmpty()) {
                        Button(
                            onClick = { onFixAll(state.selectedIssueCategory) },
                            shape = EditorialControlShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(if (state.selectedIssueCategory == null) "Fix all" else "Fix ${filteredIssues.size}")
                        }
                    }
                }

                EditorialHairline(modifier = Modifier.padding(horizontal = 20.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showStats = !showStats }
                        .padding(horizontal = 20.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Manuscript metrics & notes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (showStats) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (showStats) "Hide metrics" else "Show metrics",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showStats) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InlineMetricFigure(
                                label = "Readability",
                                value = String.format(Locale.US, "%.0f/100", analysis.fleschReadingEase),
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            InlineMetricFigure(
                                label = "Grade level",
                                value = String.format(Locale.US, "%.1f", analysis.gradeLevel),
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            InlineMetricFigure(
                                label = "Avg. sentence",
                                value = String.format(Locale.US, "%.1f w", analysis.averageSentenceWords),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        analysis.styleNotes.forEach { note ->
                            Text(
                                text = "·  $note",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                EditorialHairline()
            }
        }

        // Quiet Horizontal Category Filter Strip
        if (activeCategories.isNotEmpty()) {
            item(key = "category_filters") {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EditorialTagChip(
                            label = "All (${analysis.issues.size})",
                            selected = state.selectedIssueCategory == null,
                            onClick = { onSelectCategory(null) }
                        )
                        activeCategories.forEach { cat ->
                            val count = analysis.categoryCounts[cat] ?: 0
                            EditorialTagChip(
                                label = "${cat.label} ($count)",
                                selected = state.selectedIssueCategory == cat,
                                onClick = { onSelectCategory(cat) }
                            )
                        }
                    }
                    EditorialHairline()
                }
            }
        }

        // Editorial Diff Entries or Quiet Clean State
        if (filteredIssues.isEmpty()) {
            item(key = "clean_state") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 44.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.dp)
                            .background(MaterialTheme.colorScheme.tertiary)
                    )
                    Text(
                        text = if (analysis.issues.isEmpty()) "No issues found" else "No issues in this category",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (analysis.issues.isEmpty()) {
                            "${project.fixedIssueCount} fixes applied. Manuscript is ready for Kindle or print export."
                        } else {
                            "Switch to All to review remaining suggestions."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (analysis.issues.isEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onGoToPreview,
                            shape = EditorialControlShape
                        ) {
                            Text("Continue to export")
                        }
                    }
                }
            }
        } else {
            itemsIndexed(filteredIssues, key = { _, issue -> issue.id }) { idx, issue ->
                ProofreadIssueRow(
                    issue = issue,
                    onApplyFix = { onApplyFix(issue) },
                    onIgnore = { onIgnoreIssue(issue) }
                )
                if (idx < filteredIssues.lastIndex) {
                    EditorialHairline(modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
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
        modifier = modifier.padding(horizontal = 10.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProofreadIssueRow(
    issue: ProofreadIssue,
    onApplyFix: () -> Unit,
    onIgnore: () -> Unit
) {
    val errorColor = MaterialTheme.colorScheme.error
    val fixColor = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${issue.chapterTitle}  ·  ¶${issue.blockIndex + 1}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Text(
                text = issue.category.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Surface(
            shape = EditorialControlShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            val snippet = buildAnnotatedString {
                if (issue.contextBefore.isNotEmpty()) {
                    append("…")
                    append(issue.contextBefore)
                }
                withStyle(
                    SpanStyle(
                        color = errorColor,
                        textDecoration = TextDecoration.LineThrough,
                        fontWeight = FontWeight.Medium
                    )
                ) {
                    append(issue.originalText.replace(" ", "·"))
                }
                append(" → ")
                withStyle(
                    SpanStyle(
                        color = fixColor,
                        fontWeight = FontWeight.SemiBold
                    )
                ) {
                    append(issue.replacementText)
                }
                if (issue.contextAfter.isNotEmpty()) {
                    append(issue.contextAfter)
                    append("…")
                }
            }
            Text(
                text = snippet,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = issue.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onIgnore,
                    shape = EditorialControlShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Ignore",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onApplyFix,
                    shape = EditorialControlShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Fix", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun EmptyManuscriptPlaceholder(
    title: String,
    subtitle: String,
    onAction: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onAction,
                shape = EditorialControlShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text("Go to Books")
            }
        }
    }
}
