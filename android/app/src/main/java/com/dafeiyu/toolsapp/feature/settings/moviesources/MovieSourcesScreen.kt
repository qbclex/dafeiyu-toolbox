package com.dafeiyu.toolsapp.feature.settings.moviesources

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun MovieSourcesScreen() {
    val context = LocalContext.current
    val io = remember(context) { MovieSourceIo(SharedMovieSourceBackend(context)) }
    var enabled by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(Unit) { enabled = io.loadEnabled() }

    Scaffold(
        topBar = { TopAppBar(title = { Text("影视源管理") }) },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { enabled = io.setAll(true) }) { Text("全部开启") }
                    TextButton(onClick = { enabled = io.setAll(false) }) { Text("全部关闭") }
                }
                SectionHeader("源管理")
            }
            sourceSection(SourceKind.WEBSITE, enabled) { id, on ->
                enabled = io.setEnabled(id, on)
            }
            sourceSection(SourceKind.API, enabled) { id, on ->
                enabled = io.setEnabled(id, on)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.sourceSection(
    kind: SourceKind,
    enabled: Set<String>,
    onToggle: (String, Boolean) -> Unit,
) {
    val sources = when (kind) {
        SourceKind.WEBSITE -> MovieSourceCatalog.websites
        SourceKind.API -> MovieSourceCatalog.apis
        SourceKind.JS -> emptyList()
    }
    item { SectionHeader(kind.label, sources.size) }
    items(sources, key = { it.id }) { source ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(source.name, style = MaterialTheme.typography.titleMedium)
                if (source.summary.isNotBlank()) {
                    Text(
                        source.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(
                checked = source.id in enabled,
                onCheckedChange = { onToggle(source.id, it) },
            )
        }
        HorizontalDivider()
    }
}

@Composable
private fun SectionHeader(title: String, count: Int? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal class SharedMovieSourceBackend(context: Context) : MovieSourceBackend {
    private val prefs = context.getSharedPreferences("movie_source_prefs", Context.MODE_PRIVATE)

    override fun readDisabled(): Set<String> =
        prefs.getStringSet("disabled_ids", emptySet()).orEmpty().toSet()

    override fun writeDisabled(ids: Set<String>) {
        prefs.edit().putStringSet("disabled_ids", ids.toSet()).apply()
    }

    override fun isExplicit(id: String): Boolean = prefs.getBoolean("explicit_$id", false)

    override fun markExplicit(id: String) {
        prefs.edit().putBoolean("explicit_$id", true).apply()
    }
}
