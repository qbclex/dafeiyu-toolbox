package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dafeiyu.toolsapp.BuildConfig
import com.dafeiyu.toolsapp.R
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink

// ---------------------------------------------------------------------------
// 肥鱼小屋：海边木屋 + 鲸鱼娘看板娘。
// 屋子与角色是仓库交付的离线 Three.js 场景（assets/whale_house，含本地 GLB），
// 由 WhaleHouseStage 用 WebView 承载；她带骨架动画，直接点角色或桌上的大白饭会撒娇。
// ---------------------------------------------------------------------------
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------
// 肥鱼小屋：半开放木屋 + 鲸鱼娘看板娘。
// 屋子是程序化 3D 盒庭（无资源依赖、可拖动旋转），她是唯一的主角：
// 点一下会撒娇，连着点会不耐烦，闲着的时候会自己说两句话。
// ---------------------------------------------------------------------------

/** 四种心境：3D 场景只有日/夜两套光，其余心境共用日间光，文案与明信片仍按心境走。 */
private enum class CabinMood(val key: String, val label: String, val night: Boolean = false) {
    MORNING("MORNING", "清晨"),
    AFTERNOON("AFTERNOON", "午后"),
    DUSK("DUSK", "黄昏"),
    NIGHT("NIGHT", "夜航", night = true);

    companion object {
        fun of(key: String?): CabinMood = entries.firstOrNull { it.key == key } ?: DUSK
    }
}

/** 镜头预设：与 assets/whale_house/index.html 里的 VIEWS 一一对应。 */
private enum class CabinCam(val label: String, val view: String) {
    ALL("全览", "overview"),
    NEAR("望饭", "character"),
    PLAQUE("铭牌", "plaque"),
}

private val SPOILED_LINES = listOf(
    "诶嘿……被你摸到啦。",
    "尾巴是敏感点，轻一点嘛。",
    "今天也来了呀，我一直在等。",
    "嗯……再摸一下也可以。",
    "头发被你揉乱了啦。",
    "你手好暖，像小屋里的灯。",
    "我把地擦干净了，就等你回来坐。",
    "别急着走呀，再陪我一会儿。",
)

private val ANNOYED_LINES = listOf(
    "喂——再摸就秃了啦！",
    "停停停，我不是靠被摸发电的。",
    "都说了，停一下嘛。",
    "尾巴！尾巴要被拽掉了！",
    "（鼓起脸）再点就真的生气了。",
    "手、手拿开……",
    "哼，现在不理你了。",
)

private val IDLE_LINES = listOf(
    "外面的海今天很安静。",
    "想看电影的话，工具箱里有一整排。",
    "想听歌吗？我帮你翻歌单。",
    "累了就随便点点，我都在。",
    "小屋的电是太阳给的，不联网也能待着。",
    "要不要试着搜点什么？",
    "发呆也算一种休息。",
)

private val BOND_NAMES = listOf("刚认识", "有点眼熟", "朋友", "老朋友", "很熟的人", "家人")
private val BOND_STEPS = listOf(0, 5, 20, 60, 150, 300)

private fun bondLevel(bond: Int): Int {
    var index = 0
    BOND_STEPS.forEachIndexed { i, step -> if (bond >= step) index = i }
    return index
}

private fun nextBondStep(bond: Int): Int {
    val index = bondLevel(bond)
    return if (index >= BOND_STEPS.lastIndex) BOND_STEPS.last() else BOND_STEPS[index + 1]
}


// ---------------------------------------------------------------------------
// 页面
// ---------------------------------------------------------------------------

/** 肥鱼小屋：看板娘的家。屋子与她是仓库里那份离线 3D 交付包（Three.js + 本地 GLB）。 */
@Composable
fun FishCabinScreen(onBack: () -> Unit, onOpenRoute: (String) -> Unit) {
    val context = LocalContext.current

    var mood by remember { mutableStateOf(CabinMood.of(ShellPrefs.cabinMood(context))) }
    var camera by remember { mutableStateOf(CabinCam.ALL) }
    var bond by remember { mutableIntStateOf(ShellPrefs.cabinBond(context)) }
    // 展示版直接预置门牌号，不需要 GitHub 点星；正式包仍读本机领取记录
    var whaleNo by remember {
        mutableIntStateOf(if (BuildConfig.STAR_GATE_ENABLED) ShellPrefs.whaleNo(context) else 8888)
    }
    var starLogin by remember {
        mutableStateOf(if (BuildConfig.STAR_GATE_ENABLED) ShellPrefs.starLogin(context) else "")
    }
    var sheetOpen by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }

    // 正式版需先为仓库点 Star 领取编号；展示版跳过该限制。
    if (BuildConfig.STAR_GATE_ENABLED && whaleNo == 0 && starLogin.isBlank()) {
        StarGateScreen(onBack = onBack) { login, serial ->
            starLogin = login
            whaleNo = serial
        }
        return
    }

    var line by remember { mutableStateOf("") }
    var bubbleWall by remember { mutableLongStateOf(0L) }
    var bubbleOn by remember { mutableStateOf(false) }
    var pet by remember { mutableIntStateOf(0) }
    val taps = remember { mutableStateListOf<Long>() }

    fun say(text: String) {
        line = text
        bubbleWall = System.currentTimeMillis()
        bubbleOn = true
    }

    // 台词只停留几秒
    LaunchedEffect(bubbleWall) {
        if (bubbleWall > 0L) {
            kotlinx.coroutines.delay(4_600L)
            bubbleOn = false
        }
    }

    fun poke() {
        val now = System.currentTimeMillis()
        taps.add(now)
        while (taps.isNotEmpty() && now - taps.first() > 2000L) taps.removeAt(0)
        if (taps.size >= 4) {
            say(ANNOYED_LINES.random())
            Feedback.error(context)
        } else {
            say(SPOILED_LINES.filter { it != line }.random())
            Feedback.done(context)
            pet += 1
            bond += 1
            ShellPrefs.setCabinBond(context, bond)
        }
    }

    // 进门问候：隔了几天没来，她会记得
    LaunchedEffect(Unit) {
        val last = ShellPrefs.cabinLastVisit(context)
        val now = System.currentTimeMillis()
        val days = if (last <= 0L) -1f else (now - last) / 86_400_000f
        say(
            when {
                days < 0f -> "第一次来呀……随便坐，别客气。"
                days >= 3f -> "好久没见了，我还以为你把我忘了。"
                days >= 1.2f -> "昨天没来哦，我等了一整天。"
                else -> "回来啦，先坐一会儿吧。"
            },
        )
        ShellPrefs.setCabinLastVisit(context, now)
    }

    // 闲着的时候自己找话说
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay((9_000L..14_000L).random())
            if (System.currentTimeMillis() - bubbleWall > 6_000L) {
                say(IDLE_LINES.filter { it != line }.random())
            }
        }
    }

    val level = bondLevel(bond)
    val nextStep = nextBondStep(bond)
    val progress = if (level >= BOND_STEPS.lastIndex) 1f else {
        val base = BOND_STEPS[level]
        ((bond - base).toFloat() / (nextStep - base).toFloat()).coerceIn(0f, 1f)
    }

    SettingsPage(
        title = "肥鱼小屋",
        subtitle = "离线 3D 场景 · 拖动转一圈 · 双指放大",
        onBack = onBack,
    ) {
        Surface(
            color = Color(0xFF0E2230),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().height(430.dp),
        ) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))) {
                WhaleHouseStage(
                    residentNo = whaleNo,
                    view = camera.view,
                    night = mood.night,
                    modifier = Modifier.fillMaxSize(),
                    card = true,
                    active = !fullscreen,
                    petSignal = pet,
                    onPet = { poke() },
                )

                // 左上角：心境与门牌
                Surface(
                    color = Color.Black.copy(alpha = 0.34f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                ) {
                    Text(
                        "${mood.label} · ${if (whaleNo == 0) "小屋" else "No.%04d".format(whaleNo)}",
                        color = Color.White,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }

                // 右上角：全屏
                Surface(
                    color = Color.Black.copy(alpha = 0.34f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(32.dp)
                        .clickable {
                            Feedback.tap(context)
                            fullscreen = true
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Fullscreen,
                            contentDescription = "全屏看小屋",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }

                // 她的话：贴在镜头条上方，替代原来画在头顶的气泡
                if (bubbleOn && line.isNotEmpty()) {
                    Surface(
                        color = Color(0xFFFDF8EC).copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
                    ) {
                        Text(
                            line,
                            color = Color(0xFF3A3730),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 2.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (bond == 0) "直接点她一下，或者点桌上那碗大白饭"
                else "直接点她一下 · 墙上的铭牌显示你的编号",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
            )
        }

        SettingsGroupTitle("她的心情")
        ChoiceChips(
            options = CabinMood.entries.map { it.key to it.label },
            selectedKey = mood.key,
            onSelect = { key ->
                mood = CabinMood.of(key)
                ShellPrefs.setCabinMood(context, key)
                Feedback.toggle(context, true)
            },
        )
        Text(
            "场景只分日/夜两套光：夜航会点亮屋里暖灯与灯串，其余三种共用日间光。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(start = 6.dp, top = 6.dp),
        )

        SettingsGroupTitle("镜头")
        ChoiceChips(
            options = CabinCam.entries.map { it.name to it.label },
            selectedKey = camera.name,
            onSelect = { key ->
                camera = CabinCam.valueOf(key)
                Feedback.tap(context)
            },
        )

        SettingsGroupTitle("默契")
        SettingsGroup {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsIcon(Icons.Rounded.Favorite, Color(0xFFE4695E))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Lv.${level + 1} · ${BOND_NAMES[level]}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            if (bond == 0) "她还没记住你，去点她一下"
                            else "她记住了你的 ${bond} 次打招呼",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFE4695E)),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (level >= BOND_STEPS.lastIndex) "已经是最熟的人了"
                    else "再熟一点：还差 ${nextStep - bond} 次",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
        }

        SettingsGroupTitle("墙上的铭牌")
        SettingsGroup {
            if (BuildConfig.STAR_GATE_ENABLED) {
                SettingsRow(
                    icon = Icons.Rounded.Star,
                    tint = FishColors.Orange,
                    title = if (whaleNo == 0) "还没开通" else "小屋 No.%04d".format(whaleNo),
                    subtitle = if (whaleNo == 0) {
                        "去仓库点 Star 才能领编号"
                    } else {
                        if (starLogin.isBlank()) "编号已挂上 · 用户名未记录"
                        else "Star 已验证 · @$starLogin · 挂在场景里的墙上"
                    },
                    trailingText = if (whaleNo == 0) "去点亮" else "已挂上",
                    onClick = {
                        Feedback.tap(context)
                        openLink(context, StarGate.STAR_URL)
                    },
                )
            } else {
                // 展示版：不出现任何 GitHub 点星入口，编号已内置
                SettingsRow(
                    icon = Icons.Rounded.Star,
                    tint = FishColors.Orange,
                    title = "小屋 No.%04d".format(whaleNo),
                    subtitle = "展示版已预置门牌号 · 无需 GitHub 点星",
                    trailingText = "展示版",
                    onClick = { Feedback.tap(context) },
                )
            }
        }

        SettingsGroupTitle("她替你想的几件事")
        SettingsGroup {
            SettingsRow(
                icon = Icons.Rounded.Movie,
                tint = FishColors.Blue,
                title = "找部电影窝着看",
                subtitle = "她说：「灯我就不关了，你随便挑。」",
                onClick = {
                    Feedback.tap(context)
                    onOpenRoute("Media")
                },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.MusicNote,
                tint = FishColors.Green,
                title = "放点音乐",
                subtitle = "她说：「我唱歌跑调，你的歌单应该不跑。」",
                onClick = {
                    Feedback.tap(context)
                    onOpenRoute("MusicHub")
                },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Photo,
                tint = FishColors.SeaDeep,
                title = "换张壁纸",
                subtitle = "她说：「墙面空着也是空着。」",
                onClick = {
                    Feedback.tap(context)
                    onOpenRoute("AggregatedWallpaper")
                },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Search,
                tint = FishColors.Orange,
                title = "或者随便找点什么",
                subtitle = "她说：「工具箱里东西多，我陪你一间间看。」",
                onClick = {
                    Feedback.tap(context)
                    onOpenRoute("__categories")
                },
            )
        }

        SettingsGroupTitle("她的小档案")
        SettingsGroup {
            SettingsRow(
                icon = Icons.Rounded.Explore,
                tint = FishColors.SeaDeep,
                title = "角色设定 · 三视图",
                subtitle = "蓝发、鲸尾、深蓝女仆裙，围裙上有一头小鲸鱼",
                onClick = {
                    Feedback.tap(context)
                    sheetOpen = true
                },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Favorite,
                tint = Color(0xFFE4695E),
                title = "让她说句话",
                subtitle = "她说：「……你又想听什么呀。」",
                onClick = {
                    Feedback.question(context)
                    pet += 1
                    say(SPOILED_LINES.filter { it != line }.random())
                },
            )
        }

        SettingsGroupTitle("小屋明信片")
        Postcard(whaleNo = whaleNo, level = level, mood = mood)

        SettingsGroupTitle("说明")
        Text(
            "小屋是打包在安装包里的离线 3D 场景：木屋、海面、角色全部本地渲染，不联网、不常驻后台。" +
                "她带着骨架动画，会呼吸、会眨眼、会望饭；点一下会撒娇，连着点会不耐烦—别欺负她。" +
                "默契与门牌只存在本机。模型许可见「设置 · 开源许可」。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }

    if (fullscreen) {
        Dialog(
            onDismissRequest = { fullscreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Box(Modifier.fillMaxSize().background(Color(0xFF0E2230))) {
                WhaleHouseStage(
                    residentNo = whaleNo,
                    view = camera.view,
                    night = mood.night,
                    modifier = Modifier.fillMaxSize(),
                    card = false,
                    active = true,
                    petSignal = pet,
                    onPet = { poke() },
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .size(38.dp)
                        .clickable { fullscreen = false },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "退出全屏",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }

    if (sheetOpen) {
        Dialog(onDismissRequest = { sheetOpen = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp)) {
                    Text("她的小档案", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Image(
                        painter = painterResource(R.drawable.whale_girl_sheet),
                        contentDescription = "鲸鱼娘角色三视图",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "正面、侧面、背面各一张，右下角是围裙刺绣、蝴蝶结和鞋子的细节。",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { sheetOpen = false }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("收起来", fontSize = 14.sp, color = FishColors.Blue)
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = FishColors.Blue,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Postcard(whaleNo: Int, level: Int, mood: CabinMood) {
    Surface(
        color = Color(0xFFF6F1E4),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("肥 鱼 小 屋", color = Color(0xFF2C3B45), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${mood.label}，窗外的海很平。\n她说：「你今天来，我就很开心了。」",
                    color = Color(0xFF4F5A61),
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    if (whaleNo == 0) "NO. —" else "NO.%04d".format(whaleNo),
                    color = Color(0xFF8A949B),
                    fontSize = 10.sp,
                )
                Text(
                    "大肥鱼工具箱 · ${BOND_NAMES[level]}",
                    color = Color(0xFF8A949B),
                    fontSize = 10.sp,
                )
            }
            Spacer(Modifier.width(10.dp))
            Image(
                painter = painterResource(R.drawable.whale_girl_stand),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(132.dp),
            )
        }
    }
}
