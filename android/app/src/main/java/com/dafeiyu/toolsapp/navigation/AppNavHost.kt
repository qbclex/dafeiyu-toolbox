package com.dafeiyu.toolsapp.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dafeiyu.toolsapp.feature.collage.DrawingBoardScreen
import com.dafeiyu.toolsapp.feature.collage.FreeCollageToolScreen
import com.dafeiyu.toolsapp.feature.collage.ImageStitchScreen
import com.dafeiyu.toolsapp.feature.collage.PolaroidStoryScreen
import com.dafeiyu.toolsapp.feature.collage.ScreenshotFrameScreen
import com.dafeiyu.toolsapp.feature.collage.StickerTopScreen
import com.dafeiyu.toolsapp.feature.culture.anime.AnimeHubCalendarScreen
import com.dafeiyu.toolsapp.feature.culture.anime.AnimeRankingScreen
import com.dafeiyu.toolsapp.feature.culture.anime.AnimeUpdatesScreen
import com.dafeiyu.toolsapp.feature.culture.anime.BilibiliAnimeRankScreen
import com.dafeiyu.toolsapp.feature.culture.anime.SeasonalAnimeScreen
import com.dafeiyu.toolsapp.feature.culture.boxoffice.BoxOfficeScreen
import com.dafeiyu.toolsapp.feature.culture.boxoffice.ChinaBoxOfficeScreen
import com.dafeiyu.toolsapp.feature.culture.daily.DailyBriefScreen
import com.dafeiyu.toolsapp.feature.culture.daily.DailyNewsScreen
import com.dafeiyu.toolsapp.feature.culture.delta.DeltaDailyPasswordScreen
import com.dafeiyu.toolsapp.feature.culture.novel.NovelHotListScreen
import com.dafeiyu.toolsapp.feature.culture.novel.NovelScreen
import com.dafeiyu.toolsapp.feature.culture.study.RunShotScreen
import com.dafeiyu.toolsapp.feature.culture.study.StudyScreen
import com.dafeiyu.toolsapp.feature.culture.study.ZzuPocketScreen
import com.dafeiyu.toolsapp.feature.culture.wordbook.WordBookScreen
import com.dafeiyu.toolsapp.feature.culture.rating.RatingRankScreen
import com.dafeiyu.toolsapp.feature.culture.rick.RickMortyScreen
import com.dafeiyu.toolsapp.feature.culture.rss.EsportsScreen
import com.dafeiyu.toolsapp.feature.culture.rss.ScienceNewsScreen
import com.dafeiyu.toolsapp.feature.debug.CarouselDemoScreen
import com.dafeiyu.toolsapp.feature.debug.ComponentLibraryScreen
import com.dafeiyu.toolsapp.feature.debug.IconExportScreen
import com.dafeiyu.toolsapp.feature.debug.LottiePickerScreen
import com.dafeiyu.toolsapp.feature.debug.SnapScaffoldDemoScreen
import com.dafeiyu.toolsapp.feature.debug.VerticalTabTestScreen
import com.dafeiyu.toolsapp.feature.debug.VideoTestScreen
import com.dafeiyu.toolsapp.feature.files.checksum.ChecksumScreen
import com.dafeiyu.toolsapp.feature.files.cipher.ImageCipherScreen
import com.dafeiyu.toolsapp.feature.files.editor.TextEditorScreen
import com.dafeiyu.toolsapp.feature.files.imageformat.ImageFormatScreen
import com.dafeiyu.toolsapp.feature.files.notes.NoteScreen
import com.dafeiyu.toolsapp.feature.files.pdf.PdfListScreen
import com.dafeiyu.toolsapp.feature.files.pdf.PdfToolsScreen
import com.dafeiyu.toolsapp.feature.files.rss.RssScreen
import com.dafeiyu.toolsapp.feature.find.airank.AiRankScreen
import com.dafeiyu.toolsapp.feature.find.appleserial.AppleSerialScreen
import com.dafeiyu.toolsapp.feature.find.blood.BloodScreen
import com.dafeiyu.toolsapp.feature.find.butterfly.ButterflyScreen
import com.dafeiyu.toolsapp.feature.find.carrank.CarRankScreen
import com.dafeiyu.toolsapp.feature.find.garbage.GarbageScreen
import com.dafeiyu.toolsapp.feature.find.gold.GoldScreen
import com.dafeiyu.toolsapp.feature.find.highway.HighwayScreen
import com.dafeiyu.toolsapp.feature.find.history.HistoryScreen
import com.dafeiyu.toolsapp.feature.find.periodic.PeriodicScreen
import com.dafeiyu.toolsapp.feature.find.quake.QuakeScreen
import com.dafeiyu.toolsapp.feature.find.tibo.TiboScreen
import com.dafeiyu.toolsapp.feature.find.netdisk.NetDiskSearchScreen
import com.dafeiyu.toolsapp.feature.games.cs2.Cs2Screen
import com.dafeiyu.toolsapp.feature.games.epic.EpicFreeGamesScreen
import com.dafeiyu.toolsapp.feature.games.g123.G123Screen
import com.dafeiyu.toolsapp.feature.games.mc.McVersionScreen
import com.dafeiyu.toolsapp.feature.games.minesweeper.MinesweeperScreen
import com.dafeiyu.toolsapp.feature.games.site.FlingTrainerScreen
import com.dafeiyu.toolsapp.feature.games.site.RetroGameScreen
import com.dafeiyu.toolsapp.feature.games.site.Switch520Screen
import com.dafeiyu.toolsapp.feature.games.snake.SnakeScreen
import com.dafeiyu.toolsapp.feature.games.webgame.WebGamesScreen
import com.dafeiyu.toolsapp.feature.inspire.ApiQuoteScreen
import com.dafeiyu.toolsapp.feature.inspire.ChineseGibberishScreen
import com.dafeiyu.toolsapp.feature.inspire.HitokotoScreen
import com.dafeiyu.toolsapp.feature.inspire.MemeNameScreen
import com.dafeiyu.toolsapp.feature.inspire.PoetryScreen
import com.dafeiyu.toolsapp.feature.inspire.StoryDiceScreen
import com.dafeiyu.toolsapp.feature.inspire.SuperpowerScreen
import com.dafeiyu.toolsapp.feature.inspire.WenAnScreen
import com.dafeiyu.toolsapp.feature.inspire.InspireKit
import com.dafeiyu.toolsapp.feature.lab.ainews.AiNewsScreen
import com.dafeiyu.toolsapp.feature.lab.comic.ComicHomeScreen
import com.dafeiyu.toolsapp.feature.lab.music.LabMusicScreen
import com.dafeiyu.toolsapp.feature.lab.wallpaper.LabWallpaperScreen
import com.dafeiyu.toolsapp.feature.life.antutu.AntutuRankingScreen
import com.dafeiyu.toolsapp.feature.life.appmanager.AppManagerScreen
import com.dafeiyu.toolsapp.feature.life.bmi.BmiScreen
import com.dafeiyu.toolsapp.feature.life.compass.CompassScreen
import com.dafeiyu.toolsapp.feature.life.decibel.DecibelScreen
import com.dafeiyu.toolsapp.feature.life.deviceinfo.DeviceInfoScreen
import com.dafeiyu.toolsapp.feature.life.focus.FocusScreen
import com.dafeiyu.toolsapp.feature.life.food.WhatToEatScreen
import com.dafeiyu.toolsapp.feature.life.hidden.HiddenSettingsScreen
import com.dafeiyu.toolsapp.feature.life.kinship.KinshipScreen
import com.dafeiyu.toolsapp.feature.life.mbti.MbtiScreen
import com.dafeiyu.toolsapp.feature.life.metal.MetalDetectorScreen
import com.dafeiyu.toolsapp.feature.life.momo.MomoScreen
import com.dafeiyu.toolsapp.feature.life.nmc.NmcWeatherScreen
import com.dafeiyu.toolsapp.feature.life.reaction.ReactionTestScreen
import com.dafeiyu.toolsapp.feature.life.ruler.RulerScreen
import com.dafeiyu.toolsapp.feature.life.scoreboard.ScoreboardScreen
import com.dafeiyu.toolsapp.feature.life.screeninfo.ScreenInfoScreen
import com.dafeiyu.toolsapp.feature.life.slope.SlopeGaugeScreen
import com.dafeiyu.toolsapp.feature.life.socpk.SocpkScreen
import com.dafeiyu.toolsapp.feature.life.stores.AppSearchScreen
import com.dafeiyu.toolsapp.feature.life.stores.AppStoreScreen
import com.dafeiyu.toolsapp.feature.life.stores.GithubStoreScreen
import com.dafeiyu.toolsapp.feature.life.stores.OpenApkScreen
import com.dafeiyu.toolsapp.feature.life.stores.TechBlogScreen
import com.dafeiyu.toolsapp.feature.life.stores.ThemeDownloadScreen
import com.dafeiyu.toolsapp.feature.life.stores.XiaomiRomScreen
import com.dafeiyu.toolsapp.feature.life.sysmon.SystemMonitorScreen
import com.dafeiyu.toolsapp.feature.life.tips.ShenghuoChangshiScreen
import com.dafeiyu.toolsapp.feature.life.vibrator.VibratorScreen
import com.dafeiyu.toolsapp.feature.life.weather.WeatherScreen
import com.dafeiyu.toolsapp.feature.life.wheel.RandomWheelScreen
import com.dafeiyu.toolsapp.feature.media.avatar.DouyinAvatarScreen
import com.dafeiyu.toolsapp.feature.media.avatar.QqAvatarScreen
import com.dafeiyu.toolsapp.feature.media.bing.BingWallpaperScreen
import com.dafeiyu.toolsapp.feature.media.cover.AudioCoverExtractorScreen
import com.dafeiyu.toolsapp.feature.media.drum.DrumPadScreen
import com.dafeiyu.toolsapp.feature.media.girl.RandomGirlScreen
import com.dafeiyu.toolsapp.feature.media.imghost.ImageHostScreen
import com.dafeiyu.toolsapp.feature.media.metro.MetronomeScreen
import com.dafeiyu.toolsapp.feature.media.piano.PianoScreen
import com.dafeiyu.toolsapp.feature.media.retro.RetroSfxScreen
import com.dafeiyu.toolsapp.feature.media.tools.MediaToolsScreen
import com.dafeiyu.toolsapp.feature.media.voice.VoiceGeneratorScreen
import com.dafeiyu.toolsapp.feature.media.wallpaper.WallpaperScreen
import com.dafeiyu.toolsapp.feature.media.wechat.WechatAlbumScreen
import com.dafeiyu.toolsapp.feature.minigames.DogfightScreen
import com.dafeiyu.toolsapp.feature.minigames.FourInRowScreen
import com.dafeiyu.toolsapp.feature.minigames.Game2048Screen
import com.dafeiyu.toolsapp.feature.minigames.JumpGameScreen
import com.dafeiyu.toolsapp.feature.minigames.OneStrokeScreen
import com.dafeiyu.toolsapp.feature.news.animehub.AnimeHubScreen
import com.dafeiyu.toolsapp.feature.news.cat.CatBreedScreen
import com.dafeiyu.toolsapp.feature.news.cctv.CctvScreen
import com.dafeiyu.toolsapp.feature.news.english.DailyEnglishScreen
import com.dafeiyu.toolsapp.feature.news.hot.HotListScreen
import com.dafeiyu.toolsapp.feature.news.jiyao.JiyaoScreen
import com.dafeiyu.toolsapp.feature.news.junpin.JunpinScreen
import com.dafeiyu.toolsapp.feature.news.mmnews.MmNewsScreen
import com.dafeiyu.toolsapp.feature.news.tianyuan.TianyuanZhiyiScreen
import com.dafeiyu.toolsapp.feature.news.usstock.UsStockDailyScreen
import com.dafeiyu.toolsapp.feature.parse.BiliParseScreen
import com.dafeiyu.toolsapp.feature.parse.DouyinParseScreen
import com.dafeiyu.toolsapp.feature.parse.Parse10Screen
import com.dafeiyu.toolsapp.feature.parse.Parse11Screen
import com.dafeiyu.toolsapp.feature.parse.Parse1Screen
import com.dafeiyu.toolsapp.feature.parse.Parse2Screen
import com.dafeiyu.toolsapp.feature.parse.Parse3Screen
import com.dafeiyu.toolsapp.feature.parse.Parse5Screen
import com.dafeiyu.toolsapp.feature.parse.Parse6Screen
import com.dafeiyu.toolsapp.feature.parse.Parse7Screen
import com.dafeiyu.toolsapp.feature.parse.Parse8Screen
import com.dafeiyu.toolsapp.feature.parse.Parse9Screen
import com.dafeiyu.toolsapp.feature.recommend.aggregate.AggregatedImageSearchScreen
import com.dafeiyu.toolsapp.feature.recommend.aggregate.AggregatedWallpaperScreen
import com.dafeiyu.toolsapp.feature.recommend.avatar.AvatarListScreen
import com.dafeiyu.toolsapp.feature.recommend.cnu.CnuVisionScreen
import com.dafeiyu.toolsapp.feature.recommend.cookbook.CookbookScreen
import com.dafeiyu.toolsapp.feature.recommend.fitness.FitnessScreen
import com.dafeiyu.toolsapp.feature.recommend.hachimi.HachimiScreen
import com.dafeiyu.toolsapp.feature.recommend.movie.FreeMovieScreen
import com.dafeiyu.toolsapp.feature.recommend.movie.LiveScreen
import com.dafeiyu.toolsapp.feature.recommend.music.MusicHubScreen
import com.dafeiyu.toolsapp.feature.recommend.music.MusicFloatingWindow
import com.dafeiyu.toolsapp.feature.recommend.music.MusicPlaybackCore
import com.dafeiyu.toolsapp.feature.recommend.radio.RadioScreen
import com.dafeiyu.toolsapp.feature.recommend.sticker.StickerScreen
import com.dafeiyu.toolsapp.feature.recommend.sticker.StickerSearchScreen
import com.dafeiyu.toolsapp.feature.recommend.wallpaper.DaFeiYuWallpaperScreen
import com.dafeiyu.toolsapp.feature.platform.account.AccountNotificationsScreen
import com.dafeiyu.toolsapp.feature.platform.account.AvatarModerationScreen
import com.dafeiyu.toolsapp.feature.platform.account.ContributorScreen
import com.dafeiyu.toolsapp.feature.platform.account.DataCardScreen
import com.dafeiyu.toolsapp.feature.platform.account.DonateScreen
import com.dafeiyu.toolsapp.feature.platform.account.InfringementScreen
import com.dafeiyu.toolsapp.feature.platform.account.InviteFriendsScreen
import com.dafeiyu.toolsapp.feature.platform.account.LoginRegisterScreen
import com.dafeiyu.toolsapp.feature.platform.account.MembershipScreen
import com.dafeiyu.toolsapp.feature.platform.account.OfficialGroupsScreen
import com.dafeiyu.toolsapp.feature.platform.account.PointsDetailScreen
import com.dafeiyu.toolsapp.feature.platform.account.PointsLeaderboardScreen
import com.dafeiyu.toolsapp.feature.platform.account.PointsLedgerScreen
import com.dafeiyu.toolsapp.feature.platform.account.ProfileScreen
import com.dafeiyu.toolsapp.feature.platform.account.DaFeiYuLevelsScreen
import com.dafeiyu.toolsapp.feature.platform.login.BiliLoginScreen
import com.dafeiyu.toolsapp.feature.platform.login.GithubLoginScreen
import com.dafeiyu.toolsapp.feature.platform.portal.ButtonGroupsDemoScreen
import com.dafeiyu.toolsapp.feature.platform.portal.ChinesePaintingScreen
import com.dafeiyu.toolsapp.feature.platform.portal.DebugDemoListScreen
import com.dafeiyu.toolsapp.feature.platform.portal.HolidayCountdownScreen
import com.dafeiyu.toolsapp.feature.platform.portal.HomeScreen
import com.dafeiyu.toolsapp.feature.platform.portal.MovieGridScreen
import com.dafeiyu.toolsapp.feature.platform.portal.OriginalComponentsScreen
import com.dafeiyu.toolsapp.feature.platform.portal.ProverbScreen
import com.dafeiyu.toolsapp.feature.platform.portal.RandomBoyImageScreen
import com.dafeiyu.toolsapp.feature.platform.portal.SymmetricDrawingScreen
import com.dafeiyu.toolsapp.feature.platform.portal.ToolbarDemoScreen
import com.dafeiyu.toolsapp.feature.platform.portal.UniversalWallpaperScreen
import com.dafeiyu.toolsapp.feature.platform.portal.VideoToLiveScreen
import com.dafeiyu.toolsapp.feature.platform.portal.WallpaperUploadScreen
import com.dafeiyu.toolsapp.feature.platform.portal.WatchHistoryScreen
import com.dafeiyu.toolsapp.feature.platform.portal.WelcomePageScreen
import com.dafeiyu.toolsapp.feature.platform.search.AiSearchScreen
import com.dafeiyu.toolsapp.feature.platform.search.AnimeHubSearchScreen
import com.dafeiyu.toolsapp.feature.platform.search.BingImageSearchScreen
import com.dafeiyu.toolsapp.feature.platform.search.CatAnatomyScreen
import com.dafeiyu.toolsapp.feature.platform.search.CatFeedScreen
import com.dafeiyu.toolsapp.feature.platform.search.CatFoodScreen
import com.dafeiyu.toolsapp.feature.platform.search.ComicSearchScreen
import com.dafeiyu.toolsapp.feature.platform.search.FunctionSearchScreen
import com.dafeiyu.toolsapp.feature.platform.search.MarketScreen
import com.dafeiyu.toolsapp.feature.platform.search.MarketSearchScreen
import com.dafeiyu.toolsapp.feature.platform.search.ModelLeaderboardScreen
import com.dafeiyu.toolsapp.feature.platform.search.RssStarredScreen
import com.dafeiyu.toolsapp.feature.platform.search.Switch520SearchScreen
import com.dafeiyu.toolsapp.feature.platform.webtools.WebToolsScreen
import com.dafeiyu.toolsapp.feature.settings.moviesources.MovieSourcesScreen
import com.dafeiyu.toolsapp.feature.system.cache.CacheScreen
import com.dafeiyu.toolsapp.feature.system.cookie.CookieScreen
import com.dafeiyu.toolsapp.feature.system.download.DownloadScreen
import com.dafeiyu.toolsapp.feature.system.help.HelpScreen
import com.dafeiyu.toolsapp.feature.system.license.LicenseScreen
import com.dafeiyu.toolsapp.feature.system.settings.SettingsScreen
import com.dafeiyu.toolsapp.feature.text.aes.AesScreen
import com.dafeiyu.toolsapp.feature.text.codec.EncodeScreen
import com.dafeiyu.toolsapp.feature.text.danmaku.DanmakuScreen
import com.dafeiyu.toolsapp.feature.text.fontweight.FontWeightScreen
import com.dafeiyu.toolsapp.feature.text.json.JsonEditorScreen
import com.dafeiyu.toolsapp.feature.text.kaomoji.KaomojiScreen
import com.dafeiyu.toolsapp.feature.text.morse.MorseScreen
import com.dafeiyu.toolsapp.feature.text.numberscript.NumberScriptScreen
import com.dafeiyu.toolsapp.feature.text.password.PasswordScreen
import com.dafeiyu.toolsapp.feature.text.ping.WebsitePingScreen
import com.dafeiyu.toolsapp.feature.text.pinyin.ChinesePinyinScreen
import com.dafeiyu.toolsapp.feature.text.radix.RadixScreen
import com.dafeiyu.toolsapp.feature.text.review.TextReviewScreen
import com.dafeiyu.toolsapp.feature.text.translate.TranslateScreen
import com.dafeiyu.toolsapp.feature.text.websource.WebSourceScreen
import com.dafeiyu.toolsapp.feature.tools.calculator.CalculatorScreen
import com.dafeiyu.toolsapp.feature.tools.color.ColorCodeConvertScreen
import com.dafeiyu.toolsapp.feature.tools.color.ColorPaletteScreen
import com.dafeiyu.toolsapp.feature.tools.color.ColorPickerToolScreen
import com.dafeiyu.toolsapp.feature.tools.color.GradientReferenceScreen
import com.dafeiyu.toolsapp.feature.tools.color.ImageColorPickerScreen
import com.dafeiyu.toolsapp.feature.tools.color.ImageThemeColorScreen
import com.dafeiyu.toolsapp.feature.tools.color.Md3ColorReferenceScreen
import com.dafeiyu.toolsapp.feature.tools.color.PaletteCardScreen
import com.dafeiyu.toolsapp.feature.tools.color.ReferenceColorScreen
import com.dafeiyu.toolsapp.feature.tools.currency.CurrencyConvertScreen
import com.dafeiyu.toolsapp.feature.tools.finance.FinanceCalculatorScreen
import com.dafeiyu.toolsapp.feature.tools.generate.ascii.AsciiArtScreen
import com.dafeiyu.toolsapp.feature.tools.generate.avatar.GithubAvatarScreen
import com.dafeiyu.toolsapp.feature.tools.generate.bead.BeadScreen
import com.dafeiyu.toolsapp.feature.tools.generate.codecard.CodePreviewCardScreen
import com.dafeiyu.toolsapp.feature.tools.generate.gradient.GradientScreen
import com.dafeiyu.toolsapp.feature.tools.generate.island.IsometricScreen
import com.dafeiyu.toolsapp.feature.tools.generate.maze.MazeScreen
import com.dafeiyu.toolsapp.feature.tools.generate.paperbox.PaperBoxScreen
import com.dafeiyu.toolsapp.feature.tools.generate.planet.PixelPlanetScreen
import com.dafeiyu.toolsapp.feature.tools.generate.plant.ProceduralPlantScreen
import com.dafeiyu.toolsapp.feature.tools.generate.qr.QrCodeScreen
import com.dafeiyu.toolsapp.feature.tools.generate.receipt.FunReceiptScreen
import com.dafeiyu.toolsapp.feature.tools.generate.solid.SolidColorScreen
import com.dafeiyu.toolsapp.feature.tools.generate.spirograph.SpirographScreen
import com.dafeiyu.toolsapp.feature.tools.generate.stereogram.StereogramScreen
import com.dafeiyu.toolsapp.feature.tools.generate.sticker.StickerWorkshopScreen
import com.dafeiyu.toolsapp.feature.tools.generate.texture.TextureScreen
import com.dafeiyu.toolsapp.feature.tools.generate.wordcloud.WordCloudScreen
import com.dafeiyu.toolsapp.feature.tools.generate.wordsearch.WordSearchScreen
import com.dafeiyu.toolsapp.feature.tools.media.CurvesToolScreen
import com.dafeiyu.toolsapp.feature.tools.media.ExifToolScreen
import com.dafeiyu.toolsapp.feature.tools.media.FilterStudioScreen
import com.dafeiyu.toolsapp.feature.tools.media.GaussianBlurScreen
import com.dafeiyu.toolsapp.feature.tools.media.GridCutScreen
import com.dafeiyu.toolsapp.feature.tools.media.ImageCompareScreen
import com.dafeiyu.toolsapp.feature.tools.media.ImageCompressScreen
import com.dafeiyu.toolsapp.feature.tools.media.ImageHistogramScreen
import com.dafeiyu.toolsapp.feature.tools.media.ImageMetadataScreen
import com.dafeiyu.toolsapp.feature.tools.media.ImageScrambleScreen
import com.dafeiyu.toolsapp.feature.tools.media.PixelSvgToolScreen
import com.dafeiyu.toolsapp.feature.tools.media.WatermarkScreen
import com.dafeiyu.toolsapp.feature.tools.random.RandomNumberScreen
import com.dafeiyu.toolsapp.feature.tools.time.CalendarScreen
import com.dafeiyu.toolsapp.feature.tools.time.GanZhiScreen
import com.dafeiyu.toolsapp.feature.tools.time.HoroscopeScreen
import com.dafeiyu.toolsapp.feature.tools.time.StopwatchScreen
import com.dafeiyu.toolsapp.feature.tools.time.TimeScreen
import com.dafeiyu.toolsapp.feature.tools.time.WorldTimeScreen
import com.dafeiyu.toolsapp.feature.tools.time.ZiWeiScreen
import com.dafeiyu.toolsapp.feature.tools.unit.LengthConvertScreen
import com.dafeiyu.toolsapp.feature.tools.unit.VolumeConvertScreen
import com.dafeiyu.toolsapp.feature.tools.unit.WeightConvertScreen
import com.dafeiyu.toolsapp.feature.wallpaper.WallpaperSourceScreen
import com.dafeiyu.toolsapp.feature.wallpaper.wallpapersites.WallpaperSitesScreen
import com.dafeiyu.toolsapp.ui.PlaceholderScreen
import com.dafeiyu.toolsapp.ui.shell.AccentPalette
import com.dafeiyu.toolsapp.ui.shell.AppearanceScreen
import com.dafeiyu.toolsapp.ui.shell.CategoryScreen
import com.dafeiyu.toolsapp.ui.shell.AboutScreen
import com.dafeiyu.toolsapp.ui.shell.SettingsHomeScreen
import com.dafeiyu.toolsapp.ui.shell.ShellBottomBar
import com.dafeiyu.toolsapp.ui.shell.ShellPrefs
import com.dafeiyu.toolsapp.ui.shell.ThemeMode
import com.dafeiyu.toolsapp.ui.shell.AppBackground
import com.dafeiyu.toolsapp.ui.shell.AppStyle
import com.dafeiyu.toolsapp.ui.shell.FishCabinScreen
import com.dafeiyu.toolsapp.ui.shell.WorkbenchScreen
import com.dafeiyu.toolsapp.ui.shell.shellTabRoutes
/** 工具路由由 work/features/gen_navigation_kt.py 生成；外壳页签为手写扩展。 */
@Composable
fun AppNavHost(
    startRoute: String = "__workbench",
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accent: Color = AccentPalette.MIST.seed,
    appStyle: AppStyle = AppStyle.STANDARD,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onAccentChange: (Color) -> Unit = {},
    onAppStyleChange: (AppStyle) -> Unit = {},
) {
    val nav = rememberNavController()
    val current by nav.currentBackStackEntryAsState()
    val currentRoute = current?.destination?.route
    // 网站「一键导入」深链：无论当前在哪个页面，都切到小说工具并弹出书源导入
    val pendingNovelImport by com.dafeiyu.toolsapp.feature.culture.novel.NovelImportBridge.pending
    LaunchedEffect(pendingNovelImport) {
        if (!pendingNovelImport.isNullOrBlank() &&
            nav.currentBackStackEntry?.destination?.route != "Novel"
        ) {
            runCatching { nav.navigate("Novel") { launchSingleTop = true } }
        }
    }
    // 点系统媒体胶囊回播放页：复用任务栈，导航到音乐工具
    val openPlayerRequest by com.dafeiyu.toolsapp.feature.recommend.music.MusicPlaybackCore.openPlayerRequest
    LaunchedEffect(openPlayerRequest) {
        if (openPlayerRequest > 0 && nav.currentBackStackEntry?.destination?.route != "MusicHub") {
            runCatching { nav.navigate("MusicHub") { launchSingleTop = true } }
        }
    }
    // 打开任意工具时记一笔「最近使用」，工作台顶部会按打开顺序展示
    LaunchedEffect(currentRoute) {
        val route = currentRoute ?: return@LaunchedEffect
        if (FeatureCatalog.byRoute.containsKey(route)) {
            ShellPrefs.recordRecentTool(nav.context, route)
        }
    }
    val density = LocalDensity.current
    // 分类页当前选中的分类提升到这里，底部来回切换时保留阅读位置
    var categoryGroup by rememberSaveable { mutableStateOf<String?>(null) }
    // 键盘弹出时收起底栏，并让内容整体上移到键盘上沿（否则会在底部留一大片空白）
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    // 外壳三个页签统一从这里切换：回工作台一律 popBackStack 退回起始页，
    // 避免「从工作台点全部分类压入分类页后，再点工作台页签导航变空操作」的卡死
    fun switchTab(target: String) {
        // 每次调用时现查栈顶，避免闭包捕获旧的 currentRoute
        if (target == nav.currentBackStackEntry?.destination?.route) return
        if (target == startRoute) {
            if (!nav.popBackStack(startRoute, inclusive = false)) {
                nav.navigate(startRoute) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
            return
        }
        nav.navigate(target) {
            popUpTo(startRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Box(Modifier.fillMaxSize()) {
        // 页面背景：极简 / 标准是纯色底，液态玻璃在底色上铺彩色流光，玻璃卡片叠在上面
        AppBackground(Modifier.matchParentSize())
        // 根布局不再用 Surface，这里补上内容色，避免没写 color 的标题/正文在深色下仍是纯黑
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                NavHost(
                    navController = nav,
                    startDestination = startRoute,
                    // 暮光式轻量转场：前进向右进入、返回向左退回，配合短淡入淡出，避免硬切
                    enterTransition = {
                        slideInHorizontally(
                            initialOffsetX = { it / 16 },
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    },
                    exitTransition = {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 20 },
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                        ) + fadeOut(animationSpec = tween(180))
                    },
                    popEnterTransition = {
                        slideInHorizontally(
                            initialOffsetX = { -it / 20 },
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                        ) + fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            targetOffsetX = { it / 16 },
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                        ) + fadeOut(animationSpec = tween(180))
                    },
                ) {
        composable("__workbench") {
            WorkbenchScreen(
                onOpenRoute = { route -> nav.navigate(route) { launchSingleTop = true } },
                onOpenCategories = {
                    categoryGroup = null
                    switchTab("__categories")
                },
            )
        }
        composable("__categories") {
            CategoryScreen(
                onOpenRoute = { route -> nav.navigate(route) { launchSingleTop = true } },
                selectedGroup = categoryGroup,
                onSelectGroup = { group -> categoryGroup = group },
            )
        }
        composable("__settings") {
            SettingsHomeScreen(
                themeMode = themeMode,
                accent = accent,
                appStyle = appStyle,
                onOpenRoute = { route -> nav.navigate(route) { launchSingleTop = true } },
                onThemeModeChange = { mode ->
                    ShellPrefs.setThemeMode(nav.context, mode)
                    onThemeModeChange(mode)
                },
                onAppStyleChange = { style ->
                    ShellPrefs.setAppStyle(nav.context, style)
                    onAppStyleChange(style)
                },
            )
        }
        composable("__appearance") {
            AppearanceScreen(
                themeMode = themeMode,
                accent = accent,
                appStyle = appStyle,
                onBack = { nav.popBackStack() },
                onThemeModeChange = { mode ->
                    ShellPrefs.setThemeMode(nav.context, mode)
                    onThemeModeChange(mode)
                },
                onAccentChange = { color -> onAccentChange(color) },
                onAppStyleChange = { style ->
                    ShellPrefs.setAppStyle(nav.context, style)
                    onAppStyleChange(style)
                },
            )
        }
        composable("__cabin") {
            FishCabinScreen(
                onBack = { nav.popBackStack() },
                onOpenRoute = { route -> nav.navigate(route) { launchSingleTop = true } },
            )
        }
        composable("__about") {
            AboutScreen(onBack = { nav.popBackStack() })
        }
        // 从鱼儿工具箱 v101 迁移来的三件套（小说 / 学习 / 单词本），
        // 不走 RouteRegistry（那份表是 APK 注册表 1:1 还原，不含新功能）。
        composable("Novel") {
            NovelScreen(onBack = { nav.popBackStack() })
        }
        composable("FocusStudy") {
            StudyScreen(section = "focus", onBack = { nav.popBackStack() })
        }
        composable("HomeworkTodo") {
            StudyScreen(section = "todo", onBack = { nav.popBackStack() })
        }
        composable("FormulaLookup") {
            StudyScreen(section = "formula", onBack = { nav.popBackStack() })
        }
        composable("StudyResources") {
            StudyScreen(section = "resources", onBack = { nav.popBackStack() })
        }
        composable("ZzuPocket") {
            ZzuPocketScreen(onBack = { nav.popBackStack() })
        }
        composable("RunShot") {
            RunShotScreen(onBack = { nav.popBackStack() })
        }
        composable("Study") {
            StudyScreen(onBack = { nav.popBackStack() })
        }
        composable("WordBook") {
            WordBookScreen(onBack = { nav.popBackStack() })
        }
        RouteRegistry.all.forEach { e ->
            composable(e.route) {
                when (e.route) {
                    "AccountNotifications" -> AccountNotificationsScreen(onLogin = { nav.navigate("LoginRegister") })
                    "Aes" -> AesScreen()
                    "AggregatedImageSearch" -> AggregatedImageSearchScreen()
                    "AggregatedWallpaper" -> AggregatedWallpaperScreen()
                    "AiHotNews" -> AiNewsScreen(latest = false)
                    "AiLatestNews" -> AiNewsScreen(latest = true)
                    "AiModelRanking" -> AiRankScreen()
                    "AiSearch" -> AiSearchScreen()
                    "AnimeHub" -> AnimeHubScreen()
                    "AnimeHubBrowse" -> AnimeHubSearchScreen(browse = true)
                    "AnimeHubCalendar" -> AnimeHubCalendarScreen()
                    "AnimeHubSearch" -> AnimeHubSearchScreen(browse = false)
                    "AnimeRanking" -> AnimeRankingScreen()
                    "AnimeUpdates" -> AnimeUpdatesScreen()
                    "AnimeWallCraft" -> WallpaperSourceScreen(route = "AnimeWallCraft")
                    "AntutuRanking" -> AntutuRankingScreen()
                    "AosiWallpaper" -> WallpaperSourceScreen(route = "AosiWallpaper")
                    "AppManager" -> AppManagerScreen()
                    "AppSearch" -> AppSearchScreen()
                    "AppStore" -> AppStoreScreen()
                    "AppStoreSearch" -> AppStoreScreen()
                    "AppleSerial" -> AppleSerialScreen()
                    "Arst" -> WallpaperSourceScreen(route = "Arst")
                    "AsciiArt" -> AsciiArtScreen()
                    "AudioCoverExtractor" -> AudioCoverExtractorScreen()
                    "AvatarList" -> AvatarListScreen()
                    "AvatarModeration" -> AvatarModerationScreen()
                    "Backiee" -> LabWallpaperScreen(route = "Backiee")
                    "BaijiMusic" -> LabMusicScreen(route = "BaijiMusic")
                    "BasiGallery" -> WallpaperSourceScreen(route = "BasiGallery")
                    "BasicCalculator" -> CalculatorScreen()
                    "BatteryLifeRanking" -> SocpkScreen(route = "BatteryLifeRanking")
                    "BeadPattern" -> BeadScreen()
                    "BiliLogin" -> BiliLoginScreen()
                    "BiliParse" -> BiliParseScreen()
                    "BilibiliAnimeRank" -> BilibiliAnimeRankScreen()
                    "BingWallpaper" -> BingWallpaperScreen()
                    "BloodType" -> BloodScreen()
                    "Bmi" -> BmiScreen()
                    "BoxOffice" -> BoxOfficeScreen()
                    "Butterfly" -> ButterflyScreen()
                    "ButtonGroupsDemo" -> ButtonGroupsDemoScreen()
                    "CacheManagement" -> CacheScreen()
                    "Calculator" -> CalculatorScreen()
                    "Calendar" -> CalendarScreen()
                    "CarRanking" -> CarRankScreen()
                    "CarouselTest" -> CarouselDemoScreen()
                    "CatBreed" -> CatBreedScreen()
                    "CatBreedAnatomy" -> CatAnatomyScreen()
                    "CatBreedFeed" -> CatFeedScreen()
                    "CatBreedFood" -> CatFoodScreen()
                    "CatBreedSearch" -> CatBreedScreen()
                    "Cctv" -> CctvScreen()
                    "ChecksumTool" -> ChecksumScreen()
                    "ChinaBoxOffice" -> ChinaBoxOfficeScreen()
                    "ChineseGibberish" -> ChineseGibberishScreen()
                    "ChinesePainting" -> ChinesePaintingScreen()
                    "ChinesePinyin" -> ChinesePinyinScreen()
                    "CnuVision" -> CnuVisionScreen()
                    "CodePreviewCard" -> CodePreviewCardScreen()
                    "ColorCodeConvert" -> ColorCodeConvertScreen()
                    "ColorPalette" -> ColorPaletteScreen()
                    "ColorPickerTool" -> ColorPickerToolScreen()
                    "Comic" -> ComicHomeScreen()
                    "ComicHome" -> ComicHomeScreen()
                    "ComicHomeSearch" -> ComicSearchScreen()
                    "ComicSearch" -> ComicSearchScreen()
                    "Compass" -> CompassScreen()
                    "ComponentLibrary" -> ComponentLibraryScreen()
                    "Contributor" -> ContributorScreen()
                    "Cookbook" -> CookbookScreen()
                    "CookbookSearch" -> CookbookScreen()
                    "CookieManager" -> CookieScreen()
                    "Craft" -> WallpaperSourceScreen(route = "Craft")
                    "Cs2" -> Cs2Screen()
                    "CurrencyConvert" -> CurrencyConvertScreen()
                    "CurvesTool" -> CurvesToolScreen()
                    "DailyBrief" -> DailyBriefScreen()
                    "DailyEnglish" -> DailyEnglishScreen()
                    "Danmaku" -> DanmakuScreen()
                    "DataCard" -> DataCardScreen()
                    "DebugDemoList" -> DebugDemoListScreen(onNavigate = { nav.navigate(it) })
                    "Decibel" -> DecibelScreen()
                    "DeltaDailyPassword" -> DeltaDailyPasswordScreen()
                    "DeviceInfo" -> DeviceInfoScreen()
                    "Dogfight" -> DogfightScreen()
                    "Donate" -> DonateScreen()
                    "DouyinAvatar" -> DouyinAvatarScreen()
                    "DouyinParse" -> DouyinParseScreen()
                    "DownloadManager" -> DownloadScreen(onBack = { nav.popBackStack() })
                    "DrawingBoard" -> DrawingBoardScreen()
                    "DrumPad" -> DrumPadScreen()
                    "EarthquakeCatalog" -> QuakeScreen()
                    "EncodeDecode" -> EncodeScreen()
                    "EpicFreeGames" -> EpicFreeGamesScreen()
                    "Esports" -> EsportsScreen()
                    "ExifTool" -> ExifToolScreen()
                    "Expert" -> WallpaperSourceScreen(route = "Expert")
                    "FilterStudio" -> FilterStudioScreen()
                    "FinanceCalculator" -> FinanceCalculatorScreen()
                    "Fitness" -> FitnessScreen()
                    "FlingTrainer" -> FlingTrainerScreen()
                    "Focus" -> FocusScreen()
                    "FontWeightTest" -> FontWeightScreen()
                    "FourInRow" -> FourInRowScreen()
                    "FreeCollageTool" -> FreeCollageToolScreen()
                    "FunReceipt" -> FunReceiptScreen()
                    "FunctionSearch" -> FunctionSearchScreen(onNavigate = { nav.navigate(it) })
                    "G123" -> G123Screen()
                    "Game2048" -> Game2048Screen()
                    "GanZhi" -> GanZhiScreen()
                    "GarbageClassification" -> GarbageScreen()
                    "GaussianBlur" -> GaussianBlurScreen()
                    "GithubAvatar" -> GithubAvatarScreen()
                    "GithubLogin" -> GithubLoginScreen()
                    "GithubStore" -> GithubStoreScreen()
                    "GithubStoreSearch" -> GithubStoreScreen()
                    "GithubWall" -> WallpaperSourceScreen(route = "GithubWall")
                    "GoldPrice" -> GoldScreen()
                    "GradientReference" -> GradientReferenceScreen()
                    "GradientTool" -> GradientScreen()
                    "GridCut" -> GridCutScreen()
                    "Hachimi" -> HachimiScreen()
                    "HachimiSearch" -> HachimiScreen()
                    "Help" -> HelpScreen()
                    "HiddenSettings" -> HiddenSettingsScreen()
                    "HighwayTraffic" -> HighwayScreen()
                    "HistoryToday" -> HistoryScreen()
                    "Hitokoto" -> HitokotoScreen()
                    "Hive" -> WallpaperSourceScreen(route = "Hive")
                    "HolidayCountdown" -> HolidayCountdownScreen()
                    "Home" -> HomeScreen(onNavigate = { nav.navigate(it) })
                    "Horoscope" -> HoroscopeScreen()
                    "HotList" -> HotListScreen()
                    "IconExport" -> IconExportScreen()
                    "ImageCipherTool" -> ImageCipherScreen()
                    "ImageCollection" -> WallpaperSourceScreen(route = "ImageCollection")
                    "ImageColorPicker" -> ImageColorPickerScreen()
                    "ImageCompare" -> ImageCompareScreen()
                    "ImageCompress" -> ImageCompressScreen()
                    "ImageFormatConvert" -> ImageFormatScreen()
                    "ImageHistogram" -> ImageHistogramScreen()
                    "ImageHost" -> ImageHostScreen()
                    "ImageMetadata" -> ImageMetadataScreen()
                    "ImageScramble" -> ImageScrambleScreen()
                    "ImageStitch" -> ImageStitchScreen()
                    "ImageThemeColor" -> ImageThemeColorScreen()
                    "Infringement" -> InfringementScreen()
                    "InviteFriends" -> InviteFriendsScreen(onLogin = { nav.navigate("LoginRegister") })
                    "IoWallpaper" -> WallpaperSourceScreen(route = "IoWallpaper")
                    "IsometricIsland" -> IsometricScreen()
                    "Jiyao" -> JiyaoScreen()
                    "JsonEditor" -> JsonEditorScreen()
                    "JumpGame" -> JumpGameScreen()
                    "Junpin" -> JunpinScreen()
                    "Kaomoji" -> KaomojiScreen()
                    "Kinship" -> KinshipScreen()
                    "LengthConvert" -> LengthConvertScreen()
                    "License" -> LicenseScreen()
                    "LoginRegister" -> LoginRegisterScreen()
                    "LottiePicker" -> LottiePickerScreen()
                    "Market" -> MarketScreen()
                    "MarketSearch" -> MarketSearchScreen()
                    "MazeGenerator" -> MazeScreen()
                    "Mbti" -> MbtiScreen()
                    "MbtiQuiz" -> MbtiScreen()
                    "MbtiTypes" -> MbtiScreen()
                    "McVersion" -> McVersionScreen()
                    "Md3ColorReference" -> Md3ColorReferenceScreen()
                    "Media" -> FreeMovieScreen()
                    "Live" -> LiveScreen(onBack = { nav.popBackStack() })
                    "MediaTools" -> MediaToolsScreen()
                    "Membership" -> MembershipScreen()
                    "MemeGenerator" -> MemeNameScreen()
                    "Memory" -> WallpaperSourceScreen(route = "Memory")
                    "MetalDetector" -> MetalDetectorScreen()
                    "Metronome" -> MetronomeScreen()
                    "MgWallpaper" -> LabWallpaperScreen(route = "MgWallpaper")
                    "Minesweeper" -> MinesweeperScreen()
                    "MmNews" -> MmNewsScreen()
                    "ModelLeaderboard" -> ModelLeaderboardScreen()
                    "Momo" -> MomoScreen()
                    "MorseCode" -> MorseScreen()
                    "MovieGrid" -> MovieGridScreen()
                    "MovieSourceSettings" -> MovieSourcesScreen()
                    "Music2Search" -> LabMusicScreen(route = "Music2Search")
                    "Music3Search" -> LabMusicScreen(route = "Music3Search")
                    "MusicHub" -> MusicHubScreen()
                    "MusicSearch" -> LabMusicScreen(route = "MusicSearch")
                    "NmcWeather" -> NmcWeatherScreen()
                    "NoteList" -> NoteScreen()
                    "NovelHotList" -> NovelHotListScreen()
                    "NumberScript" -> NumberScriptScreen()
                    "OfficialGroups" -> OfficialGroupsScreen()
                    "OneStroke" -> OneStrokeScreen()
                    "OpenApk" -> OpenApkScreen()
                    "OpenApkSearch" -> OpenApkScreen()
                    "OriginalComponents" -> OriginalComponentsScreen()
                    "PaletteCard" -> PaletteCardScreen()
                    "PaperBox" -> PaperBoxScreen()
                    "Parse1" -> Parse1Screen()
                    "Parse10" -> Parse10Screen()
                    "Parse11" -> Parse11Screen()
                    "Parse2" -> Parse2Screen()
                    "Parse3" -> Parse3Screen()
                    "Parse5" -> Parse5Screen()
                    "Parse6Spapi" -> Parse6Screen()
                    "Parse7" -> Parse7Screen()
                    "Parse8" -> Parse8Screen()
                    "Parse9" -> Parse9Screen()
                    "PasswordGenerator" -> PasswordScreen()
                    "PdfList" -> PdfListScreen()
                    "PdfTools" -> PdfToolsScreen()
                    "PeriodicTable" -> PeriodicScreen()
                    "Phone" -> WallpaperSourceScreen(route = "Phone")
                    "Piano" -> PianoScreen()
                    "Pic" -> WallpaperSourceScreen(route = "Pic")
                    "PicSearch" -> BingImageSearchScreen(title = "Pic 壁纸搜索", querySuffix = "壁纸 4k", sourceLabel = "Bing 图片")
                    "Picks" -> WallpaperSourceScreen(route = "Picks")
                    "PixelPlanet" -> PixelPlanetScreen()
                    "PixelSvgTool" -> PixelSvgToolScreen()
                    "Poetry" -> PoetryScreen()
                    "PointsDetail" -> PointsDetailScreen(onLogin = { nav.navigate("LoginRegister") })
                    "PointsLeaderboard" -> PointsLeaderboardScreen(onLogin = { nav.navigate("LoginRegister") })
                    "PointsLedger" -> PointsLedgerScreen(onLogin = { nav.navigate("LoginRegister") })
                    "PolaroidStory" -> PolaroidStoryScreen()
                    "ProceduralPlant" -> ProceduralPlantScreen()
                    "Profile" -> ProfileScreen(onLogin = { nav.navigate("LoginRegister") }, onNavigate = { nav.navigate(it) })
                    "Proverb" -> ProverbScreen()
                    "Qingxin" -> WallpaperSourceScreen(route = "Qingxin")
                    "QqAvatar" -> QqAvatarScreen()
                    "QrCode" -> QrCodeScreen()
                    "Radio" -> RadioScreen()
                    "RadixConvert" -> RadixScreen()
                    "RandomBoy" -> RandomBoyImageScreen()
                    "RandomGirl" -> RandomGirlScreen()
                    "RandomGirlImage" -> RandomBoyImageScreen()
                    "RandomNumber" -> RandomNumberScreen()
                    "RandomWheel" -> RandomWheelScreen()
                    "RatingRank" -> RatingRankScreen()
                    "ReactionTest" -> ReactionTestScreen()
                    "ReferenceColor" -> ReferenceColorScreen()
                    "RetroGame" -> RetroGameScreen()
                    "RetroGameSearch" -> BingImageSearchScreen(title = "怀旧游戏搜索", querySuffix = "游戏 壁纸", sourceLabel = "Bing 图片")
                    "RetroSfx" -> RetroSfxScreen()
                    "RickAndMorty" -> RickMortyScreen()
                    "RssHome" -> RssScreen()
                    "RssStarred" -> RssStarredScreen()
                    "Ruler" -> RulerScreen()
                    "ScienceNews" -> ScienceNewsScreen()
                    "Scoreboard" -> ScoreboardScreen()
                    "ScraftWall" -> WallpaperSourceScreen(route = "ScraftWall")
                    "ScreenInfo" -> ScreenInfoScreen()
                    "ScreenshotFrame" -> ScreenshotFrameScreen()
                    "SeasonalAnime" -> SeasonalAnimeScreen()
                    "Settings" -> SettingsScreen(onNavigate = { nav.navigate(it) })
                    "ShenghuoChangshi" -> ShenghuoChangshiScreen()
                    "SlopeGauge" -> SlopeGaugeScreen()
                    "Snake" -> SnakeScreen()
                    "SnapScaffoldDemo" -> SnapScaffoldDemoScreen()
                    "Socpk3dmark" -> SocpkScreen(route = "Socpk3dmark")
                    "SocpkCpu" -> SocpkScreen(route = "SocpkCpu")
                    "SocpkCpuEfficiency" -> SocpkScreen(route = "SocpkCpuEfficiency")
                    "SocpkGeekbench5" -> SocpkScreen(route = "SocpkGeekbench5")
                    "SocpkGeekbench6" -> SocpkScreen(route = "SocpkGeekbench6")
                    "SocpkGfxbench5" -> SocpkScreen(route = "SocpkGfxbench5")
                    "SocpkGpu" -> SocpkScreen(route = "SocpkGpu")
                    "SocpkOverall" -> SocpkScreen(route = "SocpkOverall")
                    "SolidColor" -> SolidColorScreen()
                    "Spirograph" -> SpirographScreen()
                    "Spot" -> WallpaperSourceScreen(route = "Spot")
                    "Stereogram" -> StereogramScreen()
                    "Sticker" -> StickerScreen()
                    "StickerSearch" -> StickerSearchScreen()
                    "StickerTop" -> StickerTopScreen()
                    "StickerWorkshop" -> StickerWorkshopScreen()
                    "Stokie" -> WallpaperSourceScreen(route = "Stokie")
                    "Stopwatch" -> StopwatchScreen()
                    "StoryDice" -> StoryDiceScreen()
                    "Superpower" -> SuperpowerScreen()
                    "Switch520" -> Switch520Screen()
                    "Switch520Search" -> Switch520SearchScreen()
                    "SymmetricDrawing" -> SymmetricDrawingScreen()
                    "SystemMonitor" -> SystemMonitorScreen()
                    "TechBlog" -> TechBlogScreen()
                    "TextEditor" -> TextEditorScreen()
                    "TextReview" -> TextReviewScreen()
                    "TextureTool" -> TextureScreen()
                    "ThemeDownload" -> ThemeDownloadScreen()
                    "TianyuanZhiyi" -> TianyuanZhiyiScreen()
                    "TiboResets" -> TiboScreen()
                    "TimeScreen" -> TimeScreen()
                    "Titan" -> LabWallpaperScreen(route = "Titan")
                    "ToolbarDemo" -> ToolbarDemoScreen()
                    "Translate" -> TranslateScreen()
                    "DaFeiYuLevels" -> DaFeiYuLevelsScreen(onLogin = { nav.navigate("LoginRegister") })
                    "DaFeiYuWallpaper" -> DaFeiYuWallpaperScreen()
                    "UnWallpaper" -> WallpaperSourceScreen(route = "UnWallpaper")
                    "UniversalWallpaper" -> UniversalWallpaperScreen()
                    "Unsplash" -> WallpaperSourceScreen(route = "Unsplash")
                    "UsStockDaily" -> UsStockDailyScreen()
                    "VerticalTabTest" -> VerticalTabTestScreen()
                    "Vibrator" -> VibratorScreen()
                    "VideoTest" -> VideoTestScreen()
                    "VideoToLive" -> VideoToLiveScreen()
                    "VoiceGenerator" -> VoiceGeneratorScreen()
                    "VolumeConvert" -> VolumeConvertScreen()
                    "Walli" -> WallpaperSourceScreen(route = "Walli")
                    "Wallpaper2D" -> LabWallpaperScreen(route = "Wallpaper2D")
                    "WallpaperCategory" -> WallpaperSourceScreen(route = "WallpaperCategory")
                    "WallpaperHome" -> WallpaperScreen(lock = false)
                    "WallpaperLock" -> WallpaperScreen(lock = true)
                    "WallpaperUpload" -> WallpaperUploadScreen()
                    "WallpaperWall" -> WallpaperSourceScreen(route = "WallpaperWall")
                    "WallpaperWallSearch" -> BingImageSearchScreen(title = "壁纸墙搜索", querySuffix = "壁纸", sourceLabel = "Bing 图片")
                    "Wallspic" -> WallpaperSourceScreen(route = "Wallspic")
                    "WatchHistory" -> WatchHistoryScreen()
                    "Watermark" -> WatermarkScreen()
                    "Weather" -> WeatherScreen()
                    "WebSource" -> WebSourceScreen()
                    "WebsitePing" -> WebsitePingScreen()
                    "WechatAlbum" -> WechatAlbumScreen()
                    "WeightConvert" -> WeightConvertScreen()
                    "WelcomePage" -> WelcomePageScreen(onEnter = { nav.navigate("Home") })
                    "WenAn" -> WenAnScreen()
                    "WhatToEat" -> WhatToEatScreen()
                    "WordCloud" -> WordCloudScreen()
                    "WordSearch" -> WordSearchScreen()
                    "WorldTime" -> WorldTimeScreen()
                    "XiaomiRom" -> XiaomiRomScreen()
                    "YutuWallpaper" -> WallpaperSourceScreen(route = "YutuWallpaper")
                    "ZeFengWallpaper" -> WallpaperSourceScreen(route = "ZeFengWallpaper")
                    "ZiWei" -> ZiWeiScreen()
                    // VLink 聚合板块：内嵌网页入口
                    "NetDiskSearch" -> NetDiskSearchScreen(onBack = { nav.popBackStack() })
                    "WebGames" -> WebGamesScreen(onBack = { nav.popBackStack() })
                    "WebTools" -> WebToolsScreen(onBack = { nav.popBackStack() })
                    "WallpaperSites" -> WallpaperSitesScreen(onBack = { nav.popBackStack() })
                    // 27 个早期漏注册的新增工具
                    "DailyNews" -> DailyNewsScreen()
                    "PolaroidCollage" -> PolaroidStoryScreen()
                    "SuijiRenshe", "Caihongpi", "Tiangou", "Dujitang", "Xiaohua", "Zhanan",
                    "Ruozhiba", "Brainteasers", "Shijing", "Yuanshen", "Wenrou", "Saying" -> {
                        val titles = mapOf(
                            "SuijiRenshe" to "随机人设", "Caihongpi" to "随机彩虹屁",
                            "Tiangou" to "舔狗日记", "Dujitang" to "毒鸡汤",
                            "Xiaohua" to "冷笑话", "Zhanan" to "渣男语录",
                            "Ruozhiba" to "弱智吧", "Brainteasers" to "脑筋急转弯",
                            "Shijing" to "诗经", "Yuanshen" to "原神语录",
                            "Wenrou" to "温柔语录", "Saying" to "每日一句",
                        )
                        val title = titles[e.route] ?: e.title
                        val url = InspireKit.DIALOG_FEATURES.firstOrNull { it.title == title }?.url
                            ?: InspireKit.DIALOG_FEATURES.first().url
                        ApiQuoteScreen(title = title, url = url)
                    }
                    else -> PlaceholderScreen(e)
                }
            }
        }
                }
            }
            if (currentRoute in shellTabRoutes && !imeVisible) {
                Box(Modifier.navigationBarsPadding()) {
                    ShellBottomBar(current = currentRoute) { target -> switchTab(target) }
                }
            }
        }
        }
        // 音乐迷你悬浮窗：离开音乐页后悬浮在任意工具页面上方；
        // 小说阅读等纯文字界面由系统媒体胶囊接管，不显示 App 内悬浮窗
        if (currentRoute != "MusicHub" && !com.dafeiyu.toolsapp.feature.recommend.music.MusicFloatVisibility.suppressed.value) {
            MusicFloatingWindow(onOpenPlayer = { MusicPlaybackCore.openPlayerRequest.intValue++ })
        }
    }
}
