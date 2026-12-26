package com.example.data

import com.example.engine.CellNumberFormat
import com.example.engine.DocBlock
import com.example.engine.DocBlockType
import com.example.engine.RichDocument
import com.example.engine.SheetCell
import com.example.engine.SlideDeck
import com.example.engine.SlideItem
import com.example.engine.SlideShapeType
import com.example.engine.SlideThemePreset
import com.example.engine.SpreadsheetData
import com.example.engine.TextAlignOption

object SampleData {
    private const val FOLDER_WORKSPACE = "folder_workspace"
    private const val FOLDER_FINANCE = "folder_finance"

    fun starterFolders(): List<DeskFolderEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            DeskFolderEntity(
                id = FOLDER_WORKSPACE,
                name = "Product Launch",
                colorKey = "indigo",
                createdAt = now - 86_400_000L * 4,
            ),
            DeskFolderEntity(
                id = FOLDER_FINANCE,
                name = "Budgets & KPIs",
                colorKey = "emerald",
                createdAt = now - 86_400_000L * 2,
            ),
        )
    }

    fun starterFiles(): List<DeskFileEntity> {
        val now = System.currentTimeMillis()

        val sampleDoc = RichDocument(
            blocks = listOf(
                DocBlock(
                    type = DocBlockType.H1,
                    text = "Q1 Release Brief — MMJ Core Desk 27",
                    bold = true,
                    colorHex = 0xFF4F46E5,
                ),
                DocBlock(
                    type = DocBlockType.PARAGRAPH,
                    text = "This offline-first workspace keeps every document, spreadsheet, and presentation stored securely on your device. Open the Assistant drawer anytime to draft sections, rewrite paragraphs, or summarize key takeaways with Gemini AI.",
                ),
                DocBlock(
                    type = DocBlockType.H2,
                    text = "Launch Objectives",
                    bold = true,
                ),
                DocBlock(
                    type = DocBlockType.BULLET,
                    text = "Deliver fast local editing across Docs, Sheets, and Slides with instant autosave.",
                ),
                DocBlock(
                    type = DocBlockType.BULLET,
                    text = "Support open exports including PDF print, HTML, .doc, CSV, and JSON workspace backup.",
                ),
                DocBlock(
                    type = DocBlockType.BULLET,
                    text = "Keep AI requests safe with Firebase AI Logic and App Check attestation — no API key in the client.",
                ),
                DocBlock(
                    type = DocBlockType.QUOTE,
                    text = "Focus on clarity, speed, and zero-friction ownership of your work.",
                    italic = true,
                ),
                DocBlock(
                    type = DocBlockType.H3,
                    text = "Milestone Schedule",
                    bold = true,
                ),
                DocBlock(
                    type = DocBlockType.TABLE,
                    tableRows = listOf(
                        listOf("Phase", "Owner", "Status"),
                        listOf("Core Editors", "Desk Team", "Complete"),
                        listOf("Formula Engine", "Data Lab", "Complete"),
                        listOf("Assistant Integration", "AI Platform", "Active"),
                    ),
                ),
            )
        )

        val cells = mapOf(
            "A1" to SheetCell("Category", bold = true, bgColorHex = 0xFFE0E7FF),
            "B1" to SheetCell("Q1 Plan", bold = true, align = TextAlignOption.END, bgColorHex = 0xFFE0E7FF),
            "C1" to SheetCell("Q1 Actual", bold = true, align = TextAlignOption.END, bgColorHex = 0xFFE0E7FF),
            "D1" to SheetCell("Variance", bold = true, align = TextAlignOption.END, bgColorHex = 0xFFE0E7FF),

            "A2" to SheetCell("Cloud Hosting"),
            "B2" to SheetCell("1400", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "C2" to SheetCell("1180", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "D2" to SheetCell("=C2-B2", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),

            "A3" to SheetCell("Design Tools"),
            "B3" to SheetCell("650", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "C3" to SheetCell("620", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "D3" to SheetCell("=C3-B3", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),

            "A4" to SheetCell("QA Devices"),
            "B4" to SheetCell("2200", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "C4" to SheetCell("2390", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "D4" to SheetCell("=C4-B4", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),

            "A5" to SheetCell("Docs & Outreach"),
            "B5" to SheetCell("950", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "C5" to SheetCell("840", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "D5" to SheetCell("=C5-B5", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),

            "A7" to SheetCell("Total Budget", bold = true, bgColorHex = 0xFFD1FAE5),
            "B7" to SheetCell("=SUM(B2:B5)", bold = true, align = TextAlignOption.END, format = CellNumberFormat.CURRENCY, bgColorHex = 0xFFD1FAE5),
            "C7" to SheetCell("=SUM(C2:C5)", bold = true, align = TextAlignOption.END, format = CellNumberFormat.CURRENCY, bgColorHex = 0xFFD1FAE5),
            "D7" to SheetCell("=SUM(D2:D5)", bold = true, align = TextAlignOption.END, format = CellNumberFormat.CURRENCY, bgColorHex = 0xFFD1FAE5),

            "A8" to SheetCell("Average Line"),
            "B8" to SheetCell("=AVERAGE(B2:B5)", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "C8" to SheetCell("=AVERAGE(C2:C5)", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "D8" to SheetCell("=C8-B8", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),

            "A9" to SheetCell("Line Count"),
            "B9" to SheetCell("=COUNT(B2:B5)", align = TextAlignOption.END, format = CellNumberFormat.NUMBER),
            "C9" to SheetCell("=MAX(C2:C5)", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),
            "D9" to SheetCell("=MIN(C2:C5)", align = TextAlignOption.END, format = CellNumberFormat.CURRENCY),

            "A10" to SheetCell("Note: C9=Max, D9=Min", align = TextAlignOption.START),
        )
        val sampleSheet = SpreadsheetData(rows = 12, cols = 5, cells = cells)

        val sampleDeck = SlideDeck(
            themePreset = SlideThemePreset.GRADIENT_ACCENT,
            slides = listOf(
                SlideItem(
                    title = "MMJ Core Desk 27",
                    body = "Offline-first productivity suite built for clarity, speed, and mobile ownership.",
                    shapeType = SlideShapeType.HIGHLIGHT_BAR,
                    shapeLabel = "Ecosystem",
                    shapeValue = "v1.0 Ready",
                    speakerNotes = "Welcome everyone. Open by highlighting offline-first reliability and zero-bloat editing.",
                ),
                SlideItem(
                    title = "Three Focused Workspaces",
                    body = "• Docs: Rich formatted writing with Find & Replace and PDF/HTML/.doc export.\n• Sheets: Formula engine with SUM, AVERAGE, COUNT, MIN, MAX & CSV sync.\n• Slides: Themes, shapes, speaker notes, and fullscreen Present Mode.",
                    shapeType = SlideShapeType.STAT_BADGE,
                    shapeLabel = "Core Modules",
                    shapeValue = "3 in 1",
                    speakerNotes = "Walk through how each module shares a unified slate aesthetic with indigo, emerald, and amber accents.",
                ),
                SlideItem(
                    title = "Gemini-Powered Assistant",
                    body = "Draft documents, explain spreadsheet formulas, and outline presentation decks without exposing any client-side API key.",
                    shapeType = SlideShapeType.CALLOUT,
                    shapeLabel = "Security",
                    shapeValue = "App Check Protected",
                    speakerNotes = "Emphasize that Firebase AI Logic handles authentication and model routing securely.",
                ),
            )
        )

        return listOf(
            DeskFileEntity(
                id = "sample_doc_q1_brief",
                title = "Q1 Release Brief",
                type = DeskFileType.DOC.name,
                contentJson = sampleDoc.toJson(),
                folderId = FOLDER_WORKSPACE,
                isStarred = true,
                createdAt = now - 7_200_000L,
                updatedAt = now - 1_200_000L,
            ),
            DeskFileEntity(
                id = "sample_sheet_budget",
                title = "Q1 Launch Budget",
                type = DeskFileType.SHEET.name,
                contentJson = sampleSheet.toJson(),
                folderId = FOLDER_FINANCE,
                isStarred = true,
                createdAt = now - 5_400_000L,
                updatedAt = now - 2_400_000L,
            ),
            DeskFileEntity(
                id = "sample_slide_overview",
                title = "Desk 27 Overview Deck",
                type = DeskFileType.SLIDE.name,
                contentJson = sampleDeck.toJson(),
                folderId = FOLDER_WORKSPACE,
                isStarred = false,
                createdAt = now - 3_600_000L,
                updatedAt = now - 3_000_000L,
            ),
        )
    }
}
