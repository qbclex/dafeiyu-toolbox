package io.legado.app.ui.book.read

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.dafeiyu.toolsapp.feature.culture.novel.FontManager
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.model.ReadBook
import io.legado.app.model.ReaderBridge
import java.util.Locale
import kotlin.math.roundToInt

/** 阅读界面当前打开的面板。 */
enum class ReaderPanel {
    STYLE, SETTINGS, CHAPTERS, FONT, PADDING, CLICK_ZONES, CUSTOM_BG,
    MORE, SEARCH, REPLACE, TTS, BOOKMARK, SOURCES,
}

/** 全文搜索结果项。 */
data class ReaderSearchHit(
    val chapterIndex: Int,
    val chapterTitle: String,
    val snippet: String,
)

/** 阅读界面 UI 状态（由 ReadBookActivity 持有，Compose 只读/改这里的状态）。 */
class ReaderUiState {
    var menuVisible by mutableStateOf(false)
    var panel by mutableStateOf<ReaderPanel?>(null)
    var fontVersion by mutableIntStateOf(0)
    var settingsTick by mutableIntStateOf(0)
    var isNight by mutableStateOf(false)
    var autoPage by mutableStateOf(false)
    var brightness by mutableFloatStateOf(0.6f)
    var autoBrightness by mutableStateOf(false)

    // 页码同步
    var currentPage by mutableIntStateOf(0)
    var pageCount by mutableIntStateOf(1)
    var pageTick by mutableIntStateOf(0)

    // 全文搜索
    var searchQuery by mutableStateOf("")
    var searchResults by mutableStateOf<List<ReaderSearchHit>>(emptyList())
    var searching by mutableStateOf(false)
    var searchProgress by mutableStateOf("")

    // 换源
    var sourceOptions by mutableStateOf<List<ReaderBridge.SourceOption>>(emptyList())
    var sourcesLoading by mutableStateOf(false)

    // 朗读
    var ttsPlaying by mutableStateOf(false)
    var ttsSpeaking by mutableStateOf(false)
    var ttsReady by mutableStateOf(false)
    var ttsUnavailable by mutableStateOf(false)
    var ttsRate by mutableFloatStateOf(1f)
    var ttsAutoNext by mutableStateOf(true)

    // 其它面板刷新
    var bookmarkTick by mutableIntStateOf(0)
    var replaceTick by mutableIntStateOf(0)
    var zhTick by mutableIntStateOf(0)
}

/** 颜色与背景预设（对齐 legado-E 界面面板的圆形色卡）。 */
data class ReaderColorPreset(
    val name: String,
    val bg: Int,
    val text: Int,
    val title: Int,
    val night: Boolean = false,
)

val READER_COLOR_PRESETS = listOf(
    ReaderColorPreset("微信读书", 0xFFC0EDC6.toInt(), 0xFF1B2A1F.toInt(), 0xFF142016.toInt()),
    ReaderColorPreset("预设1", 0xFFF8EEDC.toInt(), 0xFF3A2F1E.toInt(), 0xFF2B2215.toInt()),
    ReaderColorPreset("预设2", 0xFFE8D3B0.toInt(), 0xFF3A2F1E.toInt(), 0xFF2B2215.toInt()),
    ReaderColorPreset("预设3", 0xFFC0EDC6.toInt(), 0xFF1B2A1F.toInt(), 0xFF142016.toInt()),
    ReaderColorPreset("预设4", 0xFFE8DDF5.toInt(), 0xFF2E2438.toInt(), 0xFF211A2A.toInt()),
    ReaderColorPreset("预设5", 0xFFCFE3F7.toInt(), 0xFF1E2F42.toInt(), 0xFF152232.toInt()),
)

/** 设置面板中点击区域可循环的动作（含义与 ReadView.click 一致）。 */
val CLICK_ACTIONS = listOf(
    0 to "菜单",
    1 to "下一页",
    2 to "上一页",
    3 to "下一章",
    4 to "上一章",
    7 to "添加书签",
    9 to "替换净化",
    10 to "目录",
    11 to "全文搜索",
    13 to "朗读",
    8 to "无操作",
)

val CLICK_ZONE_NAMES = listOf("左上", "中上", "右上", "左中", "中间", "右中", "左下", "中下", "右下")

private val Accent = Color(0xFFE53935)
private val TopBarColor = Color(0xFF795548)
private val LightSheet = Color(0xFFF2F2F2)
private val DarkSheet = Color(0xFF2A2A2A)

fun isLightColor(color: Int): Boolean = ColorUtils.calculateLuminance(color) > 0.5

private fun fmt1(value: Float): String = String.format(Locale.US, "%.1f", value)

// ---------------------------------------------------------------- 手势辅助

@Composable
private fun Modifier.tap(onTap: () -> Unit): Modifier {
    val current by rememberUpdatedState(onTap)
    return pointerInput(Unit) { detectTapGestures { current() } }
}

@Composable
private fun Modifier.tapAndLong(onTap: () -> Unit, onLong: () -> Unit): Modifier {
    val curTap by rememberUpdatedState(onTap)
    val curLong by rememberUpdatedState(onLong)
    return pointerInput(Unit) {
        detectTapGestures(
            onTap = { curTap() },
            onLongPress = { curLong() },
        )
    }
}

// ---------------------------------------------------------------- 入口

@Composable
fun ReaderOverlay(activity: ReadBookActivity, ui: ReaderUiState) {
    // 读取 ui.isNight，夜间/白天切换时菜单与面板配色一起刷新
    val night = ui.isNight
    val sheetBg = if (night) DarkSheet else LightSheet
    val sheetText = if (night) Color(0xFFDADADA) else Color(0xFF1B1B1B)
    Box(Modifier.fillMaxSize()) {
        if (ui.menuVisible) {
            ReaderMenu(activity, ui, sheetBg, sheetText)
        }
        when (ui.panel) {
            ReaderPanel.STYLE -> StylePanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.SETTINGS -> SettingsPanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.CHAPTERS -> ChapterPanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.FONT -> FontPanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.PADDING -> PaddingPanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.CLICK_ZONES -> ClickZonesPanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.CUSTOM_BG -> CustomBgPanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.MORE -> MorePanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.SEARCH -> SearchPanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.REPLACE -> ReplacePanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.TTS -> TtsPanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.BOOKMARK -> BookmarkPanel(activity, ui, sheetBg, sheetText)
            ReaderPanel.SOURCES -> SourcesPanel(activity, ui, sheetBg, sheetText)
            null -> Unit
        }
    }
}

// ---------------------------------------------------------------- 主菜单

@Composable
private fun ReaderMenu(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    Box(Modifier.fillMaxSize()) {
        // 点击空白处收起菜单
        Box(Modifier.fillMaxSize().tap { ui.menuVisible = false })

        // 顶部标题栏
        Row(
            Modifier.align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(TopBarColor)
                .tap { }
                .padding(horizontal = 4.dp)
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButtonFlat(Icons.Rounded.ArrowBack, Color.White) { activity.finish() }
            Text(
                text = activity.currentBookTitle,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            )
            IconButtonFlat(Icons.Rounded.SwapHoriz, Color.White) {
                ui.menuVisible = false
                ui.panel = ReaderPanel.SOURCES
                activity.refreshSourceOptions()
            }
            IconButtonFlat(Icons.Rounded.MoreVert, Color.White) {
                ui.menuVisible = false
                ui.panel = ReaderPanel.MORE
            }
        }

        // 左侧亮度调节条
        if (AppConfig.showBrightnessView) {
            BrightnessBar(activity, ui, Modifier.align(Alignment.CenterStart).padding(start = 10.dp))
        }

        // 底部操作区
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleFab(Icons.Rounded.Search) {
                    ui.menuVisible = false
                    ui.panel = ReaderPanel.SEARCH
                }
                CircleFab(
                    if (ui.autoPage) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
                ) { activity.toggleAutoPage() }
                CircleFab(Icons.Rounded.FindReplace) {
                    ui.menuVisible = false
                    ui.panel = ReaderPanel.REPLACE
                }
                CircleFab(
                    if (ui.isNight) Icons.Rounded.LightMode else Icons.Rounded.DarkMode
                ) { activity.toggleNightMode() }
            }
            BottomMenuBar(activity, ui, sheetBg, sheetText)
        }
    }
}

@Composable
private fun IconButtonFlat(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).tap { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun CircleFab(icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(Color(0xFFF4F4F4))
            .tap { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF333333), modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun BrightnessBar(activity: ReadBookActivity, ui: ReaderUiState, modifier: Modifier = Modifier) {
    Column(
        modifier.width(38.dp)
            .height(250.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(Color.White.copy(alpha = 0.55f))
            .tap { }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Rounded.WbSunny,
            contentDescription = "亮度",
            tint = if (ui.autoBrightness) Color(0xFF9E9E9E) else Accent,
            modifier = Modifier.size(20.dp),
        )
        VerticalSlider(
            value = ui.brightness,
            enabled = !ui.autoBrightness,
            onValueChange = { v -> activity.setBrightness(v) },
            accent = Accent,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        )
        Box(Modifier.size(30.dp).tap { activity.setAutoBrightness(!ui.autoBrightness) }, contentAlignment = Alignment.Center) {
            Icon(
                Icons.Rounded.BrightnessAuto,
                contentDescription = "跟随系统亮度",
                tint = if (ui.autoBrightness) Accent else Color(0xFF333333),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun BottomMenuBar(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val chapterIndex = activity.currentChapterIndex
    val chapterCount = activity.chapterCount
    // 读取 pageTick 保证翻页后页码状态同步
    val pageCount = ui.pageCount.coerceAtLeast(1)
    val syncedPage = ui.currentPage.coerceIn(0, pageCount - 1)
    var dragPage by remember { mutableStateOf<Float?>(null) }
    val pageFloat = dragPage ?: syncedPage.toFloat()

    Column(Modifier.fillMaxWidth().background(sheetBg).tap { }.padding(top = 4.dp, bottom = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(46.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "上一章",
                color = if (chapterIndex > 0) sheetText.copy(alpha = 0.85f) else sheetText.copy(alpha = 0.3f),
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 4.dp).tap {
                    if (chapterIndex > 0) activity.jumpToChapter(chapterIndex - 1)
                },
            )
            HgSliderRaw(
                value = pageFloat,
                range = 0f..(pageCount - 1).coerceAtLeast(1).toFloat(),
                enabled = pageCount > 1,
                accent = Accent,
                onValueChange = { dragPage = it.roundToInt().toFloat() },
                onValueChangeFinished = {
                    val target = (dragPage ?: syncedPage.toFloat()).roundToInt()
                    dragPage = null
                    activity.jumpToPage(target)
                },
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp).height(26.dp),
            )
            Text(
                "下一章",
                color = if (chapterIndex < chapterCount - 1) sheetText.copy(alpha = 0.85f) else sheetText.copy(alpha = 0.3f),
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 4.dp).tap {
                    if (chapterIndex < chapterCount - 1) activity.jumpToChapter(chapterIndex + 1)
                },
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp)) {
            BottomMenuItem(Icons.Rounded.MenuBook, "目录", sheetText, Modifier.weight(1f)) {
                ui.menuVisible = false
                ui.panel = ReaderPanel.CHAPTERS
            }
            BottomMenuItem(
                if (ui.ttsPlaying) Icons.Rounded.Pause else Icons.Rounded.RecordVoiceOver,
                if (ui.ttsPlaying) "朗读中" else "朗读",
                sheetText,
                Modifier.weight(1f),
            ) {
                ui.menuVisible = false
                ui.panel = ReaderPanel.TTS
                if (!ui.ttsPlaying) activity.startTts()
            }
            BottomMenuItem(Icons.Rounded.TextFields, "界面", sheetText, Modifier.weight(1f)) {
                ui.menuVisible = false
                ui.panel = ReaderPanel.STYLE
            }
            BottomMenuItem(Icons.Rounded.Settings, "设置", sheetText, Modifier.weight(1f)) {
                ui.menuVisible = false
                ui.panel = ReaderPanel.SETTINGS
            }
        }
    }
}

@Composable
private fun BottomMenuItem(icon: ImageVector, label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.tap { onClick() }.padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = color, fontSize = 12.sp)
    }
}

// ---------------------------------------------------------------- 界面（排版）面板

@Composable
private fun StylePanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val scroll = rememberScrollState()

    var textSize by remember { mutableIntStateOf(ReadBookConfig.textSize) }
    var letterProgress by remember { mutableIntStateOf((ReadBookConfig.letterSpacing * 100).roundToInt() + 50) }
    var lineProgress by remember { mutableIntStateOf(ReadBookConfig.lineSpacingExtra) }
    var paraProgress by remember { mutableIntStateOf(ReadBookConfig.paragraphSpacing) }
    var pageAnim by remember { mutableIntStateOf(ReadBookConfig.pageAnim) }
    var bgColor by remember { mutableIntStateOf(ReadBookConfig.bgMeanColor) }
    var styleSel by remember { mutableIntStateOf(ReadBookConfig.styleSelect) }
    var shareLayout by remember { mutableStateOf(ReadBookConfig.shareLayout) }
    var bold by remember { mutableIntStateOf(ReadBookConfig.textBold) }
    var indent by remember { mutableIntStateOf(indentLevel(ReadBookConfig.paragraphIndent)) }
    var tick by remember { mutableIntStateOf(0) }
    // 读取外部变更（简繁 / 字体 / 背景）后刷新
    val zhTick = ui.zhTick
    val fontTick = ui.fontVersion
    val zhLabel = ReaderContentTools.zhMode().let { ZhMode.label(it) }
    if (zhTick < 0 || fontTick < 0) tick++

    fun changed() {
        tick++
        activity.scheduleApply()
    }

    BottomSheet(sheetBg, onDismiss = { ui.panel = null }) {
        Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(bottom = 16.dp)) {
            // 顶部功能键
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StyleChip(listOf("常规", "粗体", "特粗").getOrElse(bold) { "常规" }, sheetText) {
                    bold = (bold + 1) % 3
                    ReadBookConfig.textBold = bold
                    changed()
                }
                Spacer(Modifier.width(12.dp))
                StyleChip("字体", sheetText) { ui.panel = ReaderPanel.FONT }
                Spacer(Modifier.width(12.dp))
                StyleChip("缩进", sheetText) {
                    indent = (indent + 1) % 3
                    ReadBookConfig.paragraphIndent = "　".repeat(indent)
                    changed()
                }
                Spacer(Modifier.width(12.dp))
                StyleChip("简/繁·$zhLabel", sheetText) {
                    activity.cycleZhMode()
                }
                Spacer(Modifier.width(12.dp))
                StyleChip("边距", sheetText) { ui.panel = ReaderPanel.PADDING }
                Spacer(Modifier.width(12.dp))
                StyleChip("信息", sheetText) { activity.showReaderInfo() }
                if (tick < 0) Text("")
            }

            // 排版滑条
            HgSliderRow(
                label = "字号",
                value = textSize.toFloat(),
                range = 12f..40f,
                display = textSize.toString(),
                accent = Accent,
                textColor = sheetText,
                step = 1f,
                onValueChange = {
                    textSize = it.roundToInt()
                    ReadBookConfig.textSize = textSize
                    changed()
                },
            )
            HgSliderRow(
                label = "字距",
                value = letterProgress.toFloat(),
                range = 0f..100f,
                display = fmt1((letterProgress - 50) / 100f),
                accent = Accent,
                textColor = sheetText,
                step = 5f,
                onValueChange = {
                    letterProgress = it.roundToInt()
                    ReadBookConfig.letterSpacing = (letterProgress - 50) / 100f
                    changed()
                },
            )
            HgSliderRow(
                label = "行距",
                value = lineProgress.toFloat(),
                range = 0f..50f,
                display = fmt1(lineProgress / 10f),
                accent = Accent,
                textColor = sheetText,
                step = 1f,
                onValueChange = {
                    lineProgress = it.roundToInt()
                    ReadBookConfig.lineSpacingExtra = lineProgress
                    changed()
                },
            )
            HgSliderRow(
                label = "段距",
                value = paraProgress.toFloat(),
                range = 0f..20f,
                display = fmt1(paraProgress / 10f),
                accent = Accent,
                textColor = sheetText,
                step = 1f,
                onValueChange = {
                    paraProgress = it.roundToInt()
                    ReadBookConfig.paragraphSpacing = paraProgress
                    changed()
                },
            )

            DividerLine(sheetText)

            Text(
                "翻页动画",
                color = sheetText.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            val animNames = listOf("覆盖", "平移", "仿真", "滚动", "无动画")
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                animNames.forEachIndexed { index, name ->
                    val selected = pageAnim == index
                    Box(
                        Modifier.weight(1f)
                            .padding(horizontal = 3.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) Accent else Color.Transparent)
                            .border(1.dp, if (selected) Accent else sheetText.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .tap {
                                pageAnim = index
                                ReadBookConfig.pageAnim = index
                                ReadBook.book?.pageAnim = index
                                activity.onPageAnimChanged()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            name,
                            color = if (selected) Color.White else sheetText,
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            DividerLine(sheetText)

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "颜色与背景（长按自定义）",
                    color = sheetText.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                Text("共用布局", color = sheetText.copy(alpha = 0.85f), fontSize = 12.sp)
                Spacer(Modifier.width(8.dp))
                LegadoSwitch(shareLayout, accent = Accent, offColor = sheetText.copy(alpha = 0.3f)) {
                    shareLayout = it
                    ReadBookConfig.shareLayout = it
                }
            }

            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                READER_COLOR_PRESETS.forEachIndexed { index, preset ->
                    val selected = styleSel == index
                    Column(
                        Modifier.width(64.dp).padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(44.dp)
                                .clip(CircleShape)
                                .background(Color(preset.bg))
                                .border(
                                    if (selected) 3.dp else 1.dp,
                                    if (selected) Accent else sheetText.copy(alpha = 0.35f),
                                    CircleShape,
                                )
                                .tapAndLong(
                                    onTap = {
                                        bgColor = preset.bg
                                        styleSel = index
                                        ReadBookConfig.styleSelect = index
                                        activity.applyReaderColors(preset.bg, preset.text, preset.title, preset.night)
                                    },
                                    onLong = {
                                        styleSel = -1
                                        ui.panel = ReaderPanel.CUSTOM_BG
                                    },
                                ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            preset.name,
                            color = if (selected) Accent else sheetText,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
                Column(
                    Modifier.width(64.dp).padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(44.dp)
                            .clip(CircleShape)
                            .border(1.dp, sheetText.copy(alpha = 0.4f), CircleShape)
                            .tap { ui.panel = ReaderPanel.CUSTOM_BG },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "自定义背景", tint = sheetText, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("自定义", color = sheetText, fontSize = 11.sp)
                }
            }
            if (tick < 0) Text("")
        }
    }
}

private fun indentLevel(indent: String): Int = indent.length.coerceIn(0, 2)

@Composable
private fun StyleChip(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(4.dp))
            .border(1.dp, color.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
            .tap { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(label, color = color, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun DividerLine(textColor: Color) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .height(1.dp).background(textColor.copy(alpha = 0.18f)),
    )
}

@Composable
private fun HgSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    accent: Color,
    textColor: Color,
    step: Float,
    onValueChange: (Float) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp).height(42.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = textColor, fontSize = 14.sp, modifier = Modifier.width(44.dp))
        Box(
            Modifier.size(28.dp).tap {
                onValueChange((value - step).coerceIn(range.start, range.endInclusive))
            },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "减小$label", tint = textColor, modifier = Modifier.size(17.dp))
        }
        HgSliderRaw(
            value = value,
            range = range,
            enabled = true,
            accent = accent,
            onValueChange = onValueChange,
            onValueChangeFinished = {},
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp).height(28.dp),
        )
        Box(
            Modifier.size(28.dp).tap {
                onValueChange((value + step).coerceIn(range.start, range.endInclusive))
            },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "增大$label", tint = textColor, modifier = Modifier.size(17.dp))
        }
        Text(
            display,
            color = textColor.copy(alpha = 0.75f),
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier.width(38.dp).padding(start = 4.dp),
        )
    }
}

/** 水平滑条：红色已选轨道 + 圆点手柄，左右可拖动/点击。 */
@Composable
private fun HgSliderRaw(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    accent: Color,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val thumbRadiusPx = with(density) { 6.dp.toPx() }
    val trackHeightPx = with(density) { 3.dp.toPx() }
    var widthPx by remember { mutableIntStateOf(1) }
    val currentChange by rememberUpdatedState(onValueChange)
    val currentFinish by rememberUpdatedState(onValueChangeFinished)
    val currentEnabled by rememberUpdatedState(enabled)
    val span = (range.endInclusive - range.start).coerceAtLeast(0.0001f)
    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)

    fun updateFromX(x: Float) {
        if (!currentEnabled || widthPx <= 1) return
        val usable = (widthPx - thumbRadiusPx * 2).coerceAtLeast(1f)
        val f = ((x - thumbRadiusPx) / usable).coerceIn(0f, 1f)
        currentChange(range.start + f * span)
    }

    Canvas(
        modifier
            .onSizeChanged { widthPx = it.width }
            .pointerInput(widthPx, range, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    updateFromX(down.position.x)
                    down.consume()
                    drag(down.id) { change ->
                        updateFromX(change.position.x)
                        change.consume()
                    }
                    currentFinish()
                }
            },
    ) {
        val cy = size.height / 2f
        val startX = thumbRadiusPx
        val endX = size.width - thumbRadiusPx
        val thumbX = startX + (endX - startX) * fraction
        val trackColor = if (enabled) Color(0xFF9E9E9E).copy(alpha = 0.45f) else Color(0xFFBDBDBD).copy(alpha = 0.45f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(startX, cy - trackHeightPx / 2f),
            size = Size((endX - startX).coerceAtLeast(0f), trackHeightPx),
            cornerRadius = CornerRadius(trackHeightPx / 2f),
        )
        drawRoundRect(
            color = if (enabled) accent else accent.copy(alpha = 0.35f),
            topLeft = Offset(startX, cy - trackHeightPx / 2f),
            size = Size((thumbX - startX).coerceAtLeast(0f), trackHeightPx),
            cornerRadius = CornerRadius(trackHeightPx / 2f),
        )
        drawCircle(
            color = if (enabled) accent else accent.copy(alpha = 0.45f),
            radius = thumbRadiusPx,
            center = Offset(thumbX, cy),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = thumbRadiusPx * 0.42f,
            center = Offset(thumbX, cy),
        )
    }
}

/** 垂直亮度滑条。 */
@Composable
private fun VerticalSlider(
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val thumbRadiusPx = with(density) { 5.dp.toPx() }
    val trackWidthPx = with(density) { 3.dp.toPx() }
    var heightPx by remember { mutableIntStateOf(1) }
    val currentChange by rememberUpdatedState(onValueChange)
    val currentEnabled by rememberUpdatedState(enabled)

    fun updateFromY(y: Float) {
        if (!currentEnabled || heightPx <= 1) return
        val usable = (heightPx - thumbRadiusPx * 2).coerceAtLeast(1f)
        val f = ((y - thumbRadiusPx) / usable).coerceIn(0f, 1f)
        currentChange(1f - f)
    }

    Canvas(
        modifier
            .onSizeChanged { heightPx = it.height }
            .pointerInput(heightPx, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    updateFromY(down.position.y)
                    down.consume()
                    drag(down.id) { change ->
                        updateFromY(change.position.y)
                        change.consume()
                    }
                }
            },
    ) {
        val cx = size.width / 2f
        val topY = thumbRadiusPx
        val bottomY = size.height - thumbRadiusPx
        val fraction = value.coerceIn(0f, 1f)
        val thumbY = bottomY - (bottomY - topY) * fraction
        val trackColor = Color(0xFF9E9E9E).copy(alpha = 0.45f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(cx - trackWidthPx / 2f, topY),
            size = Size(trackWidthPx, (bottomY - topY).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(trackWidthPx / 2f),
        )
        drawRoundRect(
            color = if (enabled) accent else accent.copy(alpha = 0.3f),
            topLeft = Offset(cx - trackWidthPx / 2f, thumbY),
            size = Size(trackWidthPx, (bottomY - thumbY).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(trackWidthPx / 2f),
        )
        drawCircle(
            color = if (enabled) accent else accent.copy(alpha = 0.35f),
            radius = thumbRadiusPx,
            center = Offset(cx, thumbY),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = thumbRadiusPx * 0.42f,
            center = Offset(cx, thumbY),
        )
    }
}

// ---------------------------------------------------------------- 设置面板

@Composable
private fun SettingsPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val scroll = rememberScrollState()
    val tick = ui.settingsTick
    @Suppress("UNUSED_EXPRESSION")
    tick

    fun changed() {
        ui.settingsTick++
        activity.scheduleApply()
    }

    val doubleLabels = listOf("关闭", "开启", "自动", "自动（平板）")
    val doubleIdx = (AppConfig.doublePageHorizontal.toIntOrNull() ?: 0).coerceIn(0, 3)
    val punctModes = PunctuationCompressMode.entries
    val punctCur = punctModes.indexOf(ReadBookConfig.punctuationCompress).coerceAtLeast(0)

    BottomSheet(sheetBg, onDismiss = { ui.panel = null }, maxHeight = 640.dp) {
        Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(vertical = 6.dp)) {
            SettingsValueRow("屏幕方向", activity.orientationLabel(), sheetText) {
                activity.cycleOrientation()
                ui.settingsTick++
            }
            SettingsValueRow("屏幕常亮", activity.keepLightLabel(), sheetText) {
                activity.cycleKeepLight()
                ui.settingsTick++
            }
            SettingsSwitchRow("隐藏状态栏", ReadBookConfig.hideStatusBar, sheetText) {
                ReadBookConfig.hideStatusBar = it
                ui.settingsTick++
                activity.applySystemBars()
            }
            SettingsSwitchRow("隐藏导航栏", ReadBookConfig.hideNavigationBar, sheetText) {
                ReadBookConfig.hideNavigationBar = it
                ui.settingsTick++
                activity.applySystemBars()
            }
            SettingsSwitchRow("延展到刘海", AppConfig.extendCutout, sheetText) {
                AppConfig.extendCutout = it
                ui.settingsTick++
                activity.applyCutoutMode()
                activity.scheduleApply(120)
            }
            SettingsSwitchRow("边距适配挖孔", AppConfig.paddingDisplayCutouts, sheetText) {
                AppConfig.paddingDisplayCutouts = it
                changed()
            }
            SettingsValueRow("双页水平", doubleLabels[doubleIdx], sheetText) {
                AppConfig.doublePageHorizontal = ((doubleIdx + 1) % 4).toString()
                ui.settingsTick++
                activity.scheduleApply(0)
            }
            SettingsSwitchRow("使用中文排版", ReadBookConfig.useZhLayout, sheetText) {
                ReadBookConfig.useZhLayout = it
                changed()
            }
            SettingsSwitchRow("文字两端对齐", ReadBookConfig.textFullJustify, sheetText) {
                ReadBookConfig.textFullJustify = it
                changed()
            }
            SettingsSwitchRow("文字底部对齐", ReadBookConfig.textBottomJustify, sheetText) {
                ReadBookConfig.textBottomJustify = it
                changed()
            }
            SettingsSwitchRow("行首悬挂标点", ReadBookConfig.hangingPunctuation, sheetText) {
                ReadBookConfig.hangingPunctuation = it
                changed()
            }
            SettingsValueRow(
                "标点压缩",
                listOf(
                    PunctuationCompressMode.None to "关闭",
                    PunctuationCompressMode.LineEnd to "行尾",
                    PunctuationCompressMode.Adjacent to "相邻",
                    PunctuationCompressMode.AdjacentLineEnd to "相邻+行尾",
                    PunctuationCompressMode.All to "全部",
                ).getOrElse(punctCur) { PunctuationCompressMode.None to "关闭" }.second,
                sheetText,
            ) {
                val next = (punctCur + 1) % punctModes.size
                ReadBookConfig.punctuationCompressKey = punctModes[next].key
                ui.settingsTick++
                activity.scheduleApply(0)
            }
            SettingsSwitchRow("音量键翻页", AppConfig.volumeKeyPage, sheetText) {
                AppConfig.volumeKeyPage = it
                ui.settingsTick++
            }
            SettingsValueRow("点击区域设置", "调整", sheetText) {
                ui.panel = ReaderPanel.CLICK_ZONES
            }
            SettingsValueRow("长按选择段落", if (AppConfig.longPressSelectParagraph) "已开启" else "关闭", sheetText) {
                AppConfig.longPressSelectParagraph = !AppConfig.longPressSelectParagraph
                ui.settingsTick++
            }
            SettingsSwitchRow("下拉切换书签", AppConfig.pullToToggleBookmark, sheetText) {
                AppConfig.pullToToggleBookmark = it
                ui.settingsTick++
                activity.upBookmarkIndicator()
            }
            SettingsSwitchRow("文本可选择", AppConfig.textSelectAble, sheetText) {
                AppConfig.textSelectAble = it
                ui.settingsTick++
                activity.applyTextSelectAble()
            }
            SettingsSwitchRow("显示亮度调节控件", AppConfig.showBrightnessView, sheetText) {
                AppConfig.showBrightnessView = it
                ui.settingsTick++
            }
            SettingsValueRow(
                "自动翻页间隔",
                "${ReadBookConfig.autoReadSpeed}秒",
                sheetText,
            ) {
                val speeds = listOf(5, 10, 15, 20, 30)
                val cur = speeds.indexOf(ReadBookConfig.autoReadSpeed).coerceAtLeast(0)
                ReadBookConfig.autoReadSpeed = speeds[(cur + 1) % speeds.size]
                ui.settingsTick++
            }
            SettingsValueRow("替换净化", "${ReaderContentTools.enabledReplaceRuleCount()} 条启用", sheetText) {
                ui.panel = ReaderPanel.REPLACE
            }
            SettingsValueRow("书签管理", "${activity.bookmarks().size} 个书签", sheetText) {
                ui.panel = ReaderPanel.BOOKMARK
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(title: String, checked: Boolean, textColor: Color, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).tap { onChange(!checked) }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = textColor, fontSize = 15.sp, modifier = Modifier.weight(1f))
        LegadoSwitch(checked, accent = Accent, offColor = textColor.copy(alpha = 0.3f), onChange = onChange)
    }
}

@Composable
private fun SettingsValueRow(title: String, value: String, textColor: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).tap { onClick() }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = textColor, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Box(
            Modifier.clip(RoundedCornerShape(16.dp))
                .background(textColor.copy(alpha = 0.12f))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(value, color = textColor.copy(alpha = 0.9f), fontSize = 13.sp, maxLines = 1)
        }
    }
}

@Composable
private fun LegadoSwitch(
    checked: Boolean,
    accent: Color,
    offColor: Color,
    onChange: (Boolean) -> Unit,
) {
    Box(
        Modifier.width(44.dp).height(22.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (checked) accent else offColor)
            .tap { onChange(!checked) }
            .padding(2.dp),
    ) {
        Box(
            Modifier.size(18.dp)
                .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .shadow(1.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

// ---------------------------------------------------------------- 目录面板

@Composable
private fun ChapterPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val chapters = remember { ReaderBridge.source?.chapters().orEmpty() }
    val current = activity.currentChapterIndex
    BottomSheet(sheetBg, onDismiss = { ui.panel = null }, maxHeight = 660.dp) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("目录", color = sheetText, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("共 ${chapters.size} 章", color = sheetText.copy(alpha = 0.65f), fontSize = 12.sp)
                Spacer(Modifier.width(4.dp))
                IconButtonFlat(Icons.Rounded.Close, sheetText) { ui.panel = null }
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 580.dp)) {
                itemsIndexed(chapters) { index, chapter ->
                    val selected = index == current
                    Row(
                        Modifier.fillMaxWidth()
                            .background(if (selected) Accent.copy(alpha = 0.10f) else Color.Transparent)
                            .tap {
                                activity.jumpToChapter(index)
                                ui.panel = null
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = chapter.title.ifBlank { "第${index + 1}章" },
                            color = if (selected) Accent else sheetText.copy(alpha = 0.88f),
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 字体面板

@Composable
private fun FontPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val tick = ui.fontVersion
    @Suppress("UNUSED_EXPRESSION")
    tick
    val context = LocalContext.current
    val currentPath = ReadBookConfig.textFont

    BottomSheet(sheetBg, onDismiss = { ui.panel = ReaderPanel.STYLE }, maxHeight = 640.dp) {
        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("字体", color = sheetText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButtonFlat(Icons.Rounded.Close, sheetText) { ui.panel = ReaderPanel.STYLE }
            }
            Text(
                "共 ${FontManager.FONTS.size} 款字体，按需下载后即可使用",
                color = sheetText.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            )
            Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState())) {
                val systemSelected = currentPath.isBlank()
                Row(
                    Modifier.fillMaxWidth().tap {
                        activity.selectFont(null)
                        ui.fontVersion++
                    }.padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "系统默认",
                        color = if (systemSelected) Color(0xFF2F6FED) else sheetText,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (systemSelected) {
                        Text("使用中", color = Color(0xFF2F6FED), fontSize = 12.sp)
                    }
                }
                FontManager.FONTS.forEach { entry ->
                    val file = FontManager.localFile(context, entry)
                    val downloaded = file.exists() && file.length() > 0
                    val selected = currentPath == file.absolutePath
                    val downloading = activity.isFontDownloading(entry.index)
                    Row(
                        Modifier.fillMaxWidth().tap {
                            if (downloaded) {
                                activity.selectFont(entry)
                                ui.fontVersion++
                            } else if (!downloading) {
                                activity.downloadFont(entry)
                            }
                        }.padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            entry.name,
                            color = if (selected) Color(0xFF2F6FED) else sheetText,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Text("使用中", color = Color(0xFF2F6FED), fontSize = 12.sp)
                        } else if (downloaded) {
                            Box(
                                Modifier.clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF2F6FED).copy(alpha = 0.12f))
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text("使用", color = Color(0xFF2F6FED), fontSize = 12.sp)
                            }
                        } else {
                            Box(
                                Modifier.clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF2F6FED))
                                    .padding(horizontal = 14.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    if (downloading) "下载中…" else "下载",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 边距面板

@Composable
private fun PaddingPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    var top by remember { mutableIntStateOf(ReadBookConfig.paddingTop) }
    var bottom by remember { mutableIntStateOf(ReadBookConfig.paddingBottom) }
    var left by remember { mutableIntStateOf(ReadBookConfig.paddingLeft) }
    var right by remember { mutableIntStateOf(ReadBookConfig.paddingRight) }

    fun apply() {
        ReadBookConfig.paddingTop = top
        ReadBookConfig.paddingBottom = bottom
        ReadBookConfig.paddingLeft = left
        ReadBookConfig.paddingRight = right
        ReadBookConfig.headerPaddingLeft = left
        ReadBookConfig.headerPaddingRight = right
        ReadBookConfig.footerPaddingLeft = left
        ReadBookConfig.footerPaddingRight = right
        activity.scheduleApply()
    }

    BottomSheet(sheetBg, onDismiss = { ui.panel = ReaderPanel.STYLE }, maxHeight = 460.dp) {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("边距", color = sheetText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButtonFlat(Icons.Rounded.Close, sheetText) { ui.panel = ReaderPanel.STYLE }
            }
            PaddingSlider("上边距", top, sheetText) { top = it; apply() }
            PaddingSlider("下边距", bottom, sheetText) { bottom = it; apply() }
            PaddingSlider("左边距", left, sheetText) { left = it; apply() }
            PaddingSlider("右边距", right, sheetText) { right = it; apply() }
        }
    }
}

@Composable
private fun PaddingSlider(label: String, value: Int, textColor: Color, onChange: (Int) -> Unit) {
    HgSliderRow(
        label = label,
        value = value.toFloat(),
        range = 0f..48f,
        display = "${value}dp",
        accent = Color(0xFFE53935),
        textColor = textColor,
        step = 1f,
        onValueChange = { onChange(it.roundToInt()) },
    )
}

// ---------------------------------------------------------------- 点击区域面板

@Composable
private fun ClickZonesPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    var tick by remember { mutableIntStateOf(0) }
    fun read(index: Int): Int {
        @Suppress("UNUSED_EXPRESSION")
        tick
        return when (index) {
            0 -> AppConfig.clickActionTL
            1 -> AppConfig.clickActionTC
            2 -> AppConfig.clickActionTR
            3 -> AppConfig.clickActionML
            4 -> AppConfig.clickActionMC
            5 -> AppConfig.clickActionMR
            6 -> AppConfig.clickActionBL
            7 -> AppConfig.clickActionBC
            else -> AppConfig.clickActionBR
        }
    }

    fun write(index: Int, value: Int) {
        when (index) {
            0 -> AppConfig.clickActionTL = value
            1 -> AppConfig.clickActionTC = value
            2 -> AppConfig.clickActionTR = value
            3 -> AppConfig.clickActionML = value
            4 -> AppConfig.clickActionMC = value
            5 -> AppConfig.clickActionMR = value
            6 -> AppConfig.clickActionBL = value
            7 -> AppConfig.clickActionBC = value
            else -> AppConfig.clickActionBR = value
        }
    }

    fun nextAction(current: Int): Int {
        val idx = CLICK_ACTIONS.indexOfFirst { it.first == current }.let { if (it < 0) 0 else it }
        return CLICK_ACTIONS[(idx + 1) % CLICK_ACTIONS.size].first
    }

    BottomSheet(sheetBg, onDismiss = { ui.panel = ReaderPanel.SETTINGS }, maxHeight = 560.dp) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("点击区域", color = sheetText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    "恢复默认",
                    color = Accent,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 8.dp).tap {
                        activity.resetClickZones()
                        tick++
                    },
                )
                IconButtonFlat(Icons.Rounded.Close, sheetText) { ui.panel = ReaderPanel.SETTINGS }
            }
            Text(
                "点击方格循环切换该区域动作",
                color = sheetText.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            for (row in 0..2) {
                Row(Modifier.fillMaxWidth()) {
                    for (col in 0..2) {
                        val index = row * 3 + col
                        val action = read(index)
                        val actionName = CLICK_ACTIONS.firstOrNull { it.first == action }?.second ?: "无操作"
                        Column(
                            Modifier.weight(1f).aspectRatio(1.35f).padding(4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(sheetText.copy(alpha = 0.08f))
                                .border(1.dp, sheetText.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                .tap {
                                    write(index, nextAction(action))
                                    tick++
                                },
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(CLICK_ZONE_NAMES[index], color = sheetText.copy(alpha = 0.55f), fontSize = 11.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(actionName, color = sheetText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 自定义背景

@Composable
private fun CustomBgPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val bgChoices = listOf(
        0xFFF5F5F5.toInt(), 0xFFF8EEDC.toInt(), 0xFFC0EDC6.toInt(), 0xFFCFE3F7.toInt(),
        0xFFE8DDF5.toInt(), 0xFFE8D3B0.toInt(), 0xFF2B2B2B.toInt(), 0xFF121212.toInt(),
    )
    val textChoices = listOf(
        0xFF1B1B1B.toInt(), 0xFF3A2F1E.toInt(), 0xFF1F2E18.toInt(),
        0xFF1A2438.toInt(), 0xFF5A5A5A.toInt(), 0xFFBDBDBD.toInt(), 0xFFF0F0F0.toInt(),
    )
    var bg by remember { mutableIntStateOf(ReadBookConfig.bgMeanColor) }
    var text by remember { mutableIntStateOf(ReadBookConfig.textColor) }

    BottomSheet(sheetBg, onDismiss = { ui.panel = ReaderPanel.STYLE }, maxHeight = 420.dp) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 18.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("自定义背景与文字", color = sheetText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButtonFlat(Icons.Rounded.Close, sheetText) { ui.panel = ReaderPanel.STYLE }
            }
            Text("背景", color = sheetText.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                bgChoices.forEach { color ->
                    val selected = bg == color
                    Box(
                        Modifier.padding(end = 10.dp).size(42.dp)
                            .clip(CircleShape)
                            .background(Color(color))
                            .border(if (selected) 3.dp else 1.dp, if (selected) Accent else sheetText.copy(alpha = 0.35f), CircleShape)
                            .tap {
                                bg = color
                                ReadBookConfig.styleSelect = -1
                                activity.applyReaderColors(bg, text, text, !isLightColor(bg))
                            },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("文字", color = sheetText.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                textChoices.forEach { color ->
                    val selected = text == color
                    Box(
                        Modifier.padding(end = 10.dp).size(42.dp)
                            .clip(CircleShape)
                            .background(Color(color))
                            .border(if (selected) 3.dp else 1.dp, if (selected) Accent else sheetText.copy(alpha = 0.35f), CircleShape)
                            .tap {
                                text = color
                                ReadBookConfig.styleSelect = -1
                                activity.applyReaderColors(bg, text, text, !isLightColor(bg))
                            },
                    )
                }
            }
        }
    }
}


// ---------------------------------------------------------------- 输入框与通用行

@Composable
private fun ReaderTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textColor: Color,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    onSubmit: (() -> Unit)? = null,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(textColor.copy(alpha = 0.08f))
            .border(1.dp, textColor.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = textColor.copy(alpha = 0.4f), fontSize = 14.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = TextStyle(color = textColor, fontSize = 14.sp),
            cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Search else ImeAction.Default),
            keyboardActions = KeyboardActions(onSearch = { onSubmit?.invoke() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SheetHeader(title: String, color: Color, onClose: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        trailing?.invoke()
        IconButtonFlat(Icons.Rounded.Close, color) { onClose() }
    }
}

@Composable
private fun PillButton(label: String, accent: Color, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (filled) accent else Color.Transparent)
            .border(1.dp, accent, RoundedCornerShape(18.dp))
            .tap { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (filled) Color.White else accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MoreRow(title: String, value: String, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).tap { onClick() }.padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = color, fontSize = 15.sp, modifier = Modifier.weight(1f))
        if (value.isNotBlank()) {
            Text(value, color = color.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(4.dp))
        }
        Text("›", color = color.copy(alpha = 0.35f), fontSize = 18.sp)
    }
}

// ---------------------------------------------------------------- 更多面板

@Composable
private fun MorePanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val bookmarkTick = ui.bookmarkTick
    val zhTick = ui.zhTick
    val bookmarkCount = activity.bookmarks().size
    if (bookmarkTick < 0 || zhTick < 0) Unit
    val zhLabel = ReaderContentTools.zhMode().let { ZhMode.label(it) }
    BottomSheet(sheetBg, onDismiss = { ui.panel = null }, maxHeight = 560.dp) {
        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            SheetHeader("更多", sheetText, onClose = { ui.panel = null })
            MoreRow("全文搜索", "全书查找关键词", sheetText) { ui.panel = ReaderPanel.SEARCH }
            MoreRow("替换净化", "${ReaderContentTools.enabledReplaceRuleCount()} 条规则启用", sheetText) { ui.panel = ReaderPanel.REPLACE }
            MoreRow("朗读", if (ui.ttsPlaying) "正在朗读" else "TTS 语音朗读", sheetText) { ui.panel = ReaderPanel.TTS }
            MoreRow("书签管理", "$bookmarkCount 个书签", sheetText) { ui.panel = ReaderPanel.BOOKMARK }
            MoreRow("换源", ReadBook.book?.origin.orEmpty().ifBlank { "当前书源" }, sheetText) {
                ui.panel = ReaderPanel.SOURCES
                activity.refreshSourceOptions()
            }
            MoreRow("简繁转换", zhLabel, sheetText) { activity.cycleZhMode() }
            MoreRow("添加/移除当前页书签", "", sheetText) { activity.toggleBookmark() }
            MoreRow("阅读信息", "", sheetText) { activity.showReaderInfo() }
            MoreRow("设置", "", sheetText) { ui.panel = ReaderPanel.SETTINGS }
        }
    }
}

// ---------------------------------------------------------------- 全文搜索面板

@Composable
private fun SearchPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val query = ui.searchQuery
    val results = ui.searchResults
    val searching = ui.searching
    val progress = ui.searchProgress
    BottomSheet(sheetBg, onDismiss = {
        activity.cancelSearch()
        ui.panel = null
    }, maxHeight = 680.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
            SheetHeader("全文搜索", sheetText, onClose = {
                activity.cancelSearch()
                ui.panel = null
            })
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ReaderTextField(
                    value = query,
                    onValueChange = {
                        ui.searchQuery = it
                        if (it.isBlank()) {
                            activity.cancelSearch()
                            ui.searchResults = emptyList()
                            ui.searchProgress = ""
                        }
                    },
                    placeholder = "输入关键词，搜索全书章节",
                    textColor = sheetText,
                    modifier = Modifier.weight(1f),
                    onSubmit = { activity.searchBook(ui.searchQuery) },
                )
                Spacer(Modifier.width(8.dp))
                PillButton("搜索", Accent, filled = true, onClick = {
                    activity.searchBook(ui.searchQuery)
                })
            }
            if (progress.isNotBlank() || searching) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        progress.ifBlank { "正在搜索…" },
                        color = sheetText.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (searching) {
                        Text(
                            "停止",
                            color = Accent,
                            fontSize = 12.sp,
                            modifier = Modifier.tap { activity.cancelSearch() }.padding(4.dp),
                        )
                    } else if (query.isNotBlank()) {
                        Text(
                            "清空",
                            color = Accent,
                            fontSize = 12.sp,
                            modifier = Modifier.tap { activity.clearSearch() }.padding(4.dp),
                        )
                    }
                }
            }
            if (results.isEmpty()) {
                Text(
                    when {
                        query.isBlank() -> "输入关键词后点击搜索，结果按章节列出，点击即可跳转。"
                        searching -> "正在逐章搜索，请稍候…"
                        progress.startsWith("已搜完") || progress.startsWith("已停止") -> "没有找到「$query」"
                        else -> ""
                    },
                    color = sheetText.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 500.dp)) {
                    itemsIndexed(results) { _, item ->
                        Column(
                            Modifier.fillMaxWidth().tap {
                                activity.jumpToSearchResult(item)
                            }.padding(vertical = 10.dp),
                        ) {
                            Text(
                                item.chapterTitle,
                                color = sheetText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                item.snippet,
                                color = sheetText.copy(alpha = 0.65f),
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        DividerLine(sheetText)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 替换净化面板

@Composable
private fun ReplacePanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val replaceTick = ui.replaceTick
    var pattern by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var useRegex by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val rules = ReaderContentTools.replaceRules()
    if (replaceTick < 0) Unit

    BottomSheet(sheetBg, onDismiss = { ui.panel = ReaderPanel.STYLE }, maxHeight = 680.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 14.dp)) {
            SheetHeader("替换净化", sheetText, onClose = { ui.panel = ReaderPanel.STYLE })
            Text(
                "规则按顺序作用于正文与标题，保存后立即重新排版。支持普通文本替换与正则表达式。",
                color = sheetText.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            ReaderTextField(
                value = pattern,
                onValueChange = { pattern = it; error = null },
                placeholder = if (useRegex) "查找（正则表达式）" else "查找内容",
                textColor = sheetText,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            ReaderTextField(
                value = replacement,
                onValueChange = { replacement = it; error = null },
                placeholder = "替换为（留空表示删除）",
                textColor = sheetText,
                modifier = Modifier.fillMaxWidth(),
            )
            if (error != null) {
                Text(error!!, color = Accent, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegadoSwitch(useRegex, accent = Accent, offColor = sheetText.copy(alpha = 0.3f)) { useRegex = it; error = null }
                Spacer(Modifier.width(8.dp))
                Text("正则表达式", color = sheetText.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.weight(1f))
                PillButton("添加规则", Accent, filled = true, onClick = {
                    val err = ReaderContentTools.addReplaceRule(pattern, replacement, useRegex)
                    if (err != null) {
                        error = err
                    } else {
                        pattern = ""
                        replacement = ""
                        useRegex = false
                        error = null
                        activity.applyContentFilterChanged()
                    }
                })
            }
            DividerLine(sheetText)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "已有规则（${rules.size}）",
                    color = sheetText.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                if (rules.isNotEmpty()) {
                    Text(
                        "全部删除",
                        color = Accent,
                        fontSize = 12.sp,
                        modifier = Modifier.tap {
                            ReaderContentTools.clearReplaceRules()
                            activity.applyContentFilterChanged()
                        }.padding(6.dp),
                    )
                }
            }
            if (rules.isEmpty()) {
                Text(
                    "还没有规则。添加后会自动净化章节正文，可在设置里随时开启或关闭。",
                    color = sheetText.copy(alpha = 0.5f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                    itemsIndexed(rules) { _, rule ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    (if (rule.isRegex) "正则  " else "") + rule.pattern,
                                    color = if (rule.enabled) sheetText else sheetText.copy(alpha = 0.45f),
                                    fontSize = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "→ " + rule.replacement.ifBlank { "（删除）" },
                                    color = sheetText.copy(alpha = 0.55f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            LegadoSwitch(rule.enabled, accent = Accent, offColor = sheetText.copy(alpha = 0.3f)) { enabled ->
                                ReaderContentTools.setReplaceRuleEnabled(rule.id, enabled)
                                activity.applyContentFilterChanged()
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "删除",
                                color = Accent,
                                fontSize = 12.sp,
                                modifier = Modifier.tap {
                                    ReaderContentTools.deleteReplaceRule(rule.id)
                                    activity.applyContentFilterChanged()
                                }.padding(6.dp),
                            )
                        }
                        DividerLine(sheetText)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 朗读面板

@Composable
private fun TtsPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val playing = ui.ttsPlaying
    val speaking = ui.ttsSpeaking
    val rateLabel = activity.ttsRateLabel()
    BottomSheet(sheetBg, onDismiss = { ui.panel = null }, maxHeight = 420.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            SheetHeader("朗读", sheetText, onClose = { ui.panel = null })
            Text(
                when {
                    playing && speaking -> "正在朗读当前页"
                    playing -> "准备朗读 / 翻页中…"
                    ui.ttsUnavailable -> "未检测到可用的系统语音引擎，无法朗读"
                    else -> "点击播放，从当前页开始朗读"
                },
                color = sheetText.copy(alpha = 0.78f),
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                activity.currentChapterTitle.ifBlank { "当前页" },
                color = sheetText.copy(alpha = 0.5f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PillButton(if (playing) "暂停" else "播放", Accent, filled = true, onClick = {
                    activity.ttsToggle()
                })
                Spacer(Modifier.width(10.dp))
                PillButton("停止", Accent, filled = false, onClick = {
                    activity.stopTts()
                })
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(sheetText.copy(alpha = 0.1f))
                        .tap { activity.cycleTtsRate() }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text("语速 $rateLabel", color = sheetText, fontSize = 13.sp)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("读完自动翻页", color = sheetText, fontSize = 15.sp, modifier = Modifier.weight(1f))
                LegadoSwitch(ui.ttsAutoNext, accent = Accent, offColor = sheetText.copy(alpha = 0.3f)) {
                    activity.ttsToggleAutoNext()
                }
            }
            if (ui.ttsUnavailable || (playing && !ui.ttsReady)) {
                Text(
                    if (ui.ttsUnavailable) {
                        "请在系统设置中安装并启用「语音合成（TTS）」引擎后重试。"
                    } else {
                        "正在初始化系统语音引擎…"
                    },
                    color = sheetText.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 书签管理面板

@Composable
private fun BookmarkPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val tick = ui.bookmarkTick
    if (tick < 0) Unit
    val list = activity.bookmarks()
    BottomSheet(sheetBg, onDismiss = { ui.panel = ReaderPanel.SETTINGS }, maxHeight = 620.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 14.dp)) {
            SheetHeader("书签", sheetText, onClose = { ui.panel = ReaderPanel.SETTINGS })
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PillButton("添加当前页书签", Accent, filled = true, onClick = { activity.toggleBookmark() })
                Spacer(Modifier.weight(1f))
                Text("共 ${list.size} 个", color = sheetText.copy(alpha = 0.55f), fontSize = 12.sp)
            }
            if (list.isEmpty()) {
                Text(
                    "还没有书签。阅读时下拉页面、在点击区域中把某区域设为「添加书签」，或点上方按钮即可添加。",
                    color = sheetText.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 14.dp),
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                    itemsIndexed(list) { _, bm ->
                        Row(
                            Modifier.fillMaxWidth().tap { activity.jumpToBookmark(bm) }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    bm.chapterTitle.ifBlank { "第${bm.chapterIndex + 1}章" },
                                    color = sheetText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "第 ${bm.pageIndex + 1} 页" + if (bm.preview.isNotBlank()) " · ${bm.preview.take(28)}" else "",
                                    color = sheetText.copy(alpha = 0.55f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                "删除",
                                color = Accent,
                                fontSize = 12.sp,
                                modifier = Modifier.tap { activity.removeBookmark(bm) }.padding(6.dp),
                            )
                        }
                        DividerLine(sheetText)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 换源面板

@Composable
private fun SourcesPanel(activity: ReadBookActivity, ui: ReaderUiState, sheetBg: Color, sheetText: Color) {
    val loading = ui.sourcesLoading
    val options = ui.sourceOptions
    val currentSource = ReadBook.book?.origin.orEmpty().ifBlank { "当前书源" }
    BottomSheet(sheetBg, onDismiss = { ui.panel = null }, maxHeight = 580.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 14.dp)) {
            SheetHeader("换源", sheetText, onClose = { ui.panel = null }, trailing = {
                if (!loading) {
                    Text(
                        "重新搜索",
                        color = Accent,
                        fontSize = 12.sp,
                        modifier = Modifier.tap { activity.refreshSourceOptions() }.padding(6.dp),
                    )
                }
            })
            Text(
                "当前书源：$currentSource",
                color = sheetText.copy(alpha = 0.65f),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            when {
                loading -> Text(
                    "正在查找同一本书的其他书源…",
                    color = sheetText.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                options.isEmpty() -> Text(
                    "没有找到其他可用书源。可以点右上角「重新搜索」再试一次。",
                    color = sheetText.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
                    itemsIndexed(options) { _, opt ->
                        Column(
                            Modifier.fillMaxWidth().tap { activity.switchSource(opt) }.padding(vertical = 10.dp),
                        ) {
                            Text(
                                opt.name.ifBlank { "未命名书源" },
                                color = sheetText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (opt.note.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    opt.note,
                                    color = sheetText.copy(alpha = 0.55f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        DividerLine(sheetText)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 通用底部面板

@Composable
private fun BottomSheet(
    sheetBg: Color,
    onDismiss: () -> Unit,
    maxHeight: Dp = 700.dp,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        // 空白区点击关闭（与 legado-E 一致：不压暗页面）
        Box(Modifier.fillMaxSize().tap { onDismiss() })
        Column(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(sheetBg)
                .tap { }
                .padding(bottom = 4.dp),
        ) {
            content()
        }
    }
}
