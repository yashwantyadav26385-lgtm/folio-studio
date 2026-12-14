package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DocumentEntity
import com.example.data.model.DocumentFormat
import com.example.ui.FolioViewModel

private enum class ActiveToolModal {
    NONE, MERGE, SPLIT, WATERMARK, CONVERT
}

@Composable
fun PdfToolsScreen(
    viewModel: FolioViewModel,
    onOpenPdf: (Long) -> Unit,
    onPickImagesForPdf: () -> Unit,
    onImportFile: () -> Unit
) {
    val allDocs by viewModel.allDocuments.collectAsStateWithLifecycle()
    val pdfDocs = remember(allDocs) { allDocs.filter { it.docFormat == DocumentFormat.PDF } }
    val convertibleDocs = remember(allDocs) { allDocs.filter { it.docFormat != DocumentFormat.PDF } }

    var activeModal by remember { mutableStateOf(ActiveToolModal.NONE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "PDF Toolkit",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Merge, split, watermark, convert docs, and turn photos into PDFs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                ToolActionCard(
                    title = "Merge PDFs",
                    subtitle = "Combine 2 or more PDFs into one unified file (${pdfDocs.size} PDFs ready)",
                    icon = Icons.AutoMirrored.Filled.CallMerge,
                    accent = Color(0xFFD9381E),
                    tag = "tool_merge_pdfs",
                    onClick = { activeModal = ActiveToolModal.MERGE }
                )
            }

            item {
                ToolActionCard(
                    title = "Split & Extract Pages",
                    subtitle = "Pull specific page numbers or ranges out of any PDF",
                    icon = Icons.AutoMirrored.Filled.CallSplit,
                    accent = Color(0xFF1D4ED8),
                    tag = "tool_split_pdf",
                    onClick = { activeModal = ActiveToolModal.SPLIT }
                )
            }

            item {
                ToolActionCard(
                    title = "Images to PDF",
                    subtitle = "Select gallery photos or scans and build a clean multi-page PDF",
                    icon = Icons.Default.PhotoLibrary,
                    accent = Color(0xFF047857),
                    tag = "tool_images_to_pdf",
                    onClick = onPickImagesForPdf
                )
            }

            item {
                ToolActionCard(
                    title = "Watermark PDF",
                    subtitle = "Stamp diagonal CONFIDENTIAL, DRAFT, or custom text on all pages",
                    icon = Icons.Default.BrandingWatermark,
                    accent = Color(0xFFB45309),
                    tag = "tool_watermark_pdf",
                    onClick = { activeModal = ActiveToolModal.WATERMARK }
                )
            }

            item {
                ToolActionCard(
                    title = "Convert Any Document to PDF",
                    subtitle = "Turn Word (.docx), Markdown, CSV tables, HTML, or Rich Docs into PDF (${convertibleDocs.size} ready)",
                    icon = Icons.Default.Transform,
                    accent = Color(0xFF0F766E),
                    tag = "tool_convert_to_pdf",
                    onClick = { activeModal = ActiveToolModal.CONVERT }
                )
            }

            item {
                ToolActionCard(
                    title = "Import File from Device",
                    subtitle = "Open external .pdf, .docx, .md, .csv, .html, or .txt files directly",
                    icon = Icons.Default.FileOpen,
                    accent = Color(0xFF475569),
                    tag = "tool_import_device",
                    onClick = onImportFile
                )
            }
        }
    }

    when (activeModal) {
        ActiveToolModal.MERGE -> MergePdfsDialog(
            pdfs = pdfDocs,
            onDismiss = { activeModal = ActiveToolModal.NONE },
            onMerge = { title, selected ->
                activeModal = ActiveToolModal.NONE
                viewModel.mergePdfs(title, selected, onOpenPdf)
            }
        )
        ActiveToolModal.SPLIT -> SplitPdfDialog(
            pdfs = pdfDocs,
            onDismiss = { activeModal = ActiveToolModal.NONE },
            onSplit = { source, title, pagesZeroBased ->
                activeModal = ActiveToolModal.NONE
                viewModel.splitPdf(source, title, pagesZeroBased, onOpenPdf)
            }
        )
        ActiveToolModal.WATERMARK -> WatermarkPdfDialog(
            pdfs = pdfDocs,
            onDismiss = { activeModal = ActiveToolModal.NONE },
            onApply = { source, text, colorArgb ->
                activeModal = ActiveToolModal.NONE
                viewModel.watermarkPdf(source, text, colorArgb, onOpenPdf)
            }
        )
        ActiveToolModal.CONVERT -> ConvertToPdfDialog(
            docs = convertibleDocs,
            onDismiss = { activeModal = ActiveToolModal.NONE },
            onConvert = { doc ->
                activeModal = ActiveToolModal.NONE
                viewModel.exportEntityToPdf(doc, onOpenPdf)
            }
        )
        ActiveToolModal.NONE -> Unit
    }
}

@Composable
private fun ToolActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MergePdfsDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onMerge: (String, List<DocumentEntity>) -> Unit
) {
    val selected = remember { mutableStateListOf<DocumentEntity>() }
    var outTitle by remember { mutableStateOf("Merged Document") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Merge PDFs") },
        text = {
            if (pdfs.size < 2) {
                Text("You need at least 2 PDF files in your workspace to merge them. Create or import PDFs first.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = outTitle,
                        onValueChange = { outTitle = it },
                        label = { Text("Merged PDF Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Tap PDFs in the order you want them merged:", style = MaterialTheme.typography.labelMedium)
                    pdfs.forEach { pdf ->
                        val orderIdx = selected.indexOf(pdf)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (orderIdx >= 0) selected.remove(pdf) else selected.add(pdf)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = orderIdx >= 0,
                                onCheckedChange = {
                                    if (orderIdx >= 0) selected.remove(pdf) else selected.add(pdf)
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pdf.title, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${pdf.pageCount} page(s)" + if (orderIdx >= 0) " • #${orderIdx + 1}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onMerge(outTitle, selected.toList()) },
                enabled = selected.size >= 2
            ) {
                Text("Merge (${selected.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SplitPdfDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onSplit: (DocumentEntity, String, List<Int>) -> Unit
) {
    var chosen by remember { mutableStateOf(pdfs.firstOrNull()) }
    var rangeText by remember { mutableStateOf("1") }
    var outTitle by remember { mutableStateOf("Extracted Pages") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Split / Extract Pages") },
        text = {
            if (pdfs.isEmpty()) {
                Text("No PDFs found in your workspace yet. Create or import a PDF first.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose PDF:", style = MaterialTheme.typography.labelMedium)
                    pdfs.take(5).forEach { pdf ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    chosen = pdf
                                    outTitle = "${pdf.title} (Split)"
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = chosen?.id == pdf.id, onClick = {
                                chosen = pdf
                                outTitle = "${pdf.title} (Split)"
                            })
                            Text("${pdf.title} (${pdf.pageCount} pg)", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    OutlinedTextField(
                        value = rangeText,
                        onValueChange = { rangeText = it },
                        label = { Text("Pages (e.g. 1, 3-5)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = outTitle,
                        onValueChange = { outTitle = it },
                        label = { Text("Output Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val target = chosen
            val parsed = parsePageRange(rangeText, target?.pageCount ?: 1)
            Button(
                onClick = {
                    if (target != null) onSplit(target, outTitle, parsed)
                },
                enabled = target != null && parsed.isNotEmpty()
            ) {
                Text("Extract (${parsed.size} pg)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun WatermarkPdfDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onApply: (DocumentEntity, String, Int) -> Unit
) {
    var chosen by remember { mutableStateOf(pdfs.firstOrNull()) }
    var watermarkText by remember { mutableStateOf("CONFIDENTIAL") }
    var colorChoice by remember { mutableStateOf(Color(0xFFD9381E)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Watermark PDF") },
        text = {
            if (pdfs.isEmpty()) {
                Text("No PDFs found in your workspace yet.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pdfs.take(5).forEach { pdf ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { chosen = pdf },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = chosen?.id == pdf.id, onClick = { chosen = pdf })
                            Text(pdf.title, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    OutlinedTextField(
                        value = watermarkText,
                        onValueChange = { watermarkText = it },
                        label = { Text("Watermark text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Red" to Color(0xFFD9381E),
                            "Blue" to Color(0xFF1D4ED8),
                            "Slate" to Color(0xFF334155)
                        ).forEach { (label, col) ->
                            FilterChip(
                                selected = colorChoice == col,
                                onClick = { colorChoice = col },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val target = chosen
            Button(
                onClick = {
                    if (target != null && watermarkText.isNotBlank()) {
                        onApply(target, watermarkText.trim(), colorChoice.toArgb())
                    }
                },
                enabled = target != null && watermarkText.isNotBlank()
            ) {
                Text("Apply Watermark")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ConvertToPdfDialog(
    docs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onConvert: (DocumentEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Convert Document to PDF") },
        text = {
            if (docs.isEmpty()) {
                Text("Create a Rich Document, Word (.docx), Markdown, CSV, HTML, or Text file first, then convert it to PDF here.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    docs.take(8).forEach { doc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onConvert(doc) }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(doc.title, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    doc.docFormat.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun parsePageRange(input: String, maxPages: Int): List<Int> {
    if (maxPages <= 0) return emptyList()
    val result = mutableListOf<Int>()
    input.split(",").forEach { token ->
        val trimmed = token.trim()
        if (trimmed.contains("-")) {
            val parts = trimmed.split("-")
            val start = parts.getOrNull(0)?.trim()?.toIntOrNull()
            val end = parts.getOrNull(1)?.trim()?.toIntOrNull()
            if (start != null && end != null && start <= end) {
                for (p in start..end) {
                    if (p in 1..maxPages) result.add(p - 1)
                }
            }
        } else {
            val single = trimmed.toIntOrNull()
            if (single != null && single in 1..maxPages) {
                result.add(single - 1)
            }
        }
    }
    return result.distinct()
}
