package com.dafeiyu.toolsapp.feature.culture.novel.legado.rule

import org.mozilla.javascript.Context
import org.mozilla.javascript.NativeArray
import org.mozilla.javascript.NativeJavaObject
import org.mozilla.javascript.NativeObject
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.ScriptableObject

/** Rhino 执行环境。Legado 大量书源把 URL / 正文规则写成 JS，必须执行才能得到真实地址。 */
object JsEngine {

    fun newScope(): Scriptable {
        val cx = Context.enter()
        try {
            return cx.initStandardObjects()
        } finally {
            Context.exit()
        }
    }

    fun put(scope: Scriptable, name: String, value: Any?) {
        val cx = Context.enter()
        try {
            val js = when (value) {
                is Scriptable -> value
                else -> Context.javaToJS(value, scope)
            }
            ScriptableObject.putProperty(scope, name, js)
        } finally {
            Context.exit()
        }
    }

    /** 在同一个 scope 里执行脚本，并返回变量 result 的值（没有则返回最后一条表达式）。 */
    fun eval(scope: Scriptable, script: String): Any? {
        val cx = Context.enter()
        return try {
            cx.languageVersion = Context.VERSION_ES6
            cx.optimizationLevel = -1
            val out = cx.evaluateString(scope, script, "booksSourceRule", 1, null)
            val result = ScriptableObject.getProperty(scope, "result")
            toKotlin(if (result != null && result != Scriptable.NOT_FOUND) result else out)
        } catch (t: Throwable) {
            ScriptableObject.putProperty(scope, "result", Context.javaToJS("", scope))
            null
        } finally {
            Context.exit()
        }
    }

    /** 只返回脚本求值结果，不读取 scope 里的 result 变量。
     *  用于把脚本包成函数、返回值即最终结果的场景（@js: 后置脚本）。 */
    fun evalRaw(scope: Scriptable, script: String): Any? {
        val cx = Context.enter()
        return try {
            cx.languageVersion = Context.VERSION_ES6
            cx.optimizationLevel = -1
            val out = cx.evaluateString(scope, script, "booksSourceRule", 1, null)
            toKotlin(out)
        } catch (t: Throwable) {
            null
        } finally {
            Context.exit()
        }
    }

    fun toKotlin(value: Any?): Any? = when (value) {
        null, Scriptable.NOT_FOUND -> null
        is NativeJavaObject -> toKotlin(value.unwrap())
        is NativeArray -> (0 until value.length).map { i -> toKotlin(value.get(i)) }
        is Scriptable -> {
            val ids = value.ids
            if (ids.isNullOrEmpty()) null
            else ids.associate { id -> id.toString() to toKotlin(ScriptableObject.getProperty(value, id.toString())) }
        }
        // 关键：JSONObject/JSONArray/Map 必须转成 Kotlin 集合，
        // 否则会落到 else 分支被 toString() 成 "{k=v}"，导致后续 JSONPath 解析失败。
        is org.json.JSONObject -> value.keys().asSequence()
            .associate { k -> k to toKotlin(value.opt(k)) }
        is org.json.JSONArray -> (0 until value.length()).map { i -> toKotlin(value.opt(i)) }
        is Map<*, *> -> value.entries.associate { (k, v) -> k.toString() to toKotlin(v) }
        is Collection<*> -> value.map(::toKotlin)
        is String, is Number, is Boolean -> value
        else -> value.toString()
    }

    fun string(value: Any?): String = when (val v = toKotlin(value)) {
        null -> ""
        is List<*> -> v.joinToString("\n") { string(it) }
        is Map<*, *> -> v.values.joinToString("\n") { string(it) }
        else -> v.toString()
    }

    /** 把 Kotlin Map 变成 JS 里可以用点号取属性的对象。 */
    fun objectOf(scope: Scriptable, map: Map<String, Any?>): Scriptable {
        val obj = NativeObject()
        obj.setParentScope(scope)
        map.forEach { (k, v) ->
            ScriptableObject.putProperty(obj, k, if (v is Scriptable) v else Context.javaToJS(v, scope))
        }
        return obj
    }
}
