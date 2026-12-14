package com.example.data.model

import java.util.UUID

enum class PdfEditorTool(val label: String) {
    HAND("Pan / View"),
    PEN("Draw"),
    HIGHLIGHT("Highlight"),
    TEXT("Text"),
    SIGNATURE("Sign"),
    SHAPE("Shapes"),
    STAMP("Stamp"),
    IMAGE("Photo"),
    WHITEOUT("Whiteout")
}

enum class ShapeKind(val label: String) {
    RECTANGLE("Rectangle"),
    CIRCLE("Ellipse"),
    LINE("Line"),
    ARROW("Arrow"),
    WHITEOUT("Whiteout Box")
}

data class NormPoint(val x: Float, val y: Float)

sealed class PdfAnnotation {
    abstract val id: String

    data class InkStroke(
        override val id: String = UUID.randomUUID().toString(),
        val points: List<NormPoint>,
        val colorArgb: Int,
        val strokeWidthNorm: Float,
        val isHighlighter: Boolean = false
    ) : PdfAnnotation()

    data class TextBox(
        override val id: String = UUID.randomUUID().toString(),
        val xNorm: Float,
        val yNorm: Float,
        val text: String,
        val fontSizePt: Float = 16f,
        val colorArgb: Int = 0xFF18181B.toInt(),
        val isBold: Boolean = false,
        val hasBackground: Boolean = false,
        val backgroundArgb: Int = 0xFFFDF8EE.toInt()
    ) : PdfAnnotation()

    data class ShapeBox(
        override val id: String = UUID.randomUUID().toString(),
        val kind: ShapeKind,
        val startX: Float,
        val startY: Float,
        val endX: Float,
        val endY: Float,
        val colorArgb: Int,
        val strokeWidthNorm: Float = 0.005f,
        val filled: Boolean = false
    ) : PdfAnnotation()

    data class StampMark(
        override val id: String = UUID.randomUUID().toString(),
        val label: String,
        val xNorm: Float,
        val yNorm: Float,
        val colorArgb: Int,
        val rotationDeg: Float = -12f
    ) : PdfAnnotation()

    data class ImageBox(
        override val id: String = UUID.randomUUID().toString(),
        val imagePath: String,
        val xNorm: Float,
        val yNorm: Float,
        val widthNorm: Float = 0.28f,
        val heightNorm: Float = 0.14f,
        val isSignature: Boolean = false
    ) : PdfAnnotation()
}

data class DocumentTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val format: DocumentFormat,
    val accentHex: String
)
