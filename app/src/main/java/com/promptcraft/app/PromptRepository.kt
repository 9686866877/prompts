package com.promptcraft.app

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class PromptRepository(private val endpoint: String = BuildConfig.PROMPT_API_URL) {
    fun create(idea: String, answers: Map<String, String>): ApiResponse {
        if (endpoint.isBlank()) return demoResponse(idea, answers)

        val connection = URL(endpoint.trimEnd('/') + "/prompt").openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            val body = JSONObject()
                .put("idea", idea)
                .put("answers", JSONObject(answers))
                .toString()
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val text = (if (status in 200..299) connection.inputStream else connection.errorStream)
                .bufferedReader().use { it.readText() }
            if (status !in 200..299) error(JSONObject(text).optString("error", "Ошибка сервера: $status"))
            parse(JSONObject(text))
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(json: JSONObject): ApiResponse = when (json.getString("type")) {
        "questions" -> {
            val array = json.getJSONArray("questions")
            ApiResponse.Questions(List(array.length()) { index ->
                val q = array.getJSONObject(index)
                ClarifyingQuestion(
                    id = q.getString("id"),
                    text = q.getString("text"),
                    options = q.getJSONArray("options").toStringList()
                )
            })
        }
        else -> ApiResponse.Result(
            PromptResult(
                prompt = json.getString("prompt"),
                summary = json.getString("summary"),
                parameters = json.optString("parameters")
            )
        )
    }

    private fun demoResponse(idea: String, answers: Map<String, String>): ApiResponse {
        if (answers.isEmpty()) return ApiResponse.Questions(
            listOf(
                ClarifyingQuestion("style", "Какой визуальный стиль вам нужен?", listOf("Кинематографичный", "Реалистичная фотография", "Анимационный", "На ваше усмотрение")),
                ClarifyingQuestion("ratio", "Какой формат кадра?", listOf("16:9", "9:16", "1:1", "Не важно"))
            )
        )
        val style = answers["style"] ?: "cinematic"
        val ratio = answers["ratio"]?.takeIf { it.matches(Regex("\\d+:\\d+")) } ?: "16:9"
        return ApiResponse.Result(
            PromptResult(
                prompt = "$idea, $style visual style, expressive composition, natural cinematic lighting, rich textures, coherent color palette, high detail --ar $ratio",
                summary = "Промпт уточняет стиль, композицию, свет, фактуру и формат кадра.",
                parameters = "--ar $ratio"
            )
        )
    }
}

private fun JSONArray.toStringList() = List(length()) { getString(it) }

sealed interface ApiResponse {
    data class Questions(val items: List<ClarifyingQuestion>) : ApiResponse
    data class Result(val value: PromptResult) : ApiResponse
}
