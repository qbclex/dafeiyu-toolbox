package com.dafeiyu.toolsapp.feature.news.usstock

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.news.TextFeedScreen

@Composable
fun UsStockDailyScreen() {
    TextFeedScreen(
        title = UsStockKit.TITLE,
        subtitle = UsStockKit.SUBTITLE,
        emptyText = UsStockKit.EMPTY,
        failText = UsStockKit.FAIL,
        loader = { UsStockKit.load() },
    )
}
