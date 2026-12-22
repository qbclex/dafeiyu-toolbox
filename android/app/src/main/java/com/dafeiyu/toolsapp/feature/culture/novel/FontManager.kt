package com.dafeiyu.toolsapp.feature.culture.novel

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * 小说阅读器字体按需下载：字体文件不再内置于 APK，改为从本站托管站点下载。
 * 下载后保存到应用私有目录 files/fonts/，加载时从这里读取。
 */
object FontManager {
    /** 与下载站 fonts/ 目录一一对应。索引 0 为系统默认，无需下载。 */
    data class FontEntry(val index: Int, val name: String, val file: String)

    val FONTS = listOf(
        FontEntry(1, "思源宋体", "NotoSerifSC.ttf"),
        FontEntry(2, "思源黑体", "NotoSansSC.ttf"),
        FontEntry(3, "霞鹜文楷", "LXGWWenKai-Regular.ttf"),
        FontEntry(4, "站酷快乐体", "ZCOOLKuaiLe.ttf"),
        FontEntry(5, "站酷黄油体", "ZCOOLQingKeHuangYou.ttf"),
        FontEntry(6, "站酷小薇体", "ZCOOLXiaoWei.ttf"),
        FontEntry(7, "马善政楷书", "MaShanZheng.ttf"),
        FontEntry(8, "柳建毛草", "LiuJianMaoCao.ttf"),
        FontEntry(9, "志莽行书", "ZhiMangXing.ttf"),
        FontEntry(10, "龙藏体", "LongCang.ttf"),
    )

    private const val FONT_BASE =
        "https://via-it-to-download.app.workbuddy.host/font/"
    private const val FONT_SHARECODE = "7UVTPGOSX7"

    private fun fontDir(context: Context): File =
        File(context.filesDir, "fonts").apply { if (!exists()) mkdirs() }

    fun localFile(context: Context, entry: FontEntry): File = File(fontDir(context), entry.file)

    fun isDownloaded(context: Context, entry: FontEntry): Boolean {
        val f = localFile(context, entry)
        return f.exists() && f.length() > 0L
    }

    suspend fun download(context: Context, entry: FontEntry): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val url = URL("$FONT_BASE${entry.file}?sharecode=$FONT_SHARECODE")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 60000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 dafeiyu-toolbox")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(Exception("下载站返回 $code"))
                }
                val total = conn.contentLength
                val dir = fontDir(context)
                val tmp = File(dir, entry.file + ".part")
                conn.inputStream.use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                        }
                        out.flush()
                    }
                }
                conn.disconnect()
                if (total > 0 && tmp.length() != total.toLong()) {
                    tmp.delete()
                    return@withContext Result.failure(Exception("文件不完整，请重试"))
                }
                val final = localFile(context, entry)
                if (final.exists()) final.delete()
                if (!tmp.renameTo(final)) {
                    tmp.copyTo(final, overwrite = true)
                    tmp.delete()
                }
                Result.success(final)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
