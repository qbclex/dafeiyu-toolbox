package io.legado.app.help.config

import io.legado.app.utils.appCtxPrefs

/**
 * legado ReadTipConfig 精简兼容层。
 * 页眉页脚提示信息配置：常量与原版一致，配置项用 SharedPreferences 持久化。
 */
object ReadTipConfig {
    const val minTextSize = 5
    const val maxTextSize = 50
    const val none = 0
    const val chapterTitle = 1
    const val time = 2
    const val battery = 3
    const val batteryPercentage = 10
    const val page = 4
    const val totalProgress = 5
    const val pageAndTotal = 6
    const val bookName = 7
    const val timeBattery = 8
    const val timeBatteryPercentage = 9
    const val totalProgress1 = 11

    private val sp = appCtxPrefs

    var tipHeaderLeft: Int by sp.intPref("tipHeaderLeft", bookName)
    var tipHeaderMiddle: Int by sp.intPref("tipHeaderMiddle", none)
    var tipHeaderRight: Int by sp.intPref("tipHeaderRight", timeBattery)
    var tipFooterLeft: Int by sp.intPref("tipFooterLeft", none)
    var tipFooterMiddle: Int by sp.intPref("tipFooterMiddle", pageAndTotal)
    var tipFooterRight: Int by sp.intPref("tipFooterRight", totalProgress1)

    var tipHeaderLeftTemplate: String? by sp.nullableStrPref("tipHeaderLeftTemplate")
    var tipHeaderMiddleTemplate: String? by sp.nullableStrPref("tipHeaderMiddleTemplate")
    var tipHeaderRightTemplate: String? by sp.nullableStrPref("tipHeaderRightTemplate")
    var tipFooterLeftTemplate: String? by sp.nullableStrPref("tipFooterLeftTemplate")
    var tipFooterMiddleTemplate: String? by sp.nullableStrPref("tipFooterMiddleTemplate")
    var tipFooterRightTemplate: String? by sp.nullableStrPref("tipFooterRightTemplate")

    fun effectiveTemplate(template: String?, legacyTip: Int): String =
        if (template.isNullOrEmpty()) ReaderInfoTemplate.fromLegacy(legacyTip) else template

    var headerMode: Int by sp.intPref("headerMode", 0)
    var footerMode: Int by sp.intPref("footerMode", 0)
    var tipTextSize: Int by sp.intPref("tipTextSize", 12)
    var tipColor: Int by sp.intPref("tipColor", 0)
    var tipDividerColor: Int by sp.intPref("tipDividerColor", 0)
}
