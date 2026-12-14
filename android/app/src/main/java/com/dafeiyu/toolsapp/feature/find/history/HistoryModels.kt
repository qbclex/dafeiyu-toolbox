package com.dafeiyu.toolsapp.feature.find.history

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * 历史上的今天（程序员向）—— 数据源 `https://uapis.cn/api/v1/history/programmer?month=&day=`，
 * 返回 { date, events: [{ year, title, description, category }] }（已实测）。
 * 文案来自 `bk0` / `o61`：历史记录 / 暂无有效记录 / 暂无记录 可切换其他日期查看。
 */

data class HistoryEvent(
    val year: String,
    val title: String,
    val description: String,
    val category: String,
)

object HistoryKit {
    const val TITLE = "历史上的今天"
    const val PREV_DAY = "前一天"
    const val NEXT_DAY = "后一天"
    const val TODAY = "今天"
    const val EMPTY = "暂无记录\n可切换其他日期查看"
    const val EMPTY_EVENTS = "暂无有效记录"
    const val LOAD_FAIL = "历史记录获取失败，请稍后重试"
    const val SOURCE = "数据来源于 uapis.cn，条目内容以原始描述为准。"
    const val BASE = "https://uapis.cn/api/v1/history/programmer"

    fun url(date: LocalDate): String = "$BASE?month=${date.monthValue}&day=${date.dayOfMonth}"

    fun parse(text: String): List<HistoryEvent>? = runCatching {
        val root = JSONObject(text)
        val array = root.optJSONArray("events") ?: JSONArray()
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                if (title.isBlank()) continue
                add(
                    HistoryEvent(
                        year = obj.optString("year"),
                        title = title,
                        description = obj.optString("description"),
                        category = obj.optString("category"),
                    )
                )
            }
        }.sortedByDescending { it.year.toIntOrNull() ?: 0 }
    }.getOrNull()

    fun dateLabel(date: LocalDate): String = "%d 月 %d 日".format(date.monthValue, date.dayOfMonth)

    fun isToday(date: LocalDate): Boolean = date == LocalDate.now()
}
