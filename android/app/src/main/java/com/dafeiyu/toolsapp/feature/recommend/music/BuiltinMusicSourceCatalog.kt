package com.dafeiyu.toolsapp.feature.recommend.music

/**
 * 华缘社音乐聚合「内置音源脚本」目录。
 *
 * 直链来源（均用 fastly.jsdelivr.net 国内镜像，与项目既有 GitHub 直链约定一致）：
 *  - 洛雪音源：github.com/pdone/lx-music-source（洛雪 Music 音源仓库，每个 latest.js 一个音源）
 *  - MusicFree 插件：github.com/hebijunge/musicfree-plugins（MusicFree 插件声库）
 *
 * 洛雪脚本走「自动模式兜底解析」；MusicFree 插件是独立音源（自带 search + getMediaSource）。
 * 二者均通过「一键导入」下载脚本、校验后写入本地存储，用户无需手动翻仓库。
 */
data class BuiltinLxSource(val name: String, val url: String)

data class BuiltinMfPlugin(val name: String, val url: String)

object BuiltinMusicSourceCatalog {

    // 洛雪音源脚本（已逐条验证为 globalThis.lx 事件式，可在 LxRuntime 里声明音源）
    val lxSources = listOf(
        BuiltinLxSource("聚合", "https://fastly.jsdelivr.net/gh/pdone/lx-music-source@main/juhe/latest.js"),
        BuiltinLxSource("长青", "https://fastly.jsdelivr.net/gh/pdone/lx-music-source@main/changqing/latest.js"),
        BuiltinLxSource("Fish", "https://fastly.jsdelivr.net/gh/pdone/lx-music-source@main/fish/latest.js"),
        BuiltinLxSource("非常刀", "https://fastly.jsdelivr.net/gh/pdone/lx-music-source@main/feichangdao/latest.js"),
        BuiltinLxSource("Helloworld", "https://fastly.jsdelivr.net/gh/pdone/lx-music-source@main/helloworld/latest.js"),
        BuiltinLxSource("幻音", "https://fastly.jsdelivr.net/gh/pdone/lx-music-source@main/huanyin/latest.js"),
        BuiltinLxSource("Huibq", "https://fastly.jsdelivr.net/gh/pdone/lx-music-source@main/huibq/latest.js"),
    )

    // MusicFree 插件（commonjs module.exports，自带 search + getMediaSource，主流音乐平台）
    val mfPlugins = listOf(
        BuiltinMfPlugin("网易云音乐", "https://fastly.jsdelivr.net/gh/hebijunge/musicfree-plugins@master/plugins/netease-source.plugin.js"),
        BuiltinMfPlugin("QQ音乐", "https://fastly.jsdelivr.net/gh/hebijunge/musicfree-plugins@master/plugins/qq-source.plugin.js"),
        BuiltinMfPlugin("酷我音乐", "https://fastly.jsdelivr.net/gh/hebijunge/musicfree-plugins@master/plugins/kuwo-source.plugin.js"),
        BuiltinMfPlugin("酷狗音乐", "https://fastly.jsdelivr.net/gh/hebijunge/musicfree-plugins@master/plugins/kugou-source.plugin.js"),
        BuiltinMfPlugin("咪咕音乐", "https://fastly.jsdelivr.net/gh/hebijunge/musicfree-plugins@master/plugins/migu-source.plugin.js"),
        BuiltinMfPlugin("汽水音乐", "https://fastly.jsdelivr.net/gh/hebijunge/musicfree-plugins@master/plugins/qishui-source.plugin.js"),
        BuiltinMfPlugin("聚合", "https://fastly.jsdelivr.net/gh/hebijunge/musicfree-plugins@master/plugins/agg-source.plugin.js"),
    )
}
