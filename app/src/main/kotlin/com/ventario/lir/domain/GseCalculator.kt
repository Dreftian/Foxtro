package com.ventario.lir.domain

import kotlin.math.min

/**
 * Computes Ground Support Equipment (GSE) requirements and Talma / LAP operational alerts
 * from parsed [UldItem] entries and optional station [InventoryConfig].
 */
object GseCalculator {

    private val dgrCodes = setOf("ICE", "ELM", "REQ", "RNG")
    private val pharmaColdCodes = setOf("CRT", "PIL", "XPH", "PER", "COI")

    fun calculate(
        items: List<UldItem>,
        inventoryConfig: InventoryConfig = InventoryConfig(),
    ): GseRequirementReport {
        val activeItems = items.filter { it.category != LoadCategory.EMPTY_SLOT }

        val largePallets = activeItems.filter { it.uldType.isLargePallet }
        val fullSizePallets = largePallets.filter { it.uldType.isFullSizePallet }
        val narrowPallets = largePallets.filter { it.uldType.isNarrowPallet }
        val ld3Items = activeItems.filter { it.uldType.isLd3Container }
        val bulkActiveItems = activeItems.filter { it.uldType.isBulk }

        val mixedCargoBulk = bulkActiveItems.filter { item ->
            val codes = item.specialCodes.map { it.uppercase() }
            val hasBaggageMarker = codes.any {
                it in setOf("B", "BB", "BF", "BC", "BY", "GB", "LCL", "PRIO", "XFR") ||
                    it.startsWith("BB") || it.startsWith("BF") || it.startsWith("BY") ||
                    it.startsWith("LB") || it.startsWith("LD") || it.startsWith("LG") ||
                    it.startsWith("OB") || it.startsWith("OD") || it.startsWith("OG") ||
                    it.startsWith("PB") || it.startsWith("PD") || it.startsWith("PG")
            }
            val hasCargoDocMailMarker = codes.any {
                it in setOf("C", "CX", "MAIL", "INM MAIL", "LM", "FR", "POSTALES") ||
                    it.startsWith("C.")
            }
            hasBaggageMarker && hasCargoDocMailMarker
        }

        val akeCargoItems = ld3Items.filter { it.category == LoadCategory.CARGO }
        val baggageContainers = ld3Items.filter { it.category == LoadCategory.BAGGAGE }
        val mailContainers = ld3Items.filter { it.category == LoadCategory.MAIL }
        val emptyContainers = ld3Items.filter { it.category == LoadCategory.EMPTY_ULD }
        val emptyUldCount = activeItems.count { it.category == LoadCategory.EMPTY_ULD }

        val fullDoublePalletItems = largePallets.filter { it.palletUnits > 1 }
        val fullDoublePalletCount = fullDoublePalletItems.size
        val largePalletCount = largePallets.sumOf { it.palletUnits }
        val fullPalletCount = fullSizePallets.size
        val narrowPalletCount = narrowPallets.size
        val akeCargoCount = akeCargoItems.size

        // Talma / LAP practice: full PMC/PAG pallets ride on standard dollies; PLA half-pallets
        // and pairs of AKE/AKY cargo containers need the full-lock dolly.
        // A KLM/AF FULL DPL item is two pallet units but still one large dolly.
        val palletDolliesForPallets = largePallets.size
        val palletDolliesForAkeCargo = (akeCargoCount + 1) / 2
        val palletDolliesForNarrowPallets = narrowPalletCount
        val palletDolliesForFullPallets = fullPalletCount
        val palletDolliesStandardRequired = fullPalletCount
        val palletDolliesFullLocksRequired = narrowPalletCount + palletDolliesForAkeCargo

        val hasOddAkeCargo = akeCargoCount % 2 == 1
        val oddAkeCargoItem = if (hasOddAkeCargo) akeCargoItems.lastOrNull() else null

        val akeCargoPairs = akeCargoItems.chunked(2).mapIndexed { index, pair ->
            AkeCargoPair(
                pairIndex = index + 1,
                first = pair[0],
                second = pair.getOrNull(1),
                isOddSingle = pair.size == 1,
            )
        }

        val containerDolliesBaggage = baggageContainers.size
        val containerDolliesMail = mailContainers.size
        val containerDolliesRequired = containerDolliesBaggage + containerDolliesMail + emptyContainers.size

        val dollyLoadedContainers = baggageContainers + mailContainers + emptyContainers
        val containerDolliesPriority = dollyLoadedContainers.count { it.isPriority }
        val containerDolliesTransfer = dollyLoadedContainers.count { it.isTransfer }

        val bulkCartsRequired = if (bulkActiveItems.isNotEmpty()) 1 else 0
        val bulkCartsRecommended = if (mixedCargoBulk.isNotEmpty()) 2 else bulkCartsRequired

        val alerts = mutableListOf<GseAlert>()

        // 1. Inventory checks: standard covers PMC/PAG; full-lock covers PLA and AKE/AKY pairs.
        var standardFallback = 0
        var inventoryDeficitCritical = false

        val fullLockAvailable = inventoryConfig.fullLockPalletDolliesAvailable
        val standardAvailable = inventoryConfig.standardPalletDolliesAvailable
        if (fullLockAvailable != null || standardAvailable != null) {
            val safeFullLockAvail = (fullLockAvailable ?: palletDolliesFullLocksRequired).coerceAtLeast(0)
            val safeStandardAvail = (standardAvailable ?: palletDolliesStandardRequired).coerceAtLeast(0)

            val fullLockShortfall = (palletDolliesFullLocksRequired - safeFullLockAvail).coerceAtLeast(0)
            val standardShortfall = (palletDolliesStandardRequired - safeStandardAvail).coerceAtLeast(0)
            val fullLockSurplus = (safeFullLockAvail - palletDolliesFullLocksRequired).coerceAtLeast(0)
            val standardCoveredByFullLock = min(standardShortfall, fullLockSurplus)
            val uncoveredStandard = standardShortfall - standardCoveredByFullLock

            if (fullLockShortfall > 0) {
                inventoryDeficitCritical = true
                alerts += GseAlert(
                    severity = AlertSeverity.CRITICAL,
                    title = "Déficit crítico de Porta Palets c/ seguros",
                    message = "Se requieren $palletDolliesFullLocksRequired Porta Palet(s) con todos los seguros " +
                        "($narrowPalletCount PLA + $palletDolliesForAkeCargo par(es) por $akeCargoCount AKE/AKY de carga) " +
                        "y solo hay $safeFullLockAvail disponible(s); faltan $fullLockShortfall. " +
                        "El Porta Palet estándar NO puede cubrir PLA ni AKE/AKY de carga.",
                    relatedPositions = (narrowPallets + akeCargoItems).map { it.position },
                )
            }

            if (uncoveredStandard > 0) {
                inventoryDeficitCritical = true
                alerts += GseAlert(
                    severity = AlertSeverity.CRITICAL,
                    title = "Déficit crítico de Porta Palets estándar",
                    message = "Se requieren $palletDolliesStandardRequired Porta Palet(s) estándar para pallets " +
                        "completos PMC/PAG y hay $safeStandardAvail disponible(s); faltan $uncoveredStandard.",
                    relatedPositions = fullSizePallets.map { it.position },
                )
            } else if (standardCoveredByFullLock > 0) {
                standardFallback = standardCoveredByFullLock
                alerts += GseAlert(
                    severity = AlertSeverity.WARNING,
                    title = "Contingencia: full-lock para pallets completos",
                    message = "Faltan $standardShortfall Porta Palet(s) estándar. Usar $standardCoveredByFullLock " +
                        "Porta Palet(s) con seguros para pallets completos PMC/PAG verificando topes; " +
                        "nunca para AKE/AKY de carga.",
                    relatedPositions = fullSizePallets.map { it.position },
                )
            }
        }

        val containerAvail = inventoryConfig.containerDolliesAvailable
        if (containerAvail != null && containerAvail.coerceAtLeast(0) < containerDolliesRequired) {
            inventoryDeficitCritical = true
            val missing = containerDolliesRequired - containerAvail.coerceAtLeast(0)
            alerts += GseAlert(
                severity = AlertSeverity.CRITICAL,
                title = "Déficit de Dollys en PEA",
                message = "Se requieren $containerDolliesRequired dollys y hay ${containerAvail.coerceAtLeast(0)} disponibles (faltan $missing).",
                relatedPositions = dollyLoadedContainers.map { it.position },
            )
        }

        val bulkAvail = inventoryConfig.bulkCartsAvailable
        if (bulkAvail != null && bulkAvail.coerceAtLeast(0) < bulkCartsRequired) {
            inventoryDeficitCritical = true
            alerts += GseAlert(
                severity = AlertSeverity.CRITICAL,
                title = "Déficit de Carretas Bulk en PEA",
                message = "Se requiere $bulkCartsRequired carreta(s) bulk y hay ${bulkAvail.coerceAtLeast(0)} disponible(s).",
                relatedPositions = bulkActiveItems.map { it.position },
            )
        }

        // 2. Odd AKE cargo alert
        if (hasOddAkeCargo && oddAkeCargoItem != null) {
            alerts += GseAlert(
                severity = AlertSeverity.WARNING,
                title = "AKE de carga impar",
                message = "AKE de carga impar: queda 1 AKE de carga suelto (${oddAkeCargoItem.position}/${oddAkeCargoItem.uldSerial}) que ocupa 1 Porta Palet con todos los seguros propio (1/2 ocupado).",
                relatedPositions = listOf(oddAkeCargoItem.position),
            )
        }

        // 2b. FULL DPL: two complete pallets on a single large dolly
        if (fullDoublePalletCount > 0) {
            val labels = fullDoublePalletItems.joinToString(", ") { "${it.position}/${it.uldSerial}" }
            alerts += GseAlert(
                severity = AlertSeverity.INFO,
                title = "FULL DPL · dolly grande",
                message = "$fullDoublePalletCount posición(es) FULL DPL de KLM/Air France ($labels): " +
                    "cada una equivale a 2 pallets completos y se traslada en 1 dolly grande " +
                    "(1 Porta Palet estándar). No sumes un segundo porta-palet.",
                relatedPositions = fullDoublePalletItems.map { it.position },
            )
        }

        // 3. Mail / Postales in container dollies
        if (containerDolliesMail > 0) {
            val mailLabels = mailContainers.joinToString(", ") { "${it.position}/${it.uldSerial}" }
            alerts += if (inventoryConfig.dedicateMailDolly) {
                GseAlert(
                    severity = AlertSeverity.INFO,
                    title = "Dolly dedicado para Correo / Postales",
                    message = "Separar $containerDolliesMail dolly(s) dedicado(s) exclusivo(s) para correo ($mailLabels) del total de $containerDolliesRequired dollys para despacho directo postal/aduana.",
                    relatedPositions = mailContainers.map { it.position },
                )
            } else {
                GseAlert(
                    severity = AlertSeverity.INFO,
                    title = "Correo en Dollys (MAIL / POSTALES)",
                    message = "$containerDolliesMail contenedor(es) de correo ($mailLabels) sumado(s) al total de $containerDolliesRequired dollys.",
                    relatedPositions = mailContainers.map { it.position },
                )
            }
        }

        // 4. Special ramp alerts: STROLLER, WCHR/WCMP, BKE/BIKE, Mixed Bulk, PRIO, XFR, DGR/Pharma
        val strollerItems = activeItems.filter { item ->
            item.specialCodes.any { it.contains("STROLLER", ignoreCase = true) }
        }
        if (strollerItems.isNotEmpty()) {
            alerts += GseAlert(
                severity = AlertSeverity.WARNING,
                title = "Coche de bebé (STROLLER)",
                message = "STROLLER en bodega ${strollerItems.joinToString(", ") { it.position }} — coordinar entrega rápida en puerta/puente.",
                relatedPositions = strollerItems.map { it.position },
            )
        }

        val wheelchairItems = activeItems.filter { item ->
            item.specialCodes.any { code ->
                code.contains("WCHR", ignoreCase = true) ||
                    code.contains("WCMP", ignoreCase = true) ||
                    code.startsWith("WMP", ignoreCase = true)
            }
        }
        if (wheelchairItems.isNotEmpty()) {
            alerts += GseAlert(
                severity = AlertSeverity.WARNING,
                title = "Silla de ruedas (WCHR / WCMP)",
                message = "Silla de ruedas detectada en ${wheelchairItems.joinToString(", ") { "${it.position} (${it.uldSerial})" }} — entrega prioritaria en puerta.",
                relatedPositions = wheelchairItems.map { it.position },
            )
        }

        val bikeItems = activeItems.filter { item ->
            item.specialCodes.any { code ->
                code.startsWith("BKE", ignoreCase = true) || code.startsWith("BIKE", ignoreCase = true)
            }
        }
        if (bikeItems.isNotEmpty()) {
            alerts += GseAlert(
                severity = AlertSeverity.INFO,
                title = "Bicicleta / Sobredimensionado (BKE)",
                message = "Bicicleta declarada en ${bikeItems.joinToString(", ") { "${it.position} (${it.uldSerial})" }} — verificar espacio en dolly.",
                relatedPositions = bikeItems.map { it.position },
            )
        }

        val companyEquipmentBulk = bulkActiveItems.filter { item ->
            item.specialCodes.any { code ->
                val upper = code.uppercase()
                upper == "E" || upper.startsWith("E.") || upper == "CSU" || upper.startsWith("CSU.")
            }
        }
        if (companyEquipmentBulk.isNotEmpty()) {
            alerts += GseAlert(
                severity = AlertSeverity.INFO,
                title = "Equipo de compañía en Bulk (E / COMAT)",
                message = "Bodega ${companyEquipmentBulk.joinToString(", ") { it.position }} incluye equipo de compañía; confirmar con tripulación si permanece a bordo o se descarga.",
                relatedPositions = companyEquipmentBulk.map { it.position },
            )
        }

        if (mixedCargoBulk.isNotEmpty()) {
            val tags = mixedCargoBulk.flatMap { it.specialCodes }.distinct().joinToString(" · ")
            alerts += GseAlert(
                severity = AlertSeverity.WARNING,
                title = "Bulk mixto (Equipaje + Carga/DOC/MAIL)",
                message = "Bodega ${mixedCargoBulk.joinToString(", ") { it.position }} mezcla equipaje con carga/DOC/correo ($tags): 1 carreta base y 2.ª carreta recomendada si hay despacho separado a almacén.",
                relatedPositions = mixedCargoBulk.map { it.position },
            )
        }

        if (containerDolliesPriority > 0) {
            val prioPos = dollyLoadedContainers.filter { it.isPriority }.map { it.position }
            alerts += GseAlert(
                severity = AlertSeverity.INFO,
                title = "Equipaje prioritario (PRIO / BF)",
                message = "$containerDolliesPriority dolly(s) prioritario(s) en ${prioPos.joinToString(", ")} para despacho inmediato a faja.",
                relatedPositions = prioPos,
            )
        }

        if (containerDolliesTransfer > 0) {
            val xfrPos = dollyLoadedContainers.filter { it.isTransfer }.map { it.position }
            alerts += GseAlert(
                severity = AlertSeverity.INFO,
                title = "Equipaje en conexión (XFR / BT)",
                message = "$containerDolliesTransfer dolly(s) con equipaje en transferencia en ${xfrPos.joinToString(", ")}.",
                relatedPositions = xfrPos,
            )
        }

        val dgrItems = activeItems.filter { item ->
            item.specialCodes.any { it.uppercase() in dgrCodes }
        }
        if (dgrItems.isNotEmpty()) {
            val detail = dgrItems.joinToString(", ") { item ->
                val matched = item.specialCodes.filter { it.uppercase() in dgrCodes }.joinToString("/")
                "${item.position} ($matched)"
            }
            alerts += GseAlert(
                severity = AlertSeverity.WARNING,
                title = "Mercancía peligrosa / Litio / Hielo seco (DGR)",
                message = "Verificar manipulación y documentación DGR en: $detail.",
                relatedPositions = dgrItems.map { it.position },
            )
        }

        val pharmaItems = activeItems.filter { item ->
            item.uldType == UldType.RKN || item.specialCodes.any { it.uppercase() in pharmaColdCodes }
        }
        if (pharmaItems.isNotEmpty()) {
            val detail = pharmaItems.joinToString(", ") { item ->
                val matched = buildList {
                    if (item.uldType == UldType.RKN) add("RKN")
                    addAll(item.specialCodes.filter { it.uppercase() in pharmaColdCodes })
                }.distinct().joinToString("/")
                "${item.position} ($matched)"
            }
            alerts += GseAlert(
                severity = AlertSeverity.INFO,
                title = "Carga Pharma / Cadena de frío",
                message = "Priorizar traslado a almacén de frío para: $detail.",
                relatedPositions = pharmaItems.map { it.position },
            )
        }

        if (emptyUldCount > 0) {
            val emptyItems = activeItems.filter { it.category == LoadCategory.EMPTY_ULD }
            alerts += GseAlert(
                severity = AlertSeverity.INFO,
                title = "ULD vacío de reposicionamiento",
                message = "$emptyUldCount ULD(s) vacío(s) (${emptyItems.joinToString(", ") { "${it.position}/${it.uldSerial}" }}) contabilizado(s) en equipo según su base física.",
                relatedPositions = emptyItems.map { it.position },
            )
        }

        val lowConfidenceItems = activeItems.filter { it.confidence < 0.85f || '?' in it.uldSerial }
        if (lowConfidenceItems.isNotEmpty()) {
            alerts += GseAlert(
                severity = AlertSeverity.WARNING,
                title = "Revisar lectura ULD",
                message = "Lectura ULD con confianza parcial en ${lowConfidenceItems.joinToString(", ") { "${it.position} (${it.uldSerial})" }}; la posición y el equipo GSE ya están incluidos.",
                relatedPositions = lowConfidenceItems.map { it.position },
            )
        }

        val dollyBreakdown = when {
            containerDolliesMail > 0 && inventoryConfig.dedicateMailDolly ->
                "$containerDolliesBaggage equipaje + $containerDolliesMail correo dedicado"
            containerDolliesMail > 0 ->
                "$containerDolliesBaggage equipaje + $containerDolliesMail correo"
            else ->
                "$containerDolliesBaggage equipaje"
        }

        val summaryLine = buildString {
            append("Porta Palets: $palletDolliesStandardRequired estándar (PMC/PAG)")
            append(" + $palletDolliesFullLocksRequired c/ seguros")
            append(" ($narrowPalletCount PLA + $palletDolliesForAkeCargo por $akeCargoCount AKE carga)")
            append(" · Dollys: $containerDolliesRequired ($dollyBreakdown)")
            append(" · Carretas Bulk: $bulkCartsRequired")
            if (bulkCartsRecommended > bulkCartsRequired) {
                append(" (2.ª recomendada si hay segregación)")
            }
            if (fullDoublePalletCount > 0) {
                append(" · FULL DPL: $fullDoublePalletCount (2 pallets c/u en 1 dolly grande)")
            }
        }

        return GseRequirementReport(
            palletDolliesFullLocksRequired = palletDolliesFullLocksRequired,
            palletDolliesForPallets = palletDolliesForPallets,
            palletDolliesForAkeCargo = palletDolliesForAkeCargo,
            palletDolliesStandardRequired = palletDolliesStandardRequired,
            palletDolliesForNarrowPallets = palletDolliesForNarrowPallets,
            palletDolliesForFullPallets = palletDolliesForFullPallets,
            fullDoublePalletCount = fullDoublePalletCount,
            palletDolliesStandardFallback = standardFallback,
            hasOddAkeCargo = hasOddAkeCargo,
            oddAkeCargoItem = oddAkeCargoItem,
            akeCargoPairs = akeCargoPairs,
            containerDolliesRequired = containerDolliesRequired,
            containerDolliesBaggage = containerDolliesBaggage,
            containerDolliesMail = containerDolliesMail,
            containerDolliesPriority = containerDolliesPriority,
            containerDolliesTransfer = containerDolliesTransfer,
            bulkCartsRequired = bulkCartsRequired,
            bulkCartsRecommended = bulkCartsRecommended,
            alerts = alerts,
            largePalletCount = largePalletCount,
            akeCargoCount = akeCargoCount,
            emptyUldCount = emptyUldCount,
            inventoryDeficitCritical = inventoryDeficitCritical,
            summaryLine = summaryLine,
        )
    }
}
