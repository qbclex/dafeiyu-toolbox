package com.dafeiyu.toolsapp.feature.life.sysmon

/** 系统监视器：标题与副标题取自 `q4b`，采样逻辑为纯函数便于自测。 */
object SystemMonitorKit {
    const val TITLE = "系统监视器"
    const val SUBTITLE = "实时硬件监控"
    const val CPU = "CPU 使用率"
    const val MEMORY = "内存占用"
    const val BATTERY = "电池"
    const val TEMPERATURE = "温度"
    const val VOLTAGE = "电压"

    data class CpuSample(val idle: Long, val total: Long)

    fun parseProcStat(text: String): CpuSample? {
        val line = text.lineSequence().firstOrNull { it.startsWith("cpu ") } ?: return null
        val parts = line.trim().split(Regex("\\s+"))
        if (parts.size < 5) return null
        val nums = parts.drop(1).mapNotNull { it.toLongOrNull() }
        if (nums.size < 4) return null
        val idle = nums[3] + nums.getOrElse(4) { 0L }
        return CpuSample(idle, nums.sum())
    }

    fun cpuPercent(prev: CpuSample, cur: CpuSample): Int {
        val dTotal = cur.total - prev.total
        val dIdle = cur.idle - prev.idle
        if (dTotal <= 0L) return 0
        return (((dTotal - dIdle) * 100) / dTotal).toInt().coerceIn(0, 100)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format("%.0f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format("%.0f MB", mb)
        return String.format("%.1f GB", mb / 1024.0)
    }

    fun batteryPercent(level: Int, scale: Int): Int =
        if (scale <= 0) 0 else (level * 100 / scale).coerceIn(0, 100)
}
