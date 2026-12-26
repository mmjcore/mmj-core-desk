package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class SlideThemePreset(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    GRADIENT_ACCENT("Gradient"),
}

enum class SlideShapeType(val label: String) {
    NONE("None"),
    CALLOUT("Callout"),
    STAT_BADGE("Metric"),
    HIGHLIGHT_BAR("Accent Bar"),
    QUOTE_FRAME("Quote"),
}

data class SlideItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Slide",
    val body: String = "",
    val shapeType: SlideShapeType = SlideShapeType.NONE,
    val shapeLabel: String = "Key Metric",
    val shapeValue: String = "98%",
    val speakerNotes: String = "",
)

data class SlideDeck(
    val themePreset: SlideThemePreset = SlideThemePreset.GRADIENT_ACCENT,
    val slides: List<SlideItem> = listOf(
        SlideItem(
            title = "Presentation Title",
            body = "Tap to edit subtitle or add key talking points.",
            shapeType = SlideShapeType.HIGHLIGHT_BAR,
            shapeLabel = "MMJ Core",
            shapeValue = "Desk 27",
        )
    ),
) {
    fun toPlainSummary(): String = buildString {
        slides.forEachIndexed { idx, s ->
            appendLine("Slide ${idx + 1}: ${s.title}")
            if (s.body.isNotBlank()) appendLine(s.body)
            if (s.speakerNotes.isNotBlank()) appendLine("Notes: ${s.speakerNotes}")
            appendLine()
        }
    }.trim()

    fun toJson(): String {
        val arr = JSONArray()
        slides.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("title", s.title)
                    .put("body", s.body)
                    .put("shapeType", s.shapeType.name)
                    .put("shapeLabel", s.shapeLabel)
                    .put("shapeValue", s.shapeValue)
                    .put("speakerNotes", s.speakerNotes)
            )
        }
        return JSONObject()
            .put("themePreset", themePreset.name)
            .put("slides", arr)
            .toString()
    }

    companion object {
        fun fromJson(raw: String): SlideDeck {
            return runCatching {
                val obj = JSONObject(raw)
                val theme = runCatching { SlideThemePreset.valueOf(obj.optString("themePreset")) }
                    .getOrDefault(SlideThemePreset.GRADIENT_ACCENT)
                val arr = obj.optJSONArray("slides") ?: return SlideDeck(themePreset = theme)
                val list = mutableListOf<SlideItem>()
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    list.add(
                        SlideItem(
                            id = s.optString("id", UUID.randomUUID().toString()),
                            title = s.optString("title", "Untitled Slide"),
                            body = s.optString("body"),
                            shapeType = runCatching { SlideShapeType.valueOf(s.optString("shapeType")) }
                                .getOrDefault(SlideShapeType.NONE),
                            shapeLabel = s.optString("shapeLabel", "Highlight"),
                            shapeValue = s.optString("shapeValue", ""),
                            speakerNotes = s.optString("speakerNotes"),
                        )
                    )
                }
                if (list.isEmpty()) SlideDeck(themePreset = theme) else SlideDeck(theme, list)
            }.getOrDefault(SlideDeck())
        }
    }
}
