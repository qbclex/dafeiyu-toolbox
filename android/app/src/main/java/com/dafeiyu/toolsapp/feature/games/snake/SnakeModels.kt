package com.dafeiyu.toolsapp.feature.games.snake

/**
 * 贪吃蛇数据层 —— 对应样本 `e2b`(方向) / `x2b`(模式) / `c3b`(状态) / `z2b`(终局)
 * / `v2b`(道具) / `f2b`(效果) / `m3b`(设置) / `w2b`(取值范围)。
 * 全部数值来自 report/贪吃蛇-规则与引擎还原.md（常量级读出）。
 */
enum class Dir(val dx: Int, val dy: Int) {
    Up(0, -1), Down(0, 1), Left(-1, 0), Right(1, 0);

    fun opposite(): Dir = when (this) {
        Up -> Down; Down -> Up; Left -> Right; Right -> Left
    }
}

enum class Mode(val label: String, val subtitle: String) {
    Classic("经典", "撞墙或咬到自己即告终局"),
    Boundless("无界", "四边相通，穿出去从对面回来"),
    Maze("迷宫", "盘面预置障碍，每局重新生成"),
    Sprint("竞速", "限时九十秒，比总分"),
    Survival("生存", "速度持续攀升，毒果会缩短身体"),
    Duel("对战", "与另一条蛇争食，撞上对方即出局"),
}

enum class SnakeState { Idle, Countdown, Running, Paused, Dying, Finished }

enum class EndReason(val label: String) {
    Wall("撞上了墙"),
    Self("咬到了自己"),
    Rival("撞上了对手"),
    Starved("身体归零"),
    TimeUp("时间到"),
    Filled("盘面填满"),
    Abandoned("主动结束"),
}

enum class Effect { Rush, Calm, Phase, Magnet, Double, Freeze }

enum class Item(
    val weight: Int,
    val declaredMs: Long,
    val score: Int,
    val lenDelta: Int,
) {
    Apple(0, 0L, 10, 1),
    Golden(16, 7_000L, 80, 0),
    Rush(12, 9_000L, 15, 0),
    Calm(10, 9_000L, 15, 0),
    Trim(10, 9_000L, 20, -4),
    Phase(8, 8_000L, 25, 0),
    Magnet(8, 8_000L, 25, 0),
    Double(9, 8_000L, 25, 0),
    Freeze(7, 8_000L, 25, 0),
    Toxin(14, 11_000L, -30, -3);

    fun effect(): Effect? = when (this) {
        Rush -> Effect.Rush
        Calm -> Effect.Calm
        Phase -> Effect.Phase
        Magnet -> Effect.Magnet
        Double -> Effect.Double
        Freeze -> Effect.Freeze
        else -> null
    }
}

data class Settings(
    val mode: Mode = Mode.Classic,
    val cols: Int = 19,
    val rows: Int = 19,
    val startSpeed: Int = 7,
    val maxSpeed: Int = 18,
    val speedRamp: Boolean = true,
    val wrapWalls: Boolean = false,
    val obstacleDensity: Int = 0,
    val startLength: Int = 4,
    val itemsEnabled: Boolean = true,
    val toxinEnabled: Boolean = false,
) {
    /** `m3b.b()` 归一化：夹值 + 三条联动（无界强制环绕 / 迷宫密度下限 / 生存无道具）。 */
    fun normalized(): Settings {
        val c = cols.coerceIn(10, 40)
        val r = rows.coerceIn(10, 40)
        val s = startSpeed.coerceIn(3, 20)
        val m = maxSpeed.coerceIn(6, 30).coerceAtLeast(s)
        val dens = if (mode == Mode.Maze) obstacleDensity.coerceIn(4, 18)
        else obstacleDensity.coerceIn(0, 18)
        val wrap = wrapWalls || mode == Mode.Boundless
        val items = itemsEnabled && !(mode == Mode.Survival && !toxinEnabled)
        return copy(
            cols = c, rows = r, startSpeed = s, maxSpeed = m,
            obstacleDensity = dens, wrapWalls = wrap,
            startLength = startLength.coerceIn(2, 12), itemsEnabled = items,
        )
    }
}

data class Marker(val cell: Int, val item: Item, val expiresAtNanos: Long)

data class SnakeStats(
    val score: Int,
    val length: Int,
    val maxLength: Int,
    val steps: Int,
    val golden: Int,
    val powerUps: Int,
    val maxCombo: Int,
    val elapsedMs: Long,
)
