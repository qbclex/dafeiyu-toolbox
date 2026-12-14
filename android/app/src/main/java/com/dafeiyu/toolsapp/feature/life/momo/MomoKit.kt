package com.dafeiyu.toolsapp.feature.life.momo

enum class ProbeKind { FILE_EXISTS, PROP_EQUALS, PROP_EMPTY, ENV_EXISTS, MAPS_CONTAINS, CLASS_EXISTS, CMD_EXISTS }

data class MomoCheck(
    val id: String,
    val category: String,
    val title: String,
    val kind: ProbeKind,
    val target: String,
    val detail: String = "",
    val expectValue: String = "",
)

object MomoKit {
    const val TITLE = "MOMO"
    const val SUBTITLE = "Root / 隐藏环境检测"
    const val RECHECK = "重新检测"
    const val CHECKING = "正在检测…"
    const val CLEAN = "未发现异常"
    const val RISK_PREFIX = "检测到 "
    const val RISK_SUFFIX = " 项风险"
    const val SAFE = "安全"
    const val RISK = "风险"
    const val FOOTER = "检测项参考 MOMO 的判定思路，仅作本机环境自查，不构成安全保证。"

    val CATEGORIES = listOf("系统属性", "文件与目录", "Root 命令", "模块与框架", "注入检测")

    val CHECKS: List<MomoCheck> = listOf(
        MomoCheck("vb_yellow", "系统属性", "Verified Boot: yellow（自定义密钥）", ProbeKind.PROP_EQUALS, "ro.boot.verifiedbootstate", expectValue = "yellow"),
        MomoCheck("vb_red", "系统属性", "Verified Boot: red（校验失败）", ProbeKind.PROP_EQUALS, "ro.boot.verifiedbootstate", expectValue = "red"),
        MomoCheck("test_keys", "系统属性", "系统构建签名: test-keys", ProbeKind.PROP_EQUALS, "ro.build.tags", expectValue = "test-keys"),
        MomoCheck("vbmeta", "系统属性", "缺少 ro.boot.vbmeta.digest", ProbeKind.PROP_EMPTY, "ro.boot.vbmeta.digest"),
        MomoCheck("debuggable", "系统属性", "系统 ro.debuggable=1", ProbeKind.PROP_EQUALS, "ro.debuggable", expectValue = "1"),
        MomoCheck("secure", "系统属性", "系统 ro.secure=0", ProbeKind.PROP_EQUALS, "ro.secure", expectValue = "0"),
        MomoCheck("adb_root", "系统属性", "ADB Root 已开启 (service.adb.root=1)", ProbeKind.PROP_EQUALS, "service.adb.root", expectValue = "1"),
        MomoCheck("selinux", "系统属性", "SELinux 处于 Permissive", ProbeKind.PROP_EQUALS, "ro.boot.selinux", expectValue = "permissive"),
        MomoCheck("encrypt", "系统属性", "设备未加密", ProbeKind.PROP_EQUALS, "ro.crypto.state", expectValue = "unencrypted"),

        MomoCheck("su_file", "文件与目录", "检测到 su 文件", ProbeKind.FILE_EXISTS, "/system/bin/su"),
        MomoCheck("su_file_xbin", "文件与目录", "检测到 su 文件", ProbeKind.FILE_EXISTS, "/system/xbin/su"),
        MomoCheck("su_file_sbin", "文件与目录", "检测到 su 文件", ProbeKind.FILE_EXISTS, "/sbin/su"),
        MomoCheck("su_file_local", "文件与目录", "检测到 su 文件", ProbeKind.FILE_EXISTS, "/data/local/su"),
        MomoCheck("su_file_locbin", "文件与目录", "检测到 su 文件", ProbeKind.FILE_EXISTS, "/data/local/bin/su"),
        MomoCheck("su_file_locxbin", "文件与目录", "检测到 su 文件", ProbeKind.FILE_EXISTS, "/data/local/xbin/su"),
        MomoCheck("magisk_bin", "文件与目录", "检测到 magisk 二进制", ProbeKind.FILE_EXISTS, "/data/adb/magisk/magisk"),
        MomoCheck("magisk_dir", "文件与目录", "发现 Magisk 目录 (/data/adb/magisk)", ProbeKind.FILE_EXISTS, "/data/adb/magisk"),
        MomoCheck("magisk_db", "文件与目录", "发现 Magisk 数据库", ProbeKind.FILE_EXISTS, "/data/adb/magisk.db"),
        MomoCheck("magisk_img", "文件与目录", "发现 Magisk 镜像", ProbeKind.FILE_EXISTS, "/data/adb/magisk.img"),
        MomoCheck("magisk_log", "文件与目录", "发现 Magisk 日志", ProbeKind.FILE_EXISTS, "/cache/magisk.log"),
        MomoCheck("modules", "文件与目录", "发现 modules 目录 (Magisk/KSU/APatch 通用)", ProbeKind.FILE_EXISTS, "/data/adb/modules"),
        MomoCheck("modules_update", "文件与目录", "发现 modules_update 目录", ProbeKind.FILE_EXISTS, "/data/adb/modules_update"),
        MomoCheck("post_fs_data", "文件与目录", "发现 Magisk 脚本目录 (post-fs-data.d)", ProbeKind.FILE_EXISTS, "/data/adb/post-fs-data.d"),
        MomoCheck("service_d", "文件与目录", "发现 Magisk 脚本目录 (service.d)", ProbeKind.FILE_EXISTS, "/data/adb/service.d"),
        MomoCheck("ksu_dir", "文件与目录", "发现 KernelSU (/data/adb/ksu)", ProbeKind.FILE_EXISTS, "/data/adb/ksu"),
        MomoCheck("ksud", "文件与目录", "发现 KernelSU 守护进程 (ksud)", ProbeKind.FILE_EXISTS, "/data/adb/ksu/bin/ksud"),
        MomoCheck("apatch_dir", "文件与目录", "发现 APatch (/data/adb/ap)", ProbeKind.FILE_EXISTS, "/data/adb/ap"),
        MomoCheck("apd", "文件与目录", "发现 APatch 守护进程 (apd)", ProbeKind.FILE_EXISTS, "/data/adb/ap/bin/apd"),
        MomoCheck("riru_dir", "文件与目录", "发现 Riru (/data/misc/riru)", ProbeKind.FILE_EXISTS, "/data/misc/riru"),
        MomoCheck("xposed_jar", "文件与目录", "发现 Xposed 文件", ProbeKind.FILE_EXISTS, "/system/framework/XposedBridge.jar"),
        MomoCheck("tmp_magisk", "文件与目录", "发现 Magisk tmpfs", ProbeKind.FILE_EXISTS, "/sbin/.magisk"),

        MomoCheck("su_cmd", "Root 命令", "检测到 su 命令可执行", ProbeKind.CMD_EXISTS, "su"),
        MomoCheck("which_su", "Root 命令", "which 可定位 su", ProbeKind.CMD_EXISTS, "which su"),
        MomoCheck("magisk_cmd", "Root 命令", "检测到 magisk 二进制", ProbeKind.CMD_EXISTS, "magisk"),
        MomoCheck("ksud_cmd", "Root 命令", "发现 KernelSU bin", ProbeKind.CMD_EXISTS, "ksud"),
        MomoCheck("apd_cmd", "Root 命令", "发现 APatch bin", ProbeKind.CMD_EXISTS, "apd"),
        MomoCheck("magisktmp_env", "Root 命令", "发现 MAGISKTMP 环境变量", ProbeKind.ENV_EXISTS, "MAGISKTMP"),

        MomoCheck("shamiko", "模块与框架", "发现 Shamiko 模块", ProbeKind.FILE_EXISTS, "/data/adb/modules/shamiko"),
        MomoCheck("zygisk_mod", "模块与框架", "发现 Zygisk 相关模块", ProbeKind.FILE_EXISTS, "/data/adb/modules/zygisk_lsposed"),
        MomoCheck("lsposed_mod", "模块与框架", "发现 LSPosed 模块", ProbeKind.FILE_EXISTS, "/data/adb/modules/riru_lsposed"),
        MomoCheck("riru_mod", "模块与框架", "发现 Riru 模块", ProbeKind.FILE_EXISTS, "/data/adb/modules/riru-core"),
        MomoCheck("ksu_mod", "模块与框架", "发现 KernelSU 模块", ProbeKind.FILE_EXISTS, "/data/adb/ksu/modules"),

        MomoCheck("maps_zygisk", "注入检测", "maps 中出现 Zygisk", ProbeKind.MAPS_CONTAINS, "zygisk"),
        MomoCheck("maps_shamiko", "注入检测", "maps 中出现 Shamiko", ProbeKind.MAPS_CONTAINS, "shamiko"),
        MomoCheck("maps_lspd", "注入检测", "maps 中出现 LSPosed (lspd)", ProbeKind.MAPS_CONTAINS, "lspd"),
        MomoCheck("maps_xposed", "注入检测", "maps 中出现 Xposed", ProbeKind.MAPS_CONTAINS, "xposed"),
        MomoCheck("maps_riru", "注入检测", "maps 中出现 Riru", ProbeKind.MAPS_CONTAINS, "riru"),
        MomoCheck("maps_frida", "注入检测", "maps 中出现 Frida", ProbeKind.MAPS_CONTAINS, "frida"),
        MomoCheck("maps_gadget", "注入检测", "maps 中出现 Frida Gadget", ProbeKind.MAPS_CONTAINS, "gadget"),
        MomoCheck("maps_substrate", "注入检测", "maps 中出现 Substrate", ProbeKind.MAPS_CONTAINS, "substrate"),
        MomoCheck("maps_edxposed", "注入检测", "maps 中出现 EdXposed", ProbeKind.MAPS_CONTAINS, "edxposed"),
        MomoCheck("cls_xposed", "注入检测", "运行时可加载类", ProbeKind.CLASS_EXISTS, "de.robv.android.xposed.XposedBridge"),
        MomoCheck("cls_frida", "注入检测", "运行时可加载类", ProbeKind.CLASS_EXISTS, "re.frida.server"),
    )

    fun titleWithDetail(check: MomoCheck, found: Boolean): String =
        if (found && check.title.contains("(")) check.title
        else if (found) "${check.title} (${check.target})"
        else check.title

    fun summary(foundCount: Int): String =
        if (foundCount == 0) CLEAN else RISK_PREFIX + foundCount + RISK_SUFFIX

    fun byCategory(checks: List<MomoCheck> = CHECKS): Map<String, List<MomoCheck>> =
        CATEGORIES.associateWith { cat -> checks.filter { it.category == cat } }
}
