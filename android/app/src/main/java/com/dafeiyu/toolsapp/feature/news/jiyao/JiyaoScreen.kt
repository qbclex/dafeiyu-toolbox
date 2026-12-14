package com.dafeiyu.toolsapp.feature.news.jiyao

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.news.TextFeedScreen

@Composable
fun JiyaoScreen() {
    TextFeedScreen(
        title = JiyaoKit.TITLE,
        tabs = JiyaoKit.tabs,
        emptyText = JiyaoKit.EMPTY,
        failText = JiyaoKit.FAIL,
        footer = JiyaoKit.FOOTER,
        loader = { tab -> JiyaoKit.load(tab) },
    )
}
