package com.dafeiyu.toolsapp.feature.life.stores

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.life.LifeListScreen
import com.dafeiyu.toolsapp.feature.life.LifeRow
import com.dafeiyu.toolsapp.feature.news.NewsNet

@Composable
fun AppStoreScreen() {
    LifeListScreen(
        title = AppStoreKit.TITLE,
        hint = AppStoreKit.SEARCH_HINT,
        tabs = listOf("小米") + AppStoreKit.webSources.take(3).map { it.first },
        autoLoad = true,
        footer = AppStoreKit.NOTE,
        loader = { q, tab ->
            if (tab == 0) {
                val url = if (q.isBlank()) AppStoreKit.XIAOMI_LIST else AppStoreKit.xiaomiSearchUrl(q)
                NewsNet.get(url).map { payload ->
                    if (q.isBlank()) AppStoreKit.parseXiaomiList(payload) else
                        AppSearchKit.parse(payload)
                }
            } else {
                val src = AppStoreKit.webSources[tab - 1]
                Result.success(listOf(LifeRow(src.first, "外部商店", "点击在浏览器中打开", src.second)))
            }
        },
    )
}

@Composable
fun GithubStoreScreen() {
    LifeListScreen(
        title = GithubStoreKit.TITLE,
        hint = "按仓库名 / 描述筛选（服务端排序）",
        tabs = GithubStoreKit.TABS,
        autoLoad = true,
        loader = { q, tab ->
            NewsNet.get(GithubStoreKit.url(tab), mapOf("Accept" to "application/vnd.github+json"))
                .map { payload ->
                    val rows = GithubStoreKit.parse(payload)
                    if (q.isBlank()) rows else rows.filter {
                        it.title.contains(q, true) || it.body.contains(q, true)
                    }
                }
        },
    )
}

@Composable
fun TechBlogScreen() {
    LifeListScreen(
        title = TechBlogKit.TITLE,
        hint = "筛选博客",
        autoLoad = true,
        loader = { q, _ ->
            Result.success(
                if (q.isBlank()) TechBlogKit.load()
                else TechBlogKit.load().filter { it.title.contains(q, true) || it.body.contains(q, true) },
            )
        },
    )
}

@Composable
fun XiaomiRomScreen() {
    LifeListScreen(
        title = XiaomiRomKit.TITLE,
        hint = "筛选机型系列",
        autoLoad = true,
        loader = { q, _ ->
            NewsNet.get(XiaomiRomKit.SERIES).map { html ->
                val rows = XiaomiRomKit.parse(html)
                if (q.isBlank()) rows else rows.filter { it.title.contains(q, true) }
            }
        },
    )
}

@Composable
fun ThemeDownloadScreen() {
    LifeListScreen(
        title = ThemeKit.TITLE,
        hint = ThemeKit.HINT,
        autoLoad = true,
        footer = ThemeKit.NOTE,
        loader = { q, _ ->
            Result.success(
                if (q.isBlank()) ThemeKit.load()
                else ThemeKit.load().filter { it.title.contains(q, true) || it.body.contains(q, true) },
            )
        },
    )
}

@Composable
fun OpenApkScreen() {
    LifeListScreen(
        title = OpenApkKit.TITLE,
        hint = OpenApkKit.SEARCH_HINT,
        autoLoad = false,
        emptyText = OpenApkKit.EMPTY + " · " + OpenApkKit.EMPTY_HINT,
        footer = OpenApkKit.NOTE,
        loader = { q, _ ->
            if (q.isBlank()) Result.success(emptyList()) else
                NewsNet.get(OpenApkKit.searchUrl(q)).map { OpenApkKit.parse(it) }
        },
    )
}

@Composable
fun AppSearchScreen() {
    LifeListScreen(
        title = AppSearchKit.TITLE,
        hint = AppSearchKit.HINT,
        autoLoad = false,
        loader = { q, _ ->
            if (q.isBlank()) Result.success(emptyList()) else
                NewsNet.get(AppSearchKit.xiaomiUrl(q)).map { html ->
                    AppSearchKit.parse(html) + AppSearchKit.extra(q)
                }
        },
    )
}
