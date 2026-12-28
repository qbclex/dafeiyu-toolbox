package com.dafeiyu.toolsapp.feature.recommend.cookbook

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.BackCircleButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CookbookScreen() {
    var tab by remember { mutableStateOf(0) }
    var detail by remember { mutableStateOf<CookbookKit.Recipe?>(null) }
    BackHandler(enabled = detail != null) { detail = null }
    val favorites = remember { mutableStateListOf<Int>() }

    detail?.let { recipe ->
        RecipeDetail(recipe, favorites.contains(recipe.id), onBack = { detail = null }) {
            if (favorites.contains(recipe.id)) favorites.remove(recipe.id) else favorites.add(recipe.id)
        }
        return
    }

    Scaffold(topBar = { TopAppBar(title = { Text(CookbookKit.TITLE) }) }) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(CookbookKit.TABS.size) { index ->
                FilterChip(
                    selected = tab == index,
                    onClick = { tab = index },
                    label = { Text(CookbookKit.TABS[index]) },
                )
            }
        }
        val list = if (tab == 3) CookbookKit.RECIPES.filter { favorites.contains(it.id) } else CookbookKit.listFor(tab)
        if (list.isEmpty()) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(CookbookKit.EMPTY_FAVORITE, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(CookbookKit.EMPTY_FAVORITE_TIP, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Spacer(Modifier.height(2.dp)) }
            items(list, key = { it.id }) { recipe ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { detail = recipe }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(recipe.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(recipe.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text("${recipe.minutes} 分钟 · ${recipe.difficulty}", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = {
                            if (favorites.contains(recipe.id)) favorites.remove(recipe.id) else favorites.add(recipe.id)
                        }) {
                            Text(if (favorites.contains(recipe.id)) CookbookKit.FAVORITED else CookbookKit.FAVORITE)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
    }
}

@Composable
private fun RecipeDetail(recipe: CookbookKit.Recipe, favorited: Boolean, onBack: () -> Unit, onToggle: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(recipe.title) },
                navigationIcon = { BackCircleButton(onClick = onBack) },
                actions = {
                    TextButton(onClick = onToggle) {
                        Text(if (favorited) CookbookKit.FAVORITED else CookbookKit.FAVORITE)
                    }
                },
            )
        },
    ) { inner ->
    LazyColumn(Modifier.fillMaxSize().padding(inner).padding(horizontal = 20.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${recipe.minutes} 分钟 · ${recipe.difficulty}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
            Text("用料", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            recipe.ingredients.forEach { Text("· $it", style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(14.dp))
            Text("步骤", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            recipe.steps.forEachIndexed { index, step ->
                Text("${index + 1}. $step", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    }
}
