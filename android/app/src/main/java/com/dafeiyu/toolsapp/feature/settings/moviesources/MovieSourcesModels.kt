package com.dafeiyu.toolsapp.feature.settings.moviesources

/**
 * 影视源目录 —— `vb7.<clinit>` 的 57 条 `ub7` 构造逐条还原。
 *
 * 字段与原类对应：`id/name/kind/summary/apiBase/searchable/defaultEnabled`。
 * 默认掩码：0x70=apiBase 缺省+可搜+默认启用；0x60=可搜+默认启用；
 * 0x20=可搜但默认关闭；0x40=不可搜但默认启用（仅影巢采集）。
 * 备用接口来自 `vb7.d`（id → 额外 apiBase 列表）。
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

        MovieSource(
            "rycj", "如意", SourceKind.API, "MacCMS 资源站",
            "https://cj.rycjapi.com/api.php/provide/vod/from/rym3u8/",
        ),
        MovieSource(
            "jszy", "极速", SourceKind.API, "MacCMS 资源站",
            "https://jszyapi.com/api.php/provide/vod/from/jsm3u8/",
        ),
        MovieSource(
            "bfzy", "暴风", SourceKind.API, "MacCMS 资源站",
            "https://bfzyapi.com/api.php/provide/vod/",
        ),
        MovieSource(
            "ffzy", "非凡", SourceKind.API, "MacCMS 资源站",
            "http://api.ffzyapi.com/api.php/provide/vod/from/ffm3u8/",
        ),
        MovieSource(
            "mdzy", "魔都", SourceKind.API, "MacCMS 资源站",
            "https://www.mdzyapi.com/api.php/provide/vod/",
        ),
        MovieSource(
            "hongniu", "红牛", SourceKind.API, "MacCMS 资源站",
            "https://www.hongniuzy2.com/api.php/provide/vod/from/hnm3u8/",
        ),
        MovieSource(
            "hhzy", "豪华", SourceKind.API, "MacCMS 资源站",
            "https://hhzyapi.com/api.php/provide/vod/from/hhm3u8/",
        ),
        MovieSource(
            "lzi", "量子", SourceKind.API, "MacCMS 资源站",
            "https://cj.lziapi.com/api.php/provide/vod/from/lzm3u8/",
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
            "https://subocaiji.com/api.php/provide/vod/from/subm3u8/",
        ),
        MovieSource(
            "maoyan", "猫眼资源", SourceKind.API, "MacCMS 资源站",
            "https://api.maoyanapi.top/api.php/provide/vod",
        ),
        MovieSource(
            "dzzy", "大众资源", SourceKind.API, "MacCMS 资源站",
            "https://cdn.dzzyapi.com/api.php/provide/vod",
        ),
        MovieSource(
            "ikun", "iKun资源", SourceKind.API, "MacCMS 资源站",
            "https://ikunzyapi.com/api.php/provide/vod",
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
            "xinlang", "新浪资源", SourceKind.API, "MacCMS 资源站",
            "https://api.xinlangapi.com/xinlangapi.php/provide/vod",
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
            "yxxq_api", "映像星球资源", SourceKind.API, "MacCMS 资源站（不同于网页源）",
            "https://www.yxxq41.cc/api.php/provide/vod",
        ),
        MovieSource(
            "iqiyizy", "爱奇艺资源", SourceKind.API, "MacCMS 资源站",
            "https://iqiyizyapi.com/api.php/provide/vod",
        ),
        MovieSource(
            "girigiri", "girigiri爱动漫", SourceKind.API, "MacCMS 资源站",
            "https://m3u8.girigirilove.com/api.php/provide/vod",
        ),
        MovieSource(
            "ysxq", "星球资源", SourceKind.API, "MacCMS 资源站",
            "https://www.ysxq.cc/api.php/provide/vod",
        ),
        MovieSource(
            "dytt", "电影天堂资源", SourceKind.API, "MacCMS 资源站",
            "https://caiji.dyttzyapi.com/api.php/provide/vod",
        ),
        MovieSource(
            "yzzy", "优质资源", SourceKind.API, "MacCMS 资源站",
            "https://api.yzzy-api.com/inc/apijson.php",
        ),
        MovieSource(
            "xgzy", "西瓜资源", SourceKind.API, "MacCMS 资源站",
            "https://caiji.xgzyapi.com/api.php/provide/vod",
        ),
        MovieSource(
            "cttv", "刺桐影视", SourceKind.API, "MacCMS 资源站",
            "https://pg.cttv.vip/api.php/provide/vod",
        ),
        MovieSource(
            "lovedan", "艾旦影视", SourceKind.API, "含成人分类，默认关闭",
            "https://lovedan.net/api.php/provide/vod",
            defaultEnabled = false,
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
            "tw10010888", "TW资源站", SourceKind.API, "官采：平台网页地址需解析",
            "http://cj.10010888.xyz/api.php/provide/vod",
        ),
        MovieSource(
            "jusj", "奇妙官采", SourceKind.API, "官采：平台网页地址需解析",
            "https://cj.jusj.top/api.php/provide/vod",
        ),
        MovieSource(
            "yingchao_api", "影巢采集", SourceKind.API, "仅浏览：关键词被验证拦截",
            "https://yc.movie1080.online/api.php/provide/vod",
            searchable = false,
        ),
    )

    /** `vb7.d`：同一 id 的备用接口，顺序即原表顺序。 */
    val extraEndpoints: Map<String, List<String>> = mapOf(
        "maoyan" to listOf("https://maoyanzy.com/api.php/provide/vod"),
        "zuida" to listOf(
            "https://zuidazy.me/api.php/provide/vod",
            "https://zuidazy.co/api.php/provide/vod",
        ),
        "hhzy" to listOf("https://www.haohuazy.com/api.php/provide/vod"),
        "subo" to listOf("https://subocj.com/api.php/provide/vod"),
        "ikun" to listOf("https://www.ikunzy.com/api.php/provide/vod"),
        "rycj" to listOf(
            "https://bycj.rytvapi.com/api.php/provide/vod",
            "https://cj.rytvapi.com/api.php/provide/vod",
        ),
        "mdzy" to listOf(
            "https://www.moduzy.com/api.php/provide/vod",
            "https://caiji.moduapi.cc/api.php/provide/vod",
        ),
        "bfzy" to listOf("http://bf.xoxowin86cisyap.com/api.php/provide/vod"),
        "zy360" to listOf(
            "https://360zy.com/api.php/provide/vod",
            "https://360zy.tv/api.php/provide/vod",
        ),
        "jinying" to listOf(
            "https://jinyingzy.com/api.php/provide/vod",
            "https://jyzyapi.com/api.php/provide/vod",
        ),
        "hongniu" to listOf("https://www.hongniuzy3.com/api.php/provide/vod"),
        "iqiyizy" to listOf("https://www.iqiyizyapi.com/api.php/provide/vod"),
        "uku" to listOf("https://api.ukuapi.com/api.php/provide/vod"),
        "lzi" to listOf("https://cj.lzcaiji.com/api.php/provide/vod"),
        "ffzy" to listOf(
            "https://yonghu.ffzyapi8.com/api.php/provide/vod",
            "http://ffzy5.tv/api.php/provide/vod",
            "https://api.ffzyapi.com/api.php/provide/vod",
            "https://cj.ffzyapi.com/api.php/provide/vod",
            "https://ffzy.tv/api.php/provide/vod",
        ),
        "yzzy" to listOf("https://api.1080zyku.com/inc/apijson.php"),
        "cttv" to listOf("http://pg.cttv.vip/api.php/provide/vod"),
        "lovedan" to listOf(
            "https://www.lovedan.net/api.php/provide/vod",
            "https://ddmf.net/api.php/provide/vod",
        ),
    )

    val websites: List<MovieSource> = all.filter { it.kind == SourceKind.WEBSITE }
    val apis: List<MovieSource> = all.filter { it.kind == SourceKind.API }
    val ids: Set<String> = all.map { it.id }.toSet()

    fun byId(id: String): MovieSource? = all.firstOrNull { it.id == id }
}

/**
 * `tx5.F` 的启用集合算法：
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
