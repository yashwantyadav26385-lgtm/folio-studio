package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.DocBlockType
import com.example.data.model.PageSizePreset
import com.example.data.model.PdfAnnotation
import com.example.data.model.RichDocumentContent
import com.example.data.model.ShapeKind
import java.io.File
import java.io.FileOutputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object PdfEngine {

    fun getPageCount(file: File): Int {
        if (!file.exists() || file.length() == 0L) return 0
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        } catch (_: Exception) {
            0
        }
    }

    fun renderPageToBitmap(file: File, pageIndex: Int, targetWidthPx: Int = 1080): Bitmap? {
        if (!file.exists()) return null
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = targetWidthPx.toFloat() / max(1, page.width).toFloat()
                        val w = max(1, (page.width * scale).toInt())
                        val h = max(1, (page.height * scale).toInt())
                        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun createBlankPdf(
        outFile: File,
        pageSize: PageSizePreset = PageSizePreset.A4,
        pageCount: Int = 1,
        linedPaper: Boolean = false
    ): Int {
        val doc = PdfDocument()
        try {
            val linePaint = Paint().apply {
                color = Color.parseColor("#E2DDD5")
                strokeWidth = 0.8f
            }
            val marginPaint = Paint().apply {
                color = Color.parseColor("#E6A39A")
                strokeWidth = 1f
            }
            val pages = max(1, pageCount)
            for (i in 1..pages) {
                val info = PdfDocument.PageInfo.Builder(pageSize.widthPt, pageSize.heightPt, i).create()
                val page = doc.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                if (linedPaper) {
                    var y = 72f
                    while (y < pageSize.heightPt - 48f) {
                        canvas.drawLine(48f, y, pageSize.widthPt - 48f, y, linePaint)
                        y += 24f
                    }
                    canvas.drawLine(82f, 48f, 82f, pageSize.heightPt - 48f, marginPaint)
                }
                doc.finishPage(page)
            }
            FileOutputStream(outFile).use { doc.writeTo(it) }
            return pages
        } finally {
            doc.close()
        }
    }

    fun createPdfFromRichDocument(content: RichDocumentContent, outFile: File): Int {
        val pageW = content.pageSize.widthPt
        val pageH = content.pageSize.heightPt
        val marginH = 48f
        val marginTop = 52f
        val marginBottom = 56f
        val usableW = (pageW - marginH * 2).toInt()
        val accentColor = try {
            Color.parseColor(content.accentHex)
        } catch (_: Exception) {
            Color.parseColor("#D9381E")
        }

        val pdf = PdfDocument()
        var pageNumber = 1
        var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
        var canvas = currentPage.canvas
        canvas.drawColor(Color.WHITE)
        var cursorY = marginTop

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A847C")
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }

        fun drawFooter(c: Canvas, num: Int) {
            c.drawText("Page $num", pageW - marginH, pageH - 24f, footerPaint)
        }

        fun newPage() {
            drawFooter(canvas, pageNumber)
            pdf.finishPage(currentPage)
            pageNumber++
            currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
            canvas = currentPage.canvas
            canvas.drawColor(Color.WHITE)
            cursorY = marginTop
        }

        fun ensureSpace(needed: Float) {
            if (cursorY + needed > pageH - marginBottom) {
                newPage()
            }
        }

        fun drawWrappedText(
            text: String,
            paint: TextPaint,
            leftX: Float = marginH,
            width: Int = usableW,
            lineSpacingMult: Float = 1.25f
        ): Float {
            val safeText = if (text.isEmpty()) " " else text
            val layout = StaticLayout.Builder.obtain(safeText, 0, safeText.length, paint, max(40, width))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, lineSpacingMult)
                .build()
            val h = layout.height.toFloat()
            ensureSpace(h)
            canvas.save()
            canvas.translate(leftX, cursorY)
            layout.draw(canvas)
            canvas.restore()
            return h
        }

        // Accent top bar & title header
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRect(marginH, cursorY, marginH + 44f, cursorY + 4f, barPaint)
        cursorY += 16f

        if (content.title.isNotBlank()) {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#18181B")
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            cursorY += drawWrappedText(content.title, titlePaint, lineSpacingMult = 1.15f) + 6f
        }

        if (content.subtitle.isNotBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#57534E")
                textSize = 12.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            }
            cursorY += drawWrappedText(content.subtitle, subPaint, lineSpacingMult = 1.25f) + 12f
        } else {
            cursorY += 8f
        }

        val rulePaint = Paint().apply {
            color = Color.parseColor("#E5DFD5")
            strokeWidth = 1f
        }
        canvas.drawLine(marginH, cursorY, pageW - marginH, cursorY, rulePaint)
        cursorY += 18f

        var numberedIndex = 1
        for (block in content.blocks) {
            if (block.type != DocBlockType.NUMBERED) numberedIndex = 1
            when (block.type) {
                DocBlockType.HEADING_1 -> {
                    cursorY += 8f
                    val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#18181B")
                        textSize = 17f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    cursorY += drawWrappedText(block.text, p) + 8f
                }
                DocBlockType.HEADING_2 -> {
                    cursorY += 6f
                    val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        textSize = 14f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    cursorY += drawWrappedText(block.text, p) + 6f
                }
                DocBlockType.PARAGRAPH -> {
                    val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#27272A")
                        textSize = 11.5f
                    }
                    cursorY += drawWrappedText(block.text, p, lineSpacingMult = 1.35f) + 10f
                }
                DocBlockType.BULLET -> {
                    val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#27272A")
                        textSize = 11.5f
                    }
                    ensureSpace(20f)
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
                    canvas.drawCircle(marginH + 6f, cursorY + 6.5f, 2.5f, dotPaint)
                    cursorY += drawWrappedText(block.text, p, leftX = marginH + 18f, width = usableW - 18) + 6f
                }
                DocBlockType.NUMBERED -> {
                    val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#27272A")
                        textSize = 11.5f
                    }
                    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        textSize = 11.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    ensureSpace(20f)
                    canvas.drawText("${numberedIndex++}.", marginH, cursorY + 10.5f, numPaint)
                    cursorY += drawWrappedText(block.text, p, leftX = marginH + 22f, width = usableW - 22) + 6f
                }
                DocBlockType.CHECKLIST -> {
                    val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (block.checked) Color.parseColor("#78716C") else Color.parseColor("#27272A")
                        textSize = 11.5f
                        isStrikeThruText = block.checked
                    }
                    ensureSpace(20f)
                    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (block.checked) accentColor else Color.parseColor("#78716C")
                        style = if (block.checked) Paint.Style.FILL else Paint.Style.STROKE
                        strokeWidth = 1.2f
                    }
                    val boxRect = RectF(marginH + 1f, cursorY + 2f, marginH + 11f, cursorY + 12f)
                    canvas.drawRoundRect(boxRect, 2f, 2f, boxPaint)
                    if (block.checked) {
                        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.WHITE
                            strokeWidth = 1.5f
                            style = Paint.Style.STROKE
                        }
                        canvas.drawLine(marginH + 3.5f, cursorY + 7f, marginH + 5.5f, cursorY + 9.5f, checkPaint)
                        canvas.drawLine(marginH + 5.5f, cursorY + 9.5f, marginH + 9f, cursorY + 4.5f, checkPaint)
                    }
                    cursorY += drawWrappedText(block.text, p, leftX = marginH + 20f, width = usableW - 20) + 6f
                }
                DocBlockType.QUOTE -> {
                    val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#57534E")
                        textSize = 11.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                    }
                    val startY = cursorY
                    val h = drawWrappedText(block.text, p, leftX = marginH + 16f, width = usableW - 16)
                    val qBar = Paint().apply { color = accentColor }
                    canvas.drawRect(marginH + 2f, startY, marginH + 5f, startY + h, qBar)
                    cursorY += h + 10f
                }
                DocBlockType.DIVIDER -> {
                    ensureSpace(16f)
                    cursorY += 6f
                    canvas.drawLine(marginH, cursorY, pageW - marginH, cursorY, rulePaint)
                    cursorY += 12f
                }
                DocBlockType.IMAGE -> {
                    val imgPath = block.imagePath
                    if (!imgPath.isNullOrBlank()) {
                        val bmp = decodeScaledBitmap(File(imgPath), 900)
                        if (bmp != null) {
                            val maxImgW = usableW.toFloat()
                            val maxImgH = 260f
                            val ratio = min(maxImgW / bmp.width, maxImgH / bmp.height)
                            val drawW = bmp.width * ratio
                            val drawH = bmp.height * ratio
                            ensureSpace(drawH + 22f)
                            val left = marginH + (maxImgW - drawW) / 2f
                            canvas.drawBitmap(bmp, null, RectF(left, cursorY, left + drawW, cursorY + drawH), null)
                            bmp.recycle()
                            cursorY += drawH + 6f
                            if (block.text.isNotBlank()) {
                                val capPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = Color.parseColor("#78716C")
                                    textSize = 9.5f
                                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                                }
                                cursorY += drawWrappedText(block.text, capPaint) + 8f
                            } else {
                                cursorY += 8f
                            }
                        }
                    }
                }
            }
        }

        drawFooter(canvas, pageNumber)
        pdf.finishPage(currentPage)
        try {
            FileOutputStream(outFile).use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
        return pageNumber
    }

    fun createPdfFromMarkdown(
        title: String,
        markdown: String,
        outFile: File,
        pageSize: PageSizePreset = PageSizePreset.A4
    ): Int {
        val blocks = markdown.lines().map { raw ->
            val line = raw.trimEnd()
            when {
                line.startsWith("# ") -> com.example.data.model.DocBlock(
                    type = DocBlockType.HEADING_1,
                    text = line.removePrefix("# ").trim()
                )
                line.startsWith("## ") || line.startsWith("### ") -> com.example.data.model.DocBlock(
                    type = DocBlockType.HEADING_2,
                    text = line.trimStart('#').trim()
                )
                line.startsWith("- [x] ") || line.startsWith("- [X] ") -> com.example.data.model.DocBlock(
                    type = DocBlockType.CHECKLIST,
                    text = line.substring(6).trim(),
                    checked = true
                )
                line.startsWith("- [ ] ") -> com.example.data.model.DocBlock(
                    type = DocBlockType.CHECKLIST,
                    text = line.substring(6).trim(),
                    checked = false
                )
                line.startsWith("- ") || line.startsWith("* ") -> com.example.data.model.DocBlock(
                    type = DocBlockType.BULLET,
                    text = line.substring(2).trim()
                )
                line.startsWith("> ") -> com.example.data.model.DocBlock(
                    type = DocBlockType.QUOTE,
                    text = line.removePrefix("> ").trim()
                )
                line == "---" || line == "***" -> com.example.data.model.DocBlock(
                    type = DocBlockType.DIVIDER
                )
                Regex("^\\d+\\.\\s+.*").matches(line) -> com.example.data.model.DocBlock(
                    type = DocBlockType.NUMBERED,
                    text = line.substringAfter(". ").trim()
                )
                else -> com.example.data.model.DocBlock(
                    type = DocBlockType.PARAGRAPH,
                    text = line.replace("**", "").replace("__", "")
                )
            }
        }
        return createPdfFromRichDocument(
            RichDocumentContent(
                title = title,
                pageSize = pageSize,
                blocks = blocks
            ),
            outFile
        )
    }

    fun createPdfFromPlainText(
        title: String,
        text: String,
        outFile: File,
        pageSize: PageSizePreset = PageSizePreset.A4,
        monospace: Boolean = false
    ): Int {
        val pageW = pageSize.widthPt
        val pageH = pageSize.heightPt
        val margin = 48f
        val usableW = (pageW - margin * 2).toInt()
        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)
        var cursorY = 52f

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18181B")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#27272A")
            textSize = if (monospace) 9.5f else 11.5f
            typeface = if (monospace) Typeface.MONOSPACE else Typeface.DEFAULT
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A847C")
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }

        val titleLayout = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, usableW).build()
        canvas.save()
        canvas.translate(margin, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += titleLayout.height + 16f

        val paragraphs = text.split("\n")
        for (para in paragraphs) {
            val safe = if (para.isEmpty()) " " else para
            val layout = StaticLayout.Builder.obtain(safe, 0, safe.length, bodyPaint, usableW)
                .setLineSpacing(0f, 1.3f)
                .build()
            if (cursorY + layout.height > pageH - 52f) {
                canvas.drawText("Page $pageNum", pageW - margin, pageH - 24f, footerPaint)
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                cursorY = 52f
            }
            canvas.save()
            canvas.translate(margin, cursorY)
            layout.draw(canvas)
            canvas.restore()
            cursorY += layout.height + 4f
        }

        canvas.drawText("Page $pageNum", pageW - margin, pageH - 24f, footerPaint)
        pdf.finishPage(page)
        try {
            FileOutputStream(outFile).use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
        return pageNum
    }

    fun createPdfFromCsv(
        title: String,
        rows: List<List<String>>,
        outFile: File,
        pageSize: PageSizePreset = PageSizePreset.A4
    ): Int {
        val pageW = pageSize.widthPt
        val pageH = pageSize.heightPt
        val margin = 36f
        val tableW = pageW - margin * 2
        val colCount = max(1, rows.maxOfOrNull { it.size } ?: 1)
        val colW = tableW / colCount

        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)
        var cursorY = 42f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18181B")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title, margin, cursorY + 14f, titlePaint)
        cursorY += 32f

        val headerBg = Paint().apply { color = Color.parseColor("#D9381E") }
        val altBg = Paint().apply { color = Color.parseColor("#FAF8F5") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#DDD6CC")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#27272A")
            textSize = 9.5f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A847C")
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }

        val rowHeight = 26f
        rows.forEachIndexed { rowIndex, row ->
            if (cursorY + rowHeight > pageH - 44f) {
                canvas.drawText("Page $pageNum", pageW - margin, pageH - 20f, footerPaint)
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                cursorY = 42f
            }
            val rowRect = RectF(margin, cursorY, margin + tableW, cursorY + rowHeight)
            if (rowIndex == 0) {
                canvas.drawRect(rowRect, headerBg)
            } else if (rowIndex % 2 == 0) {
                canvas.drawRect(rowRect, altBg)
            }
            for (c in 0 until colCount) {
                val cellLeft = margin + c * colW
                val cellRect = RectF(cellLeft, cursorY, cellLeft + colW, cursorY + rowHeight)
                canvas.drawRect(cellRect, borderPaint)
                val value = row.getOrNull(c).orEmpty()
                val tp = if (rowIndex == 0) headerTextPaint else cellTextPaint
                canvas.save()
                canvas.clipRect(cellLeft + 4f, cursorY + 2f, cellLeft + colW - 4f, cursorY + rowHeight - 2f)
                canvas.drawText(value, cellLeft + 5f, cursorY + 16.5f, tp)
                canvas.restore()
            }
            cursorY += rowHeight
        }

        canvas.drawText("Page $pageNum", pageW - margin, pageH - 20f, footerPaint)
        pdf.finishPage(page)
        try {
            FileOutputStream(outFile).use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
        return pageNum
    }

    fun createPdfFromImages(
        imageFiles: List<File>,
        outFile: File,
        pageSize: PageSizePreset = PageSizePreset.A4,
        marginPt: Int = 24
    ): Int {
        if (imageFiles.isEmpty()) return 0
        val pdf = PdfDocument()
        var pageNum = 0
        try {
            for (imgFile in imageFiles) {
                val bmp = decodeScaledBitmap(imgFile, 1600) ?: continue
                pageNum++
                val pageInfo = PdfDocument.PageInfo.Builder(pageSize.widthPt, pageSize.heightPt, pageNum).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                val maxW = (pageSize.widthPt - marginPt * 2).toFloat()
                val maxH = (pageSize.heightPt - marginPt * 2).toFloat()
                val scale = min(maxW / bmp.width, maxH / bmp.height)
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val left = (pageSize.widthPt - drawW) / 2f
                val top = (pageSize.heightPt - drawH) / 2f
                canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                bmp.recycle()
                pdf.finishPage(page)
            }
            if (pageNum > 0) {
                FileOutputStream(outFile).use { pdf.writeTo(it) }
            }
            return pageNum
        } finally {
            pdf.close()
        }
    }

    fun flattenAnnotatedPdf(
        sourcePdf: File,
        overlaysByOrigPage: Map<Int, List<PdfAnnotation>>,
        pageOrder: List<Int>,
        rotationsByOrigPage: Map<Int, Int>,
        outFile: File
    ): Int {
        val tempOut = File(outFile.parentFile, "tmp_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()
        var writtenPages = 0
        try {
            ParcelFileDescriptor.open(sourcePdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val order = if (pageOrder.isEmpty()) (0 until renderer.pageCount).toList() else pageOrder
                    for (origIndex in order) {
                        if (origIndex < 0 || origIndex >= renderer.pageCount) continue
                        renderer.openPage(origIndex).use { srcPage ->
                            val rotation = ((rotationsByOrigPage[origIndex] ?: 0) % 360 + 360) % 360
                            val swapDims = rotation == 90 || rotation == 270
                            val outW = if (swapDims) srcPage.height else srcPage.width
                            val outH = if (swapDims) srcPage.width else srcPage.height

                            val renderScale = 2f
                            val bmpW = max(1, (srcPage.width * renderScale).toInt())
                            val bmpH = max(1, (srcPage.height * renderScale).toInt())
                            val baseBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            Canvas(baseBmp).drawColor(Color.WHITE)
                            srcPage.render(baseBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val finalBmp = if (rotation != 0) {
                                val m = Matrix().apply { postRotate(rotation.toFloat()) }
                                val rotated = Bitmap.createBitmap(baseBmp, 0, 0, baseBmp.width, baseBmp.height, m, true)
                                baseBmp.recycle()
                                rotated
                            } else {
                                baseBmp
                            }

                            writtenPages++
                            val pageInfo = PdfDocument.PageInfo.Builder(outW, outH, writtenPages).create()
                            val newPage = pdf.startPage(pageInfo)
                            val canvas = newPage.canvas
                            canvas.drawColor(Color.WHITE)
                            canvas.drawBitmap(
                                finalBmp,
                                Rect(0, 0, finalBmp.width, finalBmp.height),
                                RectF(0f, 0f, outW.toFloat(), outH.toFloat()),
                                Paint(Paint.FILTER_BITMAP_FLAG)
                            )
                            finalBmp.recycle()

                            val annotations = overlaysByOrigPage[origIndex].orEmpty()
                            drawAnnotationsOnCanvas(canvas, outW.toFloat(), outH.toFloat(), annotations)

                            pdf.finishPage(newPage)
                        }
                    }
                }
            }
            if (writtenPages > 0) {
                FileOutputStream(tempOut).use { pdf.writeTo(it) }
                if (outFile.exists()) outFile.delete()
                tempOut.renameTo(outFile)
            }
            return writtenPages
        } finally {
            pdf.close()
            if (tempOut.exists()) tempOut.delete()
        }
    }

    fun drawAnnotationsOnCanvas(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        annotations: List<PdfAnnotation>
    ) {
        for (item in annotations) {
            when (item) {
                is PdfAnnotation.InkStroke -> {
                    if (item.points.size < 2) continue
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = item.colorArgb
                        alpha = if (item.isHighlighter) 95 else 255
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        strokeWidth = max(1.5f, item.strokeWidthNorm * pageW)
                    }
                    val path = Path()
                    val first = item.points.first()
                    path.moveTo(first.x * pageW, first.y * pageH)
                    for (i in 1 until item.points.size) {
                        val pt = item.points[i]
                        path.lineTo(pt.x * pageW, pt.y * pageH)
                    }
                    canvas.drawPath(path, paint)
                }
                is PdfAnnotation.TextBox -> {
                    val textSizePx = item.fontSizePt * (pageW / 595f)
                    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = item.colorArgb
                        textSize = textSizePx
                        typeface = Typeface.create(
                            Typeface.DEFAULT,
                            if (item.isBold) Typeface.BOLD else Typeface.NORMAL
                        )
                    }
                    val x = item.xNorm * pageW
                    val y = item.yNorm * pageH
                    val maxW = max(80, (pageW - x - 16f).toInt())
                    val layout = StaticLayout.Builder.obtain(item.text, 0, item.text.length, tp, maxW).build()
                    if (item.hasBackground) {
                        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = item.backgroundArgb }
                        val maxLineW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: 60f
                        canvas.drawRoundRect(
                            RectF(x - 6f, y - 4f, x + maxLineW + 8f, y + layout.height + 6f),
                            6f,
                            6f,
                            bgPaint
                        )
                    }
                    canvas.save()
                    canvas.translate(x, y)
                    layout.draw(canvas)
                    canvas.restore()
                }
                is PdfAnnotation.ShapeBox -> {
                    val sx = item.startX * pageW
                    val sy = item.startY * pageH
                    val ex = item.endX * pageW
                    val ey = item.endY * pageH
                    val left = min(sx, ex)
                    val top = min(sy, ey)
                    val right = max(sx, ex)
                    val bottom = max(sy, ey)
                    val strokeW = max(1.5f, item.strokeWidthNorm * pageW)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = item.colorArgb
                        strokeWidth = strokeW
                        style = if (item.filled || item.kind == ShapeKind.WHITEOUT) {
                            Paint.Style.FILL
                        } else {
                            Paint.Style.STROKE
                        }
                    }
                    when (item.kind) {
                        ShapeKind.RECTANGLE, ShapeKind.WHITEOUT -> {
                            canvas.drawRect(left, top, right, bottom, paint)
                        }
                        ShapeKind.CIRCLE -> {
                            canvas.drawOval(RectF(left, top, right, bottom), paint)
                        }
                        ShapeKind.LINE -> {
                            paint.style = Paint.Style.STROKE
                            canvas.drawLine(sx, sy, ex, ey, paint)
                        }
                        ShapeKind.ARROW -> {
                            paint.style = Paint.Style.STROKE
                            canvas.drawLine(sx, sy, ex, ey, paint)
                            val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                            val headLen = max(10f, strokeW * 4.5f)
                            val x1 = (ex - headLen * cos(angle - Math.PI / 6)).toFloat()
                            val y1 = (ey - headLen * sin(angle - Math.PI / 6)).toFloat()
                            val x2 = (ex - headLen * cos(angle + Math.PI / 6)).toFloat()
                            val y2 = (ey - headLen * sin(angle + Math.PI / 6)).toFloat()
                            canvas.drawLine(ex, ey, x1, y1, paint)
                            canvas.drawLine(ex, ey, x2, y2, paint)
                        }
                    }
                }
                is PdfAnnotation.StampMark -> {
                    val cx = item.xNorm * pageW
                    val cy = item.yNorm * pageH
                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = item.colorArgb
                        textSize = 18f * (pageW / 595f)
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = item.colorArgb
                        style = Paint.Style.STROKE
                        strokeWidth = 2.4f * (pageW / 595f)
                    }
                    val textW = textPaint.measureText(item.label)
                    val padX = 14f * (pageW / 595f)
                    val padY = 12f * (pageW / 595f)
                    canvas.save()
                    canvas.rotate(item.rotationDeg, cx, cy)
                    val rect = RectF(cx - textW / 2f - padX, cy - padY * 1.4f, cx + textW / 2f + padX, cy + padY * 0.9f)
                    canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
                    canvas.drawText(item.label, cx, cy + padY * 0.2f, textPaint)
                    canvas.restore()
                }
                is PdfAnnotation.ImageBox -> {
                    val file = File(item.imagePath)
                    val bmp = decodeScaledBitmap(file, 1000) ?: continue
                    val left = item.xNorm * pageW
                    val top = item.yNorm * pageH
                    val w = item.widthNorm * pageW
                    val h = item.heightNorm * pageH
                    canvas.drawBitmap(bmp, null, RectF(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))
                    bmp.recycle()
                }
            }
        }
    }

    fun mergePdfs(sourceFiles: List<File>, outFile: File): Int {
        val pdf = PdfDocument()
        var pageNum = 0
        try {
            for (src in sourceFiles) {
                if (!src.exists()) continue
                ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                                Canvas(bmp).drawColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                pageNum++
                                val outPage = pdf.startPage(
                                    PdfDocument.PageInfo.Builder(page.width, page.height, pageNum).create()
                                )
                                outPage.canvas.drawBitmap(
                                    bmp,
                                    null,
                                    RectF(0f, 0f, page.width.toFloat(), page.height.toFloat()),
                                    Paint(Paint.FILTER_BITMAP_FLAG)
                                )
                                bmp.recycle()
                                pdf.finishPage(outPage)
                            }
                        }
                    }
                }
            }
            if (pageNum > 0) {
                FileOutputStream(outFile).use { pdf.writeTo(it) }
            }
            return pageNum
        } finally {
            pdf.close()
        }
    }

    fun splitPdf(sourceFile: File, zeroBasedPages: List<Int>, outFile: File): Int {
        return flattenAnnotatedPdf(
            sourcePdf = sourceFile,
            overlaysByOrigPage = emptyMap(),
            pageOrder = zeroBasedPages,
            rotationsByOrigPage = emptyMap(),
            outFile = outFile
        )
    }

    fun addWatermarkToPdf(
        sourceFile: File,
        watermarkText: String,
        colorArgb: Int = 0xFFD9381E.toInt(),
        alpha: Int = 46,
        outFile: File
    ): Int {
        val pdf = PdfDocument()
        var pageNum = 0
        try {
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            pageNum++
                            val outPage = pdf.startPage(
                                PdfDocument.PageInfo.Builder(page.width, page.height, pageNum).create()
                            )
                            val c = outPage.canvas
                            c.drawBitmap(
                                bmp,
                                null,
                                RectF(0f, 0f, page.width.toFloat(), page.height.toFloat()),
                                Paint(Paint.FILTER_BITMAP_FLAG)
                            )
                            bmp.recycle()

                            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = colorArgb
                                this.alpha = alpha
                                textSize = min(page.width, page.height) * 0.095f
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                textAlign = Paint.Align.CENTER
                            }
                            c.save()
                            c.rotate(-35f, page.width / 2f, page.height / 2f)
                            c.drawText(watermarkText.uppercase(), page.width / 2f, page.height / 2f, wmPaint)
                            c.restore()

                            pdf.finishPage(outPage)
                        }
                    }
                }
            }
            if (pageNum > 0) {
                FileOutputStream(outFile).use { pdf.writeTo(it) }
            }
            return pageNum
        } finally {
            pdf.close()
        }
    }

    fun appendBlankPage(sourceFile: File, outFile: File, pageSize: PageSizePreset = PageSizePreset.A4): Int {
        val tempOut = File(outFile.parentFile, "tmp_add_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()
        var pageNum = 0
        try {
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            pageNum++
                            val outPage = pdf.startPage(
                                PdfDocument.PageInfo.Builder(page.width, page.height, pageNum).create()
                            )
                            outPage.canvas.drawBitmap(
                                bmp,
                                null,
                                RectF(0f, 0f, page.width.toFloat(), page.height.toFloat()),
                                Paint(Paint.FILTER_BITMAP_FLAG)
                            )
                            bmp.recycle()
                            pdf.finishPage(outPage)
                        }
                    }
                }
            }
            pageNum++
            val blank = pdf.startPage(PdfDocument.PageInfo.Builder(pageSize.widthPt, pageSize.heightPt, pageNum).create())
            blank.canvas.drawColor(Color.WHITE)
            pdf.finishPage(blank)
            FileOutputStream(tempOut).use { pdf.writeTo(it) }
            if (outFile.exists()) outFile.delete()
            tempOut.renameTo(outFile)
            return pageNum
        } finally {
            pdf.close()
            if (tempOut.exists()) tempOut.delete()
        }
    }

    fun decodeScaledBitmap(file: File, maxDimension: Int): Bitmap? {
        if (!file.exists()) return null
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > maxDimension || opts.outHeight / sample > maxDimension) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        } catch (_: Exception) {
            null
        }
    }
}
