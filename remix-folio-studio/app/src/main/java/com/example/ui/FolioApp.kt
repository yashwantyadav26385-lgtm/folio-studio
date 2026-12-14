package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.DocumentEntity
import com.example.data.model.DocumentFormat
import com.example.data.model.PageSizePreset
import com.example.ui.screens.CreateHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PdfEditorScreen
import com.example.ui.screens.PdfToolsScreen
import com.example.ui.screens.RichDocumentEditorScreen
import com.example.ui.screens.SpreadsheetEditorScreen
import com.example.ui.screens.UniversalTextEditorScreen

private object FolioRoutes {
    const val HOME = "home"
    const val CREATE = "create"
    const val TOOLS = "tools"
    const val PDF_EDITOR = "pdf_editor/{docId}"
    const val RICH_EDITOR = "rich_editor/{docId}"
    const val TEXT_EDITOR = "text_editor/{docId}"
    const val SHEET_EDITOR = "sheet_editor/{docId}"

    fun pdfEditor(id: Long) = "pdf_editor/$id"
    fun richEditor(id: Long) = "rich_editor/$id"
    fun textEditor(id: Long) = "text_editor/$id"
    fun sheetEditor(id: Long) = "sheet_editor/$id"
}

private data class TopTab(
    val route: String,
    val labelRes: Int,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector
)

@Composable
fun FolioApp(viewModel: FolioViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: FolioRoutes.HOME
    val snackbarHostState = remember { SnackbarHostState() }
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var pendingExportEntity by remember { mutableStateOf<DocumentEntity?>(null) }

    fun navigateToEditor(id: Long, format: DocumentFormat) {
        val route = when (format) {
            DocumentFormat.PDF -> FolioRoutes.pdfEditor(id)
            DocumentFormat.RICH_DOC -> FolioRoutes.richEditor(id)
            DocumentFormat.CSV -> FolioRoutes.sheetEditor(id)
            DocumentFormat.DOCX,
            DocumentFormat.MARKDOWN,
            DocumentFormat.HTML,
            DocumentFormat.TEXT -> FolioRoutes.textEditor(id)
        }
        navController.navigate(route)
    }

    // Zero-permission SAF OpenDocument launcher
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFromUri(uri) { id, fmt ->
                navigateToEditor(id, fmt)
            }
        }
    }

    // Zero-permission SAF CreateDocument launcher for exporting to device storage
    val saveToDeviceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val entity = pendingExportEntity
        if (uri != null && entity != null) {
            viewModel.exportToSafUri(entity, uri)
        }
        pendingExportEntity = null
    }

    // Zero-permission Android Photo Picker for Photos-to-PDF
    val photosToPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.createPdfFromImages(
                title = "Photo PDF (${uris.size} pg)",
                uris = uris,
                pageSize = PageSizePreset.A4
            ) { newId ->
                navigateToEditor(newId, DocumentFormat.PDF)
            }
        }
    }

    val launchImport = {
        openDocumentLauncher.launch(
            arrayOf(
                "application/pdf",
                "text/*",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/json"
            )
        )
    }

    val launchPhotosToPdf = {
        photosToPdfLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val requestSaveToDevice: (DocumentEntity) -> Unit = { entity ->
        pendingExportEntity = entity
        val cleanName = entity.title.replace(Regex("[^a-zA-Z0-9._\\- ]"), "_").ifBlank { "document" }
        saveToDeviceLauncher.launch("$cleanName.${entity.docFormat.extension}")
    }

    LaunchedEffect(Unit) {
        viewModel.statusMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val tabs = remember {
        listOf(
            TopTab(FolioRoutes.HOME, R.string.nav_documents, Icons.Filled.Folder, Icons.Outlined.Folder),
            TopTab(FolioRoutes.CREATE, R.string.nav_create, Icons.Filled.CreateNewFolder, Icons.Outlined.CreateNewFolder),
            TopTab(FolioRoutes.TOOLS, R.string.nav_tools, Icons.Filled.Build, Icons.Outlined.Build)
        )
    }
    val showTopLevelChrome = currentRoute in setOf(FolioRoutes.HOME, FolioRoutes.CREATE, FolioRoutes.TOOLS)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && showTopLevelChrome) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(FolioRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                Scaffold(
                    contentWindowInsets = if (showTopLevelChrome) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        if (currentRoute == FolioRoutes.HOME) {
                            FloatingActionButton(
                                onClick = {
                                    navController.navigate(FolioRoutes.CREATE) {
                                        popUpTo(FolioRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_new_document")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Create new document")
                            }
                        }
                    },
                    bottomBar = {
                        if (!useNavRail && showTopLevelChrome) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (!selected) {
                                                navController.navigate(tab.route) {
                                                    popUpTo(FolioRoutes.HOME) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = FolioRoutes.HOME
                        ) {
                            composable(FolioRoutes.HOME) {
                                HomeScreen(
                                    viewModel = viewModel,
                                    onOpenDocument = { doc -> navigateToEditor(doc.id, doc.docFormat) },
                                    onNavigateToCreate = {
                                        navController.navigate(FolioRoutes.CREATE) {
                                            popUpTo(FolioRoutes.HOME) { saveState = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onImportFileClick = launchImport,
                                    onQuickImagesToPdf = launchPhotosToPdf,
                                    onRequestSaveToDevice = requestSaveToDevice
                                )
                            }

                            composable(FolioRoutes.CREATE) {
                                CreateHubScreen(
                                    viewModel = viewModel,
                                    onOpenCreated = { id, fmt -> navigateToEditor(id, fmt) },
                                    onPickImagesForPdf = launchPhotosToPdf
                                )
                            }

                            composable(FolioRoutes.TOOLS) {
                                PdfToolsScreen(
                                    viewModel = viewModel,
                                    onOpenPdf = { id -> navigateToEditor(id, DocumentFormat.PDF) },
                                    onPickImagesForPdf = launchPhotosToPdf,
                                    onImportFile = launchImport
                                )
                            }

                            composable(
                                route = FolioRoutes.PDF_EDITOR,
                                arguments = listOf(navArgument("docId") { type = NavType.LongType })
                            ) { entry ->
                                val id = entry.arguments?.getLong("docId") ?: 0L
                                PdfEditorScreen(
                                    documentId = id,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onRequestSaveToDevice = requestSaveToDevice
                                )
                            }

                            composable(
                                route = FolioRoutes.RICH_EDITOR,
                                arguments = listOf(navArgument("docId") { type = NavType.LongType })
                            ) { entry ->
                                val id = entry.arguments?.getLong("docId") ?: 0L
                                RichDocumentEditorScreen(
                                    documentId = id,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenExported = { newId, fmt -> navigateToEditor(newId, fmt) }
                                )
                            }

                            composable(
                                route = FolioRoutes.TEXT_EDITOR,
                                arguments = listOf(navArgument("docId") { type = NavType.LongType })
                            ) { entry ->
                                val id = entry.arguments?.getLong("docId") ?: 0L
                                UniversalTextEditorScreen(
                                    documentId = id,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenExportedPdf = { pdfId -> navigateToEditor(pdfId, DocumentFormat.PDF) },
                                    onRequestSaveToDevice = requestSaveToDevice
                                )
                            }

                            composable(
                                route = FolioRoutes.SHEET_EDITOR,
                                arguments = listOf(navArgument("docId") { type = NavType.LongType })
                            ) { entry ->
                                val id = entry.arguments?.getLong("docId") ?: 0L
                                SpreadsheetEditorScreen(
                                    documentId = id,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenExportedPdf = { pdfId -> navigateToEditor(pdfId, DocumentFormat.PDF) },
                                    onRequestSaveToDevice = requestSaveToDevice
                                )
                            }
                        }
                    }
                }

                if (isBusy) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp
                        ) {
                            Box(modifier = Modifier.padding(24.dp)) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }
        }
    }
}
