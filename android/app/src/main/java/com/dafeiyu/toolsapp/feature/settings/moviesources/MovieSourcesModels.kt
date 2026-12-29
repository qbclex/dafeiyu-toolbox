package com.dafeiyu.toolsapp.feature.settings.moviesources

/**
 * 影视源目录 —— 在 `vb7.<clinit>` 的 57 条源基础上，按 2026-12 实测连通性筛选：
 * 40 个 API 源中移除 15 个主/备用地址均失效的源，5 个切换到可用的备用接口。
 *
 * 字段与原类对应：`id/name/kind/summary/apiBase/searchable/defaultEnabled`。
 * 默认掩码：0x70=apiBase 缺省+可搜+默认启用；0x60=可搜+默认启用；
 * 0x20=可搜但默认关闭；0x40=不可搜但默认启用（仅影巢采集）。
 */
enum class SourceKind(val label: String) {
    WEBSITE("影视网站"),
    API("资源站接口"),
    JS("JS 蜘蛛"),
}

data class MovieSource(
    val id: String,
    val name: String,
    val kind: SourceKind,
    val summary: String,
    val apiBase: String = "",
    val searchable: Boolean = true,
    val defaultEnabled: Boolean = true,
)

object MovieSourceCatalog {

    val all: List<MovieSource> = listOf(
        MovieSource("hdmoli", "HDmoli", SourceKind.WEBSITE, "高清影视网站"),
        MovieSource("qiyou", "奇优", SourceKind.WEBSITE, "奇优影视"),
        MovieSource("duboku", "独播", SourceKind.WEBSITE, "独播库"),
        MovieSource("fantuan", "饭团", SourceKind.WEBSITE, "饭团影视"),
        MovieSource("bahaotv", "八号", SourceKind.WEBSITE, "八号影视"),
        MovieSource("wencai", "文才", SourceKind.WEBSITE, "文才蓝光"),
        MovieSource("nivod", "泥视频", SourceKind.WEBSITE, "泥视频"),
        MovieSource("yxxq", "映像星球", SourceKind.WEBSITE, "映像星球"),
        MovieSource("libvio", "Libvio", SourceKind.WEBSITE, "Libvio"),
        MovieSource("xigua", "西瓜", SourceKind.WEBSITE, "西瓜影视"),
        MovieSource("nopod", "NO视频", SourceKind.WEBSITE, "NO视频"),
        MovieSource("zxzj", "在线之家", SourceKind.WEBSITE, "在线之家"),
        MovieSource("pom", "Pom", SourceKind.WEBSITE, "Pom 影视"),
        MovieSource("kvm", "vm源", SourceKind.WEBSITE, "4KVM"),
        MovieSource("dida", "嘀嗒影视", SourceKind.WEBSITE, "嘀嗒影视"),
        MovieSource("yingchao", "影巢源", SourceKind.WEBSITE, "影巢"),
        MovieSource("wangwang", "旺旺", SourceKind.WEBSITE, "旺旺影视 · 电影/动漫/电视剧"),

        // ---- 以下 25 个 API 源已实测可达（2026-12-29） ----
        MovieSource(
            "rycj", "如意", SourceKind.API, "MacCMS 资源站",
            "https://bycj.rytvapi.com/api.php/provide/vod",
        ),
        MovieSource(
            "bfzy", "暴风", SourceKind.API, "MacCMS 资源站",
            "http://bf.xoxowin86cisyap.com/api.php/provide/vod",
        ),
        MovieSource(
            "ffzy", "非凡", SourceKind.API, "MacCMS 资源站",
            "http://api.ffzyapi.com/api.php/provide/vod/from/ffm3u8/",
        ),
        MovieSource(
            "hongniu", "红牛", SourceKind.API, "MacCMS 资源站",
            "https://www.hongniuzy3.com/api.php/provide/vod",
        ),
        MovieSource(
            "hhzy", "豪华", SourceKind.API, "MacCMS 资源站",
            "https://hhzyapi.com/api.php/provide/vod/from/hhm3u8/",
        ),
        MovieSource(
            "jinying", "金鹰", SourceKind.API, "MacCMS 资源站",
            "https://jyzyapi.com/provide/vod/from/jinyingm3u8/",
        ),
        MovieSource(
            "zuida", "最大", SourceKind.API, "MacCMS 资源站",
            "https://api.zuidapi.com/api.php/provide/vod/from/zuidam3u8/",
        ),
        MovieSource(
            "uku", "优酷", SourceKind.API, "MacCMS 资源站",
            "https://api.ukuapi88.com/api.php/provide/vod/from/ukm3u8/",
        ),
        MovieSource(
            "subo", "速播", SourceKind.API, "MacCMS 资源站",
            "https://subocj.com/api.php/provide/vod",
        ),
        MovieSource(
            "dzzy", "大众资源", SourceKind.API, "MacCMS 资源站",
            "https://cdn.dzzyapi.com/api.php/provide/vod",
        ),
        MovieSource(
            "yinghua", "樱花资源", SourceKind.API, "MacCMS 资源站",
            "https://yhzy.cc/api.php/provide/vod",
        ),
        MovieSource(
            "p2100", "飘零资源", SourceKind.API, "MacCMS 资源站",
            "https://p2100.net/api.php/provide/vod",
        ),
        MovieSource(
            "hgyx", "HG资源", SourceKind.API, "MacCMS 资源站",
            "https://hong.hgyx.vip/api.php/provide/vod",
        ),
        MovieSource(
            "juliang", "巨量资源", SourceKind.API, "MacCMS 资源站",
            "https://api.juliang.live/api/provide/vod",
        ),
        MovieSource(
            "zy360", "360资源", SourceKind.API, "MacCMS 资源站",
            "https://360zyzz.com/api.php/provide/vod",
        ),
        MovieSource(
            "guangsu", "光速资源", SourceKind.API, "MacCMS 资源站",
            "https://api.guangsuapi.com/api.php/provide/vod",
        ),
        MovieSource(
            "bdzy", "百度云资源", SourceKind.API, "MacCMS 资源站",
            "https://api.apibdzy.com/api.php/provide/vod",
        ),
        MovieSource(
            "wyvod", "无忧影视", SourceKind.API, "MacCMS 资源站",
            "https://www.wyvod.com/api.php/provide/vod",
        ),
        MovieSource(
            "huya", "虎牙资源", SourceKind.API, "MacCMS 资源站",
            "https://www.huyaapi.com/api.php/provide/vod",
        ),
        MovieSource(
            "girigiri", "girigiri爱动漫", SourceKind.API, "MacCMS 资源站",
            "https://m3u8.girigirilove.com/api.php/provide/vod",
        ),
        MovieSource(
            "cttv", "刺桐影视", SourceKind.API, "MacCMS 资源站",
            "http://pg.cttv.vip/api.php/provide/vod",
        ),
        MovieSource(
            "miaobo", "秒播资源", SourceKind.API, "播放 CDN 待验证，默认关闭",
            "https://api.zeqaht.com/api.php/provide/vod",
            defaultEnabled = false,
        ),
        MovieSource(
            "taopian", "淘片资源", SourceKind.API, "证书及播放待验证，默认关闭",
            "https://taopianapi.com/cjapi/mc/vod/json.html",
            defaultEnabled = false,
        ),
        MovieSource(
            "jiaheyy", "龙马影视", SourceKind.API, "官采：平台网页地址需解析",
            "http://jhysj.jiaheyy.top/api.php/provide/vod",
        ),
        MovieSource(
            "yingchao_api", "影巢采集", SourceKind.API, "仅浏览：关键词被验证拦截",
            "https://yc.movie1080.online/api.php/provide/vod",
            searchable = false,
        ),

        // ---- 以下为华缘社影视聚合实测新增（2026-12-29） ----
        MovieSource(
            "jacloud", "佳云资源", SourceKind.API, "MacCMS 资源站",
            "http://154.219.117.232:9981/jacloudapi.php/provide/vod",
            defaultEnabled = false,
        ),
        MovieSource(
            "sdzy", "闪电资源", SourceKind.API, "MacCMS 资源站",
            "http://sdzyapi.com/api.php/provide/vod/",
        ),
        MovieSource(
            "tyys", "天翼影视", SourceKind.API, "MacCMS 资源站",
            "http://tyyszy.com/api.php/provide/vod",
        ),
        MovieSource(
            "jingpin", "精品资源", SourceKind.API, "MacCMS 资源站",
            "http://www.jingpinx.com/api.php/provide/vod/",
        ),
        MovieSource(
            "zuidazy", "最大资源", SourceKind.API, "MacCMS 资源站",
            "http://zuidazy.me/api.php/provide/vod",
        ),
        MovieSource(
            "ddzy", "DD资源", SourceKind.API, "MacCMS 资源站",
            "https://api.ddapi.cc/api.php/provide/vod/",
        ),
        MovieSource(
            "niuniu", "牛牛资源", SourceKind.API, "MacCMS 资源站",
            "https://api.niuniuzy.me/api.php/provide/vod",
        ),
        MovieSource(
            "wujin", "无痕资源", SourceKind.API, "MacCMS 资源站",
            "https://api.wujinapi.cc/api.php/provide/vod",
        ),
        MovieSource(
            "lsb", "LSB资源", SourceKind.API, "MacCMS 资源站",
            "https://apilsbzy1.com/api.php/provide/vod/",
        ),
        MovieSource(
            "modu", "魔都采集", SourceKind.API, "MacCMS 资源站",
            "https://caiji.moduapi.cc/api.php/provide/vod",
        ),
        MovieSource(
            "yaya", "亚亚资源", SourceKind.API, "MacCMS 资源站",
            "https://cj.yayazy.net/api.php/provide/vod",
        ),
        MovieSource(
            "ckzy", "CK资源", SourceKind.API, "MacCMS 资源站",
            "https://ckzy.me/api.php/provide/vod",
        ),
        MovieSource(
            "jkun", "JKUN资源", SourceKind.API, "MacCMS 资源站",
            "https://jkunzyapi.com/api.php/provide/vod/",
        ),
        MovieSource(
            "vnzy", "VN资源", SourceKind.API, "MacCMS 资源站",
            "https://vnzyz.com/api.php/provide/vod/",
        ),
        MovieSource(
            "mdzy2", "魔都资源", SourceKind.API, "MacCMS 资源站",
            "https://www.mdzyapi.com/api.php/provide/vod",
        ),
        MovieSource(
            "ip12678", "IP采集站", SourceKind.API, "IP直连不稳定，默认关闭",
            "http://110.42.66.100:12678/api.php",
            defaultEnabled = false,
        ),
    )

    /** 同 id 的可达备用接口（实测 200 才保留）。 */
    val extraEndpoints: Map<String, List<String>> = mapOf(
        "rycj" to listOf("https://cj.rytvapi.com/api.php/provide/vod"),
        "hongniu" to listOf("https://www.hongniuzy2.com/api.php/provide/vod"),
        "hhzy" to listOf("https://www.haohuazy.com/api.php/provide/vod"),
        "jinying" to listOf("https://jinyingzy.com/api.php/provide/vod"),
        "zy360" to listOf("https://360zy.com/api.php/provide/vod"),
        "ffzy" to listOf(
            "https://yonghu.ffzyapi8.com/api.php/provide/vod",
            "https://api.ffzyapi.com/api.php/provide/vod",
            "https://ffzy.tv/api.php/provide/vod",
        ),
    )

    val websites: List<MovieSource> = all.filter { it.kind == SourceKind.WEBSITE }
    val apis: List<MovieSource> = all.filter { it.kind == SourceKind.API }
    val ids: Set<String> = all.map { it.id }.toSet()

    fun byId(id: String): MovieSource? = all.firstOrNull { it.id == id }
}

/**
 * 启用集合算法：
 * 候选 = 默认启用 ∪ 被显式打开过的源；再减去 `disabled_ids`。
 */
object MovieSourceRules {

    fun enabledIds(disabled: Set<String>, explicitIds: Set<String>): Set<String> =
        MovieSourceCatalog.all
            .filter { it.defaultEnabled || it.id in explicitIds }
            .map { it.id }
            .filterNot { it in disabled }
            .toSet()

    fun toggle(disabled: Set<String>, id: String, enabled: Boolean): Set<String> =
        if (enabled) disabled - id else disabled + id

    fun bulk(enableAll: Boolean, allIds: Set<String> = MovieSourceCatalog.ids): Set<String> =
        if (enableAll) emptySet() else allIds
}

interface MovieSourceBackend {
    fun readDisabled(): Set<String>
    fun writeDisabled(ids: Set<String>)
    fun isExplicit(id: String): Boolean
    fun markExplicit(id: String)
}

class MovieSourceIo(private val backend: MovieSourceBackend) {

    fun loadEnabled(): Set<String> {
        val explicit = MovieSourceCatalog.all
            .filter { !it.defaultEnabled && backend.isExplicit(it.id) }
            .map { it.id }
            .toSet()
        return MovieSourceRules.enabledIds(backend.readDisabled(), explicit)
    }

    fun setEnabled(id: String, enabled: Boolean): Set<String> {
        backend.writeDisabled(MovieSourceRules.toggle(backend.readDisabled(), id, enabled))
        backend.markExplicit(id)
        return loadEnabled()
    }

    fun setAll(enabled: Boolean): Set<String> {
        backend.writeDisabled(MovieSourceRules.bulk(enabled))
        MovieSourceCatalog.all.forEach { backend.markExplicit(it.id) }
        return loadEnabled()
    }
}
