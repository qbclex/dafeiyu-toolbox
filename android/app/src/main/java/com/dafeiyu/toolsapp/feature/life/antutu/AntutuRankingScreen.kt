package com.dafeiyu.toolsapp.feature.life.antutu

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.life.LifeListScreen
import com.dafeiyu.toolsapp.feature.life.LifeRow
import com.dafeiyu.toolsapp.feature.news.NewsNet

@Composable
fun AntutuRankingScreen() {
    LifeListScreen(
        title = AntutuKit.TITLE,
        hint = "切换分类查看排行",
        tabs = AntutuKit.CATEGORIES.map { it.label },
        autoLoad = true,
        emptyText = "没有匹配的机型，换个关键词试试",
        failText = AntutuKit.ERR_OFFICIAL,
        footer = AntutuKit.NOTE,
        loader = { query, tab ->
            val cat = AntutuKit.CATEGORIES.getOrNull(tab) ?: AntutuKit.CATEGORIES.first()
            val url = AntutuKit.apiUrl(cat.key).orEmpty()
            val entries = runCatching {
                    NewsNet.get(url, readTimeoutMs = 4_000).getOrNull()
                        ?.let { AntutuKit.parse(it).getOrDefault(emptyList()) }.orEmpty()
            }.getOrNull().orEmpty().ifEmpty { AntutuKit.offline(tab) }
            val q = query.trim()
            Result.success(
                entries.filter { q.isEmpty() || it.model.contains(q, true) || it.spec.contains(q, true) }
                    .map { entry ->
                        LifeRow(
                            title = "#${entry.rank}  ${entry.model.ifBlank { AntutuKit.NONE }}",
                            subtitle = AntutuKit.SPEC + entry.spec.ifBlank { AntutuKit.NONE },
                            body = AntutuKit.summary(entry) + " · " + AntutuKit.TOTAL + entry.total,
                        )
                    }
            )
        },
    )
}
