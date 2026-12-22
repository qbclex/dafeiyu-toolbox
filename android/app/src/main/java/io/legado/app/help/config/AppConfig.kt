package io.legado.app.help.config

import io.legado.app.utils.appCtxPrefs

/**
 * legado AppConfig 精简兼容层：字段类型与原版一致，默认值对齐 legado-E 原版。
 * 原版中可在阅读设置里修改的字段改为 var，供阅读界面直接读写。
 */
object AppConfig {
    var optimizeRender: Boolean by appCtxPrefs.boolPref("optimizeRender", true)
    var useAntiAlias: Boolean by appCtxPrefs.boolPref("useAntiAlias", true)
    var isNightTheme: Boolean by appCtxPrefs.boolPref("isNightTheme", false)
    var isEInkMode: Boolean by appCtxPrefs.boolPref("isEInkMode", false)
    var doublePageHorizontal: String by appCtxPrefs.strPref("doublePageHorizontal", "0")

    // 点击区域默认动作对齐 legado 原版：左/上排为上一页、右排为下一页、中间为菜单
    var clickActionBL: Int by appCtxPrefs.intPref("clickActionBL", 2)
    var clickActionBC: Int by appCtxPrefs.intPref("clickActionBC", 1)
    var clickActionBR: Int by appCtxPrefs.intPref("clickActionBR", 1)
    var clickActionML: Int by appCtxPrefs.intPref("clickActionML", 2)
    var clickActionMC: Int by appCtxPrefs.intPref("clickActionMC", 0)
    var clickActionMR: Int by appCtxPrefs.intPref("clickActionMR", 1)
    var clickActionTL: Int by appCtxPrefs.intPref("clickActionTL", 2)
    var clickActionTC: Int by appCtxPrefs.intPref("clickActionTC", 2)
    var clickActionTR: Int by appCtxPrefs.intPref("clickActionTR", 1)

    var pageTouchSlop: Int by appCtxPrefs.intPref("pageTouchSlop", 20)
    var pageTouchClick: Int by appCtxPrefs.intPref("pageTouchClick", 0)
    var pullBookmarkDistance: Int by appCtxPrefs.intPref("pullBookmarkDistance", 100)
    var pullToToggleBookmark: Boolean by appCtxPrefs.boolPref("pullToToggleBookmark", true)
    var highlightActionTrigger: String by appCtxPrefs.strPref("highlightActionTrigger", "click")
    var textSelectAble: Boolean by appCtxPrefs.boolPref("textSelectAble", true)
    var longPressSelectParagraph: Boolean by appCtxPrefs.boolPref("longPressSelectParagraph", false)
    var noAnimScrollPage: Boolean by appCtxPrefs.boolPref("noAnimScrollPage", false)
    var twoFingerReplacePreview: Boolean by appCtxPrefs.boolPref("twoFingerReplacePreview", true)
    var adaptSpecialStyle: Boolean by appCtxPrefs.boolPref("adaptSpecialStyle", true)
    var systemTypefaces: Int by appCtxPrefs.intPref("systemTypefaces", 0)
    var clickImgWay: String by appCtxPrefs.strPref("clickImgWay", "0")
    var paddingDisplayCutouts: Boolean by appCtxPrefs.boolPref("paddingDisplayCutouts", false)

    // 阅读界面设置（legado-E 设置面板）
    var showBrightnessView: Boolean by appCtxPrefs.boolPref("showBrightnessView", true)
    var volumeKeyPage: Boolean by appCtxPrefs.boolPref("volumeKeyPage", false)
    var extendCutout: Boolean by appCtxPrefs.boolPref("extendCutout", false)
}
