package com.dafeiyu.toolsapp.feature.media.avatar

/** 头像获取（pr6/oa2 QQ，r00/wb3 抖音）：URL 构造与页面解析。 */
object MediaAvatarKit {
    const val QQ_TITLE = "QQ头像获取"
    const val QQ_HINT = "输入 QQ 号"
    const val QQ_FETCH = "获取头像"
    const val QQ_INVALID = "请输入正确的 QQ 号"
    const val DOUYIN_TITLE = "抖音头像获取"
    const val DOUYIN_HINT = "粘贴抖音分享链接或主页链接"
    const val DOUYIN_FETCH = "获取头像"
    const val DOUYIN_FAIL = "头像获取失败"
    const val SAVE = "保存头像"
    const val SAVE_PERMISSION = "保存头像需要存储权限，用于将图片保存到 Download/大肥鱼 文件夹。"

    fun qqUrl(uin: String, spec: Int = 640): String =
        "http://q.qlogo.cn/headimg_dl?dst_uin=$uin&spec=$spec&img_type=jpg"

    fun validQq(uin: String): Boolean = uin.matches(Regex("\\d{5,12}"))

    private val AVATAR_PATH = Regex("""(https?://[^"'\s\\]+?)/aweme-avatar/""")
    private val ANY_AVATAR = Regex("""https?://[^"'\s\\]+aweme-avatar[^"'\s\\]*""")

    /** r00：命中 aweme-avatar 后替换为 /aweme/1080x1080/aweme-avatar/ 高清路径。 */
    fun findDouyinAvatar(html: String): String? {
        AVATAR_PATH.find(html)?.let { m ->
            return m.groupValues[1] + "/aweme/1080x1080/aweme-avatar/"
        }
        val raw = ANY_AVATAR.find(html)?.value ?: return null
        return raw.substringBefore('?')
    }

    fun avatarFileName(name: String): String = "${name}_头像.jpg"
}
