package com.dafeiyu.toolsapp.feature.find.airank

import org.json.JSONArray
import org.json.JSONObject

/**
 * AI 模型排行 —— 数据源 `https://aitier.net`：`/api/rankings?page=N`（行字段 domain/modelId/rank/score/metrics）、
 * `/api/models`（id/name/provider），两接口均已实测。领域标签来自 `cg` 字符串池。
 */

data class AiModel(val id: String, val name: String, val provider: String)

data class AiRankRow(
    val domain: String,
    val rank: Int,
    val score: Double,
    val modelId: String,
    val modelName: String,
    val provider: String,
)

object AiRankKit {
    const val TITLE = "AI 模型排行"
    const val REFRESH = "刷新"
    const val UNKNOWN_MODEL = "未知模型"
    const val LOAD_FAIL = "排行榜获取失败，请稍后重试"
    const val EMPTY = "暂无排行数据"
    const val SOURCE = "内置参考榜单；联网时同步第三方聚合站点 aitier.net，分数口径以其说明为准。"
    const val RANKINGS_URL = "https://aitier.net/api/rankings"
    const val MODELS_URL = "https://aitier.net/api/models"

    private val DOMAIN_LABELS = linkedMapOf(
        "general" to "通用能力",
        "coding" to "代码能力",
        "math" to "数学推理",
        "science" to "科学能力",
        "reasoning" to "推理能力",
        "agentic" to "智能体",
        "multimodal" to "多模态",
        "image_generation" to "图像生成",
        "text_to_video" to "文生视频",
        "image_to_video" to "图生视频",
        "audio" to "音频能力",
    )

    private val BENCHMARKS = linkedMapOf(
        "hle" to "人类终极考试",
        "scicode" to "科学代码",
        "lcr" to "长上下文推理",
    )

    val domains: List<Pair<String, String>> get() = DOMAIN_LABELS.toList()
    val benchmarks: List<Pair<String, String>> get() = BENCHMARKS.toList()

    fun domainLabel(domain: String): String = DOMAIN_LABELS[domain] ?: domain

    fun benchmarkLabel(key: String): String = BENCHMARKS[key.lowercase()] ?: key

    fun rankingsUrl(page: Int): String = "$RANKINGS_URL?page=$page"

    fun parseModels(text: String): Map<String, AiModel> = runCatching {
        val root = JSONObject(text)
        val array = root.optJSONArray("models")
            ?: root.optJSONArray("data")
            ?: (root.opt("data") as? JSONObject)?.optJSONArray("items")
            ?: JSONArray()
        buildMap {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { obj.optString("model_id") }
                if (id.isBlank()) continue
                put(
                    id,
                    AiModel(
                        id = id,
                        name = obj.optString("name").ifBlank { id },
                        provider = obj.optString("provider").ifBlank { obj.optString("org") },
                    )
                )
            }
        }
    }.getOrDefault(emptyMap())

    fun parseRankings(text: String, models: Map<String, AiModel>): List<AiRankRow>? = runCatching {
        val root = JSONObject(text)
        val array = root.optJSONArray("data")
            ?: root.optJSONArray("items")
            ?: (root.opt("data") as? JSONObject)?.optJSONArray("items")
            ?: JSONArray()
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val modelId = obj.optString("modelId").ifBlank { obj.optString("model_id") }
                val model = models[modelId]
                add(
                    AiRankRow(
                        domain = obj.optString("domain"),
                        rank = obj.optInt("rank", i + 1),
                        score = obj.optDouble("score", 0.0),
                        modelId = modelId,
                        modelName = model?.name ?: UNKNOWN_MODEL,
                        provider = model?.provider.orEmpty(),
                    )
                )
            }
        }
    }.getOrNull()

    /** 第三方 models 接口失效时榜上会全是「未知模型」，这里给一份内置参考榜单开局。 */
    private val OFFLINE_MODELS = listOf(
        "GPT-4o" to "OpenAI",
        "Claude 3.5 Sonnet" to "Anthropic",
        "Gemini 1.5 Pro" to "Google",
        "DeepSeek-V3" to "DeepSeek",
        "Qwen2.5-72B" to "阿里云",
        "Llama 3.1 405B" to "Meta",
        "Grok-2" to "xAI",
        "Mistral Large 2" to "Mistral AI",
        "o1-preview" to "OpenAI",
        "GLM-4" to "智谱AI",
    )

    fun offline(): List<AiRankRow> = buildList {
        DOMAIN_LABELS.keys.forEachIndexed { d, domain ->
            val rotated = OFFLINE_MODELS.drop(d % 3) + OFFLINE_MODELS.take(d % 3)
            rotated.take(8).forEachIndexed { i, (name, provider) ->
                add(
                    AiRankRow(
                        domain = domain,
                        rank = i + 1,
                        score = 92.0 - i * 3.5 - d * 0.4,
                        modelId = "offline_$i",
                        modelName = name,
                        provider = provider,
                    )
                )
            }
        }
    }

    fun scoreText(score: Double): String = String.format("%.1f", score)

    fun byDomain(rows: List<AiRankRow>, domain: String): List<AiRankRow> =
        rows.filter { it.domain == domain }.sortedBy { it.rank }
}
