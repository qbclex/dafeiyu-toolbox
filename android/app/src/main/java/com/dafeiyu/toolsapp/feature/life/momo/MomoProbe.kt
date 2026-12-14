package com.dafeiyu.toolsapp.feature.life.momo

import java.io.File
import java.util.concurrent.TimeUnit

data class MomoResult(
    val check: MomoCheck,
    val found: Boolean,
    val detail: String = "",
)

object MomoProbe {

    fun runAll(checks: List<MomoCheck> = MomoKit.CHECKS): List<MomoResult> {
        val maps = runCatching { File("/proc/self/maps").readText() }.getOrDefault("")
        val props = HashMap<String, String>()
        return checks.map { check ->
            val found = when (check.kind) {
                ProbeKind.FILE_EXISTS -> File(check.target).exists()
                ProbeKind.PROP_EQUALS -> {
                    val value = props.getOrPut(check.target) { getProp(check.target) }
                    value.equals(check.expectValue, true)
                }
                ProbeKind.PROP_EMPTY -> {
                    val value = props.getOrPut(check.target) { getProp(check.target) }
                    value.isBlank()
                }
                ProbeKind.ENV_EXISTS -> System.getenv(check.target) != null
                ProbeKind.MAPS_CONTAINS -> maps.contains(check.target, true)
                ProbeKind.CLASS_EXISTS -> runCatching { Class.forName(check.target) }.isSuccess
                ProbeKind.CMD_EXISTS -> commandWorks(check.target)
            }
            MomoResult(check = check, found = found)
        }
    }

    private fun getProp(key: String): String = runCatching {
        val process = ProcessBuilder("getprop", key).redirectErrorStream(true).start()
        val ok = process.waitFor(800, TimeUnit.MILLISECONDS)
        if (!ok) {
            process.destroy()
            return@runCatching ""
        }
        process.inputStream.bufferedReader().readText().trim()
    }.getOrDefault("")

    private fun commandWorks(command: String): Boolean = runCatching {
        val parts = command.split(" ")
        val process = ProcessBuilder(parts).redirectErrorStream(true).start()
        val ok = process.waitFor(800, TimeUnit.MILLISECONDS)
        if (!ok) {
            process.destroy()
            return@runCatching false
        }
        process.exitValue() == 0
    }.getOrDefault(false)
}
