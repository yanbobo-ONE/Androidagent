package com.yanbo.androidagent.logging

import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

class RunArtifactStore(
    private val appFilesDir: File
) {
    private val runsRoot = File(appFilesDir, "runs")

    init {
        runsRoot.mkdirs()
    }

    fun createRunDir(runId: String): File {
        val runDir = File(runsRoot, runId)
        runDir.mkdirs()
        File(runDir, "screenshots").mkdirs()
        File(runDir, "snapshots").mkdirs()
        return runDir
    }

    fun getRunDir(runId: String): File = File(runsRoot, runId)

    fun writeScreenshot(runId: String, frameId: String, imageBytes: ByteArray): File? {
        return try {
            val runDir = getRunDir(runId)
            if (!runDir.exists()) createRunDir(runId)
            val file = File(runDir, "screenshots/$frameId.webp")
            val tempFile = File(runDir, "screenshots/$frameId.webp.tmp")
            tempFile.writeBytes(imageBytes)
            tempFile.copyTo(file, overwrite = true)
            tempFile.delete()
            file
        } catch (_: Exception) {
            null
        }
    }

    fun writeSnapshot(runId: String, observationId: String, data: Map<String, Any?>): File? {
        return try {
            val runDir = getRunDir(runId)
            if (!runDir.exists()) createRunDir(runId)
            val file = File(runDir, "snapshots/$observationId.json")
            val tempFile = File(runDir, "snapshots/$observationId.json.tmp")
            tempFile.writeText(toJsonString(data))
            tempFile.copyTo(file, overwrite = true)
            tempFile.delete()
            file
        } catch (_: Exception) {
            null
        }
    }

    fun writeFailureManifest(runId: String, data: Map<String, Any?>): File? {
        return try {
            val runDir = getRunDir(runId)
            if (!runDir.exists()) createRunDir(runId)
            val file = File(runDir, "failure-manifest.json")
            val tempFile = File(runDir, "failure-manifest.json.tmp")
            tempFile.writeText(toJsonString(data))
            tempFile.copyTo(file, overwrite = true)
            tempFile.delete()
            file
        } catch (_: Exception) {
            null
        }
    }

    fun computeSha256(file: File): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(8192)
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }

    fun getRunIds(): List<String> {
        return runsRoot.listFiles()?.filter { it.isDirectory }?.map { it.name } ?: emptyList()
    }

    fun runExists(runId: String): Boolean = File(runsRoot, runId).exists()

    fun deleteRun(runId: String): Boolean {
        return try {
            val runDir = File(runsRoot, runId)
            if (runDir.exists()) {
                runDir.deleteRecursively()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun cleanupRetention(maxAgeMs: Long, maxRuns: Int): Int {
        val runs = runsRoot.listFiles()?.filter { it.isDirectory } ?: return 0
        var deleted = 0
        val now = System.currentTimeMillis()
        val cutoff = now - maxAgeMs

        val oldRuns = runs.filter { runDir ->
            val manifest = File(runDir, "failure-manifest.json")
            val events = File(runDir, "events.jsonl")
            val lastModified = maxOf(
                if (manifest.exists()) manifest.lastModified() else 0,
                if (events.exists()) events.lastModified() else 0
            )
            lastModified > 0 && lastModified < cutoff
        }
        oldRuns.forEach { runDir ->
            if (runDir.deleteRecursively()) deleted++
        }

        val remaining = runs.filter { it.exists() }.sortedByDescending { it.lastModified() }
        if (remaining.size > maxRuns) {
            remaining.drop(maxRuns).forEach { runDir ->
                if (runDir.deleteRecursively()) deleted++
            }
        }

        return deleted
    }

    fun getEventsFile(runId: String): File = File(getRunDir(runId), "events.jsonl")

    fun getScreenshotsDir(runId: String): File = File(getRunDir(runId), "screenshots")

    fun getSnapshotsDir(runId: String): File = File(getRunDir(runId), "snapshots")

    fun getFailureManifest(runId: String): File = File(getRunDir(runId), "failure-manifest.json")

    fun collectOrphanedTempFiles() {
        runsRoot.walkTopDown().filter { it.name.endsWith(".tmp") }.forEach { tempFile ->
            tempFile.delete()
        }
    }

    companion object {
        fun toJsonString(data: Map<String, Any?>): String {
            val sb = StringBuilder("{")
            var first = true
            for ((key, value) in data) {
                if (!first) sb.append(",")
                first = false
                sb.append("\"$key\":")
                sb.append(toJsonValue(value))
            }
            sb.append("}")
            return sb.toString()
        }

        private fun toJsonValue(value: Any?): String {
            return when (value) {
                null -> "null"
                is String -> "\"${value.replace("\"", "\\\"")}\""
                is Number -> value.toString()
                is Boolean -> value.toString()
                is Map<*, *> -> toJsonString(value as Map<String, Any?>)
                is List<*> -> "[${value.joinToString(",") { toJsonValue(it) }}]"
                else -> "\"$value\""
            }
        }

        fun parseJsonString(json: String): Map<String, Any?> {
            val result = mutableMapOf<String, Any?>()
            val trimmed = json.trim().removePrefix("{").removeSuffix("}").trim()
            if (trimmed.isEmpty()) return result

            var i = 0
            while (i < trimmed.length) {
                while (i < trimmed.length && trimmed[i] == ' ') i++
                if (i >= trimmed.length) break

                if (trimmed[i] == '"') {
                    val keyStart = i + 1
                    val keyEnd = trimmed.indexOf('"', keyStart)
                    val key = trimmed.substring(keyStart, keyEnd)
                    i = keyEnd + 1

                    while (i < trimmed.length && trimmed[i] != ':') i++
                    i++

                    while (i < trimmed.length && trimmed[i] == ' ') i++

                    val (value, newI) = parseJsonValue(trimmed, i)
                    result[key] = value
                    i = newI
                } else {
                    i++
                }
            }
            return result
        }

        private fun parseJsonValue(s: String, start: Int): Pair<Any?, Int> {
            var i = start
            while (i < s.length && s[i] == ' ') i++

            return when {
                s[i] == '"' -> {
                    val strStart = i + 1
                    val strEnd = s.indexOf('"', strStart)
                    Pair(s.substring(strStart, strEnd), strEnd + 1)
                }
                s[i] == '{' -> {
                    var depth = 1
                    var j = i + 1
                    while (j < s.length && depth > 0) {
                        if (s[j] == '{') depth++
                        if (s[j] == '}') depth--
                        j++
                    }
                    Pair(parseJsonString(s.substring(i, j)), j)
                }
                s[i] == '[' -> {
                    val list = mutableListOf<Any?>()
                    var j = i + 1
                    while (j < s.length && s[j] != ']') {
                        while (j < s.length && s[j] == ' ') j++
                        if (s[j] == ']') break
                        val (value, newJ) = parseJsonValue(s, j)
                        list.add(value)
                        j = newJ
                        while (j < s.length && s[j] == ' ') j++
                        if (j < s.length && s[j] == ',') j++
                    }
                    Pair(list, j + 1)
                }
                s.startsWith("null", i) -> Pair(null, i + 4)
                s.startsWith("true", i) -> Pair(true, i + 4)
                s.startsWith("false", i) -> Pair(false, i + 5)
                else -> {
                    val numEnd = s.indexOfAny(charArrayOf(',', '}', ']'), i).let { if (it == -1) s.length else it }
                    val numStr = s.substring(i, numEnd).trim()
                    val num = numStr.toLongOrNull() ?: numStr.toDoubleOrNull() ?: numStr
                    Pair(num, numEnd)
                }
            }
        }

        fun extractField(json: String, field: String): String? {
            val regex = "\"$field\":\\s*\"?([^\",}\\]]*)\"?".toRegex()
            val match = regex.find(json)
            return match?.groupValues?.get(1)?.trim()?.trim('"')
        }
    }
}
