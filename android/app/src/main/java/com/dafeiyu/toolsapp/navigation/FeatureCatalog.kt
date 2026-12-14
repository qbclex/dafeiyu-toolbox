package com.dafeiyu.toolsapp.navigation

/**
 *
 *   FeatureEntry(category, title, description, group, route, icon, flags) 构造，
 * 六个实参中的 title / description / group / route 均为字符串常量，R8 未改写。
 *
 */
data class FeatureEntry(
    val route: String,
    val title: String,
    val description: String,
    val group: String,
    val flags: Int,
)


object FeatureCatalog {

    /** 分类顺序与样本一致（FeatureCatalog 里分组的声明顺序）。 */
    val groups: List<String> = listOf(
        "推荐",
        "玩机",
        "解析",
        "时讯",
        "游戏",
        "查询百科",
        "学习",
        "资讯文娱",
        "文本与编码",
        "文案灵感",
        "图片处理",
        "绘画拼贴",
        "颜色设计",
        "文件与阅读",
        "影音媒体",
        "设备工具",
        "设备测评",
        "生成工具",
        "日常生活",
        "时间日历",
        "计算换算",
        "测量感应",
        "小游戏",
        "壁纸",
        "关于",
    )

    val entries: List<FeatureEntry> = listOf(
        // ===== 推荐（7 项） =====
        FeatureEntry("Media", "影视", "海量影视资源观看", "推荐", 64),
        FeatureEntry("MusicHub", "音乐", "热歌榜单 · 整首播放 · 三档音质", "推荐", 64),
        FeatureEntry("CnuVision", "CNU视觉联盟", "全球视觉艺术精选", "推荐", 64),
        FeatureEntry("Fitness", "健身", "健身动作要领介绍", "推荐", 64),
        FeatureEntry("Cookbook", "菜谱", "日周月热门菜谱排行", "推荐", 64),
        FeatureEntry("Hachimi", "哈基米音乐", "哈基米音乐平台精选", "推荐", 64),
        FeatureEntry("Radio", "广播", "全球电台本地目录收听", "推荐", 64),
        // ===== 玩机（1 项，只保留开原商店） =====
        FeatureEntry("GithubStore", "Github开源商店", "最新发布 · 热门 · 最受欢迎开源应用", "玩机", 64),
        // ===== 解析（12 项） =====
        FeatureEntry("BiliParse", "bilibili解析", "解析B站视频获取音视频流", "解析", 64),
        FeatureEntry("Parse1", "解析1", "可解析多平台视频图集", "解析", 64),
        FeatureEntry("Parse2", "解析2", "可解析x作品视频", "解析", 64),
        FeatureEntry("Parse3", "解析3", "解析视频平台链接解析", "解析", 64),
        FeatureEntry("DouyinParse", "解析4", "可解析抖音视频/图集/实况", "解析", 64),
        FeatureEntry("Parse5", "解析5", "可解析微博视频/图集（接口开放仅需）带下载", "解析", 64),
        FeatureEntry("Parse6Spapi", "解析6", "SPAPI接口解析多平台视频", "解析", 64),
        FeatureEntry("Parse7", "解析7", "抖音/快手/B站综合解析（带合集）", "解析", 64),
        FeatureEntry("Parse8", "解析8", "解析视频/图集直链下载", "解析", 64),
        FeatureEntry("Parse9", "解析9", "可解析快手/小红书/B站视频图集实况", "解析", 64),
        FeatureEntry("Parse10", "解析10", "可解析多平台视频图集实况", "解析", 64),
        FeatureEntry("Parse11", "解析11", "小渡聚合解析 · 视频/图集/实况", "解析", 64),
        // ===== 时讯（8 项） =====
        FeatureEntry("HotList", "聚合热榜", "多平台实时热搜", "时讯", 64),
        FeatureEntry("Cctv", "央视新闻", "央视新闻实时热点", "时讯", 64),
        FeatureEntry("AnimeHub", "AnimeHub", "番剧动漫数据库", "时讯", 64),
        FeatureEntry("DailyEnglish", "每日英语", "每日精美英语词汇学习", "时讯", 64),
        FeatureEntry("Junpin", "战甲网", "战术装备评测与军品资讯", "时讯", 64),
        FeatureEntry("TianyuanZhiyi", "天元之奕", "王者荣耀巅峰千强大数据", "时讯", 64),
        FeatureEntry("AiHotNews", "AI热点新闻", "收录各大平台最新 AI 时讯", "时讯", 64),
        FeatureEntry("AiLatestNews", "AI最新时讯", "各平台 AI 最新时讯", "时讯", 64),
        // ===== 游戏（6 项） =====
        FeatureEntry("RetroGame", "怀旧游戏", "FC/街机/GBA经典游戏", "游戏", 64),
        FeatureEntry("Switch520", "Switch520", "Switch/PC/修改器游戏资源", "游戏", 64),
        FeatureEntry("EpicFreeGames", "Epic喜加一", "Epic每周免费游戏领取", "游戏", 64),
        FeatureEntry("Cs2", "CS2道具助手", "CS2烟雾闪光道具教学", "游戏", 64),
        FeatureEntry("FlingTrainer", "风灵月影", "FLiNG游戏修改器列表", "游戏", 64),
        FeatureEntry("G123", "G123", "来自在线免费免登陆游玩", "游戏", 64),
        // ===== 查询百科（9 项） =====
        FeatureEntry("EarthquakeCatalog", "地震数据", "近一个月3级以上地震", "查询百科", 64),
        FeatureEntry("GarbageClassification", "垃圾分类查询", "垃圾分类查询", "查询百科", 64),
        FeatureEntry("PeriodicTable", "元素周期表", "118元素 · 属性热力图 · 离线查询", "查询百科", 64),
        FeatureEntry("AppleSerial", "苹果序列号", "苹果设备序列号查询", "查询百科", 64),
        FeatureEntry("BloodType", "血型遗传查询", "血型遗传查询", "查询百科", 64),
        FeatureEntry("GoldPrice", "黄金价格", "实时黄金价格", "查询百科", 64),
        FeatureEntry("TiboResets", "Tibo今天重置了吗", "Codex 重置追踪 · 挑战与历史", "查询百科", 64),
        FeatureEntry("HistoryToday", "历史上的今天", "历史上的今天大事件", "查询百科", 64),
        FeatureEntry("AiModelRanking", "AI模型排行榜", "多维能力榜·评分与参考价格", "查询百科", 64),
        // ===== 学习（7 项，与鱼儿工具箱 v101 一一对应） =====
        FeatureEntry("FocusStudy", "专注时刻", "正计时 / 番茄倒计时 · 近 7 天专注", "学习", 64),
        FeatureEntry("HomeworkTodo", "作业待办", "点圆圈完成，长按删除 · 本机保存", "学习", 64),
        FeatureEntry("FormulaLookup", "公式速查", "高等数学常用公式 · 26 条 · 内置无需联网", "学习", 64),
        FeatureEntry("WordBook", "单词", "12 本词库离线背词 · 生词本与掌握进度", "学习", 64),
        FeatureEntry("ZzuPocket", "ZZUPocket 完整版", "郑大助手 0.38.0 · 内置安装包", "学习", 64),
        FeatureEntry("StudyResources", "学习资源", "20 个免登录课程 / 文献 / 工具入口", "学习", 64),
        FeatureEntry("RunShot", "RUNSHOT 跑步截图", "跑步截图生成站点", "学习", 64),
        // ===== 资讯文娱（10 项） =====
        FeatureEntry("DailyBrief", "每日早报", "今日热点新闻速览", "资讯文娱", 64),
        FeatureEntry("DailyNews", "每日早报图", "每天 60 秒读懂世界", "资讯文娱", 96),
        FeatureEntry("DeltaDailyPassword", "三角洲每日密码", "三角洲行动每日密码房", "资讯文娱", 64),
        FeatureEntry("BoxOffice", "实时票房", "实时票房数据查询", "资讯文娱", 64),
        FeatureEntry("BilibiliAnimeRank", "动漫榜单", "B站动漫排行榜", "资讯文娱", 64),
        FeatureEntry("AnimeRanking", "番剧排行", "番剧周榜/月榜/总榜，按首播年份筛选", "资讯文娱", 64),
        FeatureEntry("AnimeUpdates", "番剧最近更新", "最近更新番剧 · 封面集数 · 自动加载下一页", "资讯文娱", 64),
        FeatureEntry("Novel", "小说阅读", "热门推荐 · 多源搜索 · 阅读器", "资讯文娱", 64),
        FeatureEntry("RickAndMorty", "瑞克与莫蒂", "随机名场面", "资讯文娱", 64),
        FeatureEntry("ComicHome", "漫画之家", "漫画推荐 · 资讯 · 轻小说", "资讯文娱", 64),
        // ===== 文本与编码（13 项） =====
        FeatureEntry("ChinesePinyin", "汉字转拼音", "汉字转拼音转换", "文本与编码", 64),
        FeatureEntry("TextReview", "文案审查", "文本内容审查工具", "文本与编码", 64),
        FeatureEntry("NumberScript", "数字转上下标", "数字转 Unicode 上标 / 下标", "文本与编码", 64),
        FeatureEntry("FontWeightTest", "字重测试", "字体字重测试工具", "文本与编码", 64),
        FeatureEntry("Danmaku", "滚动弹幕", "自定义参数全屏滚动弹幕", "文本与编码", 64),
        FeatureEntry("Kaomoji", "颜文字", "颜文字表情集合", "文本与编码", 64),
        FeatureEntry("JsonEditor", "JSON工具", "可视化 JSON 编辑器 (MD3E)", "文本与编码", 64),
        FeatureEntry("EncodeDecode", "编解码", "多种编码解码工具", "文本与编码", 64),
        FeatureEntry("RadixConvert", "进制转换", "二进制、八进制、十进制与十六进制互转", "文本与编码", 64),
        FeatureEntry("Aes", "AES加解密", "AES加密解密工具", "文本与编码", 64),
        FeatureEntry("MorseCode", "摩斯电码", "摩斯电码编解码", "文本与编码", 64),
        FeatureEntry("PasswordGenerator", "随机密码", "随机密码生成器", "文本与编码", 64),
        FeatureEntry("WebsitePing", "网站测速", "检测网站连通性与延迟", "文本与编码", 64),
        // ===== 文案灵感（17 项） =====
        FeatureEntry("WenAn", "流光笺", "文案图文浏览", "文案灵感", 64),
        FeatureEntry("StoryDice", "故事骰子", "人物地点目标 · 锁定重抽 · 创作提示卡", "文案灵感", 64),
        FeatureEntry("MemeGenerator", "梗名生成器", "随机梗名生成", "文案灵感", 64),
        FeatureEntry("SuijiRenshe", "随机人设", "随机人设生成", "文案灵感", 64),
        FeatureEntry("Superpower", "随机超能力", "随机超能力生成", "文案灵感", 64),
        FeatureEntry("Poetry", "诗词一言", "随机诗词生成", "文案灵感", 64),
        FeatureEntry("Hitokoto", "随机一言", "随机一言生成", "文案灵感", 64),
        FeatureEntry("Caihongpi", "随机彩虹屁", "随机彩虹屁生成", "文案灵感", 64),
        FeatureEntry("Tiangou", "舔狗日记", "舔狗日记生成", "文案灵感", 0),
        FeatureEntry("Dujitang", "毒鸡汤", "毒鸡汤生成", "文案灵感", 0),
        FeatureEntry("Xiaohua", "笑话语录", "笑话语录生成", "文案灵感", 64),
        FeatureEntry("Zhanan", "渣男语录", "渣男语录生成", "文案灵感", 64),
        FeatureEntry("Shijing", "随机诗经", "随机诗经", "文案灵感", 64),
        FeatureEntry("Yuanshen", "原神语录", "原神语录", "文案灵感", 64),
        FeatureEntry("Wenrou", "温柔文案", "温柔文案", "文案灵感", 64),
        FeatureEntry("Saying", "随机名言", "随机名言生成", "文案灵感", 64),
        FeatureEntry("ChineseGibberish", "中文胡言乱语", "中文胡言乱语", "文案灵感", 64),
        // ===== 图片处理（12 项） =====
        FeatureEntry("ImageCompress", "图片压缩", "按质量/目标KB/预设尺寸智能压缩与原图对比", "图片处理", 64),
        FeatureEntry("Watermark", "图片水印", "文本/图片/时间印章/LSB数字隐写盲水印", "图片处理", 64),
        FeatureEntry("GridCut", "网格切图", "多规格网格切图 · MD3E多边形形状蒙版裁切", "图片处理", 64),
        FeatureEntry("ImageScramble", "混淆图", "希尔伯特曲线像素混淆", "图片处理", 64),
        FeatureEntry("GaussianBlur", "高斯模糊", "图片高斯模糊处理", "图片处理", 64),
        FeatureEntry("FilterStudio", "滤镜调色", "胶片预设 · 曝光/对比度/饱和度/色温/暗角调节", "图片处理", 64),
        FeatureEntry("CurvesTool", "曲线调色", "RGB与独立通道五点触控曲线 · S曲线与胶片预设", "图片处理", 64),
        FeatureEntry("ImageCompare", "图片对比", "Before/After滑块分割 · 叠透对比 · PSNR与差异热力图", "图片处理", 64),
        FeatureEntry("ImageHistogram", "图像直方图", "相机级5通道波形 · 溢出斑马纹预警 · 主色卡", "图片处理", 64),
        FeatureEntry("ImageMetadata", "图片元数据", "读取 EXIF · 无损编辑 · 导出", "图片处理", 64),
        FeatureEntry("ExifTool", "EXIF工具", "查看拍摄信息 · 编辑JPEG作者版权 · 无元数据副本", "图片处理", 64),
        FeatureEntry("PixelSvgTool", "像素转SVG", "图片转像素马赛克SVG · 分屏对比与源码复制", "图片处理", 64),
        // ===== 绘画拼贴（6 项） =====
        FeatureEntry("DrawingBoard", "画板", "画笔/马克笔/橡皮/几何 · 对称绘画 · 撤销导出", "绘画拼贴", 64),
        FeatureEntry("FreeCollageTool", "自由拼贴", "多图图层 · 拖动缩放旋转 · 4款版式预设", "绘画拼贴", 64),
        FeatureEntry("PolaroidCollage", "拍立得故事页", "照片纸框 · 注释文字 · 自由拼贴", "绘画拼贴", 64),
        FeatureEntry("ImageStitch", "长图拼接", "纵向长图 · 横向并排拼图 · 间距圆角与背景", "绘画拼贴", 64),
        FeatureEntry("ScreenshotFrame", "带壳截图", "渐变画报底 · 模糊原图底 · 弥散阴影 · 多画布比例", "绘画拼贴", 64),
        FeatureEntry("StickerTop", "后盖贴纸集", "笔记本后盖贴纸成品展示", "绘画拼贴", 64),
        // ===== 颜色设计（9 项） =====
        FeatureEntry("ImageColorPicker", "图片取色", "图片颜色提取", "颜色设计", 64),
        FeatureEntry("ReferenceColor", "参考色", "颜色参考工具", "颜色设计", 64),
        FeatureEntry("Md3ColorReference", "MD3参考色", "MD3E 主题色调色板 · tone 0-100", "颜色设计", 0),
        FeatureEntry("GradientReference", "渐变色参考", "渐变色配色参考", "颜色设计", 64),
        FeatureEntry("PaletteCard", "色卡参考", "色卡配色参考", "颜色设计", 64),
        FeatureEntry("ColorPalette", "配色参考", "经典配色方案参考", "颜色设计", 64),
        FeatureEntry("ImageThemeColor", "图片主题色", "提取图片主题色", "颜色设计", 64),
        FeatureEntry("ColorPickerTool", "调色板", "HSL色轮颜色取色工具", "颜色设计", 64),
        FeatureEntry("ColorCodeConvert", "颜色码转换", "HEX / RGB / CMYK / HSV 互转", "颜色设计", 64),
        // ===== 文件与阅读（9 项） =====
        FeatureEntry("PdfList", "PDF阅读器", "本地导入 · 缩放拖动 · 系统打开", "文件与阅读", 64),
        FeatureEntry("PdfTools", "PDF图片互转", "多图合成PDF · PDF提取图片与合并无缝长图", "文件与阅读", 64),
        FeatureEntry("ImageFormatConvert", "格式与ICO", "PNG/JPG/WebP有损无损 · 多帧复合 .ico · Base64", "文件与阅读", 64),
        FeatureEntry("ChecksumTool", "文件哈希校验", "流式计算CRC32/MD5/SHA1/SHA256/SHA512与官方比对", "文件与阅读", 64),
        FeatureEntry("ImageCipherTool", "图片加密", "AES-256-GCM · 密码加密与验证恢复 · TWLTENC1 独立格式", "文件与阅读", 64),
        FeatureEntry("NoteList", "Mark笔记", "Markdown 笔记编辑与预览", "文件与阅读", 64),
        FeatureEntry("TextEditor", "文本编辑器", "富文本编辑工具", "文件与阅读", 64),
        FeatureEntry("BookSearch", "搜书", "搜索书籍 · 详情与 TXT 下载", "文件与阅读", 64),
        FeatureEntry("RssHome", "RSS阅读", "订阅源 · 自动更新 · 文章阅读", "文件与阅读", 64),
        // ===== 影音媒体（13 项） =====
        FeatureEntry("MediaTools", "多媒体工具", "音视频处理工具", "影音媒体", 64),
        FeatureEntry("VoiceGenerator", "配音生成器", "AI配音 · 曼波语音合成与试听下载", "影音媒体", 64),
        FeatureEntry("RetroSfx", "复古游戏音效", "本地波形合成 · 试听 · WAV导出", "影音媒体", 64),
        FeatureEntry("AudioCoverExtractor", "音频封面", "提取MP3/FLAC/M4A内嵌高清专辑封面与ID3档案", "影音媒体", 64),
        FeatureEntry("DrumPad", "打击垫", "8×8 · 发光扩散 · 震动 · 合成发声", "影音媒体", 64),
        FeatureEntry("Metronome", "节拍器", "摆针 · 发声 · 震动 · 可调 BPM", "影音媒体", 64),
        FeatureEntry("WallpaperHome", "提取桌面壁纸", "提取当前桌面壁纸图片", "影音媒体", 64),
        FeatureEntry("WallpaperLock", "提取锁屏壁纸", "提取当前锁屏壁纸图片", "影音媒体", 64),
        FeatureEntry("BingWallpaper", "必应壁纸", "每日必应壁纸", "影音媒体", 64),
        FeatureEntry("QqAvatar", "QQ头像获取", "获取QQ头像", "影音媒体", 64),
        FeatureEntry("DouyinAvatar", "抖音头像获取", "获取抖音主页头像", "影音媒体", 64),
        FeatureEntry("WechatAlbum", "公众号图集解析", "微信公众号图集解析", "影音媒体", 64),
        FeatureEntry("ImageHost", "图床", "第三方聚合图床 · 多CDN · 多格式", "影音媒体", 64),
        // ===== 设备工具（4 项） =====
        FeatureEntry("SystemMonitor", "系统监视器", "CPU/内存/电池实时监控", "设备工具", 64),
        FeatureEntry("ScreenInfo", "屏幕信息", "屏幕详细信息", "设备工具", 64),
        FeatureEntry("DeviceInfo", "设备信息", "设备硬件信息", "设备工具", 0),
        FeatureEntry("Momo", "MOMO", "仿MOMO环境检测", "设备工具", 0),
        // ===== 设备测评（2 项） =====
        FeatureEntry("SocpkCpu", "CPU性能排行", "SOCPK CPU评分", "设备测评", 64),
        FeatureEntry("SocpkCpuEfficiency", "CPU能效排行", "SOCPK CPU能效评分", "设备测评", 64),
        // ===== 生成工具（19 项） =====
        FeatureEntry("GithubAvatar", "Github头像生成", "Identicon与原创小怪兽 · 离线PNG/SVG导出", "生成工具", 64),
        FeatureEntry("StickerWorkshop", "原创贴纸", "文字与自带图片 · 描边 · 透明PNG", "生成工具", 64),
        FeatureEntry("PixelPlanet", "像素星球", "种子星球 · 环带星空 · 壁纸导出", "生成工具", 64),
        FeatureEntry("IsometricIsland", "等距像素小岛", "随机地形 · 树木小屋 · 小岛画作", "生成工具", 64),
        FeatureEntry("ProceduralPlant", "程序植物", "规则生长 · 分叉调节 · 幻想植物", "生成工具", 64),
        FeatureEntry("Spirograph", "万花尺", "回旋曲线 · 齿轮参数 · 图案导出", "生成工具", 64),
        FeatureEntry("Stereogram", "隐藏立体图", "随机点立体图 · 简单深度模板", "生成工具", 64),
        FeatureEntry("GradientTool", "弥散渐变", "线性/径向/扫角/四色网格 · 6款大师弥散配色", "生成工具", 64),
        FeatureEntry("TextureTool", "噪声纹理", "纯Kotlin分形云雾 · 大理石/木纹/棋盘/条纹", "生成工具", 64),
        FeatureEntry("SolidColor", "纯色图制作", "纯色图片生成", "生成工具", 64),
        FeatureEntry("CodePreviewCard", "代码画报", "Mac窗口头 · 多色语法高亮 · 6套极客主题导出", "生成工具", 64),
        FeatureEntry("AsciiArt", "字符画生成", "标准/高密/方块/盲文字符画 · 终端海报导出", "生成工具", 64),
        FeatureEntry("WordCloud", "文字云", "词语权重 · 轮廓排版 · 海报生成", "生成工具", 64),
        FeatureEntry("MazeGenerator", "迷宫图纸", "种子迷宫 · 答案路径 · 图片导出", "生成工具", 64),
        FeatureEntry("PaperBox", "纸盒展开图", "自定义尺寸 · 折线粘贴边 · 打印图纸", "生成工具", 64),
        FeatureEntry("WordSearch", "藏词游戏", "自定义词表 · 藏词方阵 · 答案图", "生成工具", 64),
        FeatureEntry("FunReceipt", "趣味小票", "快乐账单 · 自定义条目 · 非真实凭证", "生成工具", 64),
        FeatureEntry("BeadPattern", "拼豆图纸", "图片转拼豆色号点阵 · 用量清单", "生成工具", 64),
        FeatureEntry("QrCode", "二维码工具", "二维码生成识别", "生成工具", 64),
        // ===== 日常生活（11 项） =====
        FeatureEntry("Weather", "天气", "实时定位与多日预报", "日常生活", 64),
        FeatureEntry("NmcWeather", "中央气象台", "天气实况图·卫星云图/雷达图", "日常生活", 64),
        FeatureEntry("WhatToEat", "今天吃什么", "随机推荐美食", "日常生活", 64),
        FeatureEntry("RandomWheel", "随机转盘", "自定义选项与权重抽奖", "日常生活", 64),
        FeatureEntry("Scoreboard", "计分牌", "多队伍实时计分与历史记录", "日常生活", 64),
        FeatureEntry("Kinship", "亲戚称谓", "按关系链算称呼 · 反查称谓", "日常生活", 64),
        FeatureEntry("ShenghuoChangshi", "生活常识", "生活常识", "日常生活", 64),
        FeatureEntry("Mbti", "MBTI测试", "28/60/93题 · 离线人格偏好与16型解读", "日常生活", 64),
        FeatureEntry("Bmi", "BMI指数", "BMI身体质量指数", "日常生活", 64),
        FeatureEntry("ReactionTest", "反应力测试", "测试你的反应速度", "日常生活", 64),
        FeatureEntry("Focus", "专注力训练", "记住红球 · 追踪位置 · 考验专注", "日常生活", 64),
        // ===== 时间日历（7 项） =====
        FeatureEntry("Calendar", "万年历", "农历黄历/节气假日/宜忌方位", "时间日历", 64),
        FeatureEntry("WorldTime", "世界时间", "全球城市当前时间与时差", "时间日历", 64),
        FeatureEntry("TimeScreen", "时间屏幕", "10 种时钟模板 · 世界时钟 · 防烧屏", "时间日历", 64),
        FeatureEntry("Stopwatch", "秒表", "秒表计时器", "时间日历", 64),
        FeatureEntry("GanZhi", "天干地支", "四柱八字/纳音十神/大运详解", "时间日历", 64),
        FeatureEntry("ZiWei", "紫微斗数", "专业十二宫排盘/三方四正/四化大限", "时间日历", 64),
        FeatureEntry("Horoscope", "星座运势", "十二星座运势", "时间日历", 64),
        // ===== 计算换算（8 项） =====
        FeatureEntry("BasicCalculator", "计算器", "四则运算 · 幂 · 开方 · 阶乘", "计算换算", 0),
        FeatureEntry("Calculator", "科学计算器", "科学计算 · 图像 · 求解 · 矩阵", "计算换算", 64),
        FeatureEntry("FinanceCalculator", "金融计算", "贷款 · 复利 · 定投 · 年化", "计算换算", 64),
        FeatureEntry("CurrencyConvert", "汇率转换", "实时货币汇率换算", "计算换算", 64),
        FeatureEntry("LengthConvert", "长度换算", "计算器式长度单位换算", "计算换算", 64),
        FeatureEntry("WeightConvert", "重量换算", "计算器式重量单位换算", "计算换算", 64),
        FeatureEntry("VolumeConvert", "体积换算", "计算器式体积单位换算", "计算换算", 64),
        FeatureEntry("RandomNumber", "随机数生成", "随机数生成器", "计算换算", 64),
        // ===== 测量感应（6 项） =====
        FeatureEntry("Compass", "指南针", "指南针工具", "测量感应", 64),
        FeatureEntry("SlopeGauge", "坡度仪", "手机倾斜角度测量", "测量感应", 64),
        FeatureEntry("Ruler", "屏幕尺子", "屏幕尺寸测量", "测量感应", 0),
        FeatureEntry("Decibel", "分贝仪", "环境噪音测量", "测量感应", 0),
        FeatureEntry("MetalDetector", "金属探测器", "磁力计金属探测", "测量感应", 0),
        FeatureEntry("Vibrator", "震动器", "无尽 / 定时 / 频率 / 节奏震动", "测量感应", 0),
        // ===== 小游戏（7 项） =====
        FeatureEntry("Game2048", "2048", "2048数字游戏", "小游戏", 64),
        FeatureEntry("FourInRow", "四子棋", "四子一线 · 三档人机 · 同屏双人", "小游戏", 64),
        FeatureEntry("OneStroke", "一笔画", "120关 · 单向与双线 · 离线解谜", "小游戏", 64),
        FeatureEntry("JumpGame", "跳一跳", "长按蓄力跳跃 · 历史得分", "小游戏", 64),
        FeatureEntry("Dogfight", "最后空战", "一命射击 · 拖动战机 · 历史得分", "小游戏", 64),
        FeatureEntry("Minesweeper", "扫雷", "经典扫雷 · 三档难度 · 最佳用时", "小游戏", 64),
        FeatureEntry("Snake", "贪吃蛇", "经典 · 无界 · 迷宫 · 竞速 · 对战", "小游戏", 64),
        // ===== 壁纸（1 项，28 个来源合并成一个工具） =====
        FeatureEntry("AggregatedWallpaper", "壁纸", "全网 24 个来源 · 瀑布流混排", "壁纸", 64),
        // ===== 关于（1 项） =====
        FeatureEntry("OfficialGroups", "加入官群", "查看QQ官群 · 复制群号与前往QQ", "关于", 64),
    )

    val byRoute: Map<String, FeatureEntry> = entries.associateBy { it.route }

    fun byGroup(group: String): List<FeatureEntry> = entries.filter { it.group == group }

    fun search(query: String): List<FeatureEntry> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return entries.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.description.contains(q, ignoreCase = true) ||
                it.route.contains(q, ignoreCase = true)
        }
    }
}
