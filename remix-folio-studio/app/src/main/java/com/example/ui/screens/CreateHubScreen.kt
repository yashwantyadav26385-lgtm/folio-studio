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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DocumentFormat
import com.example.data.model.FolioTemplates
import com.example.data.model.PageSizePreset
import com.example.ui.FolioViewModel
import com.example.ui.theme.formatBadgeColor
import com.example.ui.theme.formatBadgeContainer

private data class FormatCardItem(
    val format: DocumentFormat,
    val title: String,
    val description: String,
    val icon: ImageVector
)

@Composable
fun CreateHubScreen(
    viewModel: FolioViewModel,
    onOpenCreated: (Long, DocumentFormat) -> Unit,
    onPickImagesForPdf: () -> Unit
) {
    var pendingFormat by remember { mutableStateOf<DocumentFormat?>(null) }
    var showBlankPdfDialog by remember { mutableStateOf(false) }

    val formats = remember {
        listOf(
            FormatCardItem(
                DocumentFormat.PDF,
                "Blank / Lined PDF",
                "Multi-page PDF canvas to draw, type & sign",
                Icons.Default.PictureAsPdf
            ),
            FormatCardItem(
                DocumentFormat.RICH_DOC,
                "Rich Document",
                "Headings, lists, images & 1-tap PDF/DOCX export",
                Icons.AutoMirrored.Filled.Article
            ),
            FormatCardItem(
                DocumentFormat.DOCX,
                "Word (.docx)",
                "Standard OpenXML Word file compatible anywhere",
                Icons.Default.Description
            ),
            FormatCardItem(
                DocumentFormat.MARKDOWN,
                "Markdown (.md)",
                "Write formatted notes with live PDF rendering",
                Icons.AutoMirrored.Filled.Notes
            ),
            FormatCardItem(
                DocumentFormat.CSV,
                "Spreadsheet (.csv)",
                "Editable rows & columns + clean PDF tables",
                Icons.Default.GridOn
            ),
            FormatCardItem(
                DocumentFormat.HTML,
                "HTML Page (.html)",
                "Structured web document source editor",
                Icons.Default.Code
            ),
            FormatCardItem(
                DocumentFormat.TEXT,
                "Plain Text (.txt)",
                "Fast distraction-free text & code scratchpad",
                Icons.Default.TextFields
            )
        )
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Create Anything",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Choose any document type or start from a ready-made layout",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Photos to PDF highlight banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_photos_to_pdf_card")
                        .clickable(onClick = onPickImagesForPdf),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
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
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = "Photos to PDF",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Photos & Scans to PDF",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Pick multiple gallery images and combine them into an A4 PDF",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "DOCUMENT FORMATS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 2-column format cards
            items(formats.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { item ->
                        FormatCreationCard(
                            item = item,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (item.format == DocumentFormat.PDF) {
                                    showBlankPdfDialog = true
                                } else {
                                    pendingFormat = item.format
                                }
                            }
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "READY-TO-USE TEMPLATES",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(FolioTemplates.allTemplates, key = { it.id }) { tpl ->
                val accent = formatBadgeColor(tpl.format)
                val accentBg = formatBadgeContainer(tpl.format)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_card_${tpl.id}")
                        .clickable {
                            viewModel.createFromTemplate(tpl.id, onOpenCreated)
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tpl.format.badgeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tpl.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tpl.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Blank PDF Config Dialog
    if (showBlankPdfDialog) {
        var title by remember { mutableStateOf("Untitled PDF") }
        var pageCount by remember { mutableIntStateOf(1) }
        var pageSize by remember { mutableStateOf(PageSizePreset.A4) }
        var linedPaper by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showBlankPdfDialog = false },
            title = { Text("Create New PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("PDF Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Page Size", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PageSizePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = pageSize == preset,
                                onClick = { pageSize = preset },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pages: $pageCount", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { if (pageCount > 1) pageCount-- }) { Text("-1") }
                            TextButton(onClick = { if (pageCount < 20) pageCount++ }) { Text("+1") }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { linedPaper = !linedPaper }
                    ) {
                        Checkbox(checked = linedPaper, onCheckedChange = { linedPaper = it })
                        Text("Add ruled notebook lines", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBlankPdfDialog = false
                        viewModel.createBlankPdf(title, pageSize, pageCount, linedPaper) { id ->
                            onOpenCreated(id, DocumentFormat.PDF)
                        }
                    }
                ) {
                    Text("Create PDF")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlankPdfDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Standard Document Format Dialog
    pendingFormat?.let { fmt ->
        var title by remember(fmt) { mutableStateOf("Untitled ${fmt.displayName}") }
        AlertDialog(
            onDismissRequest = { pendingFormat = null },
            title = { Text("New ${fmt.displayName}") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingFormat = null
                        viewModel.createNewDocument(fmt, title, onOpenCreated)
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFormat = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FormatCreationCard(
    item: FormatCardItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = formatBadgeColor(item.format)
    val accentBg = formatBadgeContainer(item.format)
    Card(
        modifier = modifier
            .testTag("format_card_${item.format.name.lowercase()}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = ".${item.format.extension}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2
            )
        }
    }
}
