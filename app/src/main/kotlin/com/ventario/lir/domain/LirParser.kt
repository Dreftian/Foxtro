package com.ventario.lir.domain

/**
 * Multi-format LIR / CPM / LDM / Offload Instructions / CARGO BRD parser.
 *
 * Pure Kotlin with zero Android runtime dependencies so unit tests and JVM callers
 * can invoke [parse] and [recalculate] directly.
 */
object LirParser {

    private val whitespaceRegex = Regex("""\s+""")
    private val unicodeDashRegex = Regex("""[–—−]""")
    private val cpmPositionBoundaryRegex = Regex("""-(?=\d{1,2}[A-Z]?[/.])""")
    private val cpmInlineSpacePositionRegex = Regex("""\s+(?=\d{1,2}[LRP]?/(?:AKE|AKY|AKH|AKN|RKN|PMC|PAG|PLA|P1P|P6P|PAJ|FULL\b|DPL\b|N\b|NIL\b))""")
    private val cpmStartsWithPosRegex = Regex("""^\d{1,2}[A-Z]?/(?:AKE|AKY|AKH|AKN|RKN|PMC|PAG|PLA|P1P|P6P|PAJ|FULL\b|DPL\b|LIM|N\b)|^\d{1,2}[A-Z]?\.NIL\b""")
    private val cpmStopSectionRegex = Regex("""^(?:SI\b|LDM\b|SERVICE\s+WEIGHT|CHECKED\s+BAGGAGE|[A-Z]{3}-[A-Z]{3}\b)""")
    private val fullDplRegex = Regex(
        """\b(?:FULL\s*[-/. ]?\s*DPL|DPL\s*[-/. ]?\s*FULL|2\s*[-/. ]?\s*DPL|DPL\s*[-/. ]?\s*2)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val bulkPositions = setOf("5", "50", "51", "52")
    private val baggageHeadRegex = Regex("""^(B|BB|BB0|BBO|BC|BF|BF0|BFO|BF1|BT|BT0|BT2|BY|BY0|BY1)$""")
    private val integerRegex = Regex("""^\d{1,5}$""")
    private val trailingCountDotRegex = Regex("""^(\d+)\.(.+)$""")

    /** Repairs OCR letter/digit confusion in flight headers such as `ACO088` -> `AC0088`. */
    private val flightOcrNormalizationRegex = Regex("""\b(AC|DL|KL|AF)\s*([O0]{0,2}\d{2,4})\b""")

    fun parse(
        rawText: String,
        peaStand: String? = null,
        inventoryConfig: InventoryConfig = InventoryConfig(),
    ): ParsedLirResult {
        val normalizedText = flightOcrNormalizationRegex.replace(rawText) { match ->
            match.groupValues[1] + match.groupValues[2].replace('O', '0')
        }
        val cleanedText = normalizedText.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (cleanedText.isBlank()) {
            val emptyReport = GseCalculator.calculate(emptyList(), inventoryConfig)
            return ParsedLirResult(
                airline = Airline.UNKNOWN,
                format = DocumentFormat.GENERIC_LIR,
                flightNumber = "SIN VUELO",
                peaStand = peaStand?.trim()?.takeIf { it.isNotEmpty() },
                items = emptyList(),
                warnings = listOf("El texto ingresado está vacío."),
                rawText = rawText,
                gseReport = emptyReport,
            )
        }

        val airline = AirlineDetector.detect(cleanedText)
        val format = AirlineDetector.detectFormat(cleanedText, airline)

        val parsedDraft = when (format) {
            DocumentFormat.CPM_LDM -> parseCpmLdm(cleanedText, airline, peaStand)
            DocumentFormat.CARGO_BRD -> parseCargoBrd(cleanedText, airline, peaStand)
            DocumentFormat.OFFLOAD_INSTRUCTIONS -> parseOffloadInstructions(cleanedText, airline, peaStand)
            DocumentFormat.GENERIC_LIR -> parseGenericLir(cleanedText, airline, peaStand)
        }

        val gseReport = GseCalculator.calculate(parsedDraft.items, inventoryConfig)
        return parsedDraft.copy(gseReport = gseReport)
    }

    /**
     * Recomputes [GseRequirementReport] live after UI item category overrides, inventory updates,
     * dedicated mail dolly toggle, or PEA stand reassignment.
     */
    fun recalculate(
        result: ParsedLirResult,
        itemsOverride: List<UldItem> = result.items,
        inventoryConfig: InventoryConfig = InventoryConfig(),
        peaStand: String? = result.peaStand,
    ): ParsedLirResult {
        val normalizedItems = itemsOverride.map { item ->
            if (item.uldType.isBulk) {
                item
            } else {
                item.copy(isMail = item.category == LoadCategory.MAIL)
            }
        }
        val recalculatedReport = GseCalculator.calculate(normalizedItems, inventoryConfig)
        return result.copy(
            peaStand = peaStand?.trim()?.takeIf { it.isNotEmpty() },
            items = normalizedItems,
            gseReport = recalculatedReport,
        )
    }

    // =========================================================================
    // 1. KLM & Air France CPM / LDM Parser
    // =========================================================================

    private fun parseCpmLdm(
        rawText: String,
        airline: Airline,
        peaStand: String?,
    ): ParsedLirResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        var flightNumber = ""
        var flightDate: String? = null
        var aircraftReg: String? = null
        var route: String? = null

        val headerFlightRegex = Regex("""\b(KL|AF|DL|AC)\s*(\d{2,4})(?:/(\d{2}))?(?:\.([A-Z0-9-]{4,7}))?""")
        val routeRegex = Regex("""\b([A-Z]{3})-([A-Z]{3})\b""")

        for (line in lines) {
            val upper = line.uppercase()
            if (flightNumber.isEmpty()) {
                headerFlightRegex.find(upper)?.let { match ->
                    flightNumber = "${match.groupValues[1]}${match.groupValues[2]}"
                    flightDate = match.groupValues[3].takeIf { it.isNotEmpty() }
                    aircraftReg = match.groupValues[4].takeIf { it.isNotEmpty() }
                }
            }
            if (route == null) {
                routeRegex.find(upper)?.let { match ->
                    val orig = match.groupValues[1]
                    val dest = match.groupValues[2]
                    if (orig != dest) {
                        route = "$orig-$dest"
                    }
                }
            }
        }

        val cpmLines = mutableListOf<String>()
        val siAndLdmLines = mutableListOf<String>()
        var inStopSection = false

        for (rawLine in lines) {
            val line = unicodeDashRegex.replace(rawLine, "-").trim()
            val upper = line.uppercase()

            if (!inStopSection && cpmStopSectionRegex.containsMatchIn(upper)) {
                inStopSection = true
                siAndLdmLines += line
                continue
            }

            if (inStopSection) {
                siAndLdmLines += line
                continue
            }

            if (upper == "CPM" || headerFlightRegex.containsMatchIn(upper) && !line.startsWith("-")) {
                continue
            }

            when {
                line.startsWith("-") -> {
                    cpmLines += line
                }
                cpmStartsWithPosRegex.containsMatchIn(upper) -> {
                    // Recover OCR-dropped leading dash on CPM position line
                    cpmLines += "-$line"
                }
                cpmLines.isNotEmpty() -> {
                    // Wrapped continuation line (e.g., BY0, /BY1, /BF1, BKE/1, /252/BF0)
                    cpmLines[cpmLines.lastIndex] = cpmLines.last() + line
                }
            }
        }

        val items = mutableListOf<UldItem>()
        val bulkItems = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        var itemIdx = 0
        for (joinedLine in cpmLines) {
            val lineWithDashes = cpmInlineSpacePositionRegex.replace(joinedLine, "-")
            val chunks = lineWithDashes.split(cpmPositionBoundaryRegex)
                .map { it.trim().removePrefix("-") }
                .filter { it.isNotEmpty() }

            for (chunk in chunks) {
                val parsedItem = parseCpmChunk(chunk, joinedLine, itemIdx)
                if (parsedItem != null) {
                    itemIdx++
                    items += parsedItem
                    if (parsedItem.uldType.isBulk && parsedItem.category != LoadCategory.EMPTY_SLOT) {
                        bulkItems += "${parsedItem.position}: ${parsedItem.specialCodes.joinToString(" / ")}"
                    }
                }
            }
        }

        val ldmCrossCheck = parseLdmAndSiNotes(siAndLdmLines, items, warnings)

        if (flightNumber.isEmpty()) {
            flightNumber = if (airline != Airline.UNKNOWN) "${airline.code}---" else "CPM"
        }

        return ParsedLirResult(
            airline = airline,
            format = DocumentFormat.CPM_LDM,
            flightNumber = flightNumber,
            flightDate = flightDate,
            aircraftReg = aircraftReg,
            aircraftType = null,
            route = route,
            etaLocal = null,
            peaStand = peaStand?.trim()?.takeIf { it.isNotEmpty() },
            items = items,
            bulkItems = bulkItems,
            ldmCrossCheck = ldmCrossCheck,
            warnings = warnings,
            rawText = rawText,
            gseReport = GseCalculator.calculate(emptyList()),
        )
    }

    private fun parseCpmChunk(
        chunk: String,
        rawLine: String,
        index: Int,
    ): UldItem? {
        val posMatch = Regex("""^(\d{1,2}[A-Z]?)[/.](.+)$""").find(chunk.trim()) ?: return null
        val position = posMatch.groupValues[1].uppercase()
        val body = posMatch.groupValues[2].trim()
        val bodyUpper = body.uppercase()
        val isFullDoublePallet = fullDplRegex.containsMatchIn(body)
        val normalizedBody = if (isFullDoublePallet) {
            fullDplRegex.replace(body, " ").trim().trim('/')
        } else {
            body
        }

        val id = "cpm_${index}_$position"

        // Empty slot (-22P/N, -51.NIL, -51/NIL)
        if (bodyUpper == "N" || bodyUpper == "NIL" || bodyUpper.startsWith("N/")) {
            val uldType = when {
                position in bulkPositions -> UldType.BULK
                position.endsWith("P") -> UldType.OTHER_PALLET
                else -> UldType.OTHER_CONTAINER
            }
            return UldItem(
                id = id,
                position = position,
                uldSerial = "NIL",
                uldType = uldType,
                category = LoadCategory.EMPTY_SLOT,
                rawLine = rawLine,
            )
        }

        val tokens = normalizedBody.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty() && !isFullDoublePallet) return null

        val isBulk = !isFullDoublePallet && (
            position in bulkPositions ||
                (tokens.isNotEmpty() &&
                    tokens[0].length == 3 &&
                    tokens[0].all { it.isLetter() } &&
                    UldType.fromPrefix(tokens[0]) == null)
            )

        val uldSerial: String
        val uldType: UldType
        val payloadTokens: List<String>

        if (isBulk) {
            uldSerial = "BULK $position"
            uldType = UldType.BULK
            payloadTokens = if (tokens[0].length == 3 && tokens[0].all { it.isLetter() }) {
                tokens.drop(1)
            } else {
                tokens
            }
        } else if (isFullDoublePallet) {
            // KLM / Air France: FULL DPL (or 2DPL) equals two complete pallets
            // travelling together on one large dolly. Count one standard dolly.
            val declaredSerial = tokens.firstOrNull { token ->
                token.length >= 3 && UldType.fromPrefix(token.take(3)) != null
            }
            val declaredType = declaredSerial?.let { UldType.fromPrefix(it.take(3)) }
            uldSerial = declaredSerial?.uppercase() ?: "FULL DPL"
            uldType = declaredType?.takeIf { it.isLargePallet } ?: UldType.OTHER_PALLET
            val afterSerial = if (declaredSerial != null) {
                tokens.drop(tokens.indexOf(declaredSerial) + 1)
            } else {
                tokens
            }
            payloadTokens = if (
                afterSerial.isNotEmpty() &&
                afterSerial[0].length == 3 &&
                afterSerial[0].all { it.isLetter() } &&
                !isCategoryToken(afterSerial[0])
            ) {
                afterSerial.drop(1)
            } else {
                afterSerial
            }
        } else {
            uldSerial = tokens[0].uppercase()
            uldType = UldType.fromSerial(uldSerial)
            val afterSerial = tokens.drop(1)
            // Skip 3-letter destination token (e.g., LIM)
            payloadTokens = if (
                afterSerial.isNotEmpty() &&
                afterSerial[0].length == 3 &&
                afterSerial[0].all { it.isLetter() } &&
                !isCategoryToken(afterSerial[0])
            ) {
                afterSerial.drop(1)
            } else {
                afterSerial
            }
        }

        val specialCodes = mutableListOf<String>().apply {
            if (isFullDoublePallet) add("FULL DPL")
        }
        var totalWeight = 0
        var hasWeight = false
        var hasCargo = false
        var hasMail = false
        var hasBaggage = false
        var hasEmptyX = false
        var isPriority = false
        var isTransfer = false
        var lastCountableCode: String? = null

        var i = 0
        while (i < payloadTokens.size) {
            val token = payloadTokens[i].uppercase()

            // Handle trailing count after BKE / WMP / WCMP (e.g. BF0.BKE/1 or E.CSU.DOC.WMP/1.XPS.VR14)
            if (lastCountableCode != null) {
                if (integerRegex.matches(token)) {
                    val idx = specialCodes.indexOfLast { it == lastCountableCode }
                    if (idx >= 0) specialCodes[idx] = "$lastCountableCode/$token"
                    lastCountableCode = null
                    i++
                    continue
                }
                val dotCountMatch = trailingCountDotRegex.find(token)
                if (dotCountMatch != null) {
                    val countPart = dotCountMatch.groupValues[1]
                    val restCodes = dotCountMatch.groupValues[2].split('.').filter { it.isNotEmpty() }
                    val idx = specialCodes.indexOfLast { it == lastCountableCode }
                    if (idx >= 0) specialCodes[idx] = "$lastCountableCode/$countPart"
                    specialCodes.addAll(restCodes)
                    lastCountableCode = null
                    i++
                    continue
                }
                lastCountableCode = null
            }

            // Weight followed by category token (e.g. 82/BB, 648/BF0.BKE, 1470/C.PLD)
            if (integerRegex.matches(token) && i + 1 < payloadTokens.size && isCategoryToken(payloadTokens[i + 1])) {
                totalWeight += token.toInt()
                hasWeight = true
                i++
                continue
            }

            // Standalone trailing weight if no category follows and no weight captured yet
            if (integerRegex.matches(token) && !hasWeight) {
                totalWeight += token.toInt()
                hasWeight = true
                i++
                continue
            }

            val dotParts = token.split('.').map { it.trim() }.filter { it.isNotEmpty() }
            if (dotParts.isNotEmpty()) {
                val head = dotParts[0]
                val shcs = dotParts.drop(1)

                when {
                    head == "C" || head == "CX" -> {
                        hasCargo = true
                        specialCodes += head
                        specialCodes += shcs
                    }
                    head == "M" -> {
                        hasMail = true
                        specialCodes += "MAIL"
                        specialCodes += shcs
                    }
                    head == "X" -> {
                        hasEmptyX = true
                        specialCodes += "VACÍO"
                        specialCodes += shcs
                    }
                    head == "N" || head == "NIL" -> {
                        specialCodes += shcs
                    }
                    head == "E" -> {
                        // E = extra equipment (not cargo); a container still rides on a dolly.
                        specialCodes += "E"
                        specialCodes += shcs
                    }
                    baggageHeadRegex.matches(head) -> {
                        hasBaggage = true
                        val normalizedHead = normalizeCpmBagCode(head)
                        specialCodes += normalizedHead
                        if (normalizedHead.startsWith("BF")) {
                            isPriority = true
                            specialCodes += "PRIO"
                        }
                        if (normalizedHead.startsWith("BT")) {
                            isTransfer = true
                            specialCodes += "XFR"
                        }
                        specialCodes += shcs
                    }
                    else -> {
                        // Extra contour or SHC segment like L.XPS
                        specialCodes += token
                        specialCodes += shcs
                    }
                }

                val countable = dotParts.lastOrNull { it in setOf("BKE", "BIKE", "WMP", "WCMP") }
                if (countable != null) {
                    lastCountableCode = countable
                }
            }
            i++
        }

        val category = when {
            isBulk -> LoadCategory.MIXED_BULK
            hasCargo -> LoadCategory.CARGO
            hasMail -> LoadCategory.MAIL
            hasBaggage -> LoadCategory.BAGGAGE
            hasEmptyX -> LoadCategory.EMPTY_ULD
            else -> LoadCategory.BAGGAGE
        }

        val confidence = if ('?' in uldSerial || '[' in uldSerial || ']' in uldSerial || '*' in uldSerial) {
            0.7f
        } else {
            1.0f
        }

        return UldItem(
            id = id,
            position = position,
            uldSerial = uldSerial,
            uldType = uldType,
            category = category,
            grossWeightKg = if (hasWeight) totalWeight else null,
            isPriority = isPriority,
            isTransfer = isTransfer,
            isMail = category == LoadCategory.MAIL || specialCodes.any { it.contains("MAIL", ignoreCase = true) },
            palletUnits = if (isFullDoublePallet) 2 else 1,
            specialCodes = specialCodes.distinct(),
            rawLine = rawLine,
            notes = if (confidence < 1.0f) "Serial parcial por reflejo/OCR" else null,
            confidence = confidence,
        )
    }

    private fun isCategoryToken(rawToken: String): Boolean {
        val head = rawToken.trim().uppercase().substringBefore('.')
        return head == "C" ||
            head == "CX" ||
            head == "M" ||
            head == "X" ||
            head == "E" ||
            head == "N" ||
            head == "NIL" ||
            baggageHeadRegex.matches(head)
    }

    private fun normalizeCpmBagCode(code: String): String {
        return when (code.uppercase()) {
            "BBO" -> "BB0"
            "BFO" -> "BF0"
            "BTO" -> "BT0"
            "BYO" -> "BY0"
            else -> code.uppercase()
        }
    }

    private fun parseLdmAndSiNotes(
        siAndLdmLines: List<String>,
        items: MutableList<UldItem>,
        warnings: MutableList<String>,
    ): LdmCrossCheck? {
        if (siAndLdmLines.isEmpty()) return null

        val joined = siAndLdmLines.joinToString("\n").uppercase()
        val notes = mutableListOf<String>()

        // Apply SI BIKE/1/12R or WCMP/1/5 remarks onto corresponding parsed positions
        val remarkRegex = Regex("""\b(BIKE|BKE|WCMP|WMP)/(\d+)/([0-9]{1,2}[A-Z]?)\b""")
        for (match in remarkRegex.findAll(joined)) {
            val kind = match.groupValues[1]
            val count = match.groupValues[2]
            val pos = match.groupValues[3]
            val tag = "$kind/$count"
            notes += "SI/LDM: $tag en $pos"

            val idx = items.indexOfFirst { it.position == pos }
            if (idx >= 0) {
                val existing = items[idx]
                val hasSameFamily = existing.specialCodes.any { code ->
                    (kind in setOf("BIKE", "BKE") && (code.startsWith("BKE") || code.startsWith("BIKE"))) ||
                        (kind in setOf("WCMP", "WMP") && (code.startsWith("WCMP") || code.startsWith("WMP")))
                }
                if (!hasSameFamily) {
                    items[idx] = existing.copy(specialCodes = (existing.specialCodes + tag).distinct())
                }
            }
        }

        // LDM weight totals line: LIM BAG 10425 FRE 15986 POS 0 TRA 0
        val ldmTotalsRegex = Regex("""\bLIM\s+BAG\s+(\d+)\s+FRE\s+(\d+)\s+POS\s+(\d+)(?:\s+TRA\s+(\d+))?""")
        val totalsMatch = ldmTotalsRegex.find(joined)
        val bagWt = totalsMatch?.groupValues?.get(1)?.toIntOrNull()
        val freWt = totalsMatch?.groupValues?.get(2)?.toIntOrNull()
        val posWt = totalsMatch?.groupValues?.get(3)?.toIntOrNull()

        if (totalsMatch != null) {
            val traPart = totalsMatch.groupValues[4].takeIf { it.isNotEmpty() }?.let { " · TRA $it kg" } ?: ""
            notes += "LDM: BAG ${bagWt} kg · FRE ${freWt} kg · POS ${posWt} kg$traPart"

            val activeCargoCount = items.count { it.category == LoadCategory.CARGO || (it.uldType.isBulk && it.specialCodes.any { c -> c == "C" || c == "CX" }) }
            val activeBagCount = items.count { it.category == LoadCategory.BAGGAGE || it.uldType.isBulk }
            if ((freWt ?: 0) > 0 && activeCargoCount == 0) {
                warnings += "LDM reporta FRE $freWt kg pero no se detectaron ULDs de carga."
            }
            if ((bagWt ?: 0) > 0 && activeBagCount == 0) {
                warnings += "LDM reporta BAG $bagWt kg pero no se detectaron ULDs de equipaje."
            }
        }

        return if (bagWt != null || freWt != null || posWt != null || notes.isNotEmpty()) {
            LdmCrossCheck(
                bagWeightKg = bagWt,
                freightWeightKg = freWt,
                mailWeightKg = posWt,
                notes = notes.distinct(),
            )
        } else {
            null
        }
    }

    // =========================================================================
    // 2. Delta Air Lines CARGO BRD Parser
    // =========================================================================

    private fun parseCargoBrd(
        rawText: String,
        airline: Airline,
        peaStand: String?,
    ): ParsedLirResult {
        val lines = rawText.lines().map { unicodeDashRegex.replace(it, "-").trim() }.filter { it.isNotEmpty() }

        var flightNumber = ""
        var flightDate: String? = null
        var route: String? = null
        var etaLocal: String? = null
        var aircraftReg: String? = null

        val fltHeaderRegex = Regex("""\bFLT\s+(\d{2,4})/(\d{2}[A-Z]{3}\d{2,4})\s+([A-Z]{3})\s*[>-]+\s*([A-Z]{3})""")
        val jlccRegex = Regex(""">?JLCC(\d{2,4})/([A-Z]{3})<?""")
        // CARGO BRD row: ORG SKED ETD OUT OFF DST SKIN ETA ... — ETA is the second time after DST.
        val etaRowRegex = Regex("""^[A-Z]{3}\s+\d{4}\s+.*?\bLIM\s+\d{4}\s+(\d{4})\b""")

        for (line in lines) {
            val upper = line.uppercase()
            fltHeaderRegex.find(upper)?.let { m ->
                flightNumber = "DL${m.groupValues[1]}"
                flightDate = m.groupValues[2]
                route = "${m.groupValues[3]}-${m.groupValues[4]}"
            }
            if (flightNumber.isEmpty()) {
                jlccRegex.find(upper)?.let { m ->
                    flightNumber = "DL${m.groupValues[1]}"
                    route = route ?: "${m.groupValues[2]}-LIM"
                }
            }
            etaRowRegex.find(upper)?.let { m ->
                val rawEta = m.groupValues[1]
                etaLocal = "${rawEta.substring(0, 2)}:${rawEta.substring(2, 4)}"
            }
        }

        // Pre-pass left-column metrics (weight, mail, pieces and priority/transfer flags).
        val leftMetricsByPos = mutableMapOf<String, DeltaLeftMetrics>()
        val leftColumnRegex = Regex("""^(\d{1,2}[LRP]?|5[012]?)\s+((?:FR|LM|LB|LD|LG|PB|PD|PG|OB|OD|OG)/\d+.*)$""")

        val items = mutableListOf<UldItem>()
        val bulkItems = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val rightUldRegex = Regex("""(\d{1,2}[LRP]?)\s*/\s*([A-Z]{3}[A-Z0-9?\[\]]{3,9})\s*-\s*(.+)$""")
        val rightUldNoSlashRegex = Regex("""(\d{1,2}[LRP]?)\s+((?:AKE|AKY|AKH|PMC|PAG|PLA|P1P|P6P)[A-Z0-9?\[\]]{4,8})\s*-\s*(.+)$""")
        val rightBulkRegex = Regex("""(?:^|\|)\s*(5[012]?)\s*/\s*(.+)$""")

        var summaryMailLd3: Int? = null
        var summaryCargoPmc: Int? = null
        var summaryCargoPag: Int? = null
        var summaryCargoLd3: Int? = null
        var summaryBagsLd3: Int? = null
        var summaryEmptyUlds: Int? = null
        val summaryNotes = mutableListOf<String>()

        var itemIdx = 0
        for (line in lines) {
            val upper = line.uppercase()

            // Footer summary checks
            Regex("""\bMAIL:\s*(\d+)\s*LD3\b""").find(upper)?.let {
                summaryMailLd3 = it.groupValues[1].toIntOrNull()
            }
            Regex("""\bCARGO:\s*(.+)$""").find(upper)?.let { cargoMatch ->
                val cargoSummary = cargoMatch.groupValues[1]
                Regex("""(\d+)\s*PMC\b""").find(cargoSummary)?.let {
                    summaryCargoPmc = it.groupValues[1].toIntOrNull()
                }
                Regex("""(\d+)\s*PAG\b""").find(cargoSummary)?.let {
                    summaryCargoPag = it.groupValues[1].toIntOrNull()
                }
                Regex("""(\d+)\s*LD3\b""").find(cargoSummary)?.let {
                    summaryCargoLd3 = it.groupValues[1].toIntOrNull()
                }
            }
            Regex("""\bBAGS:\s*(\d+)\s*LD3\b""").find(upper)?.let {
                summaryBagsLd3 = it.groupValues[1].toIntOrNull()
            }
            if (upper.startsWith("EMPTY ULDS:")) {
                val emptyValue = upper.substringAfter(":").trim()
                if (!emptyValue.contains("NONE") && !emptyValue.contains("NIL")) {
                    summaryEmptyUlds = Regex("""(\d+)""").find(emptyValue)?.groupValues?.get(1)?.toIntOrNull()
                    if ((summaryEmptyUlds ?: 0) > 0) {
                        summaryNotes += "EMPTY ULDS: $summaryEmptyUlds ULD(s) vacío(s) — sumar equipo adicional en PEA."
                    }
                }
                continue
            }

            val parts = line.split('|').map { it.trim() }
            val leftPart = parts.firstOrNull().orEmpty()
            val rightPart = if (parts.size > 1) parts.drop(1).joinToString(" | ") else line

            // Extract left-column metrics when present
            leftColumnRegex.find(leftPart.uppercase())?.let { leftMatch ->
                val leftPos = leftMatch.groupValues[1]
                val leftMetrics = parseDeltaLeftMetrics(leftMatch.groupValues[2])
                leftMetricsByPos[leftPos] = leftMetrics
            }

            val uldMatch = rightUldRegex.find(rightPart.uppercase())
                ?: rightUldNoSlashRegex.find(rightPart.uppercase())
            if (uldMatch != null) {
                val pos = uldMatch.groupValues[1]
                val serial = uldMatch.groupValues[2]
                val desc = uldMatch.groupValues[3].trim()
                val leftMetrics = leftMetricsByPos[pos] ?: DeltaLeftMetrics()

                val parsed = buildDeltaUldItem(
                    index = itemIdx++,
                    position = pos,
                    serial = serial,
                    description = desc,
                    leftMetrics = leftMetrics,
                    rawLine = line,
                )
                items += parsed
                continue
            }

            val bulkMatch = rightBulkRegex.find(rightPart.uppercase())
            if (bulkMatch != null) {
                val pos = bulkMatch.groupValues[1]
                val desc = bulkMatch.groupValues[2].trim()
                val leftMetrics = leftMetricsByPos[pos] ?: DeltaLeftMetrics()

                if (desc == "NIL" || desc == "NONE") {
                    items += UldItem(
                        id = "dl_${itemIdx++}_$pos",
                        position = pos,
                        uldSerial = "NIL",
                        uldType = UldType.BULK,
                        category = LoadCategory.EMPTY_SLOT,
                        rawLine = line,
                    )
                } else {
                    val specialCodes = desc.split(whitespaceRegex, limit = 0)
                        .flatMap { it.split('*') }
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && it != "/" }
                        .toMutableList()
                    if (leftMetrics.bagPieces != null) specialCodes += "LB"
                    if (leftMetrics.mailKg != null) specialCodes += "LM"
                    if (leftMetrics.freightKg != null) specialCodes += "FR"
                    if (leftMetrics.hasPriority) specialCodes += "PRIO"
                    if (leftMetrics.hasTransfer) specialCodes += "XFR"
                    bulkItems += "$pos: $desc"
                    items += UldItem(
                        id = "dl_${itemIdx++}_$pos",
                        position = pos,
                        uldSerial = "BULK $pos",
                        uldType = UldType.BULK,
                        category = LoadCategory.MIXED_BULK,
                        pieces = leftMetrics.bagPieces,
                        specialCodes = specialCodes.distinct(),
                        rawLine = line,
                    )
                }
            }
        }

        // OCR fallback: a photo may split "50 /STROLLER" across lines and drop the bulk row.
        // The stroller still needs the bulk cart even when its position line is unreadable.
        val hasStroller = items.any { item ->
            item.specialCodes.any { it.contains("STROLLER", ignoreCase = true) }
        }
        if (!hasStroller &&
            Regex("""\bSTROLLER\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawText) &&
            !Regex("""\bSTROLLER\s*[:=]\s*(?:NONE|NIL)\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawText)
        ) {
            val strollerPieces = leftMetricsByPos["50"]?.bagPieces
            items += UldItem(
                id = "dl_${itemIdx++}_50",
                position = "50",
                uldSerial = "BULK 50",
                uldType = UldType.BULK,
                category = LoadCategory.MIXED_BULK,
                pieces = strollerPieces,
                specialCodes = listOf("STROLLER"),
                rawLine = "50 /STROLLER",
                confidence = 0.85f,
            )
            bulkItems += "50: STROLLER"
        }

        // Cross-check parsed counts against CARGO BRD footer summary
        val tempReport = GseCalculator.calculate(items)
        val summaryPalletCount = (summaryCargoPmc ?: 0) + (summaryCargoPag ?: 0)
        if (summaryPalletCount > 0 && summaryPalletCount != tempReport.largePalletCount) {
            val msg = "Resumen CARGO BRD indica $summaryPalletCount pallets (PMC/PAG), pero se leyeron ${tempReport.largePalletCount}."
            warnings += msg
            summaryNotes += msg
        }
        if (summaryCargoLd3 != null && summaryCargoLd3 != tempReport.akeCargoCount) {
            val msg = "Resumen CARGO BRD indica ${summaryCargoLd3} LD3 carga, pero se leyeron ${tempReport.akeCargoCount}."
            warnings += msg
            summaryNotes += msg
        }
        if (summaryBagsLd3 != null && summaryBagsLd3 != tempReport.containerDolliesBaggage) {
            val msg = "Resumen CARGO BRD indica ${summaryBagsLd3} LD3 equipaje, pero se leyeron ${tempReport.containerDolliesBaggage}."
            warnings += msg
            summaryNotes += msg
        }
        if (summaryMailLd3 != null && summaryMailLd3 != tempReport.containerDolliesMail) {
            val msg = "Resumen CARGO BRD indica ${summaryMailLd3} LD3 correo, pero se leyeron ${tempReport.containerDolliesMail}."
            warnings += msg
            summaryNotes += msg
        }
        if ((summaryEmptyUlds ?: 0) > 0) {
            val msg = "Resumen CARGO BRD reporta $summaryEmptyUlds ULD(s) vacío(s): sumar el equipo adicional que corresponda."
            warnings += msg
        }

        val ldmCrossCheck = if (
            summaryMailLd3 != null || summaryCargoPmc != null || summaryCargoLd3 != null || summaryBagsLd3 != null
        ) {
            LdmCrossCheck(
                summaryMailLd3 = summaryMailLd3,
                summaryCargoPmc = summaryCargoPmc,
                summaryCargoPag = summaryCargoPag,
                summaryCargoLd3 = summaryCargoLd3,
                summaryBagsLd3 = summaryBagsLd3,
                summaryEmptyUlds = summaryEmptyUlds,
                notes = summaryNotes.distinct(),
            )
        } else {
            null
        }

        if (flightNumber.isEmpty()) flightNumber = "DL"

        return ParsedLirResult(
            airline = airline,
            format = DocumentFormat.CARGO_BRD,
            flightNumber = flightNumber,
            flightDate = flightDate,
            aircraftReg = aircraftReg,
            aircraftType = null,
            route = route,
            etaLocal = etaLocal,
            peaStand = peaStand?.trim()?.takeIf { it.isNotEmpty() },
            items = items,
            bulkItems = bulkItems,
            ldmCrossCheck = ldmCrossCheck,
            warnings = warnings,
            rawText = rawText,
            gseReport = tempReport,
        )
    }

    private data class DeltaLeftMetrics(
        val freightKg: Int? = null,
        val mailKg: Int? = null,
        val bagPieces: Int? = null,
        val hasPriority: Boolean = false,
        val hasTransfer: Boolean = false,
    )

    private fun parseDeltaLeftMetrics(metricsText: String): DeltaLeftMetrics {
        var freightKg: Int? = null
        var mailKg: Int? = null
        var bagPieces = 0
        var hasBagPieces = false
        var hasPriority = false
        var hasTransfer = false

        Regex("""\b(FR|LM|LB|LD|LG|PB|PD|PG|OB|OD|OG)/(\d+)\b""")
            .findAll(metricsText.uppercase())
            .forEach { match ->
                val code = match.groupValues[1]
                val value = match.groupValues[2].toIntOrNull() ?: return@forEach
                when (code) {
                    "FR" -> freightKg = (freightKg ?: 0) + value
                    "LM" -> mailKg = (mailKg ?: 0) + value
                    "PB", "PD", "PG" -> {
                        hasPriority = true
                        bagPieces += value
                        hasBagPieces = true
                    }
                    "OB", "OD", "OG" -> {
                        hasTransfer = true
                        bagPieces += value
                        hasBagPieces = true
                    }
                    else -> {
                        bagPieces += value
                        hasBagPieces = true
                    }
                }
            }

        return DeltaLeftMetrics(
            freightKg = freightKg,
            mailKg = mailKg,
            bagPieces = if (hasBagPieces) bagPieces else null,
            hasPriority = hasPriority,
            hasTransfer = hasTransfer,
        )
    }

    private fun buildDeltaUldItem(
        index: Int,
        position: String,
        serial: String,
        description: String,
        leftMetrics: DeltaLeftMetrics,
        rawLine: String,
    ): UldItem {
        val descUpper = description.uppercase()
        val uldType = UldType.fromSerial(serial)

        val isPriority = descUpper.contains("PRIO") || leftMetrics.hasPriority
        val isTransfer = descUpper.contains("XFR") || leftMetrics.hasTransfer
        val isManual = descUpper.contains("MAN")
        val isMailDesc = descUpper.contains("POSTAL") || descUpper.contains("MAIL")
        val isCargoDesc = descUpper.contains("CARGA") || descUpper.contains("CARGO") ||
            descUpper.trim() == "C" || descUpper.trim().startsWith("C.")
        val isEmptyUld = descUpper.contains("EMPTY") || descUpper.contains("VACIO") || descUpper.contains("VACÍO")
        val isCargo = isCargoDesc || leftMetrics.freightKg != null
        val isMail = isMailDesc || leftMetrics.mailKg != null

        val category = when {
            isCargo -> LoadCategory.CARGO
            isMail -> LoadCategory.MAIL
            isEmptyUld -> LoadCategory.EMPTY_ULD
            else -> LoadCategory.BAGGAGE
        }

        val codes = mutableListOf<String>()
        if (isCargo) codes += "CARGA"
        if (leftMetrics.freightKg != null) codes += "FR"
        if (isMail) codes += "POSTALES"
        if (leftMetrics.mailKg != null) codes += "LM"
        if (isPriority) codes += "PRIO"
        if (descUpper.contains("LCL")) codes += "LCL"
        if (isTransfer) codes += "XFR"
        if (isManual) codes += "MAN"
        if (descUpper.contains("WCHR")) codes += "WCHR"

        val confidence = if ('?' in serial || '[' in serial || ']' in serial || '*' in serial) 0.7f else 1.0f

        return UldItem(
            id = "dl_${index}_$position",
            position = position,
            uldSerial = serial,
            uldType = uldType,
            category = category,
            grossWeightKg = leftMetrics.freightKg ?: leftMetrics.mailKg,
            pieces = leftMetrics.bagPieces,
            isPriority = isPriority,
            isTransfer = isTransfer,
            isMail = category == LoadCategory.MAIL,
            isManual = isManual,
            specialCodes = codes.distinct(),
            rawLine = rawLine,
            confidence = confidence,
        )
    }

    // =========================================================================
    // 3. Air Canada OFFLOAD INSTRUCTIONS Parser
    // =========================================================================

    private data class AcCellMatch(
        val position: String,
        val serial: String,
        val isNil: Boolean,
        val inlineSlice: String,
    )

    private fun parseOffloadInstructions(
        rawText: String,
        airline: Airline,
        peaStand: String?,
    ): ParsedLirResult {
        val cleanedLines = rawText.lines()
            .map { unicodeDashRegex.replace(it, "-").trim() }
            .map { it.replace(Regex("""\bD\s+O\s+O\s+R\b"""), "").trim() }
            .filter { it.isNotEmpty() && !isAirCanadaNoiseLine(it) }

        var flightNumber = ""
        var flightDate: String? = null
        var etaLocal: String? = null
        var route: String? = null
        var aircraftReg: String? = null
        var aircraftType: String? = null

        val flightRegex = Regex("""\b(AC\s*\d{2,4})\b""")
        val dateRegex = Regex("""\b(\d{2}[A-Z]{3}\d{4})\b""")
        val etaRegex = Regex("""\bARR\s+(\d{2}:\d{2})\b""")
        val routeRegex = Regex("""\b([A-Z]{3})\s*-\s*\*?([A-Z]{3})\*?""")
        val finRegex = Regex("""\bFIN\s*\d+\s+([A-Z0-9-]{4,7})\s+([AB]\d{3}[A-Z0-9]?)\b""")

        for (line in cleanedLines) {
            val upper = line.uppercase()
            if (flightNumber.isEmpty()) {
                flightRegex.find(upper)?.let { flightNumber = it.groupValues[1].replace(" ", "") }
            }
            if (flightDate == null) {
                dateRegex.find(upper)?.let { flightDate = it.groupValues[1] }
            }
            if (etaLocal == null) {
                etaRegex.find(upper)?.let { etaLocal = it.groupValues[1] }
            }
            if (route == null) {
                routeRegex.find(upper)?.let { route = "${it.groupValues[1]}-${it.groupValues[2]}" }
            }
            if (aircraftReg == null) {
                finRegex.find(upper)?.let {
                    aircraftReg = it.groupValues[1]
                    aircraftType = it.groupValues[2]
                }
            }
        }

        // Normalize OCR vertical splits where position sits alone on a line above NIL/ULD
        val mergedLines = mutableListOf<String>()
        var idx = 0
        while (idx < cleanedLines.size) {
            val current = cleanedLines[idx]
            if (Regex("""^\d{2}[LRP]?$""").matches(current.uppercase()) &&
                current.uppercase() !in bulkPositions &&
                idx + 1 < cleanedLines.size &&
                Regex("""^(?:NIL|(?:PLA|PMC|PAG|P1P|P6P|PAJ|AKE|AKY|AKH|AKN|RKN)[A-Z0-9?*]{4,9})\b""")
                    .containsMatchIn(cleanedLines[idx + 1].uppercase())
            ) {
                mergedLines += "$current ${cleanedLines[idx + 1]}"
                idx += 2
            } else {
                mergedLines += current
                idx++
            }
        }

        val cellHeaderRegex = Regex(
            """(?<![A-Z0-9])(\d{2}[LRP]?)\s+(NIL\b|(?:PLA|PMC|PAG|P1P|P6P|PAJ|AKE|AKY|AKH|AKN|RKN)[A-Z0-9?*]{4,9})""",
        )
        val detailBlockRegex = Regex(
            """(?:[\[({]?\s*(BF|BB|BT|BY|B|C|M)\s*[\])}]?\s+\d+\s*/\s*\d+\s*kg[^A-Z\[]*(?:\d{1,3}\s*%)?(?:\s*\|?\s*(?:PRIO|LOC\s*\d+))*)""",
            RegexOption.IGNORE_CASE,
        )
        val bulkLineRegex = Regex("""^(?:-\s*)?(BLK|CD|BCG)\b(.*)$""", RegexOption.IGNORE_CASE)

        val items = mutableListOf<UldItem>()
        val bulkSubLines = mutableListOf<String>()
        var currentBulkPos = "51"
        var inBulkSection = false
        var itemIdx = 0

        var lineIndex = 0
        while (lineIndex < mergedLines.size) {
            val line = mergedLines[lineIndex]
            val upper = line.uppercase()

            if (upper == "[BLK]" || upper == "BLK" || upper == "51" || upper == "52" || upper.contains("PAGE 2")) {
                if (upper == "51" || upper == "52") currentBulkPos = upper
                if (upper.contains("BLK") || upper == "51" || upper == "52") inBulkSection = true
                lineIndex++
                continue
            }

            if (bulkLineRegex.matches(line)) {
                inBulkSection = true
                bulkSubLines += line.removePrefix("-").trim()
                lineIndex++
                continue
            }

            if (inBulkSection) {
                if (upper == "NIL" || upper == "$currentBulkPos NIL") {
                    items += UldItem(
                        id = "ac_${itemIdx++}_$currentBulkPos",
                        position = currentBulkPos,
                        uldSerial = "NIL",
                        uldType = UldType.BULK,
                        category = LoadCategory.EMPTY_SLOT,
                        rawLine = line,
                    )
                }
                lineIndex++
                continue
            }

            val matches = cellHeaderRegex.findAll(upper).toList()
            if (matches.isEmpty()) {
                lineIndex++
                continue
            }

            // Build cell slices on this line
            val cells = matches.mapIndexed { mIdx, m ->
                val sliceStart = m.range.last + 1
                val sliceEnd = if (mIdx + 1 < matches.size) matches[mIdx + 1].range.first else line.length
                val inlineSlice = line.substring(sliceStart.coerceAtMost(line.length), sliceEnd.coerceAtMost(line.length)).trim()
                val token2 = m.groupValues[2]
                AcCellMatch(
                    position = m.groupValues[1],
                    serial = if (token2 == "NIL") "NIL" else token2,
                    isNil = token2 == "NIL",
                    inlineSlice = inlineSlice,
                )
            }

            val nonNilCells = cells.filter { !it.isNil }
            val needsLookahead = nonNilCells.isNotEmpty() && nonNilCells.all { cell ->
                !detailBlockRegex.containsMatchIn(cell.inlineSlice) &&
                    !Regex("""\d+\s*/\s*\d+\s*kg""", RegexOption.IGNORE_CASE).containsMatchIn(cell.inlineSlice)
            }

            val lookaheadSlices = mutableListOf<String>()
            if (needsLookahead) {
                var probe = lineIndex + 1
                while (probe < mergedLines.size && lookaheadSlices.size < nonNilCells.size) {
                    val nextLine = mergedLines[probe]
                    val nextUpper = nextLine.uppercase()
                    if (cellHeaderRegex.containsMatchIn(nextUpper) ||
                        nextUpper.startsWith("[") ||
                        bulkLineRegex.matches(nextLine) ||
                        nextUpper == "51"
                    ) {
                        break
                    }
                    val foundBlocks = detailBlockRegex.findAll(nextLine).map { it.value.trim() }.toList()
                    if (foundBlocks.isNotEmpty()) {
                        lookaheadSlices += foundBlocks
                    } else if (lookaheadSlices.isNotEmpty()) {
                        // Append trailing PRIO / LOC tokens on a subsequent row if split across lines
                        val locOrPrio = Regex("""(?:PRIO|LOC\s*\d+)""", RegexOption.IGNORE_CASE)
                            .findAll(nextLine)
                            .map { it.value.trim() }
                            .toList()
                        if (locOrPrio.size == lookaheadSlices.size) {
                            for (k in locOrPrio.indices) {
                                lookaheadSlices[k] = "${lookaheadSlices[k]} | ${locOrPrio[k]}"
                            }
                        } else {
                            break
                        }
                    }
                    probe++
                }
            }

            var lookaheadCursor = 0
            for (cell in cells) {
                if (cell.isNil) {
                    items += UldItem(
                        id = "ac_${itemIdx++}_${cell.position}",
                        position = cell.position,
                        uldSerial = "NIL",
                        uldType = if (cell.position.endsWith("P")) UldType.OTHER_PALLET else UldType.OTHER_CONTAINER,
                        category = LoadCategory.EMPTY_SLOT,
                        rawLine = line,
                    )
                } else {
                    val detailText = if (needsLookahead && lookaheadCursor < lookaheadSlices.size) {
                        "${cell.inlineSlice} ${lookaheadSlices[lookaheadCursor++]}"
                    } else {
                        cell.inlineSlice
                    }
                    items += buildAirCanadaUldItem(
                        index = itemIdx++,
                        position = cell.position,
                        serial = cell.serial,
                        detailText = detailText,
                        rawLine = line,
                    )
                }
            }

            lineIndex++
        }

        if (bulkSubLines.isNotEmpty()) {
            var totalPieces = 0
            var totalWeight = 0
            var hasPieces = false
            var hasWeight = false
            val codes = mutableListOf<String>()

            for (sub in bulkSubLines) {
                val subUpper = sub.uppercase()
                Regex("""(\d+)\s*/\s*(\d+)\s*kg""", RegexOption.IGNORE_CASE).find(sub)?.let { m ->
                    totalPieces += m.groupValues[1].toIntOrNull() ?: 0
                    totalWeight += m.groupValues[2].toIntOrNull() ?: 0
                    hasPieces = true
                    hasWeight = true
                }
                if (Regex("""\bGB\b""").containsMatchIn(subUpper)) codes += "GB"
                if (Regex("""\bDOC\b""").containsMatchIn(subUpper)) codes += "DOC"
                if (subUpper.contains("INM MAIL")) {
                    codes += "INM MAIL"
                    codes += "MAIL"
                } else if (Regex("""\bMAIL\b""").containsMatchIn(subUpper)) {
                    codes += "MAIL"
                }
                if (Regex("""\bBT\b""").containsMatchIn(subUpper)) codes += "BT"
                if (Regex("""\bINT\b""").containsMatchIn(subUpper)) codes += "INT"
                if (Regex("""\bLIM\s+C\b""").containsMatchIn(subUpper)) codes += "C"
            }

            items += UldItem(
                id = "ac_${itemIdx}_$currentBulkPos",
                position = currentBulkPos,
                uldSerial = "BLK $currentBulkPos",
                uldType = UldType.BULK,
                category = LoadCategory.MIXED_BULK,
                grossWeightKg = if (hasWeight) totalWeight else null,
                pieces = if (hasPieces) totalPieces else null,
                isTransfer = codes.any { it == "BT" || it == "INT" },
                isMail = codes.any { it.contains("MAIL") },
                specialCodes = codes.distinct(),
                rawLine = bulkSubLines.joinToString("\n"),
            )
        }

        if (flightNumber.isEmpty()) flightNumber = "AC"

        return ParsedLirResult(
            airline = airline,
            format = DocumentFormat.OFFLOAD_INSTRUCTIONS,
            flightNumber = flightNumber,
            flightDate = flightDate,
            aircraftReg = aircraftReg,
            aircraftType = aircraftType,
            route = route,
            etaLocal = etaLocal,
            peaStand = peaStand?.trim()?.takeIf { it.isNotEmpty() },
            items = items,
            bulkItems = bulkSubLines,
            ldmCrossCheck = null,
            warnings = emptyList(),
            rawText = rawText,
            gseReport = GseCalculator.calculate(emptyList()),
        )
    }

    private fun buildAirCanadaUldItem(
        index: Int,
        position: String,
        serial: String,
        detailText: String,
        rawLine: String,
    ): UldItem {
        val upper = detailText.uppercase()
        val uldType = UldType.fromSerial(serial)

        val pcsWtMatch = Regex("""(\d+)\s*/\s*(\d+)\s*kg""", RegexOption.IGNORE_CASE).find(upper)
        val pieces = pcsWtMatch?.groupValues?.get(1)?.toIntOrNull()
        val weight = pcsWtMatch?.groupValues?.get(2)?.toIntOrNull()
        val fillPct = Regex("""(\d{1,3})\s*%""").find(upper)?.groupValues?.get(1)?.toIntOrNull()

        val catToken = Regex("""[\[({]\s*(BF|BB|BT|BY|B|C|M)\s*[\])}]""").find(upper)?.groupValues?.get(1)
            ?: Regex("""(?:^|\||\s)(BF|BB|BT|BY|B|C)\b(?=\s+\d+/\d+)""").find(upper)?.groupValues?.get(1)

        var confidence = 1.0f
        val category = when {
            upper.contains("MAIL") || catToken == "M" -> LoadCategory.MAIL
            catToken == "C" -> LoadCategory.CARGO
            catToken in setOf("BF", "BB", "BT", "BY", "B") -> LoadCategory.BAGGAGE
            uldType.isLargePallet -> {
                confidence = 0.75f
                LoadCategory.CARGO
            }
            else -> {
                confidence = 0.75f
                LoadCategory.BAGGAGE
            }
        }

        val isPriority = catToken == "BF" || upper.contains("PRIO")
        val isTransfer = catToken == "BT" || upper.contains("XFR")

        val codes = mutableListOf<String>()
        if (catToken != null) codes += catToken
        if (isPriority) codes += "PRIO"
        if (isTransfer) codes += "XFR"
        if (category == LoadCategory.MAIL) codes += "MAIL"
        Regex("""\bLOC\s*(\d+)\b""").find(upper)?.let { codes += "LOC ${it.groupValues[1]}" }

        return UldItem(
            id = "ac_${index}_$position",
            position = position,
            uldSerial = serial,
            uldType = uldType,
            category = category,
            grossWeightKg = weight,
            pieces = pieces,
            fillPercent = fillPct,
            isPriority = isPriority,
            isTransfer = isTransfer,
            isMail = category == LoadCategory.MAIL,
            specialCodes = codes.distinct(),
            rawLine = rawLine,
            confidence = confidence,
        )
    }

    private fun isAirCanadaNoiseLine(line: String): Boolean {
        val upper = line.uppercase()
        return upper.contains("AIRCRAFT LOADED IN ACCORDANCE") ||
            upper.contains("APPAREIL CHARGE") ||
            upper.contains("WEIGHT AND BALANCE") ||
            upper.contains("MASSE ET CENTRAGE") ||
            upper.contains("CARGO COMPARTMENTS") ||
            upper.contains("SOUTES A FRET") ||
            upper.contains("CONTACT LOAD PRIOR") ||
            upper.contains("WATER PLAN") ||
            upper.contains("BROKEN/ U/S") ||
            upper.contains("SPECIAL INSTRUCTIONS") ||
            upper.contains("ALL TIMES IN LOCAL") ||
            upper.contains("ALL WEIGHTS IN KG") ||
            upper == "LOAD AGENT"
    }

    // =========================================================================
    // 4. Generic Fallback LIR Parser
    // =========================================================================

    private fun parseGenericLir(
        rawText: String,
        airline: Airline,
        peaStand: String?,
    ): ParsedLirResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val items = mutableListOf<UldItem>()
        val bulkItems = mutableListOf<String>()

        val uldRegex = Regex("""(?:(\d{1,2}[LRP]?)\s*[/.:\s-]+)?((?:PMC|PAG|PLA|P1P|P6P|PAJ|AKE|AKY|AKH|AKN|RKN)[A-Z0-9?\[\]]{3,8})\b""")
        val bulkRegex = Regex("""^(?:-\s*)?(5[012]?|BULK|BLK)\b\s*[/.:\s-]*(.*)$""", RegexOption.IGNORE_CASE)

        var idx = 0
        for (line in lines) {
            val upper = line.uppercase()
            val uldMatch = uldRegex.find(upper)
            if (uldMatch != null) {
                val pos = uldMatch.groupValues[1].ifEmpty { "${idx + 1}" }
                val serial = uldMatch.groupValues[2]
                val uldType = UldType.fromSerial(serial)
                val category = when {
                    upper.contains("MAIL") || upper.contains("POSTAL") || Regex("""/M\b|\bM\b""").containsMatchIn(upper) -> LoadCategory.MAIL
                    upper.contains("CARGA") || upper.contains("CARGO") || Regex("""/CX?\b|\[C\]|\bC\b""").containsMatchIn(upper) -> LoadCategory.CARGO
                    upper.contains("EMPTY") || upper.contains("VACIO") || upper.contains("VACÍO") || upper.endsWith("/X") -> LoadCategory.EMPTY_ULD
                    else -> LoadCategory.BAGGAGE
                }
                val isPriority = upper.contains("PRIO") || Regex("""\bBF[01O]?\b""").containsMatchIn(upper)
                val isTransfer = upper.contains("XFR") || Regex("""\bBT[0-9]?\b""").containsMatchIn(upper)

                items += UldItem(
                    id = "gen_${idx++}_$pos",
                    position = pos,
                    uldSerial = serial,
                    uldType = uldType,
                    category = category,
                    isPriority = isPriority,
                    isTransfer = isTransfer,
                    isMail = category == LoadCategory.MAIL,
                    specialCodes = listOfNotNull(
                        if (isPriority) "PRIO" else null,
                        if (isTransfer) "XFR" else null,
                        if (category == LoadCategory.MAIL) "MAIL" else null,
                    ),
                    rawLine = line,
                    confidence = 0.85f,
                )
                continue
            }

            val bulkMatch = bulkRegex.find(upper)
            if (bulkMatch != null) {
                val pos = bulkMatch.groupValues[1].let { if (it == "BULK" || it == "BLK") "51" else it }
                val rest = bulkMatch.groupValues[2].trim()
                if (rest == "NIL" || rest == "NONE") {
                    items += UldItem(
                        id = "gen_${idx++}_$pos",
                        position = pos,
                        uldSerial = "NIL",
                        uldType = UldType.BULK,
                        category = LoadCategory.EMPTY_SLOT,
                        rawLine = line,
                    )
                } else {
                    bulkItems += "$pos: $rest"
                    items += UldItem(
                        id = "gen_${idx++}_$pos",
                        position = pos,
                        uldSerial = "BULK $pos",
                        uldType = UldType.BULK,
                        category = LoadCategory.MIXED_BULK,
                        specialCodes = rest.split(whitespaceRegex).filter { it.isNotEmpty() },
                        rawLine = line,
                    )
                }
            }
        }

        val flightRegex = Regex("""\b([A-Z]{2}\d{2,4})\b""")
        val flight = flightRegex.find(rawText.uppercase())?.groupValues?.get(1)
            ?: if (airline != Airline.UNKNOWN) airline.code else "LIR"

        return ParsedLirResult(
            airline = airline,
            format = DocumentFormat.GENERIC_LIR,
            flightNumber = flight,
            peaStand = peaStand?.trim()?.takeIf { it.isNotEmpty() },
            items = items,
            bulkItems = bulkItems,
            warnings = if (items.isEmpty()) listOf("No se reconocieron posiciones ULD en el texto ingresado.") else emptyList(),
            rawText = rawText,
            gseReport = GseCalculator.calculate(emptyList()),
        )
    }
}
