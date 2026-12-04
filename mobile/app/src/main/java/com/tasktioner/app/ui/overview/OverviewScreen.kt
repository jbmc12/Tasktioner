package com.tasktioner.app.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasktioner.app.R
import com.tasktioner.app.ui.appViewModel
import com.tasktioner.app.ui.asString
import com.tasktioner.app.ui.categoryImage
import com.tasktioner.app.ui.components.AppIcon
import com.tasktioner.app.ui.components.EmptyState
import com.tasktioner.app.ui.components.ErrorState
import com.tasktioner.app.ui.components.LoadingState
import com.tasktioner.app.ui.dueLabel
import com.tasktioner.app.ui.theme.LocalExtraColors

/**
 * Progress at a glance, like the web app's Overview page: totals, completion, tasks per category
 * and what is due in the next 7 days.
 *
 * @param onBack closes the screen
 * @param onNewTask opens an empty task form (shown when there are no tasks yet)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(onBack: () -> Unit, onNewTask: () -> Unit) {
    val viewModel = appViewModel { OverviewViewModel(it.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.overview_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { AppIcon(R.drawable.ic_back, contentDescription = stringResource(R.string.action_back)) }
                },
                actions = {
                    IconButton(onClick = viewModel::load) {
                        AppIcon(R.drawable.ic_refresh, contentDescription = stringResource(R.string.overview_refresh))
                    }
                },
            )
        },
    ) { padding ->
        val stats = state.stats
        when {
            state.loading && stats == null -> LoadingState(stringResource(R.string.overview_loading), Modifier.padding(padding))
            state.loadError != null -> ErrorState(
                title = stringResource(R.string.overview_load_failed),
                message = state.loadError!!.asString(),
                onRetry = viewModel::load,
                modifier = Modifier.padding(padding),
            )
            stats == null -> Unit
            stats.total == 0 -> EmptyState(
                R.drawable.ic_chart,
                stringResource(R.string.overview_empty),
                Modifier.padding(padding),
            ) {
                Button(onClick = onNewTask) { Text(stringResource(R.string.task_new)) }
            }
            else -> OverviewContent(stats, Modifier.padding(padding))
        }
    }
}

/** The loaded overview, in one scrolling column. */
@Composable
private fun OverviewContent(stats: OverviewStats, modifier: Modifier = Modifier) {
    val extra = LocalExtraColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Four numbers, two per row so they stay readable with a large font size
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(stringResource(R.string.overview_total), stats.total, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            StatCard(stringResource(R.string.status_pending), stats.pending, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(stringResource(R.string.status_overdue), stats.overdue, extra.overdue, Modifier.weight(1f))
            StatCard(stringResource(R.string.status_done), stats.done, extra.success, Modifier.weight(1f))
        }

        Section(stringResource(R.string.overview_completed, stats.completionPercent)) {
            LinearProgressIndicator(
                progress = { stats.completionPercent / 100f },
                color = extra.success,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp)),
            )
        }

        Section(stringResource(R.string.overview_per_category)) {
            if (stats.bars.isEmpty()) {
                Text(stringResource(R.string.overview_no_categories), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Legend()
                stats.bars.forEach { bar -> CategoryBarRow(bar) }
            }
        }

        Section(stringResource(R.string.overview_due_week)) {
            if (stats.dueThisWeek.isEmpty()) {
                Text(stringResource(R.string.overview_nothing_due), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                stats.dueThisWeek.forEach { task ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painterResource(categoryImage(task.categories.firstOrNull()?.image)),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                        )
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        ) {
                            Text(task.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                dueLabel(task).asString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A big number with its label, e.g. "3 / Overdue". */
@Composable
private fun StatCard(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A titled card holding one part of the overview. The title is marked as a heading for TalkBack. */
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

/** Explains the two bar colors. */
@Composable
private fun Legend() {
    val extra = LocalExtraColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        LegendItem(extra.success, stringResource(R.string.status_done))
        LegendItem(MaterialTheme.colorScheme.primary, stringResource(R.string.status_pending))
    }
}

/** A color square and its meaning. */
@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Spacer(Modifier.size(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

/**
 * One category: picture, name, counts and a two-color bar (done + pending).
 * TalkBack reads one sentence for the whole row instead of the separate pieces.
 */
@Composable
private fun CategoryBarRow(bar: CategoryBar) {
    val extra = LocalExtraColors.current
    val description = stringResource(R.string.overview_bar_description, bar.category.name, bar.done, bar.pending)
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(categoryImage(bar.category.image)), contentDescription = null, modifier = Modifier.size(24.dp))
            Text(
                bar.category.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
            )
            Text(
                stringResource(R.string.overview_bar_counts, bar.done, bar.total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // The track is the biggest category's length; inside it, the done part then the pending part
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            if (bar.total > 0) {
                Row(
                    Modifier
                        .fillMaxWidth(bar.fractionOfMax)
                        .fillMaxHeight(),
                ) {
                    if (bar.done > 0) {
                        Box(
                            Modifier
                                .weight(bar.done.toFloat())
                                .fillMaxHeight()
                                .background(extra.success),
                        )
                    }
                    if (bar.pending > 0) {
                        Box(
                            Modifier
                                .weight(bar.pending.toFloat())
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }
}
