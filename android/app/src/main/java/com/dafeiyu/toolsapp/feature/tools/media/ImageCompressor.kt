package com.dafeiyu.toolsapp.feature.tools.media

import android.graphics.Bitmap
import android.os.Build
import java.io.ByteArrayOutputStream
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 图片压缩 · 按目标 KB。
 *
 * 还原自 `pd5.l`（1,613 行协程体）+ `pd5.m`（单次编码）。
 * 算法骨架经真机行为对拍确认，见 `report/图片压缩-二分画质与阶梯缩放还原.md`。
 *
 * 三条已被真机数据钉死的常量：
 * 1. 首个预试画质 = 90；
 * 2. 二分区间 = [5, 94]，闭区间；
 * 3. 阶梯缩放因子 = 0.82，最多 40 档。
 */
object ImageCompressor {

    /** 压缩策略，对应 `rd5`。 */
    enum class Strategy(val label: String) {
        QUALITY("质量压缩"),
        TARGET_SIZE("按目标KB"),
        SCALE("尺寸与预设"),
    }

    /** 输出编码格式，对应 `qd5`。 */
    enum class Format(
        val enumName: String,
        val label: String,
        val extension: String,
        val mimeType: String,
    ) {
        JPEG("JPEG", "JPEG", "jpg", "image/jpeg"),
        WEBP("WEBP", "WebP有损", "webp", "image/webp"),
        WEBP_LOSSLESS("WEBP_LOSSLESS", "WebP无损", "webp", "image/webp"),
        PNG("PNG", "PNG", "png", "image/png");

        /** 对应 `qd5.a()`：PNG 与 WebP 无损视为无损格式。 */
        val isLossless: Boolean
            get() = this == PNG || this == WEBP_LOSSLESS

        /**
         * 对应 `pd5.l` 里的 ordinal 分支。
         * API 30 才有 WEBP_LOSSY / WEBP_LOSSLESS 常量；低版本 WebP 无损返回 null，
         */
        val compressFormat: Bitmap.CompressFormat?
            get() = when (this) {
                JPEG -> Bitmap.CompressFormat.JPEG
                PNG -> Bitmap.CompressFormat.PNG
                WEBP -> if (Build.VERSION.SDK_INT >= 30) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                WEBP_LOSSLESS -> if (Build.VERSION.SDK_INT >= 30) {
                    Bitmap.CompressFormat.WEBP_LOSSLESS
                } else {
                    null
                }
            }
    }

    /** 压缩产物。 */
    data class Result(
        val bytes: ByteArray,
        val width: Int,
        val height: Int,
        val format: Format,
        val quality: Int,
        /** 阶梯缩放档位，0 表示原始尺寸 */
        val scaleStep: Int,
    )

    /** 目标体积下限 / 上限，对应 `md5` 的「目标体积请输入 1～10240 KB」。 */
    const val TARGET_KB_MIN = 1
    const val TARGET_KB_MAX = 10240

    /** 首个预试画质（`pd5.l` 的 `const/16 v0, 0x5a`）。 */
    private const val FIRST_TRIAL_QUALITY = 90

    /** 二分前的高画质预试（`const/16 v15, 0x5f`）。 */
    private const val HIGH_TRIAL_QUALITY = 95

    /** 二分下界 / 上界（`const/4 v0, 0x5` / `const/16 v0, 0x5e`）。 */
    private const val SEARCH_LOW = 5
    private const val SEARCH_HIGH = 94

    /** 阶梯缩放因子与最大档数（`0x3fea3d70a3d70a3d` = 0.82，`0x28` = 40）。 */
    private const val SCALE_FACTOR = 0.82
    private const val MAX_SCALE_STEPS = 40

    /**
     * 按目标体积压缩。
     *
     * @param targetKb 目标上限，1..10240 KB
     * @param baseQuality UI 上的画质百分比（质量压缩模式用）
     */
    fun compressToTarget(
        source: Bitmap,
        format: Format,
        targetKb: Int,
        baseQuality: Int,
    ): Result {
        require(targetKb in TARGET_KB_MIN..TARGET_KB_MAX) {
            "目标体积请输入 $TARGET_KB_MIN～$TARGET_KB_MAX KB"
        }
        val targetBytes = targetKb.toLong() * 1024L

        // 「目标KB自动JPEG有损」：无损格式在此模式下被强制降级为 JPEG
        val effectiveFormat = if (format.isLossless) Format.JPEG else format
        val compressFormat = effectiveFormat.compressFormat
            ?: throw IllegalArgumentException("WebP 无损需要 Android 11 或更高版本，请改选 PNG")

        val originalWidth = source.width
        val originalHeight = source.height

        var current = source
        try {
            for (step in 0 until MAX_SCALE_STEPS) {
                val candidate = scaleForStep(current, originalWidth, originalHeight, step)
                val scaled = candidate != current

                // ① 首试 90
                var bytes = encode(candidate, compressFormat, FIRST_TRIAL_QUALITY)
                if (bytes.size.toLong() in 1..targetBytes) {
                    return Result(bytes, candidate.width, candidate.height, effectiveFormat, FIRST_TRIAL_QUALITY, step)
                }

                //    （目标 500 与 600 输出同为 382.5KB 的平台即为证据），故此处跳过。

                // ③ 再试 95
                bytes = encode(candidate, compressFormat, HIGH_TRIAL_QUALITY)
                if (bytes.size.toLong() in 1..targetBytes) {
                    return Result(bytes, candidate.width, candidate.height, effectiveFormat, HIGH_TRIAL_QUALITY, step)
                }

                // ④ 二分 [5, 94]，取满足体积的最大画质
                var low = SEARCH_LOW
                var high = SEARCH_HIGH
                var best: ByteArray? = null
                var bestQuality = SEARCH_LOW
                while (low <= high) {
                    val mid = (low + high) / 2
                    val attempt = encode(candidate, compressFormat, mid)
                    if (attempt.size.toLong() <= targetBytes) {
                        best = attempt
                        bestQuality = mid
                        low = mid + 1
                    } else {
                        high = mid - 1
                    }
                }
                best?.let {
                    return Result(it, candidate.width, candidate.height, effectiveFormat, bestQuality, step)
                }

                // ⑤ 本档无解，缩一档重来
                if (scaled && candidate !== current) current = candidate
                if (candidate.width <= 1 && candidate.height <= 1) break
            }
        } finally {
            if (current !== source) current.recycle()
        }
        throw IllegalArgumentException("无法压缩到目标体积，请提高目标 KB 后重试（未生成可保存结果）")
    }

    /** 质量压缩模式：单次编码，不判体积。 */
    fun compressByQuality(source: Bitmap, format: Format, quality: Int): Result {
        val compressFormat = format.compressFormat
            ?: throw IllegalArgumentException("WebP 无损需要 Android 11 或更高版本，请改选 PNG")
        val q = quality.coerceIn(1, 100)
        return Result(encode(source, compressFormat, q), source.width, source.height, format, q, 0)
    }

    /**
     * 阶梯缩放：`round(original * 0.82^step)`，并夹到 `[1, original]`。
     * 对应 `pd5.l` 的 `Math.pow(0.82, step)` + `roundToInt()` + `coerceIn(1, original)`。
     */
    fun scaledSize(originalWidth: Int, originalHeight: Int, step: Int): Pair<Int, Int> {
        require(step in 0 until MAX_SCALE_STEPS)
        val factor = SCALE_FACTOR.pow(step.toDouble())
        val w = (originalWidth * factor).roundToInt().coerceIn(1, originalWidth)
        val h = (originalHeight * factor).roundToInt().coerceIn(1, originalHeight)
        return w to h
    }

    private fun scaleForStep(
        bitmap: Bitmap,
        originalWidth: Int,
        originalHeight: Int,
        step: Int,
    ): Bitmap {
        val (w, h) = scaledSize(originalWidth, originalHeight, step)
        if (w == bitmap.width && h == bitmap.height) return bitmap
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    /** 单次编码，对应 `pd5.m`。 */
    private fun encode(bitmap: Bitmap, format: Bitmap.CompressFormat, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        return out.use {
            if (!bitmap.compress(format, quality, it)) {
                throw IllegalStateException("图片编码失败，请尝试其他格式")
            }
            it.toByteArray()
        }
    }
}
