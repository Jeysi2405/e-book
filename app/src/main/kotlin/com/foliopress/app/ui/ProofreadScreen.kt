package com.foliopress.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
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
            title = "No Manuscript Loaded",
            subtitle = "Import a Word (.docx) or PDF file from the Studio tab to run proofreading and manuscript analysis.",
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Manuscript Analysis & Readability Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Manuscript Analysis", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${analysis.wordCount} words · ${analysis.sentenceCount} sentences · ~${analysis.estimatedReadingMinutes} min read",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (analysis.readinessScore >= 85) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ) {
                            Text(
                                text = "Score ${analysis.readinessScore}%",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (analysis.readinessScore >= 85) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnalysisChip(
                            label = "Readability",
                            value = String.format(Locale.US, "%.0f/100", analysis.fleschReadingEase),
                            modifier = Modifier.weight(1f)
                        )
                        AnalysisChip(
                            label = "Grade Level",
                            value = String.format(Locale.US, "Gr. %.1f", analysis.gradeLevel),
                            modifier = Modifier.weight(1f)
                        )
                        AnalysisChip(
                            label = "Avg Sentence",
                            value = String.format(Locale.US, "%.1f w", analysis.averageSentenceWords),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (analysis.styleNotes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            analysis.styleNotes.forEach { note ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        modifier = Modifier.padding(top = 2.dp).size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // One-tap Fix All + Category Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (analysis.issues.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onFixAll(state.selectedIssueCategory) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            val label = if (state.selectedIssueCategory == null) {
                                "Fix All ${analysis.issues.size} Errors"
                            } else {
                                "Fix ${filteredIssues.size} ${state.selectedIssueCategory.label}"
                            }
                            Text(label)
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedIssueCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All (${analysis.issues.size})") }
                    )
                    IssueCategory.entries.forEach { cat ->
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

        // Issue List or Clean State
        if (filteredIssues.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = if (analysis.issues.isEmpty()) {
                                "Manuscript Proofread & Clean!"
                            } else {
                                "No Issues in This Category"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (analysis.issues.isEmpty()) {
                                "Fixed ${project.fixedIssueCount} typographical & formatting errors so far. Ready for Kindle, KDP, or print export."
                            } else {
                                "Switch back to All to inspect remaining suggestions."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (analysis.issues.isEmpty()) {
                            Button(
                                onClick = onGoToPreview,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Preview & Export Book")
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
private fun AnalysisChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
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

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = issue.category.label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = "${issue.chapterTitle} · ¶${issue.blockIndex + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = issue.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            // Context diff preview
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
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
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                text = issue.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onIgnore) {
                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ignore")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = onApplyFix,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply Fix")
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
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(54.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(onClick = onAction, shape = RoundedCornerShape(12.dp)) {
                Text("Go to Studio")
            }
        }
    }
}
