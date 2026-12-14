package com.dafeiyu.toolsapp.feature.news.cctv

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.news.TextFeedScreen

@Composable
fun CctvScreen() {
    TextFeedScreen(
        title = CctvKit.TITLE,
        tabs = CctvKit.tabs,
        emptyText = CctvKit.EMPTY,
        failText = CctvKit.FAIL,
        retryText = CctvKit.RETRY,
        footer = CctvKit.REALTIME,
        loader = { tab -> CctvKit.load(tab) },
    )
}
