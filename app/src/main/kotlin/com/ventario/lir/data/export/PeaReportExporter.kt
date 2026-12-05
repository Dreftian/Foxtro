package com.ventario.lir.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.ventario.lir.domain.AlertSeverity
import com.ventario.lir.domain.LoadCategory
import com.ventario.lir.domain.ParsedLirResult
import com.ventario.lir.domain.UldItem
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates shareable Spanish ramp reports (WhatsApp/radio text, A4 PDF via [PdfDocument],
 * and canonical JSON) tailored for Talma / LAP PEA setup operations at LIM.
 */
object PeaReportExporter {

    private const val PAGE_WIDTH_PT = 595 // A4 width at 72 dpi
    private const val PAGE_HEIGHT_PT = 842 // A4 height at 72 dpi
    private const val MARGIN_X = 36f
    private const val MARGIN_TOP = 36f
    private const val MARGIN_BOTTOM = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH_PT - (MARGIN_X * 2f)

    private val jsonCodec = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    /**
     * Serializes a [ParsedLirResult] into formatted JSON for Room persistence or export.
     */
    fun toJson(result: ParsedLirResult): String = jsonCodec.encodeToString(result)

    /**
     * Deserializes a stored [ParsedLirResult] JSON payload.
     */
    fun fromJson(serialized: String): ParsedLirResult = jsonCodec.decodeFromString(serialized)

    /**
     * Builds a concise, Spanish-correct operational briefing formatted for WhatsApp or ramp radio.
     */
    fun toShareableText(
        result: ParsedLirResult,
        stationLabel: String = "LIM · Talma / LAP",
        supervisorName: String = "",
        dedicateMailDolly: Boolean = false,
    ): String = buildString {
        val gse = result.gseReport
        val peaLabel = result.peaStand?.trim()?.takeIf { it.isNotEmpty() } ?: "Por asignar"
        val flightLabel = result.flightNumber.ifBlank { "SIN VUELO" }

        appendLine("*FOXTRO · INFORME DE ARMADO DE PEA — $stationLabel*")
        appendLine("Vuelo: *$flightLabel* · ${result.airline.displayName} (${result.airline.code})")

        val metaParts = buildList {
            result.route?.takeIf { it.isNotBlank() }?.let { add("Ruta: $it") }
            val ac = listOfNotNull(
                result.aircraftType?.takeIf { it.isNotBlank() },
                result.aircraftReg?.takeIf { it.isNotBlank() }?.let { "($it)" },
            ).joinToString(" ")
            if (ac.isNotBlank()) add("Aeronave: $ac")
            result.flightDate?.takeIf { it.isNotBlank() }?.let { add("Fecha: $it") }
            result.etaLocal?.takeIf { it.isNotBlank() }?.let { add("ETA: $it") }
        }
        if (metaParts.isNotEmpty()) {
            appendLine(metaParts.joinToString(" | "))
        }
        appendLine("Posición (PEA): *$peaLabel*")
        if (supervisorName.isNotBlank()) {
            appendLine("Supervisor: ${supervisorName.trim()}")
        }

        appendLine()
        appendLine("*EQUIPO GSE REQUERIDO*")
        appendLine(
            "• Porta Palets estándar (PMC/PAG): *${gse.palletDolliesStandardRequired}* " +
                "(${palletCountLabel(gse.palletDolliesForFullPallets)})",
        )
        appendLine(
            "• Porta Palets c/ todos los seguros (PLA + AKE/AKY): *${gse.palletDolliesFullLocksRequired}* " +
                "(${gse.palletDolliesForNarrowPallets} PLA + ${gse.palletDolliesForAkeCargo} por ${gse.akeCargoCount} AKE carga)",
        )
        if (gse.palletDolliesStandardFallback > 0) {
            appendLine(
                "• Full-lock adicional para cubrir estándar: *${gse.palletDolliesStandardFallback}* " +
                    "(solo para pallets completos; nunca para AKE de carga)",
            )
        }

        val dollyTags = buildList {
            if (gse.containerDolliesPriority > 0) add("${gse.containerDolliesPriority} PRIO")
            if (gse.containerDolliesTransfer > 0) add("${gse.containerDolliesTransfer} XFR")
        }
        val dollySuffix = if (dollyTags.isNotEmpty()) " [${dollyTags.joinToString(", ")}]" else ""
        appendLine(
            "• Dollys (maletas / contenedores): *${gse.containerDolliesRequired}* " +
                "(${gse.containerDolliesBaggage} equipaje + ${gse.containerDolliesMail} correo)$dollySuffix",
        )
        if (dedicateMailDolly && gse.containerDolliesMail > 0) {
            appendLine(
                "  ↳ Despacho postal: ${gse.containerDolliesBaggage} dolly(s) equipaje + " +
                    "${gse.containerDolliesMail} dolly(s) dedicado(s) a Correo/Postales",
            )
        }

        val bulkPositions = result.items
            .filter { it.category == LoadCategory.MIXED_BULK }
            .map { it.position }
            .distinct()
        val bulkTag = if (bulkPositions.isNotEmpty()) {
            " (Bodega ${bulkPositions.joinToString("/")})"
        } else {
            ""
        }
        appendLine(
            "• Carretas para el Bulk: *${gse.bulkCartsRequired}*$bulkTag" +
                if (gse.bulkCartsRecommended > gse.bulkCartsRequired) {
                    " — 2.ª recomendada si hay segregación"
                } else {
                    ""
                },
        )

        if (gse.akeCargoPairs.isNotEmpty()) {
            appendLine()
            appendLine("*EMPAREJAMIENTO AKE DE CARGA (2× AKE = 1 Porta Palet c/ seguros)*")
            gse.akeCargoPairs.forEach { pair ->
                val firstText = "${pair.first.position} (${pair.first.uldSerial})"
                if (pair.second != null) {
                    val secondText = "${pair.second!!.position} (${pair.second!!.uldSerial})"
                    appendLine("• Par ${pair.pairIndex}: $firstText + $secondText → 1 Porta Palet c/ seguros")
                } else {
                    appendLine(
                        "• ⚠️ Par ${pair.pairIndex} IMPAR: $firstText queda suelto → " +
                            "1 Porta Palet c/ seguros propio (1/2 ocupado)",
                    )
                }
            }
        }

        val mailUnits = result.items.filter { it.category == LoadCategory.MAIL || it.isMail }
        if (mailUnits.isNotEmpty()) {
            appendLine()
            appendLine("*CORREO / POSTALES EN DOLLYS*")
            mailUnits.forEach { unit ->
                val wt = unit.grossWeightKg?.let { " · $it kg" }.orEmpty()
                appendLine("• ${unit.position} · ${unit.uldSerial}$wt")
            }
        }

        if (result.bulkItems.isNotEmpty()) {
            appendLine()
            appendLine("*DETALLE DE BODEGA BULK*")
            result.bulkItems.forEach { line ->
                appendLine("• $line")
            }
        }

        if (gse.alerts.isNotEmpty()) {
            appendLine()
            appendLine("*ALERTAS OPERATIVAS*")
            gse.alerts.forEach { alert ->
                val badge = when (alert.severity) {
                    AlertSeverity.CRITICAL -> "CRÍTICA"
                    AlertSeverity.WARNING -> "ATENCIÓN"
                    AlertSeverity.INFO -> "INFO"
                }
                appendLine("• [$badge] ${alert.title}: ${alert.message}")
            }
        }
    }.trimEnd()

    /**
     * Generates a styled, paginated A4 PDF report inside `context.cacheDir/reports/` suitable
     * for sharing via `${applicationId}.fileprovider`.
     */
    fun exportPdfReport(
        context: Context,
        result: ParsedLirResult,
        stationLabel: String = "LIM · Talma / LAP",
        supervisorName: String = "",
        dedicateMailDolly: Boolean = false,
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeFlight = result.flightNumber
            .ifBlank { "VUELO" }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outputFile = File(reportsDir, "PEA_${safeFlight}_$timestamp.pdf")

        val pdfDocument = PdfDocument()
        try {
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 213, 225)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val kpiNumberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(51, 65, 85)
                textSize = 8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headerBgPaint = Paint().apply {
                color = Color.rgb(10, 18, 32)
            }
            val cardBgPaint = Paint().apply {
                color = Color.rgb(241, 245, 249)
            }
            val borderPaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val accentCyanPaint = Paint().apply {
                color = Color.rgb(2, 132, 199)
                strokeWidth = 3f
            }

            var pageNumber = 1
            var page = pdfDocument.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, pageNumber).create(),
            )
            var canvas = page.canvas
            var y = MARGIN_TOP

            fun startNewPage(continuationHeading: String) {
                pdfDocument.finishPage(page)
                pageNumber += 1
                page = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, pageNumber).create(),
                )
                canvas = page.canvas
                y = MARGIN_TOP
                canvas.drawText(
                    "$continuationHeading — Página $pageNumber",
                    MARGIN_X,
                    y + 10f,
                    sectionPaint,
                )
                y += 22f
                canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, borderPaint)
                y += 14f
            }

            fun ensureSpace(neededHeight: Float, continuationHeading: String = "Foxtro · Informe PEA ${result.flightNumber}") {
                if (y + neededHeight > PAGE_HEIGHT_PT - MARGIN_BOTTOM) {
                    startNewPage(continuationHeading)
                }
            }

            // Header Banner
            val headerHeight = 76f
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + headerHeight, headerBgPaint)
            canvas.drawLine(MARGIN_X, y, MARGIN_X, y + headerHeight, accentCyanPaint)
            canvas.drawText(
                "FOXTRO · INFORME DE ARMADO DE PEA — $stationLabel",
                MARGIN_X + 12f,
                y + 22f,
                titlePaint,
            )
            val flightMeta = buildString {
                append("Vuelo: ${result.flightNumber.ifBlank { "SIN VUELO" }} · ${result.airline.displayName} (${result.airline.code})")
                result.route?.takeIf { it.isNotBlank() }?.let { append(" · Ruta: $it") }
            }
            canvas.drawText(flightMeta, MARGIN_X + 12f, y + 40f, subtitlePaint)

            val subMeta = buildString {
                append("PEA: ${result.peaStand?.takeIf { it.isNotBlank() } ?: "Por asignar"}")
                result.aircraftType?.takeIf { it.isNotBlank() }?.let { append(" · Aeronave: $it") }
                result.aircraftReg?.takeIf { it.isNotBlank() }?.let { append(" ($it)") }
                result.flightDate?.takeIf { it.isNotBlank() }?.let { append(" · Fecha: $it") }
                if (supervisorName.isNotBlank()) append(" · Sup: ${supervisorName.trim()}")
            }
            canvas.drawText(subMeta, MARGIN_X + 12f, y + 57f, subtitlePaint)
            y += headerHeight + 16f

            // 2x2 KPI Summary Cards
            val gse = result.gseReport
            val cardGap = 10f
            val cardWidth = (CONTENT_WIDTH - cardGap) / 2f
            val cardHeight = 62f

            val kpis = listOf(
                Triple(
                    "PORTA PALETS ESTÁNDAR (PMC/PAG)",
                    gse.palletDolliesStandardRequired.toString(),
                    palletCountLabel(gse.palletDolliesForFullPallets),
                ),
                Triple(
                    "PORTA PALETS C/ TODOS LOS SEGUROS",
                    gse.palletDolliesFullLocksRequired.toString(),
                    "${gse.palletDolliesForNarrowPallets} PLA + ${gse.palletDolliesForAkeCargo} por ${gse.akeCargoCount} AKE carga",
                ),
                Triple(
                    "DOLLYS (MALETAS + CORREO)",
                    gse.containerDolliesRequired.toString(),
                    if (dedicateMailDolly && gse.containerDolliesMail > 0) {
                        "${gse.containerDolliesBaggage} equipaje + ${gse.containerDolliesMail} dedicado correo"
                    } else {
                        "${gse.containerDolliesBaggage} equipaje · ${gse.containerDolliesMail} correo · ${gse.containerDolliesPriority} PRIO"
                    },
                ),
                Triple(
                    "CARRETAS PARA EL BULK",
                    gse.bulkCartsRequired.toString(),
                    if (result.bulkItems.isNotEmpty()) "${result.bulkItems.size} ítem(s) en bodega bulk" else "Sin carga bulk activa",
                ),
            )

            kpis.chunked(2).forEach { rowCards ->
                ensureSpace(cardHeight + 8f)
                rowCards.forEachIndexed { colIndex, (label, value, detail) ->
                    val left = MARGIN_X + colIndex * (cardWidth + cardGap)
                    canvas.drawRect(left, y, left + cardWidth, y + cardHeight, cardBgPaint)
                    canvas.drawRect(left, y, left + cardWidth, y + cardHeight, borderPaint)
                    canvas.drawText(ellipsizeToWidth(label, kpiLabelPaint, cardWidth - 20f), left + 10f, y + 14f, kpiLabelPaint)
                    canvas.drawText(value, left + 10f, y + 36f, kpiNumberPaint)
                    canvas.drawText(ellipsizeToWidth(detail, bodyPaint, cardWidth - 20f), left + 10f, y + 52f, bodyPaint)
                }
                y += cardHeight + 8f
            }
            y += 8f

            // AKE Cargo Pairing Section
            if (gse.akeCargoPairs.isNotEmpty()) {
                ensureSpace(28f)
                canvas.drawText(
                    "Emparejamiento AKE / AKY de Carga (2× = 1 Porta Palet c/ todos los seguros)",
                    MARGIN_X,
                    y + 10f,
                    sectionPaint,
                )
                y += 18f
                gse.akeCargoPairs.forEach { pair ->
                    val line = if (pair.second != null) {
                        "Par ${pair.pairIndex}: ${pair.first.position} (${pair.first.uldSerial}) + " +
                            "${pair.second!!.position} (${pair.second!!.uldSerial}) → 1 Porta Palet c/ seguros"
                    } else {
                        "IMPAR Par ${pair.pairIndex}: ${pair.first.position} (${pair.first.uldSerial}) suelto → " +
                            "1 Porta Palet c/ seguros propio (1/2 ocupado)"
                    }
                    wrapText(line, bodyPaint, CONTENT_WIDTH).forEach { wrapped ->
                        ensureSpace(14f)
                        canvas.drawText(wrapped, MARGIN_X + 6f, y + 9f, if (pair.isOddSingle) boldBodyPaint else bodyPaint)
                        y += 13f
                    }
                }
                y += 8f
            }

            // Operational Alerts Section
            if (gse.alerts.isNotEmpty()) {
                ensureSpace(28f)
                canvas.drawText("Alertas Operativas de Rampa", MARGIN_X, y + 10f, sectionPaint)
                y += 18f
                gse.alerts.forEach { alert ->
                    val severityTag = when (alert.severity) {
                        AlertSeverity.CRITICAL -> "[CRÍTICA]"
                        AlertSeverity.WARNING -> "[ATENCIÓN]"
                        AlertSeverity.INFO -> "[INFO]"
                    }
                    val fullAlert = "$severityTag ${alert.title}: ${alert.message}"
                    wrapText(fullAlert, bodyPaint, CONTENT_WIDTH - 8f).forEach { wrapped ->
                        ensureSpace(14f)
                        canvas.drawText(wrapped, MARGIN_X + 6f, y + 9f, bodyPaint)
                        y += 13f
                    }
                    y += 2f
                }
                y += 8f
            }

            // Position-by-Position ULD Table
            val activeItems = result.items.filter { it.category != LoadCategory.EMPTY_SLOT }
            if (activeItems.isNotEmpty()) {
                ensureSpace(34f)
                canvas.drawText("Detalle por Posición / Bodega (${activeItems.size} unidades)", MARGIN_X, y + 10f, sectionPaint)
                y += 18f

                fun drawTableHeader() {
                    canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + 18f, cardBgPaint)
                    canvas.drawText("Pos.", MARGIN_X + 4f, y + 13f, boldBodyPaint)
                    canvas.drawText("ULD / Serial", MARGIN_X + 44f, y + 13f, boldBodyPaint)
                    canvas.drawText("Categoría", MARGIN_X + 140f, y + 13f, boldBodyPaint)
                    canvas.drawText("Peso", MARGIN_X + 248f, y + 13f, boldBodyPaint)
                    canvas.drawText("Equipo / Notas", MARGIN_X + 302f, y + 13f, boldBodyPaint)
                    y += 22f
                }

                drawTableHeader()
                activeItems.forEach { item ->
                    if (y + 16f > PAGE_HEIGHT_PT - MARGIN_BOTTOM) {
                        startNewPage("Detalle por Posición — ${result.flightNumber}")
                        drawTableHeader()
                    }
                    canvas.drawText(ellipsizeToWidth(item.position, boldBodyPaint, 38f), MARGIN_X + 4f, y + 10f, boldBodyPaint)
                    canvas.drawText(ellipsizeToWidth(item.uldSerial, bodyPaint, 92f), MARGIN_X + 44f, y + 10f, bodyPaint)
                    canvas.drawText(ellipsizeToWidth(formatCategorySpanish(item), bodyPaint, 104f), MARGIN_X + 140f, y + 10f, bodyPaint)
                    canvas.drawText(
                        ellipsizeToWidth(item.grossWeightKg?.let { "$it kg" } ?: "—", bodyPaint, 50f),
                        MARGIN_X + 248f,
                        y + 10f,
                        bodyPaint,
                    )
                    val notesText = buildItemNote(item)
                    canvas.drawText(ellipsizeToWidth(notesText, bodyPaint, CONTENT_WIDTH - 306f), MARGIN_X + 302f, y + 10f, bodyPaint)
                    y += 15f
                    canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, borderPaint)
                    y += 3f
                }
            }

            pdfDocument.finishPage(page)
            FileOutputStream(outputFile).use { stream ->
                pdfDocument.writeTo(stream)
            }
        } finally {
            pdfDocument.close()
        }

        return outputFile
    }

    private fun palletCountLabel(count: Int): String = if (count == 1) {
        "1 pallet completo"
    } else {
        "$count pallets completos"
    }

    private fun formatCategorySpanish(item: UldItem): String = when (item.category) {
        LoadCategory.CARGO -> if (item.uldType.isLargePallet) "CARGA (Pallet)" else "CARGA (AKE)"
        LoadCategory.MAIL -> "CORREO"
        LoadCategory.BAGGAGE -> buildString {
            append("EQUIPAJE")
            if (item.isPriority) append(" PRIO")
            if (item.isTransfer) append(" XFR")
        }
        LoadCategory.MIXED_BULK -> "BULK"
        LoadCategory.EMPTY_ULD -> "ULD VACÍO"
        LoadCategory.EMPTY_SLOT -> "VACÍO"
    }

    private fun buildItemNote(item: UldItem): String {
        val equipment = when {
            item.category == LoadCategory.CARGO -> when {
                item.uldType.isNarrowPallet || item.uldType.isLd3Container -> "Porta Palet c/ seguros"
                item.uldType.isLargePallet -> "Porta Palet estándar"
                else -> "Porta Palet c/ seguros"
            }
            item.category == LoadCategory.MIXED_BULK -> "Carreta Bulk"
            item.category == LoadCategory.EMPTY_ULD && item.uldType.isNarrowPallet -> "Porta Palet c/ seguros"
            item.category == LoadCategory.EMPTY_ULD && item.uldType.isLargePallet -> "Porta Palet estándar"
            item.category == LoadCategory.EMPTY_SLOT -> "—"
            else -> "Dolly"
        }
        val extra = buildList {
            if (item.isMail) add("MAIL/POSTALES")
            if (item.specialCodes.isNotEmpty()) add(item.specialCodes.joinToString("."))
            item.notes?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        return if (extra.isEmpty()) equipment else "$equipment · ${extra.joinToString(" | ")}"
    }

    private fun ellipsizeToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return text.substring(0, end) + ellipsis
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                }
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) {
            lines.add(current.toString())
        }
        return lines
    }
}
