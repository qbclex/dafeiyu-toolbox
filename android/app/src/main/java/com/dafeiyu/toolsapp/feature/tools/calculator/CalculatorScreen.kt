package com.dafeiyu.toolsapp.feature.tools.calculator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.util.Locale

/**
 * 科学计算器界面。
 *
 * 页签：计算 / 图像 / 求解 / 微积分 / 矩阵。
 * 计算页布局按装置实测坐标还原；其余页签为同语义实现：
 *  - 图像：绘制 y=f(x)（表达式可含 x），支持缩放 x 范围；
 *  - 求解：扫描 + 二分求 f(x)=0 的实根；
 *  - 微积分：数值导数与定积分（辛普森法）；
 *  - 矩阵：2×2 / 3×3 行列式、逆矩阵、转置。
 */
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel = remember { CalculatorViewModel() },
) {
    var tab by remember { mutableIntStateOf(0) }
    var showFunctions by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val tabs = listOf("计算", "图像", "求解", "微积分", "矩阵")

    // 页面底色交给全局 AppBackground，背景纹理在工具内部也保持连续
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            "科学计算器",
            color = colors.onBackground,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
        )

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            tabs.forEachIndexed { i, label ->
                Text(
                    label,
                    color = if (i == tab) colors.primary else colors.onSurfaceVariant,
                    fontSize = 15.sp,
                    fontWeight = if (i == tab) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.clickable { tab = i }.padding(vertical = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (tab) {
            0 -> CalcPane(viewModel) { showFunctions = true }
            1 -> GraphPane(viewModel)
            2 -> SolvePane(viewModel)
            3 -> CalculusPane(viewModel)
            else -> MatrixPane()
        }
    }

    if (showFunctions) {
        FunctionSheet(
            onDismiss = { showFunctions = false },
            onPickFunction = { fn ->
                viewModel.insertFunction(fn)
                showFunctions = false
            },
            onPickConstant = { c ->
                viewModel.insertConstant(c)
                showFunctions = false
            },
        )
    }
}

// ------------------------------------------------------------------ 计算页

@Composable
private fun ColumnScope.CalcPane(viewModel: CalculatorViewModel, onShowFunctions: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(verticalAlignment = Alignment.CenterVertically) {
        ModeChip(viewModel.settings.angleMode.label) {
            viewModel.updateSettings {
                it.copy(
                    angleMode = when (it.angleMode) {
                        AngleMode.DEGREE -> AngleMode.RADIAN
                        AngleMode.RADIAN -> AngleMode.GRADIAN
                        AngleMode.GRADIAN -> AngleMode.DEGREE
                    }
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        ModeChip(viewModel.settings.notation.label) {
            viewModel.updateSettings {
                it.copy(
                    notation = NotationMode.entries[
                        (it.notation.ordinal + 1) % NotationMode.entries.size
                    ]
                )
            }
        }
    }

    Spacer(Modifier.weight(1f))

    Text(
        text = viewModel.expression,
        color = colors.onBackground,
        fontSize = 34.sp,
        textAlign = TextAlign.End,
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = viewModel.preview,
        color = if (viewModel.isError) colors.outline else colors.onSurfaceVariant,
        fontSize = 20.sp,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(24.dp))

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CalculatorKeypad.topRow.forEach { key ->
            KeyBox(key, Modifier.weight(1f)) {
                if (key.label == "函数") onShowFunctions() else viewModel.press(key)
            }
        }
    }

    Spacer(Modifier.height(6.dp))

    CalculatorKeypad.rows.forEach { row ->
        Row(
            Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            row.forEach { key ->
                KeyBox(key, Modifier.weight(key.span.toFloat())) { viewModel.press(key) }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
}

// ------------------------------------------------------------------ 图像页

@Composable
private fun ColumnScope.GraphPane(viewModel: CalculatorViewModel) {
    var span by remember { mutableFloatStateOf(10f) }
    val expression = viewModel.expression
    val colors = MaterialTheme.colorScheme
    val curve = colors.primary
    val grid = colors.outline.copy(alpha = 0.25f)

    val samples = remember(expression, span, viewModel.settings) {
        val n = 480
        val values = FloatArray(n + 1)
        for (i in 0..n) {
            val x = -span + 2f * span * i / n
            val r = ExpressionEvaluator.evaluate(
                expression, viewModel.settings,
                x = BigDecimal(x.toString()),
            )
            values[i] = ((r as? ExpressionEvaluator.Result.Ok)?.value)
                ?.toDouble()?.takeIf { it.isFinite() }?.toFloat() ?: Float.NaN
        }
        values
    }

    Text("f(x) = $expression", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(6.dp))
    Box(
        Modifier.weight(1f).fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(16.dp))
            .padding(10.dp),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val amp = run {
                var m = 0f
                samples.forEach { v -> if (!v.isNaN()) m = maxOf(m, kotlin.math.abs(v)) }
                m.coerceIn(1f, 1e7f)
            }
            fun xToPx(x: Float) = (x + span) / (2f * span) * size.width
            fun yToPx(y: Float) = size.height / 2f - (y / amp) * (size.height / 2f) * 0.92f

            for (i in 0..10) {
                val gx = size.width * i / 10f
                drawLine(grid, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                val gy = size.height * i / 10f
                drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            }
            drawLine(colors.outline, Offset(0f, yToPx(0f)), Offset(size.width, yToPx(0f)), strokeWidth = 2f)
            drawLine(colors.outline, Offset(xToPx(0f), 0f), Offset(xToPx(0f), size.height), strokeWidth = 2f)

            var prev: Offset? = null
            samples.forEachIndexed { i, y ->
                if (y.isNaN()) {
                    prev = null
                } else {
                    val p = Offset(xToPx(-span + 2f * span * i / samples.size), yToPx(y))
                    prev?.let { pt ->
                        if (kotlin.math.abs(pt.y - p.y) < size.height) {
                            drawLine(curve, pt, p, strokeWidth = 4f)
                        }
                    }
                    prev = p
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("x ∈ [-${trimNum(span)}, ${trimNum(span)}]", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.weight(1f))
        Button(onClick = { span = (span / 2f).coerceAtLeast(0.5f) }) { Text("放大") }
        Spacer(Modifier.width(8.dp))
        Button(onClick = { span = (span * 2f).coerceAtMost(1000f) }) { Text("缩小") }
    }
    Text(
        "在「计算」页输入含 x 的表达式（如 sin(x)）",
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
    )
}

// ------------------------------------------------------------------ 求解页

@Composable
private fun SolvePane(viewModel: CalculatorViewModel) {
    var roots by remember { mutableStateOf<List<Double>?>(null) }
    var computing by remember { mutableStateOf(false) }
    val expression = viewModel.expression
    val colors = MaterialTheme.colorScheme

    Text("求 f(x) = 0 的实根", style = MaterialTheme.typography.titleSmall)
    Text("f(x) = $expression", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(12.dp))
    Button(onClick = {
        computing = true
        roots = solveRoots(expression, viewModel.settings)
        computing = false
    }) { Text(if (computing) "求解中…" else "开始求解（-50 ≤ x ≤ 50）") }

    Spacer(Modifier.height(16.dp))
    val result = roots
    when {
        result == null -> Text(
            "点击上方按钮扫描区间并二分逼近实根",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        result.isEmpty() -> Text("在 [-50, 50] 内未找到实根", style = MaterialTheme.typography.bodyMedium)
        else -> Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("找到 ${result.size} 个实根：", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            result.forEachIndexed { i, r ->
                Text(
                    "x${i + 1} = ${formatNum(r, 10)}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

// ------------------------------------------------------------------ 微积分页

@Composable
private fun CalculusPane(viewModel: CalculatorViewModel) {
    var x0 by remember { mutableStateOf("1") }
    var a by remember { mutableStateOf("0") }
    var b by remember { mutableStateOf("1") }
    var derivative by remember { mutableStateOf<Double?>(null) }
    var integral by remember { mutableStateOf<Double?>(null) }
    var message by remember { mutableStateOf("") }
    val expression = viewModel.expression
    val colors = MaterialTheme.colorScheme

    Text("数值导数与定积分", style = MaterialTheme.typography.titleSmall)
    Text("f(x) = $expression", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = x0, onValueChange = { x0 = it },
            label = { Text("x₀ 求导点") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = a, onValueChange = { a = it },
            label = { Text("积分下限 a") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = b, onValueChange = { b = it },
            label = { Text("上限 b") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(10.dp))
    Button(onClick = {
        val px = x0.toDoubleOrNull()
        val pa = a.toDoubleOrNull()
        val pb = b.toDoubleOrNull()
        message = when {
            px == null -> "求导点不是有效数字"
            pa == null || pb == null -> "积分区间不是有效数字"
            pa == pb -> "积分上下限不能相同"
            else -> {
                derivative = numericDerivative(expression, viewModel.settings, px)
                integral = numericIntegral(expression, viewModel.settings, pa, pb)
                ""
            }
        }
    }) { Text("计算") }

    Spacer(Modifier.height(16.dp))
    if (message.isNotBlank()) {
        Text(message, color = colors.error, style = MaterialTheme.typography.bodyMedium)
    }
    derivative?.let {
        Text("f'(x₀) ≈ ${formatNum(it, 10)}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 4.dp))
    }
    integral?.let {
        Text("∫f(x)dx ≈ ${formatNum(it, 10)}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 4.dp))
    }
    Text(
        "导数用中心差分，积分用辛普森法（n=2000）",
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

// ------------------------------------------------------------------ 矩阵页

@Composable
private fun MatrixPane() {
    var dim by remember { mutableIntStateOf(2) }
    var cells by remember { mutableStateOf(List(9) { i -> if (i % 4 == 0) "1" else "0" }) }
    var output by remember { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { dim = 2; output = "" }) { Text("2×2") }
        Button(onClick = { dim = 3; output = "" }) { Text("3×3") }
    }
    Spacer(Modifier.height(12.dp))

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (r in 0 until dim) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until dim) {
                    val idx = r * 3 + c
                    OutlinedTextField(
                        value = cells[idx],
                        onValueChange = { v ->
                            cells = cells.toMutableList().also { it[idx] = v }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(fontSize = 16.sp, textAlign = TextAlign.Center),
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    fun nums(): List<Double?> = (0 until dim * dim).map { i -> cells[(i / dim) * 3 + i % dim].toDoubleOrNull() }
    fun matrixText(m: List<Double>): String {
        val sb = StringBuilder()
        for (r in 0 until dim) {
            sb.append("[ ")
            for (c in 0 until dim) {
                sb.append(formatNum(m[r * dim + c], 6).padStart(12))
                sb.append(" ")
            }
            sb.append("]\n")
        }
        return sb.toString().trimEnd()
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
            val v = nums()
            output = if (v.any { it == null }) "存在无效数字"
            else {
                val m = v.map { it!! }
                val det = determinant(m, dim)
                "det A = ${formatNum(det, 10)}"
            }
        }) { Text("行列式") }

        Button(onClick = {
            val v = nums()
            output = if (v.any { it == null }) "存在无效数字"
            else {
                val m = v.map { it!! }
                val det = determinant(m, dim)
                if (kotlin.math.abs(det) < 1e-12) "矩阵不可逆（det = 0）"
                else "A⁻¹ =\n" + matrixText(inverse(m, dim, det))
            }
        }) { Text("逆矩阵") }

        Button(onClick = {
            val v = nums()
            output = if (v.any { it == null }) "存在无效数字"
            else "Aᵀ =\n" + matrixText(transpose(v.map { it!! }, dim))
        }) { Text("转置") }
    }

    Spacer(Modifier.height(16.dp))
    if (output.isNotBlank()) {
        Text(
            output,
            style = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 14.sp),
            color = colors.onSurface,
        )
    }
    Spacer(Modifier.height(16.dp))
    Text(
        "列主序输入：第 1 行从左到右，再第 2 行……",
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurfaceVariant,
    )
}

// ------------------------------------------------------------------ 数值算法

private fun evalAt(expression: String, settings: CalculatorSettings, x: Double): Double? {
    val r = ExpressionEvaluator.evaluate(expression, settings, x = BigDecimal(x.toString()))
    return (r as? ExpressionEvaluator.Result.Ok)?.value?.toDouble()?.takeIf { it.isFinite() }
}

private fun solveRoots(expression: String, settings: CalculatorSettings): List<Double> {
    val roots = ArrayList<Double>()
    val step = 0.1
    var prevX = -50.0
    var prevY = evalAt(expression, settings, prevX)
    var x = prevX + step
    while (x <= 50.0 + 1e-9) {
        val y = evalAt(expression, settings, x)
        if (y != null) {
            val pv = prevY
            if (y == 0.0) {
                addRoot(roots, x)
            } else if (pv != null && pv != 0.0 && pv * y < 0) {
                var lo = prevX
                var hi = x
                var flo: Double = pv
                repeat(60) {
                    val mid = (lo + hi) / 2
                    val fm = evalAt(expression, settings, mid) ?: return@repeat
                    if (flo * fm <= 0) hi = mid else { lo = mid; flo = fm }
                }
                addRoot(roots, (lo + hi) / 2)
            }
        }
        prevX = x
        prevY = y
        x += step
    }
    return roots.take(20)
}

private fun addRoot(roots: MutableList<Double>, r: Double) {
    if (roots.none { kotlin.math.abs(it - r) < 1e-4 }) roots.add(r)
}

private fun numericDerivative(expression: String, settings: CalculatorSettings, point: Double): Double? {
    val h = 1e-6
    val f1 = evalAt(expression, settings, point + h) ?: return null
    val f2 = evalAt(expression, settings, point - h) ?: return null
    return (f1 - f2) / (2 * h)
}

private fun numericIntegral(expression: String, settings: CalculatorSettings, a: Double, b: Double): Double? {
    val n = 2000
    val h = (b - a) / n
    var sum = 0.0
    for (i in 0..n) {
        val x = a + i * h
        val y = evalAt(expression, settings, x) ?: return null
        sum += when (i) {
            0, n -> y
            else -> if (i % 2 == 0) 2 * y else 4 * y
        }
    }
    return sum * h / 3
}

private fun determinant(m: List<Double>, n: Int): Double = when (n) {
    2 -> m[0] * m[3] - m[1] * m[2]
    else -> m[0] * (m[4] * m[8] - m[5] * m[7]) -
        m[1] * (m[3] * m[8] - m[5] * m[6]) +
        m[2] * (m[3] * m[7] - m[4] * m[6])
}

private fun inverse(m: List<Double>, n: Int, det: Double): List<Double> {
    if (n == 2) {
        return listOf(m[3] / det, -m[1] / det, -m[2] / det, m[0] / det)
    }
    val out = DoubleArray(9)
    for (r in 0 until 3) for (c in 0 until 3) {
        val a = m[(r + 1) % 3 * 3 + (c + 1) % 3]
        val b = m[(r + 1) % 3 * 3 + (c + 2) % 3]
        val c1 = m[(r + 2) % 3 * 3 + (c + 1) % 3]
        val d = m[(r + 2) % 3 * 3 + (c + 2) % 3]
        val cofactor = a * d - b * c1
        out[c * 3 + r] = cofactor / det
    }
    return out.toList()
}

private fun transpose(m: List<Double>, n: Int): List<Double> =
    (0 until n * n).map { i -> m[(i % n) * n + i / n] }

private fun formatNum(v: Double, digits: Int): String {
    if (!v.isFinite()) return "—"
    val s = String.format(Locale.US, "%.${digits}g", v)
    return s
}

private fun trimNum(v: Float): String {
    val s = String.format(Locale.US, "%.2f", v)
    return s.trimEnd('0').trimEnd('.')
}

// ------------------------------------------------------------------ 通用组件

@Composable
private fun ModeChip(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .background(colors.surfaceVariant, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(label, color = colors.onSurfaceVariant, fontSize = 13.sp)
    }
}

@Composable
private fun KeyBox(key: KeySpec, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isAccent = key.kind == KeyKind.EVALUATE ||
        (key.kind == KeyKind.ACTION && key.label != "清空")
    Box(
        modifier
            .height(56.dp)
            .background(
                if (isAccent) colors.primary else colors.surfaceVariant,
                RoundedCornerShape(14.dp),
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            key.label,
            color = if (isAccent) colors.onPrimary else colors.onSurfaceVariant,
            fontSize = 19.sp,
        )
    }
}

@Composable
private fun FunctionSheet(
    onDismiss: () -> Unit,
    onPickFunction: (CalculatorFunction) -> Unit,
    onPickConstant: (CalculatorConstant) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxSize().background(colors.scrim.copy(alpha = 0.4f)).clickable { onDismiss() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(520.dp)
                .align(Alignment.BottomCenter)
                .background(colors.surface, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text("函数", color = colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))

            CalculatorConstantTable.all.groupBy { it.section }.forEach { (section, list) ->
                Text(
                    section.label,
                    color = colors.primary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
                list.forEach { c ->
                    Text(
                        "${c.displayName}  ${c.description}",
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPickConstant(c) }
                            .padding(vertical = 6.dp),
                    )
                }
            }

            FunctionSection.entries.forEach { section ->
                val list = CalculatorFunctionTable.bySection[section].orEmpty()
                if (list.isEmpty()) return@forEach
                Text(
                    section.label,
                    color = colors.primary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
                )
                list.forEach { fn ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { onPickFunction(fn) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(fn.usage, color = colors.onSurface, fontSize = 14.sp)
                        Spacer(Modifier.width(12.dp))
                        Text(fn.description, color = colors.outline, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 供预览用：不依赖 Activity 的空壳 */
@Composable
fun CalculatorScreenPreviewHost() = CalculatorScreen()
