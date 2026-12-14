package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.DocBlock
import com.example.data.model.DocBlockType
import com.example.data.model.DocumentFormat
import com.example.data.model.PageSizePreset
import com.example.data.model.RichDocumentContent
import com.example.ui.FolioViewModel
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RichDocumentEditorScreen(
    documentId: Long,
    viewModel: FolioViewModel,
    onBack: () -> Unit,
    onOpenExported: (Long, DocumentFormat) -> Unit
) {
    val scope = rememberCoroutineScope()
    val docFlow = remember(documentId) { viewModel.repository.observeDocument(documentId) }
    val document by docFlow.collectAsStateWithLifecycle(initialValue = null)

    var content by remember { mutableStateOf(RichDocumentContent()) }
    var loaded by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val accents = remember {
        listOf("#D9381E", "#1D4ED8", "#047857", "#B45309", "#18181B")
    }

    LaunchedEffect(document?.id) {
        val entity = document ?: return@LaunchedEffect
        if (!loaded) {
            content = viewModel.repository.loadRichDocument(entity)
            loaded = true
        }
    }

    fun persist(showToast: Boolean = false, onDone: () -> Unit = {}) {
        val entity = document ?: return
        scope.launch {
            viewModel.repository.saveRichDocument(entity, content)
            dirty = false
            if (showToast) viewModel.notify("Document saved")
            onDone()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = viewModel.copyPickedImage(uri)
                if (path != null) {
                    content = content.copy(
                        blocks = content.blocks + DocBlock(
                            type = DocBlockType.IMAGE,
                            text = "",
                            imagePath = path
                        )
                    )
                    dirty = true
                }
            }
        }
    }

    BackHandler {
        if (dirty) persist(showToast = false) { onBack() } else onBack()
    }

    val accentColor = remember(content.accentHex) {
        runCatching { Color(android.graphics.Color.parseColor(content.accentHex)) }
            .getOrDefault(Color(0xFFD9381E))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = {
                        if (dirty) persist(false) { onBack() } else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Rich Document",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (dirty) "Editing • Unsaved" else "Saved • ${content.pageSize.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dirty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { persist(showToast = true) },
                        modifier = Modifier.testTag("rich_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save document")
                    }
                    IconButton(
                        onClick = {
                            val entity = document ?: return@IconButton
                            persist(false) {
                                scope.launch {
                                    val pdfId = viewModel.repository.exportEntityToPdf(entity, content.pageSize)
                                    viewModel.notify("PDF created")
                                    onOpenExported(pdfId, DocumentFormat.PDF)
                                }
                            }
                        },
                        modifier = Modifier.testTag("rich_export_pdf_button")
                    ) {
                        Icon(
                            Icons.Default.PictureAsPdf,
                            contentDescription = "Export as PDF",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More export options")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export as Word (.docx)") },
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    val entity = document ?: return@DropdownMenuItem
                                    persist(false) {
                                        scope.launch {
                                            val docxId = viewModel.repository.exportRichDocToDocx(entity, content)
                                            viewModel.notify("Exported Word .docx")
                                            onOpenExported(docxId, DocumentFormat.DOCX)
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export as Markdown (.md)") },
                                leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    val entity = document ?: return@DropdownMenuItem
                                    persist(false) {
                                        scope.launch {
                                            val mdId = viewModel.repository.exportRichDocToMarkdown(entity, content)
                                            viewModel.notify("Exported Markdown .md")
                                            onOpenExported(mdId, DocumentFormat.MARKDOWN)
                                        }
                                    }
                                }
                            )
                        }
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
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    fun addBlock(type: DocBlockType) {
                        content = content.copy(blocks = content.blocks + DocBlock(type = type))
                        dirty = true
                    }

                    BlockInsertChip("H1", Icons.Default.Title) { addBlock(DocBlockType.HEADING_1) }
                    BlockInsertChip("H2", Icons.Default.Title) { addBlock(DocBlockType.HEADING_2) }
                    BlockInsertChip("Text", Icons.Default.Description) { addBlock(DocBlockType.PARAGRAPH) }
                    BlockInsertChip("Bullet", Icons.AutoMirrored.Filled.FormatListBulleted) { addBlock(DocBlockType.BULLET) }
                    BlockInsertChip("1. List", Icons.Default.FormatListNumbered) { addBlock(DocBlockType.NUMBERED) }
                    BlockInsertChip("Check", Icons.Default.CheckBox) { addBlock(DocBlockType.CHECKLIST) }
                    BlockInsertChip("Quote", Icons.Default.FormatQuote) { addBlock(DocBlockType.QUOTE) }
                    BlockInsertChip("Rule", Icons.Default.HorizontalRule) { addBlock(DocBlockType.DIVIDER) }
                    BlockInsertChip("Photo", Icons.Default.AddPhotoAlternate) {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Paper settings bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            accents.forEach { hex ->
                                val col = Color(android.graphics.Color.parseColor(hex))
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = if (content.accentHex == hex) 2.5.dp else 1.dp,
                                            color = if (content.accentHex == hex) MaterialTheme.colorScheme.onBackground else Color.LightGray,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            content = content.copy(accentHex = hex)
                                            dirty = true
                                        }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PageSizePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = content.pageSize == preset,
                                    onClick = {
                                        content = content.copy(pageSize = preset)
                                        dirty = true
                                    },
                                    label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                // Editorial Header Sheet Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(accentColor)
                            )
                            Spacer(Modifier.height(12.dp))
                            BasicTextField(
                                value = content.title,
                                onValueChange = {
                                    content = content.copy(title = it)
                                    dirty = true
                                },
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rich_title_input"),
                                decorationBox = { inner ->
                                    if (content.title.isEmpty()) {
                                        Text(
                                            "Document Title",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                    inner()
                                }
                            )
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = content.subtitle,
                                onValueChange = {
                                    content = content.copy(subtitle = it)
                                    dirty = true
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontStyle = FontStyle.Italic
                                ),
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (content.subtitle.isEmpty()) {
                                        Text(
                                            "Optional subtitle, author, or date…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                    }
                }

                // Content Blocks
                itemsIndexed(content.blocks, key = { _, b -> b.id }) { index, block ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = block.type.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val list = content.blocks.toMutableList()
                                                val item = list.removeAt(index)
                                                list.add(index - 1, item)
                                                content = content.copy(blocks = list)
                                                dirty = true
                                            }
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (index < content.blocks.lastIndex) {
                                                val list = content.blocks.toMutableList()
                                                val item = list.removeAt(index)
                                                list.add(index + 1, item)
                                                content = content.copy(blocks = list)
                                                dirty = true
                                            }
                                        },
                                        enabled = index < content.blocks.lastIndex,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                    }
                                    if (content.blocks.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val list = content.blocks.toMutableList().apply { removeAt(index) }
                                                content = content.copy(blocks = list)
                                                dirty = true
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete block",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            when (block.type) {
                                DocBlockType.DIVIDER -> {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                DocBlockType.IMAGE -> {
                                    val file = block.imagePath?.let { File(it) }
                                    if (file != null && file.exists()) {
                                        AsyncImage(
                                            model = file,
                                            contentDescription = block.text.ifBlank { "Embedded photo" },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(180.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    BlockTextField(
                                        value = block.text,
                                        placeholder = "Optional image caption…",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        accentColor = accentColor,
                                        onValueChange = { updated ->
                                            val list = content.blocks.toMutableList()
                                            list[index] = block.copy(text = updated)
                                            content = content.copy(blocks = list)
                                            dirty = true
                                        }
                                    )
                                }
                                DocBlockType.CHECKLIST -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = block.checked,
                                            onCheckedChange = { checked ->
                                                val list = content.blocks.toMutableList()
                                                list[index] = block.copy(checked = checked)
                                                content = content.copy(blocks = list)
                                                dirty = true
                                            }
                                        )
                                        BlockTextField(
                                            value = block.text,
                                            placeholder = "Checklist item…",
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            accentColor = accentColor,
                                            onValueChange = { updated ->
                                                val list = content.blocks.toMutableList()
                                                list[index] = block.copy(text = updated)
                                                content = content.copy(blocks = list)
                                                dirty = true
                                            }
                                        )
                                    }
                                }
                                DocBlockType.QUOTE -> {
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(40.dp)
                                                .background(accentColor, RoundedCornerShape(2.dp))
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        BlockTextField(
                                            value = block.text,
                                            placeholder = "Enter callout or quote…",
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontStyle = FontStyle.Italic,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            accentColor = accentColor,
                                            onValueChange = { updated ->
                                                val list = content.blocks.toMutableList()
                                                list[index] = block.copy(text = updated)
                                                content = content.copy(blocks = list)
                                                dirty = true
                                            }
                                        )
                                    }
                                }
                                else -> {
                                    val textStyle = when (block.type) {
                                        DocBlockType.HEADING_1 -> MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        DocBlockType.HEADING_2 -> MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor
                                        )
                                        else -> MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 22.sp
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.Top) {
                                        if (block.type == DocBlockType.BULLET) {
                                            Text(
                                                text = "•  ",
                                                color = accentColor,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        } else if (block.type == DocBlockType.NUMBERED) {
                                            Text(
                                                text = "${index + 1}. ",
                                                color = accentColor,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                        BlockTextField(
                                            value = block.text,
                                            placeholder = "Write ${block.type.label.lowercase()}…",
                                            style = textStyle,
                                            accentColor = accentColor,
                                            onValueChange = { updated ->
                                                val list = content.blocks.toMutableList()
                                                list[index] = block.copy(text = updated)
                                                content = content.copy(blocks = list)
                                                dirty = true
                                            }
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

@Composable
private fun BlockTextField(
    value: String,
    placeholder: String,
    style: TextStyle,
    accentColor: Color,
    onValueChange: (String) -> Unit
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = style,
        cursorBrush = SolidColor(accentColor),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = style.copy(color = style.color.copy(alpha = 0.4f))
                )
            }
            inner()
        }
    )
}

@Composable
private fun BlockInsertChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
