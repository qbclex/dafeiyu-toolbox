package io.legado.app.help.config

import io.legado.app.utils.appCtxPrefs

/** legado AppConfig 精简兼容层：字段类型与原版一致，引擎调用处给合理默认值。 */
object AppConfig {
    var optimizeRender: Boolean by appCtxPrefs.boolPref("optimizeRender", true)
    var useAntiAlias: Boolean by appCtxPrefs.boolPref("useAntiAlias", true)
    var isNightTheme: Boolean by appCtxPrefs.boolPref("isNightTheme", false)
    var isEInkMode: Boolean by appCtxPrefs.boolPref("isEInkMode", false)
    val doublePageHorizontal: String by appCtxPrefs.strPref("doublePageHorizontal", "0")
    val clickActionBL: Int by appCtxPrefs.intPref("clickActionBL", 0)
    val clickActionBC: Int by appCtxPrefs.intPref("clickActionBC", 1)
    val clickActionBR: Int by appCtxPrefs.intPref("clickActionBR", 2)
    val clickActionML: Int by appCtxPrefs.intPref("clickActionML", 0)
    val clickActionMC: Int by appCtxPrefs.intPref("clickActionMC", 0)
    val clickActionMR: Int by appCtxPrefs.intPref("clickActionMR", 0)
    val clickActionTL: Int by appCtxPrefs.intPref("clickActionTL", 0)
    val clickActionTC: Int by appCtxPrefs.intPref("clickActionTC", 0)
    val clickActionTR: Int by appCtxPrefs.intPref("clickActionTR", 0)
    val pageTouchSlop: Int by appCtxPrefs.intPref("pageTouchSlop", 20)
    val pageTouchClick: Int by appCtxPrefs.intPref("pageTouchClick", 0)
    val pullBookmarkDistance: Int by appCtxPrefs.intPref("pullBookmarkDistance", 100)
    val pullToToggleBookmark: Boolean by appCtxPrefs.boolPref("pullToToggleBookmark", true)
    val highlightActionTrigger: String by appCtxPrefs.strPref("highlightActionTrigger", "click")
    val textSelectAble: Boolean by appCtxPrefs.boolPref("textSelectAble", true)
    val longPressSelectParagraph: Boolean by appCtxPrefs.boolPref("longPressSelectParagraph", false)
    val noAnimScrollPage: Boolean by appCtxPrefs.boolPref("noAnimScrollPage", false)
    val twoFingerReplacePreview: Boolean by appCtxPrefs.boolPref("twoFingerReplacePreview", true)
    val adaptSpecialStyle: Boolean by appCtxPrefs.boolPref("adaptSpecialStyle", true)
    val systemTypefaces: Int by appCtxPrefs.intPref("systemTypefaces", 0)
    val clickImgWay: String by appCtxPrefs.strPref("clickImgWay", "0")
    val paddingDisplayCutouts: Boolean by appCtxPrefs.boolPref("paddingDisplayCutouts", false)
}
