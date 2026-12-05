package com.merenotes.app.data.model

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class NoteCategory(val label: String) {
    PERSONAL("Personal"),
    WORK("Work"),
    IDEAS("Ideas"),
    TASKS("Tasks"),
    JOURNAL("Journal");

    companion object {
        fun fromName(name: String): NoteCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: PERSONAL
    }
}

enum class NoteColor(
    val key: String,
    val label: String,
    val lightContainer: Color,
    val darkContainer: Color,
    val accentDot: Color
) {
    DEFAULT(
        key = "default",
        label = "Paper",
        lightContainer = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF1A1C23),
        accentDot = Color(0xFFD6D3CC)
    ),
    AMBER(
        key = "amber",
        label = "Sunlit",
        lightContainer = Color(0xFFFFF4D9),
        darkContainer = Color(0xFF2B2314),
        accentDot = Color(0xFFE5A93C)
    ),
    SAGE(
        key = "sage",
        label = "Sage",
        lightContainer = Color(0xFFE6F3E9),
        darkContainer = Color(0xFF17281E),
        accentDot = Color(0xFF52A875)
    ),
    SKY(
        key = "sky",
        label = "Sky",
        lightContainer = Color(0xFFE4F0FD),
        darkContainer = Color(0xFF162436),
        accentDot = Color(0xFF4F8FE8)
    ),
    LAVENDER(
        key = "lavender",
        label = "Lavender",
        lightContainer = Color(0xFFF0E9FC),
        darkContainer = Color(0xFF241D35),
        accentDot = Color(0xFF8C6CE6)
    ),
    ROSE(
        key = "rose",
        label = "Rose",
        lightContainer = Color(0xFFFCE8EF),
        darkContainer = Color(0xFF331A24),
        accentDot = Color(0xFFE0668D)
    ),
    TERRACOTTA(
        key = "terracotta",
        label = "Sand",
        lightContainer = Color(0xFFFBEAE0),
        darkContainer = Color(0xFF321F17),
        accentDot = Color(0xFFDD7B55)
    ),
    SLATE(
        key = "slate",
        label = "Slate",
        lightContainer = Color(0xFFEAECEF),
        darkContainer = Color(0xFF20242D),
        accentDot = Color(0xFF7B8499)
    );

    companion object {
        fun fromKey(key: String): NoteColor =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isChecked: Boolean = false
)

object ChecklistSerializer {
    fun encode(items: List<ChecklistItem>): String {
        if (items.isEmpty()) return ""
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("text", item.text)
            obj.put("checked", item.isChecked)
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(raw: String): List<ChecklistItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        ChecklistItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            text = obj.optString("text", ""),
                            isChecked = obj.optBoolean("checked", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

object TagSerializer {
    fun encode(tags: List<String>): String =
        tags.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")

    fun decode(raw: String): List<String> =
        if (raw.isBlank()) emptyList()
        else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}
