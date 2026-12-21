package io.legado.app.ui.book.read

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import io.legado.app.constant.PageAnim
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.ui.book.read.page.provider.ChapterProvider

/**
 * 阅读设置面板：直接读写 legado 原版 [ReadBookConfig] / [AppConfig]，
 * 设置即时写入并触发重排版。作为阅读页的内嵌面板，不是独立功能。
 */
object ReaderSettingsPanel {

    private val bgPresets = listOf(
        "羊皮纸" to "#FFF6E8",
        "纯白" to "#FFFFFF",
        "护眼" to "#D7E9C8",
        "浅灰" to "#E8E8E8",
        "暗色" to "#2B2B2B",
        "深夜" to "#121212",
    )
    private val animNames = listOf("覆盖", "平移", "仿真", "滚动", "无动画")
    private val animValues = listOf(
        PageAnim.coverPageAnim, PageAnim.slidePageAnim, PageAnim.simulationPageAnim,
        PageAnim.scrollPageAnim, PageAnim.noAnim,
    )

    fun show(context: Context, onChanged: () -> Unit) {
        val density = context.resources.displayMetrics.density
        val pad = (16 * density).toInt()
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        fun title(text: String) = TextView(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(Color.parseColor("#E53935"))
            typeface = Typeface.DEFAULT_BOLD
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = (14 * density).toInt()
            layoutParams = lp
        }

        fun seekRow(label: String, min: Int, max: Int, cur: Int, fmt: (Int) -> String, set: (Int) -> Unit) {
            root.addView(TextView(context).apply {
                this.text = label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(Color.parseColor("#333333"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (10 * density).toInt() }
            })
            val valueTv = TextView(context).apply {
                text = fmt(cur)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(Color.parseColor("#888888"))
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(SeekBar(context).apply {
                this.min = min; this.max = max; progress = cur
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 4f)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                        if (!fromUser) return
                        valueTv.text = fmt(p)
                        set(p)
                        ChapterProvider.upStyle()
                        onChanged()
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            })
            row.addView(valueTv)
            root.addView(row)
        }

        fun buttonGroup(label: String, names: List<String>, selected: Int, onPick: (Int) -> Unit) {
            root.addView(title(label))
            val wrap = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            names.forEachIndexed { idx, name ->
                wrap.addView(Button(context).apply {
                    text = name
                    isAllCaps = false
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    setBackgroundResource(
                        if (idx == selected) android.R.drawable.btn_default else android.R.drawable.btn_default
                    )
                    alpha = if (idx == selected) 1f else 0.6f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        .apply { leftMargin = if (idx == 0) 0 else (4 * density).toInt() }
                    setOnClickListener { onPick(idx); this.alpha = 1f; onChanged() }
                })
            }
            root.addView(wrap)
        }

        root.addView(title("文字"))
        seekRow("字号", 12, 40, ReadBookConfig.textSize, { "${it}sp" }) {
            ReadBookConfig.textSize = it
        }
        seekRow("行距", 0, 30, ReadBookConfig.lineSpacingExtra, { "${it / 10f}" }) {
            ReadBookConfig.lineSpacingExtra = it
        }
        seekRow("段距", 0, 20, ReadBookConfig.paragraphSpacing, { "${it / 10f}" }) {
            ReadBookConfig.paragraphSpacing = it
        }
        seekRow("左右边距", 8, 40, ReadBookConfig.paddingLeft, { "${it}dp" }) {
            ReadBookConfig.paddingLeft = it; ReadBookConfig.paddingRight = it
        }

        root.addView(title("翻页方式"))
        val animSel = animValues.indexOf(ReadBookConfig.pageAnim).coerceAtLeast(0)
        buttonGroup("动画", animNames, animSel) { idx ->
            ReadBookConfig.pageAnim = animValues[idx]
        }

        root.addView(title("背景"))
        val bgWrap = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val curColor = ReadBookConfig.bgMeanColor
        bgPresets.forEach { (name, hex) ->
            val c = Color.parseColor(hex)
            bgWrap.addView(Button(context).apply {
                text = name
                isAllCaps = false
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextColor(if (c == Color.WHITE || hex == "#FFF6E8" || hex == "#E8E8E8" || hex == "#D7E9C8") Color.BLACK else Color.WHITE)
                setBackgroundColor(c)
                alpha = if (c == curColor) 1f else 0.75f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { leftMargin = (3 * density).toInt() }
                setOnClickListener {
                    ReadBookConfig.bgMeanColor = c
                    ReadBookConfig.bgStyle = hex
                    ReadBookConfig.upBg(0, 0)
                    AppConfig.isNightTheme = c == Color.parseColor("#121212") || c == Color.parseColor("#2B2B2B")
                    onChanged()
                }
            })
        }
        root.addView(bgWrap)

        val scroll = android.widget.ScrollView(context).apply { addView(root) }
        AlertDialog.Builder(context)
            .setTitle("阅读设置")
            .setView(scroll)
            .setPositiveButton("完成", null)
            .show()
    }
}
