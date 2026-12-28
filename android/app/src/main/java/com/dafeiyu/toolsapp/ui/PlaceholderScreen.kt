package com.dafeiyu.toolsapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.navigation.RouteEntry

/**
 * 功能占位页：对应功能尚未接入导航时展示。
 * 接入完成后由 AppNavHost 替换为实际模块。
 */
@Composable
fun PlaceholderScreen(entry: RouteEntry) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(entry.title) }) },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(entry.title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(entry.description, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(24.dp))
            Text("route: ${entry.route}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(24.dp))
            Text("功能开发中", style = MaterialTheme.typography.labelLarge)
        }
    }
}
