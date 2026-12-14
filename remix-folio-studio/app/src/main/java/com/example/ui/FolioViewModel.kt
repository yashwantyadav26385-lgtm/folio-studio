package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.FolioDatabase
import com.example.data.model.DocumentEntity
import com.example.data.model.DocumentFormat
import com.example.data.model.FolioTemplates
import com.example.data.model.PageSizePreset
import com.example.data.model.PdfAnnotation
import com.example.data.model.RichDocumentContent
import com.example.data.repository.DocumentRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DocumentFilter(val label: String) {
    ALL("All"),
    PDF("PDF"),
    DOCS("Docs"),
    SHEETS("Sheets"),
    STARRED("Starred")
}

enum class DocumentSort(val label: String) {
    RECENT("Recent"),
    NAME("Name"),
    SIZE("Size")
}

class FolioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = FolioDatabase.getInstance(application)
    val repository = DocumentRepository(application, database.documentDao())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(DocumentFilter.ALL)
    val selectedFilter: StateFlow<DocumentFilter> = _selectedFilter.asStateFlow()

    private val _selectedSort = MutableStateFlow(DocumentSort.RECENT)
    val selectedSort: StateFlow<DocumentSort> = _selectedSort.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val statusMessages: SharedFlow<String> = _statusMessages.asSharedFlow()

    val allDocuments: StateFlow<List<DocumentEntity>> = repository.allDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val filteredDocuments: StateFlow<List<DocumentEntity>> = combine(
        repository.allDocuments,
        _searchQuery,
        _selectedFilter,
        _selectedSort
    ) { docs, query, filter, sort ->
        val trimmed = query.trim()
        val filtered = docs.filter { doc ->
            val matchesFilter = when (filter) {
                DocumentFilter.ALL -> true
                DocumentFilter.PDF -> doc.docFormat == DocumentFormat.PDF
                DocumentFilter.DOCS -> doc.docFormat in setOf(
                    DocumentFormat.RICH_DOC,
                    DocumentFormat.DOCX,
                    DocumentFormat.MARKDOWN,
                    DocumentFormat.TEXT,
                    DocumentFormat.HTML
                )
                DocumentFilter.SHEETS -> doc.docFormat == DocumentFormat.CSV
                DocumentFilter.STARRED -> doc.isStarred
            }
            val matchesQuery = trimmed.isEmpty() ||
                doc.title.contains(trimmed, ignoreCase = true) ||
                doc.previewText.contains(trimmed, ignoreCase = true) ||
                doc.docFormat.badgeLabel.contains(trimmed, ignoreCase = true)
            matchesFilter && matchesQuery
        }
        when (sort) {
            DocumentSort.RECENT -> filtered.sortedByDescending { it.updatedAt }
            DocumentSort.NAME -> filtered.sortedBy { it.title.lowercase() }
            DocumentSort.SIZE -> filtered.sortedByDescending { it.fileSizeBytes }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setFilter(filter: DocumentFilter) {
        _selectedFilter.value = filter
    }

    fun setSort(sort: DocumentSort) {
        _selectedSort.value = sort
    }

    fun notify(message: String) {
        _statusMessages.tryEmit(message)
    }

    fun createBlankPdf(
        title: String,
        pageSize: PageSizePreset,
        pageCount: Int,
        lined: Boolean,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.createBlankPdf(
                    title = title.ifBlank { if (lined) "Lined Notebook" else "Untitled PDF" },
                    pageSize = pageSize,
                    pageCount = pageCount,
                    linedPaper = lined
                )
                onCreated(id)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createNewDocument(
        format: DocumentFormat,
        title: String,
        onCreated: (Long, DocumentFormat) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val safeTitle = title.ifBlank { "Untitled ${format.displayName}" }
                val id = when (format) {
                    DocumentFormat.PDF -> repository.createBlankPdf(safeTitle)
                    DocumentFormat.RICH_DOC -> repository.createRichDocument(
                        RichDocumentContent(title = safeTitle)
                    )
                    DocumentFormat.CSV -> repository.createTextBasedDocument(
                        title = safeTitle,
                        format = DocumentFormat.CSV,
                        initialText = "Item,Category,Notes,Value\n,,,\n,,,"
                    )
                    DocumentFormat.MARKDOWN -> repository.createTextBasedDocument(
                        title = safeTitle,
                        format = DocumentFormat.MARKDOWN,
                        initialText = "# $safeTitle\n\nStart writing in Markdown…"
                    )
                    DocumentFormat.HTML -> repository.createTextBasedDocument(
                        title = safeTitle,
                        format = DocumentFormat.HTML,
                        initialText = "<!DOCTYPE html>\n<html>\n<head><title>$safeTitle</title></head>\n<body>\n  <h1>$safeTitle</h1>\n  <p></p>\n</body>\n</html>"
                    )
                    DocumentFormat.DOCX -> repository.createTextBasedDocument(
                        title = safeTitle,
                        format = DocumentFormat.DOCX,
                        initialText = ""
                    )
                    DocumentFormat.TEXT -> repository.createTextBasedDocument(
                        title = safeTitle,
                        format = DocumentFormat.TEXT,
                        initialText = ""
                    )
                }
                onCreated(id, format)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createFromTemplate(templateId: String, onCreated: (Long, DocumentFormat) -> Unit) {
        val template = FolioTemplates.allTemplates.firstOrNull { it.id == templateId } ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = when (template.format) {
                    DocumentFormat.PDF -> repository.createBlankPdf(
                        title = template.title,
                        pageSize = PageSizePreset.A4,
                        pageCount = 3,
                        linedPaper = true
                    )
                    DocumentFormat.RICH_DOC -> repository.createRichDocument(
                        FolioTemplates.buildRichContent(template.id)
                    )
                    else -> {
                        val (title, body) = FolioTemplates.buildTextContent(template.id)
                        repository.createTextBasedDocument(title, template.format, body)
                    }
                }
                onCreated(id, template.format)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importFromUri(uri: Uri, onImported: (Long, DocumentFormat) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.importDocumentFromUri(uri)
                if (id != null) {
                    val doc = repository.getDocument(id)
                    if (doc != null) {
                        notify("Imported \"${doc.title}\"")
                        onImported(id, doc.docFormat)
                    }
                } else {
                    notify("Could not import selected file")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createPdfFromImages(
        title: String,
        uris: List<Uri>,
        pageSize: PageSizePreset,
        onCreated: (Long) -> Unit
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.createPdfFromUris(title, uris, pageSize)
                if (id != null) {
                    notify("Created PDF from ${uris.size} photo(s)")
                    onCreated(id)
                } else {
                    notify("Could not build PDF from selected photos")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportEntityToPdf(entity: DocumentEntity, onExported: (Long) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.exportEntityToPdf(entity)
                notify("Exported \"${entity.title}\" to PDF")
                onExported(id)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportToSafUri(entity: DocumentEntity, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val ok = repository.exportFileToSafUri(entity, uri)
                notify(if (ok) "Saved \"${entity.title}\" to device" else "Save failed")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun toggleStar(entity: DocumentEntity) {
        viewModelScope.launch { repository.toggleStar(entity.id, !entity.isStarred) }
    }

    fun rename(entity: DocumentEntity, newTitle: String) {
        viewModelScope.launch {
            repository.renameDocument(entity.id, newTitle)
            notify("Renamed document")
        }
    }

    fun duplicate(entity: DocumentEntity) {
        viewModelScope.launch {
            repository.duplicateDocument(entity)
            notify("Duplicated \"${entity.title}\"")
        }
    }

    fun delete(entity: DocumentEntity) {
        viewModelScope.launch {
            repository.deleteDocument(entity)
            notify("Deleted \"${entity.title}\"")
        }
    }

    fun shareDocument(context: Context, entity: DocumentEntity) {
        val intent = repository.buildShareIntent(entity)
        if (intent != null) {
            val chooser = android.content.Intent.createChooser(intent, "Share ${entity.title}")
            chooser.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } else {
            notify("File unavailable for sharing")
        }
    }

    fun printDocument(activityContext: Context, entity: DocumentEntity) {
        if (entity.docFormat == DocumentFormat.PDF) {
            val ok = repository.printPdfDocument(activityContext, entity)
            if (!ok) notify("Printing unavailable")
        } else {
            viewModelScope.launch {
                _isBusy.value = true
                try {
                    val pdfId = repository.exportEntityToPdf(entity)
                    val pdfEntity = repository.getDocument(pdfId)
                    if (pdfEntity != null) {
                        repository.printPdfDocument(activityContext, pdfEntity)
                    }
                } finally {
                    _isBusy.value = false
                }
            }
        }
    }

    fun mergePdfs(title: String, entities: List<DocumentEntity>, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.mergePdfEntities(title, entities)
                if (id != null) {
                    notify("Merged ${entities.size} PDFs")
                    onCreated(id)
                } else {
                    notify("Select at least 2 PDFs to merge")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun splitPdf(
        source: DocumentEntity,
        title: String,
        zeroBasedPages: List<Int>,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.splitPdfEntity(source, title, zeroBasedPages)
                if (id != null) {
                    notify("Extracted ${zeroBasedPages.size} page(s)")
                    onCreated(id)
                } else {
                    notify("Select at least one page")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun watermarkPdf(
        source: DocumentEntity,
        watermarkText: String,
        colorArgb: Int,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.watermarkPdfEntity(source, watermarkText, colorArgb)
                if (id != null) {
                    notify("Watermark applied")
                    onCreated(id)
                } else {
                    notify("Could not apply watermark")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveAnnotatedPdf(
        entity: DocumentEntity,
        overlaysByPage: Map<Int, List<PdfAnnotation>>,
        pageOrder: List<Int>,
        rotationsByPage: Map<Int, Int>,
        saveAsCopy: Boolean,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val id = repository.saveAnnotatedPdf(
                    entity = entity,
                    overlaysByPage = overlaysByPage,
                    pageOrder = pageOrder,
                    rotationsByPage = rotationsByPage,
                    saveAsCopy = saveAsCopy
                )
                notify(if (saveAsCopy) "Saved edited copy" else "Saved changes to PDF")
                onSaved(id)
            } finally {
                _isBusy.value = false
            }
        }
    }

    suspend fun saveSignatureBitmap(bitmap: Bitmap): String {
        return repository.saveMediaBitmap(bitmap, "sig")
    }

    suspend fun copyPickedImage(uri: Uri): String? {
        return repository.copyPickedImageToMedia(uri)
    }
}
