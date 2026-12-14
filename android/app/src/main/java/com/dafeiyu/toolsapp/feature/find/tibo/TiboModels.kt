package com.dafeiyu.toolsapp.feature.find.tibo

import org.json.JSONArray
import org.json.JSONObject
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime

/**
 * Tibo 重置追踪 —— 站点 `https://codex-resets.com`（社区工具，与 OpenAI 无关）。
 * 接口实证：`/api/resets?locale=zh-CN`（scheduled + events[reset_type, display_text, announced_at]）、
 * `/api/reset-requests`（cycle_id, since, count）。文案来自 `kj9` / `s3c` 字符串池。
 */

data class TiboEvent(
    val id: String,
    val typeLabel: String,
    val text: String,
    val announcedAt: Long,
    val url: String,
)

data class TiboSnapshot(
    val events: List<TiboEvent>,
    val nextResetText: String,
    val updatedText: String,
)

data class TiboRequests(
    val cycleId: String,
    val since: Long,
    val count: Int,
)

object TiboKit {
    const val TITLE = "Tibo今天重置了吗"
    const val REFRESH = "刷新"
    const val UPDATED_PREFIX = "更新于"
    const val REGULAR = "常规重置"
    const val BACKUP = "备用重置"
    const val OTHER = "其他重置"
    const val FULFILLED = "已兑现"
    const val UNFULFILLED = "未兑现"
    const val PENDING = "待记录"
    const val PENDING_NOTE = "待记录包含今天尚未记录及未到日期，不等同于未兑现。"
    const val OFFICIAL_NOTE = "站点观察确认，非官方公告；个人额度请自行核对。"
    const val FOOTER = "社区追踪工具，与 OpenAI 无关联。\n不代表个人账户额度或官方承诺。"
    const val CHALLENGE_TITLE = "重置挑战"
    const val CHALLENGE_UNAVAILABLE = "挑战记录暂时不可用"
    const val CHALLENGE_RETRY = "使用顶部刷新重试，或查看源站"
    const val LOAD_FAIL = "重置记录获取失败"
    const val EMPTY = "暂无重置记录"
    const val BASE = "https://codex-resets.com"
    const val RESETS_URL = "$BASE/api/resets?locale=zh-CN"
    const val REQUESTS_URL = "$BASE/api/reset-requests"

    fun typeLabel(raw: String): String = when (raw.lowercase()) {
        "regular", "normal", "primary" -> REGULAR
        "backup", "fallback" -> BACKUP
        else -> OTHER
    }

    fun parseResets(text: String, now: Long = System.currentTimeMillis()): TiboSnapshot? = runCatching {
        val root = JSONObject(text)
        val scheduled = root.optJSONObject("scheduled")
        val nextText = scheduled?.let {
            it.optString("next_reset_at")
                .ifBlank { it.optString("scheduled_at") }
                .ifBlank { it.optString("display_text") }
        }.orEmpty()
        val array = root.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val announced = parseEpoch(obj.optString("announced_at"))
                add(
                    TiboEvent(
                        id = obj.optString("id").ifBlank { obj.optString("tweet_id") },
                        typeLabel = typeLabel(obj.optString("reset_type")),
                        text = obj.optString("display_text"),
                        announcedAt = announced,
                        url = obj.optString("url").ifBlank { obj.optString("tweet_url") },
                    )
                )
            }
        }.sortedByDescending { it.announcedAt }
        TiboSnapshot(
            events = events,
            nextResetText = nextText,
            updatedText = relativeTime(now, now),
        )
    }.getOrNull()

    fun parseRequests(text: String): TiboRequests? = runCatching {
        val root = JSONObject(text)
        val obj = root.optJSONObject("data") ?: root
        TiboRequests(
            cycleId = obj.optString("cycle_id"),
            since = parseEpoch(obj.optString("since")),
            count = obj.optInt("count"),
        )
    }.getOrNull()

    fun challengeDay(since: Long, now: Long = System.currentTimeMillis()): Int {
        if (since <= 0L) return 0
        val days = Duration.between(Instant.ofEpochMilli(since), Instant.ofEpochMilli(now)).toDays()
        return (days + 1).coerceAtLeast(1).toInt()
    }

    fun challengeText(day: Int, total: Int): String = "挑战第 $day 天，共 $total 天"

    fun relativeTime(time: Long, now: Long = System.currentTimeMillis()): String {
        if (time <= 0L) return ""
        val diff = (now - time).coerceAtLeast(0)
        val minutes = diff / 60_000
        return when {
            minutes < 1 -> "刚刚"
            minutes < 60 -> "${minutes} 分钟前"
            minutes < 60 * 24 -> "${minutes / 60} 小时前"
            else -> "${minutes / (60 * 24)} 天前"
        }
    }

    fun dateText(time: Long): String {
        if (time <= 0L) return ""
        val dt = Instant.ofEpochMilli(time).atZone(java.time.ZoneId.systemDefault())
        return "%04d-%02d-%02d %02d:%02d".format(
            dt.year, dt.monthValue, dt.dayOfMonth, dt.hour, dt.minute
        )
    }

    private fun parseEpoch(raw: String): Long {
        if (raw.isBlank()) return 0L
        raw.toLongOrNull()?.let { return if (it < 10_000_000_000L) it * 1000 else it }
        return runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }
            .recoverCatching { Instant.parse(raw).toEpochMilli() }
            .getOrDefault(0L)
    }
}
