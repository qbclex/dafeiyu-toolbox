package com.dafeiyu.toolsapp.feature.culture.rss

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.news.TextFeedScreen

@Composable
fun ScienceNewsScreen() {
    TextFeedScreen(
        title = RssPresetKit.SCIENCE_TITLE,
        emptyText = RssPresetKit.EMPTY,
        failText = RssPresetKit.FAIL,
        tabs = RssPresetKit.SCIENCE_FEEDS.map { it.name },
        retryText = RssPresetKit.RETRY,
        loader = { tab ->
            val feed = RssPresetKit.SCIENCE_FEEDS[tab.coerceIn(0, RssPresetKit.SCIENCE_FEEDS.lastIndex)]
            RssPresetKit.load(feed, tab, "science")
        },
    )
}

@Composable
fun EsportsScreen() {
    TextFeedScreen(
        title = RssPresetKit.ESPORTS_TITLE,
        emptyText = RssPresetKit.EMPTY,
        failText = RssPresetKit.FAIL,
        tabs = RssPresetKit.ESPORTS_FEEDS.map { it.name },
        retryText = RssPresetKit.RETRY,
        loader = { tab ->
            val feed = RssPresetKit.ESPORTS_FEEDS[tab.coerceIn(0, RssPresetKit.ESPORTS_FEEDS.lastIndex)]
            RssPresetKit.load(feed, tab, "esports")
        },
    )
}
