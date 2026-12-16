package com.krishna.questblock.data

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

enum class OfflineFeatureType {
    ACTION,
    COUNTER,
    SECURE_SETTING,
    ICON_OVERRIDE,
}

data class OfflineFeature(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val type: OfflineFeatureType,
    val enabled: Boolean = true,
    val pkg: String = "",
    val uriOrAction: String = "",
    val settingNamespace: String = "secure",
    val settingKey: String = "",
    val settingValue: String = "",
    val counterValue: Int = 0,
    val iconMatrix: List<String> = emptyList(),
)

/**
 * 100% offline feature, 12x12 pixel icon, counter, and WRITE_SECURE_SETTINGS registry.
 */
object OfflineFeatureStore {
    private const val PREFS_NAME = "questblock_offline_features"
    private const val KEY_JSON = "features_json"
    private var loaded = false

    var features by mutableStateOf<List<OfflineFeature>>(emptyList())
        private set

    val AI_BUILDER_PROMPT: String = """
You are generating an offline feature pack JSON for the QuestBlock Android app (SmarterPhone Launcher).
QuestBlock has WRITE_SECURE_SETTINGS granted on the device, so it can modify Android Settings.Secure, Settings.System, and Settings.Global directly without root.
It also supports custom 12x12 1-bit monochrome pixel-art icons for any installed app package name, offline counters, and quick-launch actions.

Return ONLY valid JSON (either a JSON array `[...]` or `{"features":[...]}`) with zero markdown fences or extra prose.

Each item in `features` supports these fields:
- "id": unique string slug (e.g. "grayscale_toggle")
- "title": short display name
- "subtitle": short 1-line description
- "type": one of "ICON_OVERRIDE", "SECURE_SETTING", "COUNTER", "ACTION"
- "enabled": true

Type-specific fields:
1. "ICON_OVERRIDE" (custom 12x12 pixel icon for an app):
   - "pkg": exact Android package name (e.g. "com.whatsapp")
   - "iconMatrix": array of exactly 12 strings, each 12 characters using '.' (off) and '#' (on)
2. "SECURE_SETTING" (change any Android system/secure/global setting via WRITE_SECURE_SETTINGS):
   - "settingNamespace": "secure" | "system" | "global"
   - "settingKey": exact Settings key (e.g. "accessibility_display_daltonizer_enabled", "animator_duration_scale", "private_dns_mode", "screen_off_timeout")
   - "settingValue": string value to write (e.g. "1", "0", "0.5", "off")
3. "COUNTER" (offline daily habit/tally counter):
   - "counterValue": integer starting value (e.g. 0)
4. "ACTION" (quick launch package or URI/Intent action):
   - "pkg": optional package name
   - "uriOrAction": optional URL/deep-link or Android Settings action

Now generate the requested features/icons/settings as valid JSON:
""".trimIndent()

    fun ensureLoaded(ctx: Context) {
        if (loaded) return
        loaded = true
        val raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_JSON, "").orEmpty()
        if (raw.isNotBlank()) {
            features = parseFeatures(raw)
        }
    }

    private fun save(ctx: Context) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, exportJson())
            .apply()
    }

    fun addOrUpdate(ctx: Context, f: OfflineFeature) {
        ensureLoaded(ctx)
        val next = features.toMutableList()
        val idx = next.indexOfFirst { it.id == f.id }
        if (idx >= 0) next[idx] = f else next.add(0, f)
        features = next
        save(ctx)
    }

    fun remove(ctx: Context, id: String) {
        ensureLoaded(ctx)
        features = features.filterNot { it.id == id }
        save(ctx)
    }

    fun toggleEnabled(ctx: Context, id: String) {
        ensureLoaded(ctx)
        features = features.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        save(ctx)
    }

    fun stepCounter(ctx: Context, id: String, delta: Int) {
        ensureLoaded(ctx)
        features = features.map {
            if (it.id == id) it.copy(counterValue = (it.counterValue + delta).coerceAtLeast(0)) else it
        }
        save(ctx)
    }

    fun customMatrixFor(pkg: String): List<String>? {
        val f = features.firstOrNull {
            it.enabled && it.type == OfflineFeatureType.ICON_OVERRIDE && it.pkg == pkg && it.iconMatrix.size == 12
        }
        return f?.iconMatrix
    }

    fun executeSetting(ctx: Context, f: OfflineFeature): Pair<Boolean, String> {
        if (f.settingKey.isBlank()) return false to "Missing setting key"
        return runCatching {
            val cr = ctx.contentResolver
            val ok = when (f.settingNamespace.lowercase()) {
                "system" -> Settings.System.putString(cr, f.settingKey, f.settingValue)
                "global" -> Settings.Global.putString(cr, f.settingKey, f.settingValue)
                else -> Settings.Secure.putString(cr, f.settingKey, f.settingValue)
            }
            if (ok) true to "Applied ${f.settingNamespace}:${f.settingKey}=${f.settingValue}"
            else false to "System rejected ${f.settingKey}"
        }.getOrElse { e ->
            false to (e.message ?: "Permission WRITE_SECURE_SETTINGS required")
        }
    }

    fun readSetting(ctx: Context, namespace: String, key: String): String {
        if (key.isBlank()) return ""
        return runCatching {
            val cr = ctx.contentResolver
            when (namespace.lowercase()) {
                "system" -> Settings.System.getString(cr, key)
                "global" -> Settings.Global.getString(cr, key)
                else -> Settings.Secure.getString(cr, key)
            }.orEmpty()
        }.getOrDefault("")
    }

    fun exportJson(): String {
        val arr = JSONArray()
        features.forEach { f ->
            val o = JSONObject()
            o.put("id", f.id)
            o.put("title", f.title)
            o.put("subtitle", f.subtitle)
            o.put("type", f.type.name)
            o.put("enabled", f.enabled)
            if (f.pkg.isNotEmpty()) o.put("pkg", f.pkg)
            if (f.uriOrAction.isNotEmpty()) o.put("uriOrAction", f.uriOrAction)
            if (f.type == OfflineFeatureType.SECURE_SETTING) {
                o.put("settingNamespace", f.settingNamespace)
                o.put("settingKey", f.settingKey)
                o.put("settingValue", f.settingValue)
            }
            if (f.type == OfflineFeatureType.COUNTER) {
                o.put("counterValue", f.counterValue)
            }
            if (f.iconMatrix.isNotEmpty()) {
                val m = JSONArray()
                f.iconMatrix.forEach { m.put(it) }
                o.put("iconMatrix", m)
            }
            arr.put(o)
        }
        return JSONObject().put("features", arr).toString(2)
    }

    fun importJson(ctx: Context, raw: String): Int {
        ensureLoaded(ctx)
        val parsed = parseFeatures(raw)
        if (parsed.isEmpty()) return 0
        val next = features.toMutableList()
        parsed.forEach { item ->
            val idx = next.indexOfFirst { it.id == item.id }
            if (idx >= 0) next[idx] = item else next.add(0, item)
        }
        features = next
        save(ctx)
        return parsed.size
    }

    private fun parseFeatures(raw: String): List<OfflineFeature> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val arr = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    if (obj.has("features")) obj.getJSONArray("features")
                    else JSONArray().put(obj)
                }
                else -> return emptyList()
            }
            val out = ArrayList<OfflineFeature>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val typeStr = o.optString("type", "ACTION").uppercase()
                val type = runCatching { OfflineFeatureType.valueOf(typeStr) }.getOrDefault(OfflineFeatureType.ACTION)
                val id = o.optString("id", "").ifBlank { "feat_${System.currentTimeMillis()}_$i" }
                val title = o.optString("title", id)
                val matrixArr = o.optJSONArray("iconMatrix")
                val matrix = if (matrixArr != null) {
                    (0 until matrixArr.length()).map { idx -> matrixArr.optString(idx, "............").padEnd(12, '.').take(12) }
                } else emptyList()
                out += OfflineFeature(
                    id = id,
                    title = title,
                    subtitle = o.optString("subtitle", ""),
                    type = type,
                    enabled = o.optBoolean("enabled", true),
                    pkg = o.optString("pkg", ""),
                    uriOrAction = o.optString("uriOrAction", ""),
                    settingNamespace = o.optString("settingNamespace", "secure"),
                    settingKey = o.optString("settingKey", ""),
                    settingValue = o.optString("settingValue", ""),
                    counterValue = o.optInt("counterValue", 0),
                    iconMatrix = matrix,
                )
            }
            out
        }.getOrDefault(emptyList())
    }
}
