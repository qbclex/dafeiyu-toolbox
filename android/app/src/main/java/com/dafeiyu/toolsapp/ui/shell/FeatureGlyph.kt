package com.dafeiyu.toolsapp.ui.shell

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Scanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 「功能图标」三档样式，存进偏好的值就是 [key]（沿用旧版的 flat / geometry / glass）。
 *
 * 参考 dsh-Go 的 设置 › 主题 › 功能图标：「全部功能」等处磁贴的图形样式。
 */
enum class IconStyle(val key: String, val label: String, val hint: String) {
    DUOTONE("flat", "扁平双色", "浅底托着主色图形，最干净"),
    GEOMETRIC("geometry", "极简几何", "三档主色拼出来的实心块面"),
    GLASS("glass", "玻璃渐变", "渐变玻璃加一道高光"),
    ;

    companion object {
        val fallback = DUOTONE

        /** 不认识或没存过的值落到默认档。 */
        fun of(key: String?): IconStyle = entries.firstOrNull { it.key == key } ?: fallback
    }
}

/**
 * 当前生效的图标样式。做成全局 Compose 状态：设置页一改，
 * 首页、分类、搜索立刻换，不用退出再进。
 */
object IconStyleState {
    var current by mutableStateOf(IconStyle.fallback)
        private set

    /** 默认跟随界面风格；关闭后才使用保存的手动图标样式。 */
    var followAppStyle by mutableStateOf(true)
        private set

    fun load(context: Context) {
        current = ShellPrefs.iconStyle(context)
        followAppStyle = ShellPrefs.iconStyleFollowApp(context)
    }

    fun set(context: Context, style: IconStyle) {
        if (current != style) current = style
        ShellPrefs.setIconStyle(context, style)
    }

    fun setFollowAppStyle(context: Context, follow: Boolean) {
        if (followAppStyle != follow) followAppStyle = follow
        ShellPrefs.setIconStyleFollowApp(context, follow)
    }

    fun effective(appStyle: AppStyle): IconStyle {
        if (!followAppStyle) return current
        return when (appStyle) {
            AppStyle.MINIMAL -> IconStyle.GEOMETRIC
            AppStyle.STANDARD -> IconStyle.DUOTONE
            AppStyle.LIQUID -> IconStyle.GLASS
        }
    }
}

/**
 * 图标磁贴底色是否跟随主题（含壁纸取色）。做成全局 Compose 状态：
 * 设置 › 主题里一关，首页/分类/搜索的图标底色立刻回到安装包默认的奶油底。
 */
object IconTintState {
    var followWallpaper by mutableStateOf(true)
        private set

    fun load(context: Context) {
        followWallpaper = ShellPrefs.iconTileFollowWallpaper(context)
    }

    fun set(context: Context, value: Boolean) {
        if (followWallpaper != value) followWallpaper = value
        ShellPrefs.setIconTileFollowWallpaper(context, value)
    }
}

/** 安装包图标自带的奶油底色（res/values/colors.xml 的 ic_launcher_background）。 */
val IconTileBase = Color(0xFFF7F2E8)

/**
 * 路由 → 图形。先精确匹配常用工具，再按标题关键词，最后落到分类的图形。
 * 图形本身是矢量图标，三档样式只换画法，不换画的是什么。
 */
object FeatureGlyphMap {
    private val byRoute: Map<String, ImageVector> = mapOf(
        "Media" to Icons.Rounded.LocalMovies,
        "MusicHub" to Icons.Rounded.LibraryMusic,
        "DaFeiYuWallpaper" to Icons.Rounded.Wallpaper,
        "AggregatedWallpaper" to Icons.Rounded.Wallpaper,
        "AggregatedImageSearch" to Icons.Rounded.ImageSearch,
        "CnuVision" to Icons.Rounded.CollectionsBookmark,
        "Sticker" to Icons.Rounded.EmojiEmotions,
        "StickerSearch" to Icons.Rounded.EmojiEmotions,
        "AvatarList" to Icons.Rounded.Mood,
        "Fitness" to Icons.Rounded.FitnessCenter,
        "Cookbook" to Icons.Rounded.Restaurant,
        "Hachimi" to Icons.Rounded.MusicNote,
        "Radio" to Icons.Rounded.Radio,
        "AppStore" to Icons.Rounded.Shop,
        "GithubStore" to Icons.Rounded.Terminal,
        "TechBlog" to Icons.Rounded.Article,
        "XiaomiRom" to Icons.Rounded.PhoneAndroid,
        "ThemeDownload" to Icons.Rounded.Palette,
        "HiddenSettings" to Icons.Rounded.Tune,
        "AppSearch" to Icons.Rounded.Search,
        "OpenApk" to Icons.Rounded.Apps,
        "HotList" to Icons.Rounded.Whatshot,
        "Cctv" to Icons.Rounded.Newspaper,
        "DailyEnglish" to Icons.Rounded.School,
        "UsStockDaily" to Icons.Rounded.BarChart,
        "HistoryToday" to Icons.Rounded.Schedule,
        "AiModelRanking" to Icons.Rounded.Insights,
        "CarRanking" to Icons.Rounded.Insights,
        "BoxOffice" to Icons.Rounded.LocalMovies,
        "ChinaBoxOffice" to Icons.Rounded.Insights,
        "RatingRank" to Icons.Rounded.BarChart,
        "SeasonalAnime" to Icons.Rounded.LiveTv,
        "AnimeHubCalendar" to Icons.Rounded.CalendarMonth,
        "BilibiliAnimeRank" to Icons.Rounded.LiveTv,
        "AnimeRanking" to Icons.Rounded.LiveTv,
        "AnimeUpdates" to Icons.Rounded.LiveTv,
        "NovelHotList" to Icons.Rounded.MenuBook,
        "Novel" to Icons.Rounded.MenuBook,
        "FocusStudy" to Icons.Rounded.Timer,
        "HomeworkTodo" to Icons.Rounded.Article,
        "FormulaLookup" to Icons.Rounded.Functions,
        "WordBook" to Icons.Rounded.CollectionsBookmark,
        "ZzuPocket" to Icons.Rounded.School,
        "StudyResources" to Icons.Rounded.Public,
        "RunShot" to Icons.Rounded.Language,
        "Study" to Icons.Rounded.School,
        "Translate" to Icons.Rounded.Translate,
        "ChinesePinyin" to Icons.Rounded.Language,
        "TextReview" to Icons.Rounded.TextSnippet,
        "JsonEditor" to Icons.Rounded.Code,
        "EncodeDecode" to Icons.Rounded.SwapHoriz,
        "RadixConvert" to Icons.Rounded.Numbers,
        "Aes" to Icons.Rounded.Security,
        "MorseCode" to Icons.Rounded.Vibration,
        "PasswordGenerator" to Icons.Rounded.Password,
        "WebsitePing" to Icons.Rounded.Sensors,
        "WebSource" to Icons.Rounded.Code,
        "Poetry" to Icons.Rounded.FormatQuote,
        "Hitokoto" to Icons.Rounded.FormatQuote,
        "ImageCompress" to Icons.Rounded.Image,
        "Watermark" to Icons.Rounded.Draw,
        "GridCut" to Icons.Rounded.Grid3x3,
        "GaussianBlur" to Icons.Rounded.Adjust,
        "FilterStudio" to Icons.Rounded.Colorize,
        "CurvesTool" to Icons.Rounded.ShowChart,
        "ImageCompare" to Icons.Rounded.Crop,
        "ImageHistogram" to Icons.Rounded.BarChart,
        "ImageMetadata" to Icons.Rounded.Article,
        "ExifTool" to Icons.Rounded.Tune,
        "DrawingBoard" to Icons.Rounded.Draw,
        "FreeCollageTool" to Icons.Rounded.Dashboard,
        "ImageStitch" to Icons.Rounded.Dashboard,
        "ScreenshotFrame" to Icons.Rounded.PhoneAndroid,
        "ImageColorPicker" to Icons.Rounded.Colorize,
        "GradientReference" to Icons.Rounded.Palette,
        "ColorPickerTool" to Icons.Rounded.Palette,
        "PdfList" to Icons.Rounded.PictureAsPdf,
        "PdfTools" to Icons.Rounded.PictureAsPdf,
        "ImageFormatConvert" to Icons.Rounded.Image,
        "ChecksumTool" to Icons.Rounded.Security,
        "NoteList" to Icons.Rounded.Article,
        "TextEditor" to Icons.Rounded.TextSnippet,
        "BookSearch" to Icons.Rounded.LibraryBooks,
        "RssHome" to Icons.Rounded.RssFeed,
        "MediaTools" to Icons.Rounded.GraphicEq,
        "VoiceGenerator" to Icons.Rounded.GraphicEq,
        "AudioCoverExtractor" to Icons.Rounded.Album,
        "Piano" to Icons.Rounded.Piano,
        "DrumPad" to Icons.Rounded.Audiotrack,
        "Metronome" to Icons.Rounded.Timer,
        "WallpaperHome" to Icons.Rounded.Wallpaper,
        "WallpaperLock" to Icons.Rounded.Wallpaper,
        "BingWallpaper" to Icons.Rounded.Wallpaper,
        "QqAvatar" to Icons.Rounded.Mood,
        "DouyinAvatar" to Icons.Rounded.Mood,
        "ImageHost" to Icons.Rounded.Download,
        "SystemMonitor" to Icons.Rounded.Monitor,
        "ScreenInfo" to Icons.Rounded.Monitor,
        "DeviceInfo" to Icons.Rounded.Devices,
        "AppManager" to Icons.Rounded.Apps,
        "AntutuRanking" to Icons.Rounded.Insights,
        "BatteryLifeRanking" to Icons.Rounded.Insights,
        "QrCode" to Icons.Rounded.QrCode2,
        "Weather" to Icons.Rounded.WbSunny,
        "NmcWeather" to Icons.Rounded.WbSunny,
        "WhatToEat" to Icons.Rounded.Restaurant,
        "RandomWheel" to Icons.Rounded.Casino,
        "Scoreboard" to Icons.Rounded.BarChart,
        "Mbti" to Icons.Rounded.Psychology,
        "Bmi" to Icons.Rounded.FitnessCenter,
        "Calendar" to Icons.Rounded.CalendarMonth,
        "WorldTime" to Icons.Rounded.Public,
        "Stopwatch" to Icons.Rounded.Timer,
        "Horoscope" to Icons.Rounded.AutoAwesome,
        "BasicCalculator" to Icons.Rounded.Calculate,
        "Calculator" to Icons.Rounded.Functions,
        "FinanceCalculator" to Icons.Rounded.Calculate,
        "CurrencyConvert" to Icons.Rounded.SwapHoriz,
        "LengthConvert" to Icons.Rounded.Straighten,
        "RandomNumber" to Icons.Rounded.Casino,
        "Compass" to Icons.Rounded.Explore,
        "SlopeGauge" to Icons.Rounded.Straighten,
        "Ruler" to Icons.Rounded.Straighten,
        "Decibel" to Icons.Rounded.GraphicEq,
        "MetalDetector" to Icons.Rounded.Sensors,
        "Vibrator" to Icons.Rounded.Vibration,
        "Game2048" to Icons.Rounded.GridView,
        "FourInRow" to Icons.Rounded.Circle,
        "OneStroke" to Icons.Rounded.Gesture,
        "JumpGame" to Icons.Rounded.ArrowUpward,
        "Dogfight" to Icons.Rounded.Flight,
        "Minesweeper" to Icons.Rounded.Flag,
        "Snake" to Icons.Rounded.Pets,
        "OfficialGroups" to Icons.Rounded.Groups,
    )

    private val byGroup: Map<String, ImageVector> = mapOf(
        "精选" to Icons.Rounded.AutoAwesome,
        "视频解析" to Icons.Rounded.Download,
        "新闻资讯" to Icons.Rounded.Newspaper,
        "阅读追番" to Icons.Rounded.MenuBook,
        "学习成长" to Icons.Rounded.School,
        "百科查询" to Icons.Rounded.LibraryBooks,
        "文本办公" to Icons.Rounded.Code,
        "图片工具" to Icons.Rounded.PhotoLibrary,
        "绘画拼贴" to Icons.Rounded.Draw,
        "色彩设计" to Icons.Rounded.Palette,
        "创意工坊" to Icons.Rounded.Bolt,
        "影音工具" to Icons.Rounded.GraphicEq,
        "壁纸头像" to Icons.Rounded.Wallpaper,
        "设备工具" to Icons.Rounded.Devices,
        "生活日常" to Icons.Rounded.WbSunny,
        "时间历法" to Icons.Rounded.Schedule,
        "计算换算" to Icons.Rounded.Calculate,
        "游戏娱乐" to Icons.Rounded.SportsEsports,
        "文案灵感" to Icons.Rounded.FormatQuote,
        "实验室" to Icons.Rounded.Science,
        "关于" to Icons.Rounded.Groups,
    )

    /** 分组图标：分类页左侧导航栏与分类标题使用；未知分组兜底为九宫格。 */
    fun groupGlyph(group: String?): ImageVector = byGroup[group] ?: Icons.Rounded.Apps

    /** 标题里出现这些词就用这个词的图形，兜住没有精确映射的工具。 */
    private val keywords: List<Pair<String, ImageVector>> = listOf(
        "壁纸" to Icons.Rounded.Wallpaper,
        "头像" to Icons.Rounded.Mood,
        "表情" to Icons.Rounded.EmojiEmotions,
        "音乐" to Icons.Rounded.MusicNote,
        "歌" to Icons.Rounded.MusicNote,
        "影视" to Icons.Rounded.LocalMovies,
        "直播" to Icons.Rounded.LiveTv,
        "番剧" to Icons.Rounded.LiveTv,
        "漫画" to Icons.Rounded.MenuBook,
        "小说" to Icons.Rounded.MenuBook,
        "新闻" to Icons.Rounded.Newspaper,
        "资讯" to Icons.Rounded.Newspaper,
        "排行" to Icons.Rounded.Insights,
        "榜" to Icons.Rounded.Insights,
        "翻译" to Icons.Rounded.Translate,
        "密码" to Icons.Rounded.Password,
        "二维码" to Icons.Rounded.QrCode2,
        "计算" to Icons.Rounded.Calculate,
        "换算" to Icons.Rounded.SwapHoriz,
        "转换" to Icons.Rounded.SwapHoriz,
        "随机" to Icons.Rounded.Casino,
        "图片" to Icons.Rounded.Image,
        "图" to Icons.Rounded.Image,
        "色" to Icons.Rounded.Palette,
        "PDF" to Icons.Rounded.PictureAsPdf,
        "哈希" to Icons.Rounded.Security,
        "加密" to Icons.Rounded.Security,
        "笔记" to Icons.Rounded.Article,
        "文本" to Icons.Rounded.TextSnippet,
        "天气" to Icons.Rounded.WbSunny,
        "时间" to Icons.Rounded.Schedule,
        "日历" to Icons.Rounded.CalendarMonth,
        "游戏" to Icons.Rounded.SportsEsports,
        "音乐" to Icons.Rounded.MusicNote,
        "壁纸墙" to Icons.Rounded.Wallpaper,
        "书" to Icons.Rounded.LibraryBooks,
        "测" to Icons.Rounded.Speed,
        "码" to Icons.Rounded.Numbers,
        "滤镜" to Icons.Rounded.Colorize,
        "拼" to Icons.Rounded.Dashboard,
    )

    fun of(route: String?, group: String?, title: String? = null): ImageVector {
        byRoute[route]?.let { return it }
        val text = title.orEmpty()
        keywords.firstOrNull { text.contains(it.first) }?.let { return it.second }
        byGroup[group]?.let { return it }
        return Icons.Rounded.Apps
    }
}

/**
 * 一枚功能图标：三档样式只换「底怎么铺」，图形始终是同一个。
 *
 * - 扁平双色：主色 12%（深色 24%）浅底 + 主色图形。
 * - 极简几何：主色薄底上叠两枚纯色块面，图形实心。
 * - 玻璃渐变：主色渐变 + 顶部高光 + 白色图形。
 */
@Composable
fun FeatureGlyph(
    glyph: ImageVector,
    color: Color,
    size: Dp,
    style: IconStyle? = null,
    corner: Dp = size * 0.30f,
    modifier: Modifier = Modifier,
) {
    val effectiveStyle = style ?: IconStyleState.effective(LocalAppStyle.current)
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
    val shape = RoundedCornerShape(corner)
    when (effectiveStyle) {
        IconStyle.DUOTONE -> Box(
            modifier.size(size).clip(shape).background(
                if (IconTintState.followWallpaper) {
                    color.copy(alpha = if (dark) 0.24f else 0.13f)
                } else {
                    // 关掉跟随壁纸：用安装包图标的奶油底色（深色下压暗，避免太跳）
                    if (dark) lerp(IconTileBase, Color.Black, 0.78f) else IconTileBase
                },
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                glyph,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(size * 0.54f),
            )
        }

        IconStyle.GEOMETRIC -> Box(modifier.size(size).clip(shape), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val side = this.size.minDimension
                // 只有一根细框 + 图形本身：不加底，和「扁平双色」拉开距离
                drawRoundRect(
                    color = color.copy(alpha = if (dark) 0.55f else 0.40f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.30f),
                    style = Stroke(width = side * 0.055f),
                )
            }
            Icon(
                glyph,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(size * 0.54f),
            )
        }

        IconStyle.GLASS -> Box(
            modifier
                .size(size)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = if (IconTintState.followWallpaper) {
                            listOf(
                                lerp(color, Color.White, 0.62f),
                                color,
                                lerp(color, Color.Black, 0.30f),
                            )
                        } else {
                            listOf(
                                lerp(IconTileBase, Color.White, 0.45f),
                                IconTileBase,
                                lerp(IconTileBase, Color.Black, 0.14f),
                            )
                        },
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val side = this.size.minDimension
                // 斜切过去的一道高光带
                val shine = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, 0f)
                    lineTo(side * 0.78f, 0f)
                    lineTo(side * 0.30f, side * 0.62f)
                    lineTo(0f, side * 0.62f)
                    close()
                }
                drawPath(
                    shine,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.02f)),
                        start = Offset(0f, 0f),
                        end = Offset(side * 0.7f, side * 0.6f),
                    ),
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.50f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.30f),
                    style = Stroke(width = side * 0.03f),
                )
            }
            Icon(
                glyph,
                contentDescription = null,
                tint = if (IconTintState.followWallpaper) Color.White
                else lerp(color, Color.Black, 0.18f),
                modifier = Modifier.size(size * 0.52f),
            )
        }
    }
}

/** 工具磁贴的图形：按路由/分类取图形，样式跟随设置。 */
@Composable
fun ToolGlyph(
    route: String?,
    group: String?,
    color: Color,
    size: Dp,
    corner: Dp = size * 0.30f,
    style: IconStyle? = null,
    title: String? = null,
    modifier: Modifier = Modifier,
) {
    FeatureGlyph(
        glyph = FeatureGlyphMap.of(route, group, title),
        color = color,
        size = size,
        style = style,
        corner = corner,
        modifier = modifier,
    )
}

/**
 * 功能图标三选一：三张方形预览（各画 2×2 枚磁贴），选中的那档描主色边。
 * 布局约定：等宽三列、间距 12、上方预览、下方一行名字。
 */
@Composable
fun IconStylePicker(
    current: IconStyle,
    onSelect: (IconStyle) -> Unit,
    modifier: Modifier = Modifier,
    samples: List<Triple<String, String, String>> = listOf(
        Triple("AggregatedWallpaper", "壁纸", "壁纸"),
        Triple("MusicHub", "音乐", "推荐"),
        Triple("Media", "影视", "推荐"),
        Triple("Weather", "天气", "日常生活"),
    ),
) {
    val outline = MaterialTheme.colorScheme.outline
    val surface = MaterialTheme.colorScheme.surface
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconStyle.entries.forEach { style ->
            val selected = style == current
            Column(
                Modifier
                    .weight(1f)
                    .clickable { onSelect(style) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BoxWithConstraints(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(surface)
                        .border(
                            width = if (selected) 1.6.dp else 0.8.dp,
                            color = if (selected) FishColors.Blue else outline.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .padding(9.dp),
                ) {
                    val tile = (maxWidth - 6.dp) / 2
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            samples.take(2).forEach { (route, title, group) ->
                                ToolGlyph(
                                    route = route,
                                    group = group,
                                    color = FishColors.Blue,
                                    size = tile,
                                    style = style,
                                    title = title,
                                    corner = tile * 0.30f,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            samples.drop(2).take(2).forEach { (route, title, group) ->
                                ToolGlyph(
                                    route = route,
                                    group = group,
                                    color = FishColors.Blue,
                                    size = tile,
                                    style = style,
                                    title = title,
                                    corner = tile * 0.30f,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    style.label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) FishColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 分类索引行、分类导航栏用：分类名 → 图形（直接查新分类表，不走关键词兜底）。 */
fun groupGlyph(group: String): ImageVector = FeatureGlyphMap.groupGlyph(group)
