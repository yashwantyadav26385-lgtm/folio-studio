package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DocumentEntity
import com.example.data.model.DocumentFormat
import com.example.ui.FolioViewModel
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalTextEditorScreen(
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
    var body by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    var previewMode by remember { mutableStateOf(false) }

    LaunchedEffect(document?.id) {
        val entity = document ?: return@LaunchedEffect
        if (!loaded) {
            title = entity.title
            body = viewModel.repository.loadEditableText(entity)
            loaded = true
        }
    }

    fun persist(showToast: Boolean = false, onDone: () -> Unit = {}) {
        val entity = document ?: return
        scope.launch {
            viewModel.repository.saveEditableText(entity, title, body)
            dirty = false
            if (showToast) viewModel.notify("Saved ${entity.docFormat.displayName}")
            onDone()
        }
    }

    BackHandler {
        if (dirty) persist(false) { onBack() } else onBack()
    }

    val format = document?.docFormat ?: DocumentFormat.TEXT
    val isCodeLike = format == DocumentFormat.HTML || format == DocumentFormat.MARKDOWN
    val wordCount = remember(body) {
        if (body.isBlank()) 0 else body.trim().split(Regex("\\s+")).size
    }
    val lineCount = remember(body) { body.lines().size }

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
                        Text(
                            text = format.displayName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "$wordCount words • $lineCount lines" + if (dirty) " • Unsaved" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dirty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (format == DocumentFormat.MARKDOWN) {
                        IconButton(onClick = { previewMode = !previewMode }) {
                            Icon(
                                imageVector = if (previewMode) Icons.Default.Edit else Icons.Default.Visibility,
                                contentDescription = if (previewMode) "Edit Markdown" else "Preview Markdown"
                            )
                        }
                    }
                    IconButton(
                        onClick = { persist(showToast = true) },
                        modifier = Modifier.testTag("text_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                    IconButton(
                        onClick = {
                            val entity = document ?: return@IconButton
                            persist(false) {
                                viewModel.exportEntityToPdf(entity, onOpenExportedPdf)
                            }
                        },
                        modifier = Modifier.testTag("text_export_pdf_button")
                    ) {
                        Icon(
                            Icons.Default.PictureAsPdf,
                            contentDescription = "Convert to PDF",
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
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val snippets = when (format) {
                        DocumentFormat.MARKDOWN -> listOf(
                            "# H1" to "\n# ",
                            "## H2" to "\n## ",
                            "Bold" to "**bold**",
                            "Bullet" to "\n- ",
                            "Task" to "\n- [ ] ",
                            "Quote" to "\n> ",
                            "Rule" to "\n---\n"
                        )
                        DocumentFormat.HTML -> listOf(
                            "<h1>" to "\n<h1>Heading</h1>",
                            "<p>" to "\n<p>Paragraph</p>",
                            "<ul>" to "\n<ul>\n  <li>Item</li>\n</ul>",
                            "<strong>" to "<strong>text</strong>",
                            "<hr/>" to "\n<hr/>"
                        )
                        else -> listOf(
                            "Bullet" to "\n• ",
                            "Divider" to "\n────────────────\n",
                            "Date" to java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
                                .format(java.util.Date())
                        )
                    }
                    snippets.forEach { (label, insert) ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    body += insert
                                    dirty = true
                                },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    document?.let { doc ->
                        IconButton(onClick = { persist(false) { onRequestSaveToDevice(doc) } }) {
                            Icon(Icons.Default.Download, contentDescription = "Save to device")
                        }
                        IconButton(onClick = { persist(false) { viewModel.shareDocument(context, doc) } }) {
                            Icon(Icons.Default.Share, contentDescription = "Share")
                        }
                        IconButton(onClick = { persist(false) { viewModel.printDocument(context, doc) } }) {
                            Icon(Icons.Default.Print, contentDescription = "Print")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        dirty = true
                    },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_title_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    if (previewMode && format == DocumentFormat.MARKDOWN) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            body.lines().forEach { line ->
                                when {
                                    line.startsWith("# ") -> Text(
                                        line.removePrefix("# "),
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    line.startsWith("## ") -> Text(
                                        line.removePrefix("## "),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    line.startsWith("### ") -> Text(
                                        line.removePrefix("### "),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    line.startsWith("> ") -> Text(
                                        "▎ ${line.removePrefix("> ")}",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    line == "---" -> HorizontalDivider()
                                    line.startsWith("- [x] ") -> Text("☑ ${line.substring(6)}", style = MaterialTheme.typography.bodyLarge)
                                    line.startsWith("- [ ] ") -> Text("☐ ${line.substring(6)}", style = MaterialTheme.typography.bodyLarge)
                                    line.startsWith("- ") -> Text("• ${line.substring(2)}", style = MaterialTheme.typography.bodyLarge)
                                    else -> Text(line, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    } else {
                        BasicTextField(
                            value = body,
                            onValueChange = {
                                body = it
                                dirty = true
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = if (isCodeLike) MonoFontFamily else MaterialTheme.typography.bodyLarge.fontFamily,
                                fontSize = if (isCodeLike) 13.5.sp else 15.sp,
                                lineHeight = 22.sp
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                                .height(460.dp)
                                .testTag("text_body_input"),
                            decorationBox = { inner ->
                                if (body.isEmpty()) {
                                    Text(
                                        text = "Start writing your ${format.displayName.lowercase()}…",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    )
                                }
                                inner()
                            }
                        )
                    }
                }
            }
        }
    }
}
