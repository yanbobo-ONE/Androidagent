package com.yanbo.androidagent.ocr

import java.text.Normalizer

object TextNormalizer {
    fun normalize(text: String): String {
        if (text.isBlank()) return ""
        var result = text
        result = Normalizer.normalize(result, Normalizer.Form.NFKC)
        result = result.replace(Regex("\\s+"), " ")
        result = result.trim()
        result = result.lowercase()
        result = normalizePunctuation(result)
        return result
    }

    private fun normalizePunctuation(text: String): String {
        return text
            .replace("\uFF1A", ":")
            .replace("\uFF0C", ",")
            .replace("\u3002", ".")
            .replace("\uFF01", "!")
            .replace("\uFF1F", "?")
    }
}
