package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DocumentEntity
import com.example.engine.CsvEngine
import com.example.ui.FolioViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpreadsheetEditorScreen(
    documentId: Long,
    viewModel: FolioViewModel,
    onBack: () -> Unit,
    onOpenExportedPdf: (Long) -> Unit,
    onRequestSaveToDevice: (DocumentEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val docFlow = remember(documentId) { viewModel.repository.observeDocument(documentId) }
    val document by docFlow.collectAsStateWithLifecycle(initialValue = null)

    var title by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }

    LaunchedEffect(document?.id) {
        val entity = document ?: return@LaunchedEffect
        if (!loaded) {
            title = entity.title
            val raw = viewModel.repository.loadEditableText(entity)
            rows = CsvEngine.parseCsv(raw)
            loaded = true
        }
    }

    fun persist(showToast: Boolean = false, onDone: () -> Unit = {}) {
        val entity = document ?: return
        scope.launch {
            val csv = CsvEngine.serializeCsv(rows)
            viewModel.repository.saveEditableText(entity, title, csv)
            dirty = false
            if (showToast) viewModel.notify("Spreadsheet saved")
            onDone()
        }
    }

    BackHandler {
        if (dirty) persist(false) { onBack() } else onBack()
    }

    val colCount = (rows.maxOfOrNull { it.size } ?: 3).coerceAtLeast(1)

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = { if (dirty) persist(false) { onBack() } else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text("Spreadsheet Editor", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${rows.size} rows × $colCount cols" + if (dirty) " • Unsaved" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dirty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { persist(true) }, modifier = Modifier.testTag("csv_save_button")) {
                        Icon(Icons.Default.Save, contentDescription = "Save CSV")
                    }
                    IconButton(
                        onClick = {
                            val entity = document ?: return@IconButton
                            persist(false) {
                                viewModel.exportEntityToPdf(entity, onOpenExportedPdf)
                            }
                        },
                        modifier = Modifier.testTag("csv_export_pdf_button")
                    ) {
                        Icon(
                            Icons.Default.PictureAsPdf,
                            contentDescription = "Export table to PDF",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            rows = rows + listOf(List(colCount) { "" })
                            dirty = true
                        },
                        modifier = Modifier.testTag("csv_add_row_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Row")
                    }
                    OutlinedButton(
                        onClick = {
                            rows = rows.mapIndexed { idx, r ->
                                r + if (idx == 0) "Col ${colCount + 1}" else ""
                            }
                            dirty = true
                        },
                        modifier = Modifier.testTag("csv_add_col_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Column")
                    }
                    if (colCount > 1) {
                        OutlinedButton(
                            onClick = {
                                rows = rows.map { r -> r.dropLast(1) }
                                dirty = true
                            }
                        ) {
                            Text("- Col")
                        }
                    }
                    document?.let { doc ->
                        IconButton(onClick = { persist(false) { onRequestSaveToDevice(doc) } }) {
                            Icon(Icons.Default.Download, contentDescription = "Save CSV to device")
                        }
                        IconButton(onClick = { persist(false) { viewModel.shareDocument(context, doc) } }) {
                            Icon(Icons.Default.Share, contentDescription = "Share CSV")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    dirty = true
                },
                label = { Text("Sheet Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState())
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp)
                ) {
                    Column {
                        rows.forEachIndexed { rowIdx, row ->
                            val isHeader = rowIdx == 0
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.background(
                                    if (isHeader) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else if (rowIdx % 2 == 0) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(44.dp)
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isHeader) "#" else "$rowIdx",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                for (colIdx in 0 until colCount) {
                                    val cellVal = row.getOrNull(colIdx).orEmpty()
                                    Box(
                                        modifier = Modifier
                                            .width(124.dp)
                                            .height(44.dp)
                                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        BasicTextField(
                                            value = cellVal,
                                            onValueChange = { updated ->
                                                val mutableRows = rows.map { it.toMutableList() }.toMutableList()
                                                while (mutableRows[rowIdx].size < colCount) {
                                                    mutableRows[rowIdx].add("")
                                                }
                                                mutableRows[rowIdx][colIdx] = updated
                                                rows = mutableRows
                                                dirty = true
                                            },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isHeader) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                if (rows.size > 1 && !isHeader) {
                                    IconButton(
                                        onClick = {
                                            rows = rows.toMutableList().apply { removeAt(rowIdx) }
                                            dirty = true
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete row",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
