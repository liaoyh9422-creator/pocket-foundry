package app.pocketfoundry.i18n

import android.content.Context
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * A small runtime translator for Pocket Foundry's interface.
 *
 * The English text built into the app is the key. Translations live in assets/i18n/zh-hans.json, so keeping the
 * Chinese text up to date never means editing the upstream UI code. A missing key falls back to English; keys with
 * positional placeholders such as "Saved {0}" are matched as templates.
 */
object I18n {
    private val PLACEHOLDER = Regex("\\{([0-9]+)\\}")
    private val exact = HashMap<String, String>()
    private val templates = ArrayList<Template>()
    private val cache = ConcurrentHashMap<String, String>()

    @Volatile
    private var enabled = false

    private class Template(key: String, val value: String) {
        val regex: Regex
        val literalLength: Int
        private val groupOf = HashMap<Int, Int>()
        private val starts = ArrayList<Int>()
        private val ends = ArrayList<Int>()
        private val keys = ArrayList<Int>()

        init {
            val pattern = StringBuilder("^")
            var last = 0
            var literal = 0
            var group = 0
            for (match in PLACEHOLDER.findAll(key)) {
                val text = key.substring(last, match.range.first)
                pattern.append(Regex.escape(text))
                literal += text.length
                group++
                pattern.append("(.*?)")
                groupOf[match.groupValues[1].toInt()] = group
                last = match.range.last + 1
            }
            val tail = key.substring(last)
            pattern.append(Regex.escape(tail)).append('$')
            literal += tail.length
            regex = Regex(pattern.toString(), RegexOption.DOT_MATCHES_ALL)
            literalLength = literal

            last = 0
            for (match in PLACEHOLDER.findAll(value)) {
                starts += last
                ends += match.range.first
                keys += match.groupValues[1].toInt()
                last = match.range.last + 1
            }
            starts += last
            ends += value.length
            keys += -1
        }

        fun apply(match: MatchResult): String {
            val out = StringBuilder(value.length + 16)
            for (i in keys.indices) {
                out.append(value, starts[i], ends[i])
                val group = groupOf[keys[i]]
                if (group != null) out.append(match.groupValues[group])
            }
            return out.toString()
        }
    }

    /** Call once from Application.onCreate; no-op when the device language is not Chinese. */
    fun init(context: Context) {
        val locale = context.resources.configuration.locales[0]
        if (!locale.language.equals("zh", ignoreCase = true)) return
        val json = runCatching {
            context.applicationContext.assets.open("i18n/zh-hans.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return
        runCatching {
            val strings = JSONObject(json).optJSONObject("strings") ?: return
            val names = strings.keys()
            while (names.hasNext()) {
                val key = names.next()
                val value = strings.optString(key)
                if (value.isEmpty()) continue
                if (PLACEHOLDER.containsMatchIn(key)) templates += Template(key, value) else exact[key] = value
            }
            templates.sortByDescending { it.literalLength }
            enabled = true
        }
    }

    fun tr(text: String): String = translate(text)

    fun tr(text: CharSequence?): CharSequence? = if (text is String) translate(text) else text

    private fun translate(text: String): String {
        if (!enabled || text.length < 2) return text
        cache[text]?.let { return it }
        val result = exact[text] ?: templates.firstNotNullOfOrNull { template ->
            template.regex.matchEntire(text)?.let(template::apply)
        } ?: text
        cache[text] = result
        return result
    }
}
