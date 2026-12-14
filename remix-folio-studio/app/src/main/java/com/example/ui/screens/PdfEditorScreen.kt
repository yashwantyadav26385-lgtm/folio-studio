package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DocumentEntity
import com.example.data.model.NormPoint
import com.example.data.model.PdfAnnotation
import com.example.data.model.PdfEditorTool
import com.example.data.model.ShapeKind
import com.example.engine.PdfEngine
import com.example.ui.FolioViewModel
import com.example.ui.components.PdfPageManagerSheet
import com.example.ui.components.SignaturePadDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfEditorScreen(
    documentId: Long,
    viewModel: FolioViewModel,
    onBack: () -> Unit,
    onRequestSaveToDevice: (DocumentEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val docFlow = remember(documentId) { viewModel.repository.observeDocument(documentId) }
    val document by docFlow.collectAsStateWithLifecycle(initialValue = null)

    var pdfFile by remember { mutableStateOf<File?>(null) }
    var fileVersion by remember { mutableIntStateOf(0) }
    var pageOrder by remember { mutableStateOf<List<Int>>(emptyList()) }
    var currentPos by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(true) }
    var zoomLevel by remember { mutableFloatStateOf(1f) }

    val overlaysByOrigPage = remember { mutableStateMapOf<Int, List<PdfAnnotation>>() }
    val redoByOrigPage = remember { mutableStateMapOf<Int, List<PdfAnnotation>>() }
    val rotationsByOrigPage = remember { mutableStateMapOf<Int, Int>() }
    var hasUnsavedChanges by remember { mutableStateOf(false) }

    // Active tool & style
    var activeTool by remember { mutableStateOf(PdfEditorTool.HAND) }
    var activeShapeKind by remember { mutableStateOf(ShapeKind.RECTANGLE) }
    var activeStampLabel by remember { mutableStateOf("APPROVED") }
    var strokeThickness by remember { mutableFloatStateOf(0.006f) }
    val paletteColors = remember {
        listOf(
            Color(0xFF18181B),
            Color(0xFFD9381E),
            Color(0xFF1D4ED8),
            Color(0xFF047857),
            Color(0xFFF59E0B),
            Color(0xFFEC4899)
        )
    }
    var selectedColor by remember { mutableStateOf(paletteColors[1]) }

    // Transient drawing preview state
    var liveStrokePoints by remember { mutableStateOf<List<NormPoint>>(emptyList()) }
    var liveShapeStart by remember { mutableStateOf<NormPoint?>(null) }
    var liveShapeEnd by remember { mutableStateOf<NormPoint?>(null) }

    // Dialog states
    var pendingTextPoint by remember { mutableStateOf<NormPoint?>(null) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var showPageManager by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showSaveMenu by remember { mutableStateOf(false) }
    var pendingImagePlacementPoint by remember { mutableStateOf<NormPoint?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = viewModel.copyPickedImage(uri)
                val origPage = pageOrder.getOrNull(currentPos) ?: return@launch
                if (path != null) {
                    val pt = pendingImagePlacementPoint ?: NormPoint(0.28f, 0.3f)
                    val list = overlaysByOrigPage[origPage].orEmpty()
                    overlaysByOrigPage[origPage] = list + PdfAnnotation.ImageBox(
                        imagePath = path,
                        xNorm = (pt.x - 0.16f).coerceIn(0.04f, 0.62f),
                        yNorm = (pt.y - 0.10f).coerceIn(0.04f, 0.72f),
                        widthNorm = 0.34f,
                        heightNorm = 0.22f,
                        isSignature = false
                    )
                    redoByOrigPage[origPage] = emptyList()
                    hasUnsavedChanges = true
                    viewModel.notify("Photo placed on page")
                }
            }
        }
        pendingImagePlacementPoint = null
    }

    // Load PDF metadata
    LaunchedEffect(document?.id, fileVersion) {
        val doc = document ?: return@LaunchedEffect
        val file = viewModel.repository.getFile(doc)
        pdfFile = file
        val count = withContext(Dispatchers.IO) { PdfEngine.getPageCount(file) }
        if (pageOrder.isEmpty() || pageOrder.any { it >= count }) {
            pageOrder = (0 until count).toList()
            currentPos = currentPos.coerceIn(0, (count - 1).coerceAtLeast(0))
        }
    }

    val currentOrigPage = pageOrder.getOrNull(currentPos) ?: 0
    val currentRotation = rotationsByOrigPage[currentOrigPage] ?: 0

    // Render active page bitmap
    LaunchedEffect(pdfFile?.absolutePath, currentOrigPage, currentRotation, fileVersion) {
        val file = pdfFile ?: return@LaunchedEffect
        if (pageOrder.isEmpty()) return@LaunchedEffect
        isRendering = true
        val bmp = withContext(Dispatchers.IO) {
            val raw = PdfEngine.renderPageToBitmap(file, currentOrigPage, 1280) ?: return@withContext null
            if (currentRotation != 0) {
                val m = Matrix().apply { postRotate(currentRotation.toFloat()) }
                val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                raw.recycle()
                rotated
            } else {
                raw
            }
        }
        pageBitmap = bmp
        isRendering = false
    }

    val handleBack = {
        if (hasUnsavedChanges) showDiscardDialog = true else onBack()
    }
    BackHandler { handleBack() }

    fun pushAnnotation(origPage: Int, item: PdfAnnotation) {
        overlaysByOrigPage[origPage] = overlaysByOrigPage[origPage].orEmpty() + item
        redoByOrigPage[origPage] = emptyList()
        hasUnsavedChanges = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(onClick = handleBack, modifier = Modifier.testTag("pdf_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column(
                        modifier = Modifier.clickable { showPageManager = true }
                    ) {
                        Text(
                            text = document?.title ?: "PDF Editor",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (pageOrder.isNotEmpty()) {
                                "Page ${currentPos + 1} of ${pageOrder.size}" + if (hasUnsavedChanges) " • Unsaved" else ""
                            } else {
                                "Loading…"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasUnsavedChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    val curOverlays = overlaysByOrigPage[currentOrigPage].orEmpty()
                    val curRedo = redoByOrigPage[currentOrigPage].orEmpty()

                    IconButton(
                        onClick = {
                            if (curOverlays.isNotEmpty()) {
                                val last = curOverlays.last()
                                overlaysByOrigPage[currentOrigPage] = curOverlays.dropLast(1)
                                redoByOrigPage[currentOrigPage] = curRedo + last
                            }
                        },
                        enabled = curOverlays.isNotEmpty(),
                        modifier = Modifier.testTag("pdf_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = {
                            if (curRedo.isNotEmpty()) {
                                val restored = curRedo.last()
                                redoByOrigPage[currentOrigPage] = curRedo.dropLast(1)
                                overlaysByOrigPage[currentOrigPage] = curOverlays + restored
                            }
                        },
                        enabled = curRedo.isNotEmpty(),
                        modifier = Modifier.testTag("pdf_redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                    }
                    IconButton(
                        onClick = { showPageManager = true },
                        modifier = Modifier.testTag("pdf_pages_button")
                    ) {
                        Icon(Icons.Default.GridView, contentDescription = "Manage pages")
                    }

                    Box {
                        IconButton(
                            onClick = { showSaveMenu = true },
                            modifier = Modifier.testTag("pdf_save_menu_button")
                        ) {
                            Icon(
                                imageVector = if (hasUnsavedChanges) Icons.Default.Save else Icons.Default.MoreVert,
                                contentDescription = "Save and export options",
                                tint = if (hasUnsavedChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = showSaveMenu,
                            onDismissRequest = { showSaveMenu = false }
                        ) {
                            val doc = document
                            if (doc != null) {
                                DropdownMenuItem(
                                    text = { Text("Save Changes to PDF") },
                                    leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                                    onClick = {
                                        showSaveMenu = false
                                        viewModel.saveAnnotatedPdf(
                                            entity = doc,
                                            overlaysByPage = overlaysByOrigPage.toMap(),
                                            pageOrder = pageOrder,
                                            rotationsByPage = rotationsByOrigPage.toMap(),
                                            saveAsCopy = false
                                        ) {
                                            overlaysByOrigPage.clear()
                                            redoByOrigPage.clear()
                                            rotationsByOrigPage.clear()
                                            pageOrder = emptyList()
                                            hasUnsavedChanges = false
                                            fileVersion++
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Save as New Copy") },
                                    leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                                    onClick = {
                                        showSaveMenu = false
                                        viewModel.saveAnnotatedPdf(
                                            entity = doc,
                                            overlaysByPage = overlaysByOrigPage.toMap(),
                                            pageOrder = pageOrder,
                                            rotationsByPage = rotationsByOrigPage.toMap(),
                                            saveAsCopy = true
                                        ) {
                                            hasUnsavedChanges = false
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Save to Device Storage") },
                                    leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                    onClick = {
                                        showSaveMenu = false
                                        onRequestSaveToDevice(doc)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share PDF") },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    onClick = {
                                        showSaveMenu = false
                                        viewModel.shareDocument(context, doc)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Print PDF") },
                                    leadingIcon = { Icon(Icons.Default.Print, contentDescription = null) },
                                    onClick = {
                                        showSaveMenu = false
                                        viewModel.printDocument(context, doc)
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 8.dp, bottom = 10.dp)
                ) {
                    // Contextual sub-controls row
                    if (activeTool in setOf(
                            PdfEditorTool.PEN,
                            PdfEditorTool.HIGHLIGHT,
                            PdfEditorTool.SHAPE,
                            PdfEditorTool.STAMP,
                            PdfEditorTool.TEXT
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            paletteColors.forEach { col ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = if (col == selectedColor) 3.dp else 1.dp,
                                            color = if (col == selectedColor) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                Color.LightGray
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColor = col }
                                )
                            }

                            if (activeTool == PdfEditorTool.SHAPE) {
                                Spacer(Modifier.width(6.dp))
                                listOf(
                                    ShapeKind.RECTANGLE,
                                    ShapeKind.CIRCLE,
                                    ShapeKind.LINE,
                                    ShapeKind.ARROW
                                ).forEach { kind ->
                                    FilterChip(
                                        selected = activeShapeKind == kind,
                                        onClick = { activeShapeKind = kind },
                                        label = { Text(kind.label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            if (activeTool == PdfEditorTool.STAMP) {
                                Spacer(Modifier.width(6.dp))
                                listOf("APPROVED", "CONFIDENTIAL", "DRAFT", "SIGNED", "PAID", "URGENT").forEach { stamp ->
                                    FilterChip(
                                        selected = activeStampLabel == stamp,
                                        onClick = { activeStampLabel = stamp },
                                        label = { Text(stamp, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            if (activeTool == PdfEditorTool.PEN || activeTool == PdfEditorTool.HIGHLIGHT) {
                                Spacer(Modifier.width(6.dp))
                                Text("Size", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = strokeThickness,
                                    onValueChange = { strokeThickness = it },
                                    valueRange = 0.003f..0.022f,
                                    modifier = Modifier.width(100.dp)
                                )
                            }
                        }
                    }

                    // Primary tool strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val toolDefs = listOf(
                            Triple(PdfEditorTool.HAND, Icons.Default.PanTool, "View"),
                            Triple(PdfEditorTool.PEN, Icons.Default.Draw, "Draw"),
                            Triple(PdfEditorTool.HIGHLIGHT, Icons.Default.BorderColor, "Highlight"),
                            Triple(PdfEditorTool.TEXT, Icons.Default.TextFields, "Text"),
                            Triple(PdfEditorTool.SIGNATURE, Icons.Default.Brush, "Sign"),
                            Triple(PdfEditorTool.SHAPE, Icons.Default.CropSquare, "Shapes"),
                            Triple(PdfEditorTool.WHITEOUT, Icons.Default.AutoFixHigh, "Whiteout"),
                            Triple(PdfEditorTool.STAMP, Icons.Default.Approval, "Stamp"),
                            Triple(PdfEditorTool.IMAGE, Icons.Default.AddPhotoAlternate, "Photo")
                        )
                        toolDefs.forEach { (tool, icon, label) ->
                            val selected = activeTool == tool
                            ToolButton(
                                icon = icon,
                                label = label,
                                selected = selected,
                                modifier = Modifier.testTag("pdf_tool_${tool.name.lowercase()}"),
                                onClick = {
                                    activeTool = tool
                                    if (tool == PdfEditorTool.SIGNATURE) {
                                        showSignaturePad = true
                                    } else if (tool == PdfEditorTool.IMAGE) {
                                        imagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                }
                            )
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
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
        ) {
            // Helper instruction strip + page switcher + zoom
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (currentPos > 0) currentPos-- },
                        enabled = currentPos > 0,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous page")
                    }
                    Text(
                        text = "${currentPos + 1} / ${pageOrder.size.coerceAtLeast(1)}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    IconButton(
                        onClick = { if (currentPos < pageOrder.lastIndex) currentPos++ },
                        enabled = currentPos < pageOrder.lastIndex,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next page")
                    }
                }

                Text(
                    text = when (activeTool) {
                        PdfEditorTool.HAND -> "Viewing mode"
                        PdfEditorTool.PEN -> "Drag to draw ink"
                        PdfEditorTool.HIGHLIGHT -> "Drag to highlight"
                        PdfEditorTool.TEXT -> "Tap page to type"
                        PdfEditorTool.SIGNATURE -> "Sign & place"
                        PdfEditorTool.SHAPE -> "Drag ${activeShapeKind.label}"
                        PdfEditorTool.WHITEOUT -> "Drag whiteout box"
                        PdfEditorTool.STAMP -> "Tap to stamp"
                        PdfEditorTool.IMAGE -> "Tap to add photo"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { zoomLevel = (zoomLevel - 0.25f).coerceAtLeast(0.75f) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${(zoomLevel * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall
                    )
                    IconButton(
                        onClick = { zoomLevel = (zoomLevel + 0.25f).coerceAtMost(2.25f) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Main PDF Page Viewport
            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .let { base ->
                        if (activeTool == PdfEditorTool.HAND) {
                            base.verticalScroll(vScroll).horizontalScroll(hScroll)
                        } else {
                            base
                        }
                    }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = pageBitmap
                if (isRendering || bmp == null) {
                    CircularProgressIndicator()
                } else {
                    val aspect = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.45f, 2.2f)
                    val baseWidth = (340f * zoomLevel).dp
                    val pageAnnotations = overlaysByOrigPage[currentOrigPage].orEmpty()

                    Box(
                        modifier = Modifier
                            .width(baseWidth)
                            .aspectRatio(aspect)
                            .shadow(8.dp, RoundedCornerShape(4.dp))
                            .background(Color.White)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Page ${currentPos + 1}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds
                        )

                        // Interactive Annotation Overlay Canvas
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("pdf_annotation_canvas")
                                .pointerInput(activeTool, selectedColor, strokeThickness, activeShapeKind, activeStampLabel, currentOrigPage) {
                                    if (activeTool == PdfEditorTool.TEXT ||
                                        activeTool == PdfEditorTool.STAMP ||
                                        activeTool == PdfEditorTool.IMAGE
                                    ) {
                                        detectTapGestures { tapOffset ->
                                            val nx = (tapOffset.x / size.width).coerceIn(0.02f, 0.96f)
                                            val ny = (tapOffset.y / size.height).coerceIn(0.02f, 0.96f)
                                            when (activeTool) {
                                                PdfEditorTool.TEXT -> {
                                                    pendingTextPoint = NormPoint(nx, ny)
                                                }
                                                PdfEditorTool.STAMP -> {
                                                    pushAnnotation(
                                                        currentOrigPage,
                                                        PdfAnnotation.StampMark(
                                                            label = activeStampLabel,
                                                            xNorm = nx,
                                                            yNorm = ny,
                                                            colorArgb = selectedColor.toArgb()
                                                        )
                                                    )
                                                }
                                                PdfEditorTool.IMAGE -> {
                                                    pendingImagePlacementPoint = NormPoint(nx, ny)
                                                    imagePickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                                else -> Unit
                                            }
                                        }
                                    } else if (activeTool in setOf(
                                            PdfEditorTool.PEN,
                                            PdfEditorTool.HIGHLIGHT,
                                            PdfEditorTool.SHAPE,
                                            PdfEditorTool.WHITEOUT
                                        )
                                    ) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                val p = NormPoint(
                                                    (start.x / size.width).coerceIn(0f, 1f),
                                                    (start.y / size.height).coerceIn(0f, 1f)
                                                )
                                                if (activeTool == PdfEditorTool.PEN || activeTool == PdfEditorTool.HIGHLIGHT) {
                                                    liveStrokePoints = listOf(p)
                                                } else {
                                                    liveShapeStart = p
                                                    liveShapeEnd = p
                                                }
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val p = NormPoint(
                                                    (change.position.x / size.width).coerceIn(0f, 1f),
                                                    (change.position.y / size.height).coerceIn(0f, 1f)
                                                )
                                                if (activeTool == PdfEditorTool.PEN || activeTool == PdfEditorTool.HIGHLIGHT) {
                                                    liveStrokePoints = liveStrokePoints + p
                                                } else {
                                                    liveShapeEnd = p
                                                }
                                            },
                                            onDragEnd = {
                                                if (activeTool == PdfEditorTool.PEN || activeTool == PdfEditorTool.HIGHLIGHT) {
                                                    if (liveStrokePoints.size > 1) {
                                                        pushAnnotation(
                                                            currentOrigPage,
                                                            PdfAnnotation.InkStroke(
                                                                points = liveStrokePoints,
                                                                colorArgb = selectedColor.toArgb(),
                                                                strokeWidthNorm = if (activeTool == PdfEditorTool.HIGHLIGHT) {
                                                                    (strokeThickness * 3.4f).coerceAtLeast(0.022f)
                                                                } else {
                                                                    strokeThickness
                                                                },
                                                                isHighlighter = activeTool == PdfEditorTool.HIGHLIGHT
                                                            )
                                                        )
                                                    }
                                                    liveStrokePoints = emptyList()
                                                } else {
                                                    val s = liveShapeStart
                                                    val e = liveShapeEnd
                                                    if (s != null && e != null) {
                                                        val isWhiteout = activeTool == PdfEditorTool.WHITEOUT
                                                        pushAnnotation(
                                                            currentOrigPage,
                                                            PdfAnnotation.ShapeBox(
                                                                kind = if (isWhiteout) ShapeKind.WHITEOUT else activeShapeKind,
                                                                startX = s.x,
                                                                startY = s.y,
                                                                endX = e.x,
                                                                endY = e.y,
                                                                colorArgb = if (isWhiteout) Color.White.toArgb() else selectedColor.toArgb(),
                                                                strokeWidthNorm = strokeThickness,
                                                                filled = isWhiteout
                                                            )
                                                        )
                                                    }
                                                    liveShapeStart = null
                                                    liveShapeEnd = null
                                                }
                                            },
                                            onDragCancel = {
                                                liveStrokePoints = emptyList()
                                                liveShapeStart = null
                                                liveShapeEnd = null
                                            }
                                        )
                                    }
                                }
                        ) {
                            val combined = buildList {
                                addAll(pageAnnotations)
                                if (liveStrokePoints.size > 1) {
                                    add(
                                        PdfAnnotation.InkStroke(
                                            points = liveStrokePoints,
                                            colorArgb = selectedColor.toArgb(),
                                            strokeWidthNorm = if (activeTool == PdfEditorTool.HIGHLIGHT) {
                                                (strokeThickness * 3.4f).coerceAtLeast(0.022f)
                                            } else {
                                                strokeThickness
                                            },
                                            isHighlighter = activeTool == PdfEditorTool.HIGHLIGHT
                                        )
                                    )
                                }
                                val s = liveShapeStart
                                val e = liveShapeEnd
                                if (s != null && e != null) {
                                    val isWhiteout = activeTool == PdfEditorTool.WHITEOUT
                                    add(
                                        PdfAnnotation.ShapeBox(
                                            kind = if (isWhiteout) ShapeKind.WHITEOUT else activeShapeKind,
                                            startX = s.x,
                                            startY = s.y,
                                            endX = e.x,
                                            endY = e.y,
                                            colorArgb = if (isWhiteout) Color.White.toArgb() else selectedColor.toArgb(),
                                            strokeWidthNorm = strokeThickness,
                                            filled = isWhiteout
                                        )
                                    )
                                }
                            }
                            PdfEngine.drawAnnotationsOnCanvas(
                                canvas = drawContext.canvas.nativeCanvas,
                                pageW = size.width,
                                pageH = size.height,
                                annotations = combined
                            )
                        }
                    }
                }
            }
        }
    }

    // Add Text Box Dialog
    pendingTextPoint?.let { point ->
        var text by remember { mutableStateOf("") }
        var fontSize by remember { mutableFloatStateOf(16f) }
        var isBold by remember { mutableStateOf(false) }
        var hasBg by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { pendingTextPoint = null },
            title = { Text("Add Text to PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Text content") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Size: ${fontSize.toInt()} pt", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        valueRange = 10f..36f
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isBold, onCheckedChange = { isBold = it })
                        Text("Bold")
                        Spacer(Modifier.width(12.dp))
                        Checkbox(checked = hasBg, onCheckedChange = { hasBg = it })
                        Text("White background")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (text.isNotBlank()) {
                            pushAnnotation(
                                currentOrigPage,
                                PdfAnnotation.TextBox(
                                    xNorm = point.x,
                                    yNorm = point.y,
                                    text = text,
                                    fontSizePt = fontSize,
                                    colorArgb = selectedColor.toArgb(),
                                    isBold = isBold,
                                    hasBackground = hasBg,
                                    backgroundArgb = Color.White.toArgb()
                                )
                            )
                        }
                        pendingTextPoint = null
                    },
                    enabled = text.isNotBlank()
                ) {
                    Text("Place Text")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTextPoint = null }) { Text("Cancel") }
            }
        )
    }

    // Handwritten Signature Pad
    if (showSignaturePad) {
        SignaturePadDialog(
            onDismiss = {
                showSignaturePad = false
                activeTool = PdfEditorTool.HAND
            },
            onConfirmBitmap = { bmp ->
                showSignaturePad = false
                scope.launch {
                    val path = viewModel.saveSignatureBitmap(bmp)
                    bmp.recycle()
                    pushAnnotation(
                        currentOrigPage,
                        PdfAnnotation.ImageBox(
                            imagePath = path,
                            xNorm = 0.54f,
                            yNorm = 0.78f,
                            widthNorm = 0.36f,
                            heightNorm = 0.13f,
                            isSignature = true
                        )
                    )
                    activeTool = PdfEditorTool.HAND
                    viewModel.notify("Signature stamped on page ${currentPos + 1}")
                }
            }
        )
    }

    // Visual Page Manager Sheet
    val fileForSheet = pdfFile
    if (showPageManager && fileForSheet != null) {
        PdfPageManagerSheet(
            pdfFile = fileForSheet,
            pageOrder = pageOrder,
            rotationsByOrigPage = rotationsByOrigPage,
            activePosition = currentPos,
            onSelectPage = { currentPos = it },
            onRotatePage = { orig ->
                rotationsByOrigPage[orig] = ((rotationsByOrigPage[orig] ?: 0) + 90) % 360
                hasUnsavedChanges = true
            },
            onMovePage = { from, to ->
                if (from in pageOrder.indices && to in pageOrder.indices) {
                    val mutable = pageOrder.toMutableList()
                    val item = mutable.removeAt(from)
                    mutable.add(to, item)
                    pageOrder = mutable
                    currentPos = to
                    hasUnsavedChanges = true
                }
            },
            onDeletePage = { pos ->
                if (pageOrder.size > 1 && pos in pageOrder.indices) {
                    pageOrder = pageOrder.toMutableList().apply { removeAt(pos) }
                    currentPos = currentPos.coerceIn(0, pageOrder.lastIndex)
                    hasUnsavedChanges = true
                }
            },
            onAddBlankPage = {
                val doc = document ?: return@PdfPageManagerSheet
                scope.launch {
                    val total = viewModel.repository.appendBlankPageToPdf(doc)
                    pageOrder = pageOrder + (total - 1)
                    currentPos = pageOrder.lastIndex
                    fileVersion++
                    viewModel.notify("Added blank page")
                }
            },
            onDismiss = { showPageManager = false }
        )
    }

    // Unsaved changes prompt
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Save PDF edits before leaving?") },
            text = { Text("You have unsaved annotations or page changes on this PDF.") },
            confirmButton = {
                Button(
                    onClick = {
                        val doc = document
                        showDiscardDialog = false
                        if (doc != null) {
                            viewModel.saveAnnotatedPdf(
                                entity = doc,
                                overlaysByPage = overlaysByOrigPage.toMap(),
                                pageOrder = pageOrder,
                                rotationsByPage = rotationsByOrigPage.toMap(),
                                saveAsCopy = false
                            ) { onBack() }
                        } else {
                            onBack()
                        }
                    }
                ) {
                    Text("Save & Exit")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text("Discard")
                }
            }
        )
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
