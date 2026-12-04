package com.tasktioner.app.ui.help

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tasktioner.app.BuildConfig
import com.tasktioner.app.R
import com.tasktioner.app.ui.components.AppIcon
import com.tasktioner.app.ui.components.EmptyState

/**
 * One help topic. Same topics as the web app's help centre, shortened for a phone.
 *
 * @property keywords extra words the search should find (not shown), e.g. "password login"
 */
private data class HelpTopic(@StringRes val title: Int, @StringRes val body: Int, @StringRes val keywords: Int)

private val topics = listOf(
    HelpTopic(R.string.help_start_title, R.string.help_start_body, R.string.help_start_keywords),
    HelpTopic(R.string.help_account_title, R.string.help_account_body, R.string.help_account_keywords),
    HelpTopic(R.string.help_tasks_title, R.string.help_tasks_body, R.string.help_tasks_keywords),
    HelpTopic(R.string.help_search_title, R.string.help_search_body, R.string.help_search_keywords),
    HelpTopic(R.string.help_categories_title, R.string.help_categories_body, R.string.help_categories_keywords),
    HelpTopic(R.string.help_prefs_title, R.string.help_prefs_body, R.string.help_prefs_keywords),
    HelpTopic(R.string.help_messages_title, R.string.help_messages_body, R.string.help_messages_keywords),
)

/**
 * Searchable help: topics expand one at a time, and the search keeps only topics containing every word typed.
 *
 * @param onBack closes the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    // Index of the open topic, or null when all are closed
    var expanded by rememberSaveable { mutableStateOf<Int?>(null) }

    // Resolve texts once so the search can look inside titles, bodies and keywords
    val resolved = topics.map { topic ->
        Triple(topic, stringResource(topic.title), stringResource(topic.body) + " " + stringResource(topic.keywords))
    }
    // Every word must appear somewhere in the topic (AND search), in any order
    val words = query.lowercase().split(" ").filter { it.isNotBlank() }
    val results = resolved.filter { (_, title, text) ->
        val haystack = "$title $text".lowercase()
        words.all { it in haystack }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.help_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { AppIcon(R.drawable.ic_back, contentDescription = stringResource(R.string.action_back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.help_search_placeholder)) },
                    leadingIcon = { AppIcon(R.drawable.ic_search) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                AppIcon(R.drawable.ic_close, contentDescription = stringResource(R.string.action_clear_search))
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
            item {
                Text(
                    if (query.isBlank()) {
                        stringResource(R.string.help_topics)
                    } else {
                        stringResource(R.string.help_results, results.size, query.trim())
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (results.isEmpty()) {
                item { EmptyState(R.drawable.ic_search, stringResource(R.string.help_no_results)) }
            }
            items(results, key = { it.first.title }) { (topic, title, _) ->
                val open = expanded == topic.title || query.isNotBlank()
                Surface(
                    onClick = { expanded = if (expanded == topic.title) null else topic.title },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .animateContentSize(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(R.drawable.ic_help)
                            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp))
                        }
                        if (open) {
                            Text(stringResource(topic.body))
                            Text(
                                stringResource(R.string.help_keywords, stringResource(topic.keywords)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.about_body, BuildConfig.VERSION_NAME),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
