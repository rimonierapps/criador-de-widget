package com.rimonier.criadordewidget

import android.content.Context
import org.json.JSONObject
import java.util.UUID

data class WidgetConfig(
    val key: String = UUID.randomUUID().toString(),
    val name: String = "Meu widget",
    val note: String = "",
    val clock: Boolean = true,
    val battery: Boolean = true,
    val media: Boolean = false,
    val calendar: Boolean = false,
    val notifications: Boolean = false,
    val notificationPackage: String = "",
    val shortcut: String = "",
    val color: Int = 0xDF182524.toInt(),
    val foreground: Int = 0xFFFFFFFF.toInt(),
    val font: Int = 14
) {
    fun json() = JSONObject().apply {
        put("key", key); put("name", name); put("note", note); put("clock",clock)
        put("battery",battery); put("media",media); put("calendar",calendar)
        put("notifications",notifications); put("notificationPackage",notificationPackage)
        put("shortcut",shortcut); put("color",color); put("foreground",foreground); put("font",font)
    }
    companion object {
        fun parse(raw: String): WidgetConfig {
            val j = JSONObject(raw)
            return WidgetConfig(j.getString("key"),j.optString("name","Meu widget"),j.optString("note"),
                j.optBoolean("clock",true),j.optBoolean("battery",true),j.optBoolean("media"),j.optBoolean("calendar"),
                j.optBoolean("notifications"),j.optString("notificationPackage"),j.optString("shortcut"),
                j.optInt("color",0xDF182524.toInt()),j.optInt("foreground",-1),j.optInt("font",14).coerceIn(12,24))
        }
    }
}
class Store(context: Context) {
    private val p = context.getSharedPreferences("widgets",Context.MODE_PRIVATE)
    fun all(): List<WidgetConfig> = p.all.filterKeys { it.startsWith("template.") }.values.mapNotNull {
        runCatching { WidgetConfig.parse(it as String) }.getOrNull()
    }.sortedBy { it.name.lowercase() }
    fun get(key: String): WidgetConfig? = p.getString("template.$key",null)?.let { runCatching { WidgetConfig.parse(it) }.getOrNull() }
    fun save(c: WidgetConfig) { p.edit().putString("template.${c.key}", c.json().toString()).apply() }
    fun bind(id: Int,key: String) { p.edit().putString("id.$id", key).apply() }
    fun bound(id: Int): WidgetConfig? = p.getString("id.$id",null)?.let(::get)
    fun unbind(id: Int) { p.edit().remove("id.$id").apply() }
    fun remove(key: String) {
        val e = p.edit().remove("template.$key")
        p.all.filter { it.key.startsWith("id.") && it.value == key }.keys.forEach { e.remove(it) }
        e.apply()
    }
}
