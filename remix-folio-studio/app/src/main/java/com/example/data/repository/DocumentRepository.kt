package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.db.DocumentDao
import com.example.data.model.DocumentEntity
import com.example.data.model.DocumentFormat
import com.example.data.model.PageSizePreset
import com.example.data.model.PdfAnnotation
import com.example.data.model.RichDocumentContent
import com.example.engine.CsvEngine
import com.example.engine.DocxEngine
import com.example.engine.PdfEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

class DocumentRepository(
    private val context: Context,
    private val dao: DocumentDao
) {
    val allDocuments: Flow<List<DocumentEntity>> = dao.observeAllDocuments()

    private val docsDir: File
        get() = File(context.filesDir, "folio_docs").apply { if (!exists()) mkdirs() }

    private val mediaDir: File
        get() = File(context.filesDir, "folio_media").apply { if (!exists()) mkdirs() }

    fun getFile(entity: DocumentEntity): File = File(docsDir, entity.fileName)

    fun observeDocument(id: Long): Flow<DocumentEntity?> = dao.observeById(id)

    suspend fun getDocument(id: Long): DocumentEntity? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    suspend fun toggleStar(id: Long, starred: Boolean) = withContext(Dispatchers.IO) {
        dao.updateStarred(id, starred)
    }

    suspend fun renameDocument(id: Long, newTitle: String) = withContext(Dispatchers.IO) {
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            dao.rename(id, trimmed, System.currentTimeMillis())
        }
    }

    suspend fun deleteDocument(entity: DocumentEntity) = withContext(Dispatchers.IO) {
        val file = getFile(entity)
        if (file.exists()) file.delete()
        dao.deleteById(entity.id)
    }

    suspend fun duplicateDocument(entity: DocumentEntity): Long = withContext(Dispatchers.IO) {
        val src = getFile(entity)
        val newFileName = "${UUID.randomUUID()}.${entity.docFormat.extension}"
        val dst = File(docsDir, newFileName)
        if (src.exists()) {
            src.copyTo(dst, overwrite = true)
        }
        val now = System.currentTimeMillis()
        dao.insert(
            entity.copy(
                id = 0L,
                title = "${entity.title} (Copy)",
                fileName = newFileName,
                fileSizeBytes = dst.length(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun createBlankPdf(
        title: String,
        pageSize: PageSizePreset = PageSizePreset.A4,
        pageCount: Int = 1,
        linedPaper: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val fileName = "${UUID.randomUUID()}.pdf"
        val file = File(docsDir, fileName)
        val count = PdfEngine.createBlankPdf(file, pageSize, pageCount, linedPaper)
        insertRecord(
            title = title,
            format = DocumentFormat.PDF,
            file = file,
            pageCount = count,
            preview = if (linedPaper) "Lined PDF Notebook • $count page(s)" else "Blank PDF • $count page(s)"
        )
    }

    suspend fun createRichDocument(content: RichDocumentContent): Long = withContext(Dispatchers.IO) {
        val fileName = "${UUID.randomUUID()}.folio"
        val file = File(docsDir, fileName)
        file.writeText(content.toJsonString())
        val preview = content.blocks.firstOrNull { it.text.isNotBlank() }?.text?.take(120)
            ?: content.subtitle.ifBlank { "Rich formatted document" }
        insertRecord(
            title = content.title.ifBlank { "Untitled Document" },
            format = DocumentFormat.RICH_DOC,
            file = file,
            pageCount = 1,
            preview = preview
        )
    }

    suspend fun saveRichDocument(entity: DocumentEntity, content: RichDocumentContent) =
        withContext(Dispatchers.IO) {
            val file = getFile(entity)
            file.writeText(content.toJsonString())
            val preview = content.blocks.firstOrNull { it.text.isNotBlank() }?.text?.take(120)
                ?: content.subtitle
            dao.update(
                entity.copy(
                    title = content.title.ifBlank { entity.title },
                    fileSizeBytes = file.length(),
                    previewText = preview,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

    suspend fun loadRichDocument(entity: DocumentEntity): RichDocumentContent =
        withContext(Dispatchers.IO) {
            val file = getFile(entity)
            if (!file.exists()) return@withContext RichDocumentContent(title = entity.title)
            RichDocumentContent.fromJsonString(file.readText())
        }

    suspend fun createTextBasedDocument(
        title: String,
        format: DocumentFormat,
        initialText: String
    ): Long = withContext(Dispatchers.IO) {
        val fileName = "${UUID.randomUUID()}.${format.extension}"
        val file = File(docsDir, fileName)
        if (format == DocumentFormat.DOCX) {
            DocxEngine.writeDocxFromText(title, initialText, file)
        } else {
            file.writeText(initialText)
        }
        insertRecord(
            title = title,
            format = format,
            file = file,
            pageCount = 1,
            preview = initialText.replace("\n", " ").take(120)
        )
    }

    suspend fun loadEditableText(entity: DocumentEntity): String = withContext(Dispatchers.IO) {
        val file = getFile(entity)
        if (!file.exists()) return@withContext ""
        when (entity.docFormat) {
            DocumentFormat.DOCX -> DocxEngine.readDocxText(file)
            DocumentFormat.RICH_DOC -> RichDocumentContent.fromJsonString(file.readText()).toPlainText()
            else -> file.readText()
        }
    }

    suspend fun saveEditableText(entity: DocumentEntity, title: String, content: String) =
        withContext(Dispatchers.IO) {
            val file = getFile(entity)
            if (entity.docFormat == DocumentFormat.DOCX) {
                DocxEngine.writeDocxFromText(title, content, file)
            } else {
                file.writeText(content)
            }
            dao.update(
                entity.copy(
                    title = title.ifBlank { entity.title },
                    fileSizeBytes = file.length(),
                    previewText = content.replace("\n", " ").take(120),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

    suspend fun exportEntityToPdf(
        entity: DocumentEntity,
        pageSize: PageSizePreset = PageSizePreset.A4
    ): Long = withContext(Dispatchers.IO) {
        val outFile = File(docsDir, "${UUID.randomUUID()}.pdf")
        val srcFile = getFile(entity)
        val pages = when (entity.docFormat) {
            DocumentFormat.PDF -> {
                srcFile.copyTo(outFile, overwrite = true)
                PdfEngine.getPageCount(outFile)
            }
            DocumentFormat.RICH_DOC -> {
                val rich = RichDocumentContent.fromJsonString(srcFile.readText()).copy(pageSize = pageSize)
                PdfEngine.createPdfFromRichDocument(rich, outFile)
            }
            DocumentFormat.MARKDOWN -> {
                PdfEngine.createPdfFromMarkdown(entity.title, srcFile.readText(), outFile, pageSize)
            }
            DocumentFormat.CSV -> {
                val rows = CsvEngine.parseCsv(srcFile.readText())
                PdfEngine.createPdfFromCsv(entity.title, rows, outFile, pageSize)
            }
            DocumentFormat.DOCX -> {
                val text = DocxEngine.readDocxText(srcFile)
                PdfEngine.createPdfFromPlainText(entity.title, text, outFile, pageSize, monospace = false)
            }
            DocumentFormat.HTML -> {
                val text = srcFile.readText()
                PdfEngine.createPdfFromPlainText(entity.title, text, outFile, pageSize, monospace = true)
            }
            DocumentFormat.TEXT -> {
                PdfEngine.createPdfFromPlainText(entity.title, srcFile.readText(), outFile, pageSize, monospace = false)
            }
        }
        insertRecord(
            title = "${entity.title} (PDF)",
            format = DocumentFormat.PDF,
            file = outFile,
            pageCount = pages.coerceAtLeast(1),
            preview = "Exported from ${entity.docFormat.displayName} • $pages page(s)"
        )
    }

    suspend fun exportRichDocToDocx(entity: DocumentEntity, rich: RichDocumentContent): Long =
        withContext(Dispatchers.IO) {
            val outFile = File(docsDir, "${UUID.randomUUID()}.docx")
            DocxEngine.writeDocxFromRichDocument(rich, outFile)
            insertRecord(
                title = "${rich.title.ifBlank { entity.title }} (Word)",
                format = DocumentFormat.DOCX,
                file = outFile,
                pageCount = 1,
                preview = "Exported Word .docx from Rich Document"
            )
        }

    suspend fun exportRichDocToMarkdown(entity: DocumentEntity, rich: RichDocumentContent): Long =
        withContext(Dispatchers.IO) {
            val outFile = File(docsDir, "${UUID.randomUUID()}.md")
            val md = rich.toMarkdown()
            outFile.writeText(md)
            insertRecord(
                title = "${rich.title.ifBlank { entity.title }} (MD)",
                format = DocumentFormat.MARKDOWN,
                file = outFile,
                pageCount = 1,
                preview = md.replace("\n", " ").take(120)
            )
        }

    suspend fun saveAnnotatedPdf(
        entity: DocumentEntity,
        overlaysByPage: Map<Int, List<PdfAnnotation>>,
        pageOrder: List<Int>,
        rotationsByPage: Map<Int, Int>,
        saveAsCopy: Boolean
    ): Long = withContext(Dispatchers.IO) {
        val srcFile = getFile(entity)
        if (saveAsCopy) {
            val newFile = File(docsDir, "${UUID.randomUUID()}.pdf")
            val pages = PdfEngine.flattenAnnotatedPdf(
                sourcePdf = srcFile,
                overlaysByOrigPage = overlaysByPage,
                pageOrder = pageOrder,
                rotationsByOrigPage = rotationsByPage,
                outFile = newFile
            )
            insertRecord(
                title = "${entity.title} (Edited)",
                format = DocumentFormat.PDF,
                file = newFile,
                pageCount = pages,
                preview = "Annotated PDF • $pages page(s)"
            )
        } else {
            val pages = PdfEngine.flattenAnnotatedPdf(
                sourcePdf = srcFile,
                overlaysByOrigPage = overlaysByPage,
                pageOrder = pageOrder,
                rotationsByOrigPage = rotationsByPage,
                outFile = srcFile
            )
            dao.update(
                entity.copy(
                    pageCount = pages,
                    fileSizeBytes = srcFile.length(),
                    previewText = "Edited PDF • $pages page(s)",
                    updatedAt = System.currentTimeMillis()
                )
            )
            entity.id
        }
    }

    suspend fun appendBlankPageToPdf(entity: DocumentEntity): Int = withContext(Dispatchers.IO) {
        val file = getFile(entity)
        val pages = PdfEngine.appendBlankPage(file, file)
        dao.update(
            entity.copy(
                pageCount = pages,
                fileSizeBytes = file.length(),
                updatedAt = System.currentTimeMillis()
            )
        )
        pages
    }

    suspend fun createPdfFromUris(
        title: String,
        imageUris: List<Uri>,
        pageSize: PageSizePreset
    ): Long? = withContext(Dispatchers.IO) {
        val tempImages = mutableListOf<File>()
        try {
            imageUris.forEachIndexed { idx, uri ->
                val target = File(context.cacheDir, "img_pdf_${System.currentTimeMillis()}_$idx.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(target).use { output -> input.copyTo(output) }
                }
                if (target.exists() && target.length() > 0L) {
                    tempImages.add(target)
                }
            }
            if (tempImages.isEmpty()) return@withContext null
            val outFile = File(docsDir, "${UUID.randomUUID()}.pdf")
            val pages = PdfEngine.createPdfFromImages(tempImages, outFile, pageSize)
            if (pages <= 0) return@withContext null
            insertRecord(
                title = title.ifBlank { "Photo Document" },
                format = DocumentFormat.PDF,
                file = outFile,
                pageCount = pages,
                preview = "Created from $pages image(s)"
            )
        } finally {
            tempImages.forEach { it.delete() }
        }
    }

    suspend fun mergePdfEntities(title: String, entities: List<DocumentEntity>): Long? =
        withContext(Dispatchers.IO) {
            val files = entities.map { getFile(it) }.filter { it.exists() }
            if (files.size < 2) return@withContext null
            val outFile = File(docsDir, "${UUID.randomUUID()}.pdf")
            val pages = PdfEngine.mergePdfs(files, outFile)
            if (pages <= 0) return@withContext null
            insertRecord(
                title = title.ifBlank { "Merged PDF" },
                format = DocumentFormat.PDF,
                file = outFile,
                pageCount = pages,
                preview = "Merged ${files.size} PDFs • $pages page(s)"
            )
        }

    suspend fun splitPdfEntity(
        source: DocumentEntity,
        title: String,
        zeroBasedPages: List<Int>
    ): Long? = withContext(Dispatchers.IO) {
        if (zeroBasedPages.isEmpty()) return@withContext null
        val outFile = File(docsDir, "${UUID.randomUUID()}.pdf")
        val pages = PdfEngine.splitPdf(getFile(source), zeroBasedPages, outFile)
        if (pages <= 0) return@withContext null
        insertRecord(
            title = title.ifBlank { "${source.title} (Extracted)" },
            format = DocumentFormat.PDF,
            file = outFile,
            pageCount = pages,
            preview = "Extracted $pages page(s) from ${source.title}"
        )
    }

    suspend fun watermarkPdfEntity(
        source: DocumentEntity,
        watermarkText: String,
        colorArgb: Int
    ): Long? = withContext(Dispatchers.IO) {
        val outFile = File(docsDir, "${UUID.randomUUID()}.pdf")
        val pages = PdfEngine.addWatermarkToPdf(
            sourceFile = getFile(source),
            watermarkText = watermarkText,
            colorArgb = colorArgb,
            alpha = 52,
            outFile = outFile
        )
        if (pages <= 0) return@withContext null
        insertRecord(
            title = "${source.title} (Watermarked)",
            format = DocumentFormat.PDF,
            file = outFile,
            pageCount = pages,
            preview = "Watermark: ${watermarkText.uppercase()} • $pages page(s)"
        )
    }

    suspend fun importDocumentFromUri(uri: Uri): Long? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)
        val displayName = queryDisplayName(uri) ?: "Imported_${System.currentTimeMillis()}"
        val format = DocumentFormat.fromFileName(displayName, mime)
        val cleanTitle = displayName.substringBeforeLast('.').ifBlank { displayName }
        val fileName = "${UUID.randomUUID()}.${format.extension}"
        val destFile = File(docsDir, fileName)

        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: return@withContext null

        val pages = if (format == DocumentFormat.PDF) {
            PdfEngine.getPageCount(destFile).coerceAtLeast(1)
        } else {
            1
        }
        val preview = when (format) {
            DocumentFormat.PDF -> "Imported PDF • $pages page(s)"
            DocumentFormat.DOCX -> DocxEngine.readDocxText(destFile).replace("\n", " ").take(120)
                .ifBlank { "Imported Word document" }
            else -> runCatching { destFile.readText().replace("\n", " ").take(120) }
                .getOrDefault("Imported ${format.displayName}")
        }

        insertRecord(
            title = cleanTitle,
            format = format,
            file = destFile,
            pageCount = pages,
            preview = preview
        )
    }

    suspend fun exportFileToSafUri(entity: DocumentEntity, targetUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val src = getFile(entity)
            if (!src.exists()) return@withContext false
            try {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    FileInputStream(src).use { input -> input.copyTo(out) }
                }
                true
            } catch (_: Exception) {
                false
            }
        }

    suspend fun saveMediaBitmap(bitmap: Bitmap, prefix: String = "sig"): String =
        withContext(Dispatchers.IO) {
            val file = File(mediaDir, "${prefix}_${UUID.randomUUID()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file.absolutePath
        }

    suspend fun copyPickedImageToMedia(uri: Uri): String? = withContext(Dispatchers.IO) {
        val file = File(mediaDir, "img_${UUID.randomUUID()}.jpg")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { out -> input.copyTo(out) }
            }
            if (file.exists() && file.length() > 0L) file.absolutePath else null
        } catch (_: Exception) {
            null
        }
    }

    fun buildShareIntent(entity: DocumentEntity): Intent? {
        val file = getFile(entity)
        if (!file.exists()) return null
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = entity.docFormat.mimeType
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, entity.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun printPdfDocument(activityContext: Context, entity: DocumentEntity): Boolean {
        val file = getFile(entity)
        if (!file.exists() || entity.docFormat != DocumentFormat.PDF) return false
        val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return false
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("${entity.title}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(entity.pageCount.coerceAtLeast(1))
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("No destination descriptor")
                    return
                }
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(entity.title, adapter, null)
        return true
    }

    private suspend fun insertRecord(
        title: String,
        format: DocumentFormat,
        file: File,
        pageCount: Int,
        preview: String
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insert(
            DocumentEntity(
                title = title,
                format = format.name,
                fileName = file.name,
                pageCount = pageCount,
                fileSizeBytes = file.length(),
                previewText = preview,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment
    }
}
