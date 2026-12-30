package com.trungtalk

import android.content.Context
import android.util.AtomicFile
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.net.HttpURLConnection
import java.net.URL
import java.io.File

/**
 * Resilient HSK 3.0 downloader/cache.
 * Source: marpalo/hsk-vocabulary-dataset (CC BY 4.0).
 * English glosses are kept explicitly labeled; this repository does not claim them as Vietnamese.
 */
object HskVocabularyRepository {
    private const val BASE = "https://raw.githubusercontent.com/marpalo/hsk-vocabulary-dataset/main/data/"
    private const val CACHE_FILE = "hsk30_dictionary_cache.json"
    private const val CACHE_FRESHNESS_FILE = "hsk30_dictionary_cache.fresh"
    // Refresh a complete offline dictionary at most once per day; stale data remains a fallback.
    private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L

    suspend fun load(context: Context): List<DictWord> = withContext(Dispatchers.IO) {
        val cache = File(context.filesDir, CACHE_FILE)
        var cachedEntries = emptyList<DictWord>()
        try {
            if (cache.exists() && cache.length() > 1000) {
                cachedEntries = parse(cache.readText())
                // A complete but stale cache is still an offline fallback, not a permanent success.
                // Refresh it once its file age reaches the TTL; failed levels keep their cached data.
                val cachedLevels = cachedEntries.map { it.level }.toSet()
                val freshness = File(context.filesDir, CACHE_FRESHNESS_FILE)
                val refreshedAt = runCatching { freshness.readText().trim().toLong() }.getOrDefault(0L)
                if (HskCachePolicy.isFreshCompleteCache(
                        cachedLevels = cachedLevels,
                        refreshedAt = refreshedAt,
                        now = System.currentTimeMillis(),
                        ttlMs = CACHE_TTL_MS
                    )
                ) {
                    return@withContext applyVietnameseGloss(context, cachedEntries)
                }
            }
        } catch (_: Exception) { /* corrupt cache: try online */ }

        // Keep usable cached levels while refreshing the source; a temporary outage must not
        // erase words already available, and must not prevent missing levels being retried.
        val entries = cachedEntries.toMutableList()
        val failures = mutableListOf<String>()

        // Replace a cached level only after a non-empty fresh download succeeds.
        // If a request fails, its cached level remains available as an offline fallback.
        suspend fun refreshLevel(level: Int, source: String, label: String) {
            currentCoroutineContext().ensureActive()
            try {
                val fresh = parseLevel(download(BASE + source), level)
                if (fresh.isNotEmpty()) {
                    entries.removeAll { it.level == level }
                    entries.addAll(fresh)
                } else {
                    // A valid JSON response with no usable words is not a successful refresh.
                    // Keep the cached level and leave the global freshness marker stale for retry.
                    failures += "$label: nguồn không có mục từ hợp lệ"
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                failures += "$label: ${e.message ?: "download failed"}"
            }
        }

        for (level in 1..6) {
            refreshLevel(level, "hsk30-words-$level.json", "HSK $level")
        }
        refreshLevel(7, "hsk30-words-7-9.json", "HSK 7–9")
        val result = entries.distinctBy { it.hanzi + "|" + it.pinyin }
            .sortedWith(compareBy<DictWord> { it.level }.thenBy { it.hanzi })
        if (result.isEmpty()) throw IllegalStateException(failures.joinToString("; ").ifBlank { "Nguồn HSK không có dữ liệu." })
        // Save partial results too, so a temporary outage does not force a blank dictionary.
        currentCoroutineContext().ensureActive()
        // AtomicFile keeps the last valid offline dictionary if the process is interrupted
        // while writing a refreshed (possibly partial) download.
        var cacheSaved = false
        try {
            val atomicCache = AtomicFile(cache)
            var output: java.io.FileOutputStream? = null
            try {
                output = atomicCache.startWrite()
                output.write(toCache(result).toByteArray(Charsets.UTF_8))
                output.fd.sync()
                atomicCache.finishWrite(output)
                output = null
                cacheSaved = true
            } catch (e: Exception) {
                if (output != null) atomicCache.failWrite(output)
                throw e
            }
        } catch (_: Exception) { /* keep the previous cache; current result remains usable */ }

        // A partial refresh must not reset the 24-hour retry window for failed levels.
        if (cacheSaved && failures.isEmpty()) {
            runCatching {
                File(context.filesDir, CACHE_FRESHNESS_FILE)
                    .writeText(System.currentTimeMillis().toString(), Charsets.UTF_8)
            }
        }
        applyVietnameseGloss(context, result)
    }

    // Verified starter glosses; remote English gloss remains explicitly labeled for all other entries.
    private val vietnameseGloss = mapOf(
        "失败" to "thất bại; không thành công",
        "工作" to "công việc; làm việc",
        "改善" to "cải thiện; cải tiến",
        "男" to "nam; đàn ông",
        "女" to "nữ; phụ nữ",
        "成功" to "thành công",
        "问题" to "vấn đề; câu hỏi",
        "解决" to "giải quyết",
        "需要" to "cần; nhu cầu",
        "帮助" to "giúp đỡ; hỗ trợ",
        "学习" to "học; học tập",
        "开始" to "bắt đầu",
        "结束" to "kết thúc",
        "检查" to "kiểm tra",
        "质量" to "chất lượng",
        "安全" to "an toàn",
        "时间" to "thời gian",
        "公司" to "công ty",
        "工厂" to "nhà máy",
        "同事" to "đồng nghiệp",
        "生产" to "sản xuất",
        "机器" to "máy móc; máy",
        "设备" to "thiết bị",
        "材料" to "vật liệu; nguyên liệu",
        "订单" to "đơn hàng",
        "客户" to "khách hàng",
        "会议" to "cuộc họp",
        "报告" to "báo cáo",
        "计划" to "kế hoạch",
        "管理" to "quản lý",
        "负责" to "chịu trách nhiệm; phụ trách",
        "联系" to "liên hệ",
        "确认" to "xác nhận",
        "准备" to "chuẩn bị",
        "要求" to "yêu cầu",
        "完成" to "hoàn thành",
        "发现" to "phát hiện; nhận thấy",
        "原因" to "nguyên nhân",
        "结果" to "kết quả",
        "办法" to "cách; biện pháp",
        "注意" to "chú ý; lưu ý",
        "规定" to "quy định",
        "同意" to "đồng ý",
        "不同" to "khác nhau; không giống",
        "因为" to "bởi vì; vì",
        "所以" to "cho nên; vì vậy",
        "但是" to "nhưng",
        "如果" to "nếu",
        "已经" to "đã",
        "马上" to "ngay lập tức",
        "今天" to "hôm nay",
        "明天" to "ngày mai",
        "昨天" to "hôm qua"
    )

    /** Single Vietnamese gloss resolution order: saved gloss, verified starter gloss, source fallback. */
    fun vietnameseMeaning(context: Context, hanzi: String, fallback: String = ""): String {
        val saved = context.getSharedPreferences("hsk_vietnamese_glosses", Context.MODE_PRIVATE)
            .getString(hanzi, null)?.trim().orEmpty()
        if (saved.isNotBlank()) return saved
        vietnameseGloss[hanzi]?.let { return it }
        return fallback.trim()
    }

    private fun applyVietnameseGloss(context: Context, words: List<DictWord>): List<DictWord> {
        val savedGlosses = context.getSharedPreferences(
            "hsk_vietnamese_glosses", Context.MODE_PRIVATE
        )
        return words.map { word ->
            val saved = savedGlosses.getString(word.hanzi, null)?.trim().orEmpty()
            val gloss = saved.ifBlank { vietnameseGloss[word.hanzi].orEmpty() }
            if (gloss.isNotBlank()) word.copy(meaning = gloss) else word
        }
    }


    private fun download(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 15000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "TrungTalk-Android/1.0")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally { connection.disconnect() }
    }

    private fun parseLevel(raw: String, fallbackLevel: Int): List<DictWord> {
        val root = JSONObject(raw)
        val items = root.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<DictWord>(items.length())

        fun hasMeaningfulDefinitions(definitions: org.json.JSONArray?): Boolean {
            if (definitions == null) return false
            for (index in 0 until definitions.length()) {
                val meanings = definitions.optJSONObject(index)?.optJSONArray("meanings") ?: continue
                for (meaningIndex in 0 until meanings.length()) {
                    if (meanings.optString(meaningIndex).isNotBlank()) return true
                }
            }
            return false
        }

        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val word = item.optString("word").trim()
            if (word.isBlank()) continue
            val official = item.optJSONArray("official_definitions")
            val full = item.optJSONArray("full_definitions")
            // HSK 3.0 source often has empty official meanings but populated full definitions.
            val defs = when {
                hasMeaningfulDefinitions(official) -> official
                hasMeaningfulDefinitions(full) -> full
                else -> official ?: full
            }

            var pinyin = ""
            for (source in listOf(official, full)) {
                if (source == null) continue
                for (j in 0 until source.length()) {
                    val candidate = source.optJSONObject(j)?.optString("pinyin").orEmpty()
                    if (candidate.isNotBlank()) {
                        pinyin = candidate
                        break
                    }
                }
                if (pinyin.isNotBlank()) break
            }

            var meaning = ""
            if (defs != null) for (j in 0 until defs.length()) {
                val def = defs.optJSONObject(j) ?: continue
                val arr = def.optJSONArray("meanings")
                if (arr != null && arr.length() > 0) {
                    meaning = (0 until arr.length()).map { arr.optString(it) }
                        .filter { it.isNotBlank() }.joinToString("; ")
                    if (meaning.isNotBlank()) break
                }
            }
            val level = item.optJSONObject("hsk30")?.optInt("level", fallbackLevel)
                ?.takeIf { it in 1..7 } ?: fallbackLevel
            out += DictWord(word, word, pinyin,
                if (meaning.isBlank()) "Chưa có nghĩa trong dữ liệu nguồn" else "Nghĩa tham khảo (EN): $meaning",
                level, "")
        }
        return out
    }
    private fun toCache(words: List<DictWord>): String {
        val arr = org.json.JSONArray()
        words.forEach { w ->
            arr.put(JSONObject().put("h",w.hanzi).put("t",w.traditional).put("p",w.pinyin)
                .put("m",w.meaning).put("l",w.level).put("e",w.example))
        }
        return arr.toString()
    }
    private fun parse(raw: String): List<DictWord> {
        val arr = org.json.JSONArray(raw)
        val out = ArrayList<DictWord>(arr.length())
        for (i in 0 until arr.length()) {
            val o=arr.optJSONObject(i) ?: continue
            out += DictWord(o.optString("h"),o.optString("t"),o.optString("p"),o.optString("m"),o.optInt("l",1),o.optString("e"))
        }
        return out
    }
}
