package com.dafeiyu.toolsapp.feature.recommend.movie

import com.dafeiyu.toolsapp.DaFeiYuApplication
import com.dafeiyu.toolsapp.feature.settings.moviesources.DrpyRuntime
import com.dafeiyu.toolsapp.feature.settings.moviesources.MovieSource
import com.dafeiyu.toolsapp.feature.settings.moviesources.MovieSourceCatalog
import com.dafeiyu.toolsapp.feature.settings.moviesources.SourceKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 影视聚合：直接查询 MacCMS 资源站接口（ac=videolist），
 * 返回可直连播放的 m3u8 剧集，配合 ExoPlayer 在应用内播放。
 */
object FreeMovieKit {
    const val EMPTY = "没有找到相关片源，换个关键词试试"
    val HOT = listOf(
        "凡人修仙传", "庆余年", "狂飙", "流浪地球", "哪吒之魔童闹海",
        "甄嬛传", "三体", "火影忍者", "海贼王", "名侦探柯南",
    )

    const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    private val priorityIds = listOf(
        "ffzy", "hhzy", "lzi", "rycj", "jinying", "bfzy", "mdzy", "zuida",
        "xinlang", "hongniu", "subo", "ikun", "maoyan", "dzzy", "uku", "dytt",
    )

    // 注意：必须声明在 searchableSources 之前，否则对象初始化顺序会让排序读到 null
    private val sourceRank = priorityIds.withIndex().associate { it.value to it.index }

    /** 用户从 TVBox / 影视仓接口导入的自定义源（运行时注入，由影视页加载后赋值）。 */
    @Volatile var userSources: List<MovieSource> = emptyList()

    /** 可参与聚合搜索的全部 MacCMS 接口源（内置 + 用户导入），稳定源优先。 */
    fun allSearchable(): List<MovieSource> =
        (MovieSourceCatalog.apis.filter { it.searchable } + userSources.filter { it.searchable })
            .sortedBy { sourceRank[it.id] ?: 100 }

    /** 当前启用的搜索源，保持默认优先级顺序（稳定源在前）。 */
    fun enabledSources(enabledIds: Set<String>): List<MovieSource> =
        allSearchable().filter { it.id in enabledIds }

    data class Episode(val name: String, val url: String)

    data class Variant(val sourceId: String, val sourceName: String, val episodes: List<Episode>)

    data class Movie(
        val name: String,
        val pic: String,
        val remarks: String,
        val year: String,
        val area: String,
        val typeName: String,
        val variants: List<Variant>,
    ) {
        val episodeCount: Int get() = variants.maxOfOrNull { it.episodes.size } ?: 0
    }

    fun searchUrl(base: String, keyword: String): String {
        val sep = if (base.contains("?")) "&" else "?"
        return base + sep + "ac=videolist&wd=" + URLEncoder.encode(keyword, "UTF-8") + "&pg=1"
    }

    /** 剧集解析：优先 m3u8 分组，其余分组兜底；只保留 http(s) 直链。 */
    fun episodesOf(playFrom: String, playUrl: String): List<Episode> {
        val urlGroups = playUrl.split("$$$").filter { it.isNotBlank() }
        if (urlGroups.isEmpty()) return emptyList()
        val fromGroups = playFrom.split("$$$")
        val preferred = urlGroups.indices.firstOrNull { i ->
            fromGroups.getOrNull(i).orEmpty().contains("m3u8", true) ||
                urlGroups[i].contains(".m3u8", true)
        } ?: 0
        val ordered = listOf(preferred) + urlGroups.indices.filter { it != preferred }
        for (i in ordered) {
            val episodes = urlGroups[i].split("#").mapNotNull { line ->
                val parts = line.split("$", limit = 2)
                val url = (parts.getOrNull(1) ?: parts[0]).trim()
                if (!url.startsWith("http", true)) return@mapNotNull null
                val name = if (parts.size > 1) parts[0].trim() else ""
                Episode(name.ifBlank { "正片" }, url)
            }
            if (episodes.isNotEmpty()) return episodes
        }
        return emptyList()
    }

    fun parseMovies(body: String, source: MovieSource): List<Movie> {
        val start = body.indexOf('{')
        if (start < 0) return emptyList()
        val root = runCatching { JSONObject(body.substring(start)) }.getOrNull() ?: return emptyList()
        val list = root.optJSONArray("list") ?: return emptyList()
        val out = ArrayList<Movie>(list.length())
        for (i in 0 until list.length()) {
            val o = list.optJSONObject(i) ?: continue
            val name = o.optString("vod_name").trim()
            if (name.isEmpty()) continue
            val episodes = episodesOf(o.optString("vod_play_from"), o.optString("vod_play_url"))
            if (episodes.isEmpty()) continue
            out.add(
                Movie(
                    name = name,
                    pic = normalizePic(o.optString("vod_pic")),
                    remarks = o.optString("vod_remarks"),
                    year = o.optString("vod_year"),
                    area = o.optString("vod_area"),
                    typeName = o.optString("type_name"),
                    variants = listOf(Variant(source.id, source.name, episodes)),
                ),
            )
        }
        return out
    }

    private fun normalizePic(pic: String): String = when {
        pic.startsWith("http", true) -> pic
        pic.startsWith("//") -> "https:$pic"
        else -> ""
    }

    private fun sortedVariants(variants: List<Variant>): List<Variant> =
        variants.sortedBy { sourceRank[it.sourceId] ?: 100 }

    /** 同名合并线路，补全空缺元信息；稳定源排在前面当默认线路。 */
    fun merge(existing: List<Movie>, incoming: List<Movie>): List<Movie> {
        if (incoming.isEmpty()) return existing
        val out = LinkedHashMap<String, Movie>()
        existing.forEach { out[it.name] = it }
        incoming.forEach { m ->
            val prev = out[m.name]
            out[m.name] = if (prev == null) {
                m.copy(variants = sortedVariants(m.variants))
            } else {
                prev.copy(
                    pic = prev.pic.ifBlank { m.pic },
                    remarks = prev.remarks.ifBlank { m.remarks },
                    year = prev.year.ifBlank { m.year },
                    area = prev.area.ifBlank { m.area },
                    typeName = prev.typeName.ifBlank { m.typeName },
                    variants = sortedVariants(
                        prev.variants + m.variants.filter { v -> prev.variants.none { it.sourceId == v.sourceId } },
                    ),
                )
            }
        }
        return out.values.toList()
    }

    private fun fetch(url: String): String? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json, */*")
        }
        try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    suspend fun querySource(source: MovieSource, keyword: String): List<Movie> = withContext(Dispatchers.IO) {
        if (source.kind == SourceKind.JS) {
            return@withContext queryJsSource(source, keyword)
        }
        val endpoints = buildList {
            if (source.apiBase.isNotBlank()) add(source.apiBase)
            addAll(MovieSourceCatalog.extraEndpoints[source.id].orEmpty().take(2))
        }.distinct()
        for (base in endpoints) {
            val body = fetch(searchUrl(base, keyword)) ?: continue
            val movies = parseMovies(body, source)
            if (movies.isNotEmpty()) return@withContext movies
        }
        emptyList()
    }

    /** JS 蜘蛛源：搜索拿片名，再逐个取详情拿播放线路（前 6 条），转成可播放结果。 */
    private suspend fun queryJsSource(source: MovieSource, keyword: String): List<Movie> =
        withContext(Dispatchers.IO) {
            val js = fetch(source.apiBase) ?: return@withContext emptyList()
            val appContext = runCatching { DaFeiYuApplication.appContext }.getOrNull()
                ?: return@withContext emptyList()
            val vods = DrpyRuntime.search(appContext, js, keyword, 1)
            val out = ArrayList<Movie>(minOf(vods.size, 6))
            for (vod in vods.take(6)) {
                val d = DrpyRuntime.detail(appContext, js, vod.id) ?: continue
                val episodes = episodesOf(d.playFrom, d.playUrl)
                if (episodes.isEmpty()) continue
                out.add(
                    Movie(
                        name = vod.name.ifBlank { d.name },
                        pic = normalizePic(vod.pic.ifBlank { d.pic }),
                        remarks = vod.remarks.ifBlank { d.remarks },
                        year = "",
                        area = "",
                        typeName = "",
                        variants = listOf(Variant(source.id, source.name, episodes)),
                    ),
                )
            }
            out
        }

    /**
     * 逐源并发搜索：每个源返回后回调一次 `onSource(source, movies)`（没有结果也会回调，便于统计进度）；
     * 全部返回或超过总等待上限（默认 12s）即结束，未返回的源直接取消。
     */
    suspend fun searchBySource(
        keyword: String,
        sources: List<MovieSource>,
        timeoutMs: Long = 12_000,
        onSource: (MovieSource, List<Movie>) -> Unit,
    ) = supervisorScope {
        if (sources.isEmpty()) return@supervisorScope
        val channel = Channel<Pair<MovieSource, List<Movie>>>(Channel.UNLIMITED)
        val workers = sources.map { source ->
            launch(Dispatchers.IO) {
                val movies = runCatching { querySource(source, keyword) }.getOrDefault(emptyList())
                channel.send(source to movies)
            }
        }
        var received = 0
        val deadline = System.currentTimeMillis() + timeoutMs
        while (received < sources.size) {
            val remain = deadline - System.currentTimeMillis()
            if (remain <= 0) break
            val pair = withTimeoutOrNull(remain) { channel.receive() } ?: break
            received++
            onSource(pair.first, pair.second)
        }
        workers.forEach { it.cancel() }
    }

    /** 一次性拿到合并后的搜索结果（同名跨源合并线路），用于从观看历史恢复播放。 */
    suspend fun searchMerged(
        keyword: String,
        sources: List<MovieSource>,
        timeoutMs: Long = 10_000,
    ): List<Movie> {
        var merged = emptyList<Movie>()
        searchBySource(keyword, sources, timeoutMs) { _, movies ->
            if (movies.isNotEmpty()) merged = merge(merged, movies)
        }
        return merged
    }
}
