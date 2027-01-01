package com.foliopress.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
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
            title = "No Book Open",
            subtitle = "Import or select a manuscript in Books to check spelling, spacing, and book typography.",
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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Compact Summary + Collapsible Readability Details
        item(key = "summary_header") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = if (analysis.issues.isEmpty()) {
                                    "Score ${analysis.readinessScore}% · Clean"
                                } else {
                                    "${analysis.issues.size} issues · ${analysis.readinessScore}% ready"
                                },
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${analysis.wordCount} words · ~${analysis.estimatedReadingMinutes} min read",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (filteredIssues.isNotEmpty()) {
                            Button(
                                onClick = { onFixAll(state.selectedIssueCategory) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.selectedIssueCategory == null) "Fix All" else "Fix ${filteredIssues.size}")
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showStats = !showStats }
                            .padding(horizontal = 18.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Manuscript stats & notes",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showStats) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (showStats) "Hide stats" else "Show stats",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(visible = showStats) {
                        Column(
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatPill(
                                    label = "Readability",
                                    value = String.format(Locale.US, "%.0f/100", analysis.fleschReadingEase),
                                    modifier = Modifier.weight(1f)
                                )
                                StatPill(
                                    label = "Grade",
                                    value = String.format(Locale.US, "%.1f", analysis.gradeLevel),
                                    modifier = Modifier.weight(1f)
                                )
                                StatPill(
                                    label = "Avg Sentence",
                                    value = String.format(Locale.US, "%.1f w", analysis.averageSentenceWords),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            analysis.styleNotes.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Filter Strip (only non-empty categories)
        if (activeCategories.isNotEmpty()) {
            item(key = "category_filters") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedIssueCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All (${analysis.issues.size})") }
                    )
                    activeCategories.forEach { cat ->
                        val count = analysis.categoryCounts[cat] ?: 0
                        FilterChip(
                            selected = state.selectedIssueCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            label = { Text("${cat.label} ($count)") }
                        )
                    }
                }
            }
        }

        // Issue Cards or Clean State
        if (filteredIssues.isEmpty()) {
            item(key = "clean_state") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = if (analysis.issues.isEmpty()) "All Clear" else "No Issues Here",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = if (analysis.issues.isEmpty()) {
                                "${project.fixedIssueCount} fixes applied. Ready for Kindle or print export."
                            } else {
                                "Switch back to All to review remaining suggestions."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (analysis.issues.isEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onGoToPreview,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Continue to Export")
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredIssues, key = { it.id }) { issue ->
                ProofreadIssueCard(
                    issue = issue,
                    onApplyFix = { onApplyFix(issue) },
                    onIgnore = { onIgnoreIssue(issue) }
                )
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProofreadIssueCard(
    issue: ProofreadIssue,
    onApplyFix: () -> Unit,
    onIgnore: () -> Unit
) {
    val errorColor = MaterialTheme.colorScheme.error
    val fixColor = MaterialTheme.colorScheme.tertiary

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${issue.chapterTitle} · ¶${issue.blockIndex + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Text(
                    text = issue.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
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
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append(issue.originalText.replace(" ", "·"))
                    }
                    append(" → ")
                    withStyle(
                        SpanStyle(
                            color = fixColor,
                            fontWeight = FontWeight.Bold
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
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onIgnore) {
                        Text("Ignore")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    FilledTonalButton(
                        onClick = onApplyFix,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Fix")
                    }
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
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(onClick = onAction, shape = RoundedCornerShape(12.dp)) {
                Text("Go to Books")
            }
        }
    }
}
