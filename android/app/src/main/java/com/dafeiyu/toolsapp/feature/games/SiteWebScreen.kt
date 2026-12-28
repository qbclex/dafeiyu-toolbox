package com.dafeiyu.toolsapp.feature.games

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.platform.web.WebViewBody

/** 站点直连屏：保留原 App 的「内嵌网页 + 登录态」呈现方式，统一委托给通用内嵌组件。 */
@Composable
fun SiteWebBody(title: String, url: String) {
    WebViewBody(title = title, url = url)
}
