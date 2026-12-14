package com.example.data.model

object FolioTemplates {

    val allTemplates = listOf(
        DocumentTemplate(
            id = "resume",
            title = "Modern Resume / CV",
            subtitle = "Structured headings, experience bullets & skills",
            format = DocumentFormat.RICH_DOC,
            accentHex = "#D9381E"
        ),
        DocumentTemplate(
            id = "invoice",
            title = "Business Invoice",
            subtitle = "Itemized billing table ready for PDF export",
            format = DocumentFormat.CSV,
            accentHex = "#0F766E"
        ),
        DocumentTemplate(
            id = "meeting_notes",
            title = "Meeting Notes",
            subtitle = "Markdown agenda, decisions & action checklist",
            format = DocumentFormat.MARKDOWN,
            accentHex = "#047857"
        ),
        DocumentTemplate(
            id = "cover_letter",
            title = "Formal Letter (Word)",
            subtitle = "Genuine .docx letter ready for Word & PDF",
            format = DocumentFormat.DOCX,
            accentHex = "#1D4ED8"
        ),
        DocumentTemplate(
            id = "project_brief",
            title = "Project Proposal",
            subtitle = "Rich editorial layout with goals & timeline",
            format = DocumentFormat.RICH_DOC,
            accentHex = "#9A3412"
        ),
        DocumentTemplate(
            id = "lined_notebook",
            title = "Lined PDF Notebook",
            subtitle = "3-page ruled PDF ready for pen & annotations",
            format = DocumentFormat.PDF,
            accentHex = "#D9381E"
        ),
        DocumentTemplate(
            id = "html_page",
            title = "HTML Report",
            subtitle = "Clean HTML5 document source",
            format = DocumentFormat.HTML,
            accentHex = "#B45309"
        )
    )

    fun buildRichContent(templateId: String): RichDocumentContent = when (templateId) {
        "resume" -> RichDocumentContent(
            title = "Alex Rivera",
            subtitle = "Senior Product Designer  •  alex@example.com  •  San Francisco, CA",
            accentHex = "#D9381E",
            blocks = listOf(
                DocBlock(type = DocBlockType.HEADING_1, text = "Summary"),
                DocBlock(
                    type = DocBlockType.PARAGRAPH,
                    text = "Multidisciplinary designer with 7+ years crafting mobile tools, design systems, and collaborative workflows."
                ),
                DocBlock(type = DocBlockType.DIVIDER),
                DocBlock(type = DocBlockType.HEADING_1, text = "Experience"),
                DocBlock(type = DocBlockType.HEADING_2, text = "Lead Designer — Northstar Studio (2023–Present)"),
                DocBlock(type = DocBlockType.BULLET, text = "Led end-to-end redesign of mobile document editor serving 400k+ monthly users."),
                DocBlock(type = DocBlockType.BULLET, text = "Established modular typography and color token library across Android & Web."),
                DocBlock(type = DocBlockType.HEADING_2, text = "Product Designer — Meridian Labs (2020–2023)"),
                DocBlock(type = DocBlockType.BULLET, text = "Shipped real-time annotation workflows that lifted task completion by 34%."),
                DocBlock(type = DocBlockType.DIVIDER),
                DocBlock(type = DocBlockType.HEADING_1, text = "Skills & Education"),
                DocBlock(type = DocBlockType.PARAGRAPH, text = "Interaction Design, Prototyping, Typography, User Research, Design Systems • B.A. Graphic Design")
            )
        )
        "project_brief" -> RichDocumentContent(
            title = "Q1 Product Launch Brief",
            subtitle = "Prepared by Studio Team  •  Status: Draft",
            accentHex = "#1D4ED8",
            blocks = listOf(
                DocBlock(type = DocBlockType.HEADING_1, text = "Objective"),
                DocBlock(
                    type = DocBlockType.PARAGRAPH,
                    text = "Outline the scope, milestones, and deliverables required to ship our next release on schedule."
                ),
                DocBlock(type = DocBlockType.QUOTE, text = "Clarity in the brief eliminates friction during execution."),
                DocBlock(type = DocBlockType.HEADING_1, text = "Key Deliverables"),
                DocBlock(type = DocBlockType.CHECKLIST, text = "Finalize technical specification", checked = true),
                DocBlock(type = DocBlockType.CHECKLIST, text = "Complete design review sign-off", checked = false),
                DocBlock(type = DocBlockType.CHECKLIST, text = "Run QA pass and release checklist", checked = false),
                DocBlock(type = DocBlockType.HEADING_1, text = "Timeline"),
                DocBlock(type = DocBlockType.NUMBERED, text = "Week 1–2: Architecture & core implementation"),
                DocBlock(type = DocBlockType.NUMBERED, text = "Week 3: Beta validation & polish"),
                DocBlock(type = DocBlockType.NUMBERED, text = "Week 4: General availability launch")
            )
        )
        else -> RichDocumentContent(
            title = "Untitled Document",
            subtitle = "",
            blocks = listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = ""))
        )
    }

    fun buildTextContent(templateId: String): Pair<String, String> = when (templateId) {
        "invoice" -> "Invoice #1042" to """Item,Description,Qty,Rate,Total
Design Sprint,UI/UX Architecture & Prototyping,1,$1200,$1200
PDF Integration,Export & Annotation Module,1,$950,$950
QA & Delivery,Device Testing & Final Package,1,$350,$350
,,,Subtotal,$2500
,,,Tax (0%),$0
,,,TOTAL DUE,$2500"""

        "meeting_notes" -> "Weekly Sync Notes" to """# Weekly Sync Notes

## Agenda
- Review milestone progress
- Unblock open design items
- Confirm release date

## Key Decisions
> Ship core PDF export first, followed by batch merge tools.

## Action Items
- [x] Share updated specification
- [ ] Review customer feedback notes
- [ ] Prepare final PDF handout
"""

        "cover_letter" -> "Formal Cover Letter" to """Dear Hiring Manager,

I am writing to express my interest in joining your team. Over the past several years, I have focused on building thoughtful, dependable software that turns complex workflows into effortless daily tools.

I would welcome the opportunity to discuss how my background aligns with your current goals and upcoming initiatives.

Thank you for your time and consideration.

Sincerely,
Your Name"""

        "html_page" -> "Report Page" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <title>Quarterly Summary</title>
</head>
<body>
  <h1>Quarterly Summary</h1>
  <p>Edit this HTML document and export to .html or convert directly to PDF.</p>
  <ul>
    <li>Highlight 1: Faster document workflows</li>
    <li>Highlight 2: Multi-format compatibility</li>
  </ul>
</body>
</html>"""

        else -> "Untitled" to ""
    }
}
