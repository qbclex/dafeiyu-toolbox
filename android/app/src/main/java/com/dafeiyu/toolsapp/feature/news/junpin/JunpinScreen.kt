package com.dafeiyu.toolsapp.feature.news.junpin

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.news.TextFeedScreen

@Composable
fun JunpinScreen() {
    TextFeedScreen(
        title = JunpinKit.TITLE,
        emptyText = JunpinKit.EMPTY,
        failText = JunpinKit.FAIL,
        retryText = JunpinKit.RETRY,
        footer = JunpinKit.SOURCE,
        loader = { JunpinKit.load() },
        detailLoader = { row -> JunpinKit.article(row) },
    )
}
