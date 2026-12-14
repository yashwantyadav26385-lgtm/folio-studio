package com.example.data.model

enum class DocumentFormat(
    val extension: String,
    val mimeType: String,
    val badgeLabel: String,
    val displayName: String
) {
    PDF("pdf", "application/pdf", "PDF", "PDF Document"),
    RICH_DOC("folio", "application/json", "DOC", "Rich Document"),
    DOCX(
        "docx",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "DOCX",
        "Word Document"
    ),
    MARKDOWN("md", "text/markdown", "MD", "Markdown"),
    TEXT("txt", "text/plain", "TXT", "Plain Text"),
    HTML("html", "text/html", "HTML", "Web Page"),
    CSV("csv", "text/csv", "CSV", "Spreadsheet");

    companion object {
        fun fromNameOrDefault(name: String): DocumentFormat {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: TEXT
        }

        fun fromFileName(fileName: String, mimeType: String? = null): DocumentFormat {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return when {
                ext == "pdf" || mimeType == "application/pdf" -> PDF
                ext == "docx" || mimeType?.contains("wordprocessingml") == true -> DOCX
                ext == "md" || ext == "markdown" || mimeType == "text/markdown" -> MARKDOWN
                ext == "csv" || mimeType == "text/csv" || mimeType == "text/comma-separated-values" -> CSV
                ext == "html" || ext == "htm" || mimeType == "text/html" -> HTML
                ext == "folio" -> RICH_DOC
                else -> TEXT
            }
        }
    }
}
