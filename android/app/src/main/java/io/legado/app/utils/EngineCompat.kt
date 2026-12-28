package io.legado.app.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Picture
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextPaint
import android.view.View
import android.widget.Toast
import androidx.core.content.ContextCompat
import io.legado.app.utils.canvasrecorder.record
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import splitties.init.appCtx
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** legado 排版引擎工具兼容层：按原版签名提供引擎实际调用的函数。 */

val GSON: Gson = Gson()

// ---- 单位转换 ----
fun Int.dpToPx(): Int = this.toFloat().dpToPx().toInt()
fun Float.dpToPx(): Float = android.util.TypedValue.applyDimension(
    android.util.TypedValue.COMPLEX_UNIT_DIP, this, appCtx.resources.displayMetrics
)
fun Int.spToPx(): Int = this.toFloat().spToPx().toInt()
fun Float.spToPx(): Float = android.util.TypedValue.applyDimension(
    android.util.TypedValue.COMPLEX_UNIT_SP, this, appCtx.resources.displayMetrics
)

// ---- 文本测量 ----
val TextPaint.textHeight: Float
    get() = fontMetrics.run { descent - ascent + leading }

fun TextPaint.getTextWidthsCompat(text: String, widths: FloatArray, reviewCharWidth: Float) {
    getTextWidths(text, widths)
    val lastReview = text.lastOrNull() == io.legado.app.ui.book.read.page.provider.ChapterProvider.reviewChar
    if (Build.VERSION.SDK_INT >= 35) {
        val letterSpacing = letterSpacing * textSize
        val half = letterSpacing * 0.5f
        for (i in widths.indices) if (widths[i] > 0) { widths[i] += half; break }
        if (lastReview) { widths[text.lastIndex] += letterSpacing; return }
        for (i in text.lastIndex downTo 0) if (widths[i] > 0) { widths[i] += half; break }
    } else if (lastReview && text.isNotEmpty()) {
        widths[text.lastIndex] = reviewCharWidth
    }
}

// ---- 集合 ----
fun List<Float>.fastSum(): Float {
    var sum = 0f
    for (i in indices) sum += this[i]
    return sum
}

fun <T> List<T>.fastBinarySearch(fromIndex: Int = 0, toIndex: Int = size, comparison: (T) -> Int): Int {
    var low = fromIndex
    var high = toIndex - 1
    while (low <= high) {
        val mid = (low + high).ushr(1)
        val cmp = comparison(get(mid))
        if (cmp < 0) low = mid + 1
        else if (cmp > 0) high = mid - 1
        else return mid
    }
    return -(low + 1)
}

inline fun <T, K : Comparable<K>> List<T>.fastBinarySearchBy(
    key: K?, fromIndex: Int = 0, toIndex: Int = size, crossinline selector: (T) -> K?
): Int = fastBinarySearch(fromIndex, toIndex) { compareValues(selector(it), key) }

// ---- 字符串 ----
fun String.splitNotBlank(vararg delimiter: String, limit: Int = 0): Array<String> =
    split(*delimiter, limit = limit).filter { it.isNotBlank() }.toTypedArray()

fun String.splitNotBlank(regex: Regex, limit: Int = 0): Array<String> =
    split(regex, limit = limit).filter { it.isNotBlank() }.toTypedArray()

inline fun <reified T> Gson.fromJsonObject(json: String?): Result<T> = runCatching {
    if (json.isNullOrBlank()) throw IllegalArgumentException("json is null")
    fromJson(json, object : TypeToken<T>() {}.type) as T
}

inline fun <reified T> Gson.fromJsonObject(inputStream: java.io.InputStream?): Result<T> = runCatching {
    if (inputStream == null) throw IllegalArgumentException("stream is null")
    val reader = inputStream.bufferedReader()
    fromJson(reader, object : TypeToken<T>() {}.type) as T
}

// ---- Context / View ----
fun Context.getCompatColor(id: Int): Int = ContextCompat.getColor(this, id)
val Context.isPad: Boolean get() = resources.configuration.smallestScreenWidthDp >= 600

fun Context.toastOnUi(message: Int, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}
fun Context.toastOnUi(message: CharSequence?, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message ?: "", duration).show()
}
fun Context.longToastOnUi(message: Int) = toastOnUi(message, Toast.LENGTH_LONG)
fun Context.longToastOnUi(message: CharSequence?) = toastOnUi(message, Toast.LENGTH_LONG)

fun View.invisible() { visibility = View.INVISIBLE }
fun View.invisible(condition: Boolean) { if (condition) visibility = View.INVISIBLE else visibility = View.VISIBLE }
fun View.gone() { visibility = View.GONE }
fun View.gone(condition: Boolean) { visibility = if (condition) View.GONE else View.VISIBLE }
fun View.setTextIfNotEqual(text: CharSequence) {
    if (this is android.widget.TextView && this.text.toString() != text.toString()) this.text = text
}

fun View.applyStatusBarPadding() {
    setOnApplyWindowInsetsListenerCompat { v, insets ->
        val top = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars()).top
        v.setPadding(v.paddingLeft, top, v.paddingRight, v.paddingBottom)
        insets
    }
}
fun View.applyNavigationBarPadding() {
    setOnApplyWindowInsetsListenerCompat { v, insets ->
        val bottom = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars()).bottom
        v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, bottom)
        insets
    }
}
fun View.setOnApplyWindowInsetsListenerCompat(
    listener: (View, androidx.core.view.WindowInsetsCompat) -> androidx.core.view.WindowInsetsCompat
) {
    androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets -> listener(v, insets) }
}

val View.isInMultiWindow: Boolean
    get() = false

// ---- View 截图（仿真翻页用）----
// 与 legado 原版 ViewExtensions.screenshot(bitmap, canvas) 保持一致：
// 先把 Bitmap 挂到传入的 Canvas 上（delegate 会复用同一个 Canvas），再绘制 View，
// 绘制完解绑并 prepareToDraw。旧实现漏了 setBitmap，导致仿真翻页拿到的
// cur/next 两张截图永远是空白，翻起处露不出下一页、背面也没有镜像文字。
fun View.screenshot(bitmap: Bitmap? = null, canvas: Canvas? = null): Bitmap? {
    if (width <= 0 || height <= 0) return null
    val screenshot = if (bitmap != null && bitmap.width == width && bitmap.height == height) {
        bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
        bitmap
    } else {
        bitmap?.recycle()
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }
    val c = canvas ?: Canvas()
    c.setBitmap(screenshot)
    c.save()
    c.translate(-scrollX.toFloat(), -scrollY.toFloat())
    this.draw(c)
    c.restore()
    c.setBitmap(null)
    screenshot.prepareToDraw()
    return screenshot
}
fun View.screenshot(picture: Picture): Bitmap? {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    picture.draw(Canvas(bmp))
    return bmp
}
fun View.screenshot(recorder: io.legado.app.utils.canvasrecorder.CanvasRecorder) {
    if (width > 0 && height > 0) {
        recorder.record(width, height) { this@screenshot.draw(this) }
    }
}

// ---- URI / Pad 工具别名（引擎 import io.legado.app.utils.isContentScheme）----
fun String.isContentScheme(): Boolean = startsWith("content://")

// ---- 事件总线（精简层无订阅者）----
fun postEvent(event: Any, value: Any) { /* no-op */ }

// ---- 其他 ----
fun buildMainHandler(): Handler = Handler(Looper.getMainLooper())

inline fun <T> throttle(
    wait: Long = 0L, leading: Boolean = true, trailing: Boolean = true, crossinline func: () -> T
): () -> Unit {
    var last = 0L
    return {
        val now = System.currentTimeMillis()
        if (now - last >= wait) { last = now; func() }
    }
}

fun Context.startActivity(cls: Class<*>, block: (Intent.() -> Unit)? = null) {
    val intent = Intent(this, cls)
    block?.invoke(intent)
    startActivity(intent)
}

inline fun <reified T : android.app.Activity> Context.startActivity(block: Intent.() -> Unit = {}) {
    val intent = Intent(this, T::class.java)
    block(intent)
    startActivity(intent)
}

fun androidx.fragment.app.FragmentActivity.showDialogFragment(dialog: androidx.fragment.app.DialogFragment) {
    runCatching { dialog.show(supportFragmentManager, dialog.javaClass.name) }
}

val Activity.activity: Activity get() = this

/** View 所在宿主 Activity。阅读页由工具箱内 ReadBookActivity 承载。 */
val View.activity: io.legado.app.ui.book.read.ReadBookActivity?
    get() = runCatching {
        var c: android.content.Context? = context
        while (c != null) {
            if (c is io.legado.app.ui.book.read.ReadBookActivity) return c
            c = (c as? android.content.ContextWrapper)?.baseContext
        }
        null
    }.getOrNull()

val Activity.isInMultiWindow: Boolean
    get() = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) isInMultiWindowMode else false

fun postEvent(event: Any) { /* 精简层：事件总线无需实现 */ }

fun Throwable.printOnDebug() { /* 精简层：不打印 */ }

// ---- SharedPreferences 委托（供精简版配置单例使用）----
private val configPrefs = appCtx.getSharedPreferences("legado_reader_config", Context.MODE_PRIVATE)

val appCtxPrefs: Prefs get() = Prefs

object Prefs {
    fun flush() { configPrefs.edit().apply() }

    fun intPref(key: String, default: Int) = object : ReadWriteProperty<Any?, Int> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = configPrefs.getInt(key, default)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) = configPrefs.edit().putInt(key, value).apply().let { Unit }
    }
    fun floatPref(key: String, default: Float) = object : ReadWriteProperty<Any?, Float> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = configPrefs.getFloat(key, default)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Float) = configPrefs.edit().putFloat(key, value).apply().let { Unit }
    }
    fun boolPref(key: String, default: Boolean) = object : ReadWriteProperty<Any?, Boolean> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = configPrefs.getBoolean(key, default)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) = configPrefs.edit().putBoolean(key, value).apply().let { Unit }
    }
    fun strPref(key: String, default: String) = object : ReadWriteProperty<Any?, String> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = configPrefs.getString(key, default) ?: default
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: String) = configPrefs.edit().putString(key, value).apply().let { Unit }
    }
    fun nullableStrPref(key: String, default: String? = null) = object : ReadWriteProperty<Any?, String?> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = configPrefs.getString(key, default)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: String?) =
            configPrefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply().let { Unit }
    }
    fun stringSetPref(key: String, default: Set<String>) = object : ReadWriteProperty<Any?, Set<String>> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = configPrefs.getStringSet(key, default) ?: default
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Set<String>) = configPrefs.edit().putStringSet(key, value).apply().let { Unit }
    }
}
