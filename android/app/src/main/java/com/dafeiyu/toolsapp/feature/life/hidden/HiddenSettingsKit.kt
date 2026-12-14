package com.dafeiyu.toolsapp.feature.life.hidden

/** 隐启设置：文案取自 `i92`/`l30`/`v30`，条目取自 `qx4` 静态表。 */
object HiddenSettingsKit {
    const val TITLE = "隐启设置"
    const val INTRO =
        "本功能为系统-Android原生-MIUI 的隐藏入口整合，可供用户查看一些设备里被隐藏的功能，" +
            "部分功能可能设备不支持或者硬件不支持导致无法使用或打开，部分功能可能会导致手机重启，" +
            "若无一定玩机能力请慎入！\n\n本功能由启明星提供技术支持。"
    const val SEARCH_HINT = "搜索设置名称或说明"
    const val SEARCH = "搜索隐启设置"
    const val CANCEL = "取消搜索"
    const val CLEAR = "清空搜索内容"
    const val UNSUPPORTED = "不支持此功能"
    const val OPEN_FAILED = "无法打开该应用"

    fun filter(query: String, cat: String): List<HiddenSettingsData.Item> {
        val q = query.trim()
        return HiddenSettingsData.items.filter { item ->
            (cat.isBlank() || cat == "全部" || item.cat == cat) &&
                (q.isBlank() || item.name.contains(q, true) || item.desc.contains(q, true) ||
                    item.activity.contains(q, true))
        }
    }
}
