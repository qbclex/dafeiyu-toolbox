package com.dafeiyu.toolsapp.feature.life.stores

import com.dafeiyu.toolsapp.feature.life.LifeRow
import com.dafeiyu.toolsapp.feature.news.FeedParse
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * 玩机各商店。证据：`xl3`（小米/ vivo/ OPPO/ TapTap 主机与错误文案）、
 * `az8`（小米主题搜索域）、`zo0`（vivo 主题下载域）、`fj2`（openapk.net 选择器）、
 * `i0`/`vt3`/`qb4`（栏目标题）。各商店的完整请求签名未在可见代码中还原，
 * 列表抓取按公开网页/接口实现，推断项见报告。
 */
object AppStoreKit {
    const val TITLE = "应用商店"
    const val SUBTITLE = "应用与游戏"
    const val SOURCES = "小米 · vivo · OPPO · TapTap"
    const val NOTE =
        "保存至 Download/大肥鱼/应用商店，不会自动安装；来源大小及 MD5 仅供核对，不代表已验证签名。"
    const val SEARCH_HINT = "搜索应用名称"
    const val XIAOMI_LIST = "https://app.mi.com/categotyAllListApi?page=0&categoryId=15&pageSize=30"
    const val XIAOMI_SEARCH = "https://app.mi.com/searchAll?keywords="
    const val XIAOMI_DETAIL = "https://app.mi.com/details?id="
    val webSources = listOf(
        "vivo 应用商店" to "https://h5.appstore.vivo.com.cn/",
        "OPPO 软件商店" to "https://store.oppomobile.com/",
        "TapTap" to "https://www.taptap.cn/",
        "小米应用商店" to "https://app.mi.com/",
    )

    fun xiaomiSearchUrl(keyword: String): String = XIAOMI_SEARCH + URLEncoder.encode(keyword, "UTF-8")

    fun parseXiaomiList(payload: String): List<LifeRow> = runCatching {
        val arr: JSONArray = JSONObject(payload).optJSONArray("data") ?: JSONArray()
        val out = ArrayList<LifeRow>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("appName", o.optString("displayName", ""))
            if (name.isBlank()) continue
            val pkg = o.optString("packageName", "")
            out += LifeRow(
                title = name,
                subtitle = listOf(
                    o.optString("level1CategoryName", ""),
                    o.optString("versionName", "").let { if (it.isBlank()) "" else "v$it" },
                    o.optString("size", ""),
                ).filter { it.isNotBlank() }.joinToString(" · "),
                body = pkg,
                link = if (pkg.isBlank()) "" else XIAOMI_DETAIL + pkg,
            )
        }
        out
    }.getOrDefault(emptyList())
}

object GithubStoreKit {
    const val TITLE = "Github开源商店"
    val TABS = listOf("最新发布", "热门", "最受欢迎")
    const val API = "https://api.github.com/search/repositories"

    fun url(tab: Int): String {
        val sort = when (tab) {
            0 -> "updated"
            1 -> "stars"
            else -> "stars"
        }
        return "$API?q=topic:android+stars:%3E100&sort=$sort&order=desc&per_page=30"
    }

    fun parse(payload: String): List<LifeRow> = runCatching {
        val arr = JSONObject(payload).optJSONArray("items") ?: return emptyList()
        val out = ArrayList<LifeRow>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("full_name", "")
            if (name.isBlank()) continue
            out += LifeRow(
                title = name,
                subtitle = "★ " + o.optInt("stargazers_count", 0) + " · " + o.optString("language", ""),
                body = o.optString("description", ""),
                link = o.optString("html_url", ""),
            )
        }
        out
    }.getOrDefault(emptyList())
}

object TechBlogKit {
    const val TITLE = "玩机博客"

    val rows = listOf(
        LifeRow("XDA Developers", "国际安卓玩机社区", "ROM、内核、Magisk 模块与机型讨论", "https://www.xda-developers.com/"),
        LifeRow("Magisk", "系统级修改框架", "官方发布与文档", "https://github.com/topjohnwu/Magisk"),
        LifeRow("KernelSU", "内核级 Root 方案", "官方仓库与文档", "https://kernelsu.org/"),
        LifeRow("LSPosed", "Xposed 兼容框架", "模块仓库与发布说明", "https://github.com/LSPosed/LSPosed"),
        LifeRow("酷安", "国内玩机社区", "应用分享与机型讨论", "https://www.coolapk.com/"),
        LifeRow("MTKClient", "联发科工具箱", "刷机与分区操作", "https://github.com/bkerler/mtkclient"),
        LifeRow("Scrcpy", "投屏与控制", "开源安卓投屏工具", "https://github.com/Genymobile/scrcpy"),
        LifeRow("Shizuku", "授权中转服务", "让应用以 ADB 权限运行", "https://shizuku.rikka.app/"),
        LifeRow("APatch", "内核补丁方案", "KernelPatch 发行页", "https://github.com/bmax121/APatch"),
        LifeRow("Android Developers", "官方开发者站", "平台行为变更与文档", "https://developer.android.com/"),
    )

    fun load(): List<LifeRow> = rows
}

object XiaomiRomKit {
    const val TITLE = "小米ROM"
    const val BASE = "https://xiaomirom.com"
    const val SERIES = "https://xiaomirom.com/series/"

    fun parse(html: String): List<LifeRow> =
        FeedParse.anchors(html, BASE, 80)
            .filter { it.link.contains("/series/") || it.link.contains("/rom/") }
            .map { LifeRow(it.title, it.summary, it.body, it.link) }
}
