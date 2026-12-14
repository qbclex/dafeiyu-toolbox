package com.dafeiyu.toolsapp.feature.news.mmnews

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.news.TextFeedScreen

@Composable
fun MmNewsScreen() {
    TextFeedScreen(
        title = MmNewsKit.TITLE,
        emptyText = MmNewsKit.EMPTY,
        failText = MmNewsKit.FAIL,
        retryText = MmNewsKit.RETRY,
        footer = MmNewsKit.RELOAD,
        loader = { MmNewsKit.load() },
    )
}
