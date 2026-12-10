package com.ventario.lir.domain

import kotlinx.serialization.Serializable

/**
 * Supported airlines operating at LIM (Talma / LAP) with their operational GSE profile hints.
 */
@Serializable
enum class Airline(
    val code: String,
    val displayName: String,
    val operationalProfileTip: String,
) {
    DELTA(
        code = "DL",
        displayName = "Delta Air Lines",
        operationalProfileTip = "Delta CARGO BRD: mezcla carga (PMC/AKE), POSTALES en dolly y equipaje LCL/XFR + STROLLER en bulk 50.",
    ),
    KLM(
        code = "KL",
        displayName = "KLM Royal Dutch Airlines",
        operationalProfileTip = "KLM: predominancia de pallets y contenedores AKE de carga.",
    ),
    AIR_FRANCE(
        code = "AF",
        displayName = "Air France",
        operationalProfileTip = "Air France: predominancia de dollys para equipaje y correo en contenedores AKE.",
    ),
    AIR_CANADA(
        code = "AC",
        displayName = "Air Canada",
        operationalProfileTip = "Air Canada llegada: combinación de pallets PLA/PMC, dollys AKE y bulk mixto en bodega 51.",
    ),
    UNKNOWN(
        code = "??",
        displayName = "Aerolínea Desconocida",
        operationalProfileTip = "Formato LIR genérico: verifique manualmente las posiciones y categorías antes de posicionar equipos.",
    ),
}

/**
 * Source message or sheet format recognized by [LirParser].
 */
@Serializable
enum class DocumentFormat(val displayName: String, val shortName: String) {
    CPM_LDM("CPM / LDM (IATA Altéa)", "CPM · LDM"),
    CARGO_BRD("Delta CARGO BRD", "CARGO BRD"),
    OFFLOAD_INSTRUCTIONS("Air Canada · Descarga de llegada", "LLEGADA"),
    GENERIC_LIR("LIR Genérico", "LIR"),
}

/**
 * Physical ULD footprint or bulk compartment type.
 */
@Serializable
enum class UldType {
    PMC,
    PAG,
    PLA,
    P1P,
    P6P,
    PAJ,
    OTHER_PALLET,
    AKE,
    AKY,
    AKH,
    AKN,
    RKN,
    OTHER_CONTAINER,
    BULK,
    ;

    val isLargePallet: Boolean
        get() = this == PMC ||
            this == PAG ||
            this == PLA ||
            this == P1P ||
            this == P6P ||
            this == PAJ ||
            this == OTHER_PALLET

    /** PLA is a half-width pallet (60.4" x 125"); it needs a full-lock dolly on its own. */
    val isNarrowPallet: Boolean
        get() = this == PLA

    val isFullSizePallet: Boolean
        get() = isLargePallet && !isNarrowPallet

    val isLd3Container: Boolean
        get() = this == AKE ||
            this == AKY ||
            this == AKH ||
            this == AKN ||
            this == RKN ||
            this == OTHER_CONTAINER

    val isBulk: Boolean
        get() = this == BULK

    companion object {
        private val extraPalletPrefixes = setOf("PAP", "PGA", "PGB", "PNA", "PRA", "PZA", "QKE")
        private val extraLd3Prefixes = setOf("AKP", "AKW", "AVE", "DPE", "DQF")

        fun fromPrefix(prefix: String): UldType? {
            return when (prefix.trim().uppercase()) {
                "PMC" -> PMC
                "PAG" -> PAG
                "PLA" -> PLA
                "P1P" -> P1P
                "P6P" -> P6P
                "PAJ" -> PAJ
                in extraPalletPrefixes -> OTHER_PALLET
                "AKE" -> AKE
                "AKY" -> AKY
                "AKH" -> AKH
                "AKN" -> AKN
                "RKN" -> RKN
                in extraLd3Prefixes -> OTHER_CONTAINER
                "BLK", "BULK" -> BULK
                else -> null
            }
        }

        fun fromSerial(serial: String): UldType {
            val clean = serial.trim().uppercase()
            if (clean.length < 3) return OTHER_CONTAINER
            return fromPrefix(clean.substring(0, 3)) ?: when {
                clean.startsWith("P") -> OTHER_PALLET
                clean.startsWith("A") || clean.startsWith("D") || clean.startsWith("R") -> OTHER_CONTAINER
                else -> OTHER_CONTAINER
            }
        }
    }
}

/**
 * Operational load category determining which GSE equipment must be staged at the PEA stand.
 */
@Serializable
enum class LoadCategory {
    CARGO,
    BAGGAGE,
    MAIL,
    MIXED_BULK,
    EMPTY_ULD,
    EMPTY_SLOT,
}

/**
 * Ground Support Equipment categories managed on Talma / LAP ramps in LIM.
 */
@Serializable
enum class GseEquipmentType(
    val displayName: String,
    val shortLabel: String,
) {
    PALLET_DOLLY_FULL_LOCKS(
        displayName = "Porta Palets con todos los seguros",
        shortLabel = "Porta Palets c/ seguros",
    ),
    PALLET_DOLLY_STANDARD(
        displayName = "Porta Palets estándar",
        shortLabel = "Porta Palets estándar",
    ),
    CONTAINER_DOLLY(
        displayName = "Dollys para maletas / contenedores",
        shortLabel = "Dollys",
    ),
    BULK_CART(
        displayName = "Carretas para el Bulk",
        shortLabel = "Carretas Bulk",
    ),
}

/**
 * Operational alert severity for ramp supervisors.
 */
@Serializable
enum class AlertSeverity {
    INFO,
    WARNING,
    CRITICAL,
}

/**
 * Single parsed aircraft hold position, ULD, or bulk compartment entry.
 */
@Serializable
data class UldItem(
    val id: String,
    val position: String,
    val uldSerial: String,
    val uldType: UldType,
    val category: LoadCategory,
    val grossWeightKg: Int? = null,
    val pieces: Int? = null,
    val fillPercent: Int? = null,
    val isPriority: Boolean = false,
    val isTransfer: Boolean = false,
    val isMail: Boolean = false,
    val isManual: Boolean = false,
    /** Pallet-equivalent units carried by this item; FULL DPL counts as 2 on one large dolly. */
    val palletUnits: Int = 1,
    val specialCodes: List<String> = emptyList(),
    val rawLine: String = "",
    val notes: String? = null,
    val confidence: Float = 1.0f,
)

/**
 * Pairing of two LD3/AKE/AKY cargo containers onto a single full-lock pallet dolly.
 */
@Serializable
data class AkeCargoPair(
    val pairIndex: Int,
    val first: UldItem,
    val second: UldItem? = null,
    val isOddSingle: Boolean = false,
)

/**
 * Optional station inventory available at the PEA to compute contingency fallbacks and shortages.
 */
@Serializable
data class InventoryConfig(
    val fullLockPalletDolliesAvailable: Int? = null,
    val standardPalletDolliesAvailable: Int? = null,
    val containerDolliesAvailable: Int? = null,
    val bulkCartsAvailable: Int? = null,
    val dedicateMailDolly: Boolean = false,
)

/**
 * Actionable operational alert surfaced on the PEA dashboard and exported reports.
 */
@Serializable
data class GseAlert(
    val severity: AlertSeverity,
    val title: String,
    val message: String,
    val relatedPositions: List<String> = emptyList(),
)

/**
 * Complete GSE equipment breakdown and operational alerts calculated for a parsed flight LIR.
 */
@Serializable
data class GseRequirementReport(
    val palletDolliesFullLocksRequired: Int,
    val palletDolliesForPallets: Int,
    val palletDolliesForAkeCargo: Int,
    val palletDolliesStandardRequired: Int = 0,
    val palletDolliesForNarrowPallets: Int = 0,
    val palletDolliesForFullPallets: Int = 0,
    val fullDoublePalletCount: Int = 0,
    val palletDolliesStandardFallback: Int = 0,
    val hasOddAkeCargo: Boolean = false,
    val oddAkeCargoItem: UldItem? = null,
    val akeCargoPairs: List<AkeCargoPair> = emptyList(),
    val containerDolliesRequired: Int,
    val containerDolliesBaggage: Int,
    val containerDolliesMail: Int,
    val containerDolliesPriority: Int = 0,
    val containerDolliesTransfer: Int = 0,
    val bulkCartsRequired: Int,
    val bulkCartsRecommended: Int = bulkCartsRequired,
    val alerts: List<GseAlert> = emptyList(),
    val largePalletCount: Int,
    val akeCargoCount: Int,
    val emptyUldCount: Int = 0,
    val inventoryDeficitCritical: Boolean = false,
    val summaryLine: String,
) {
    /** Total pallet dollies, summing standard full-pallet units and full-lock LD3/PLA units. */
    val totalPalletDollies: Int
        get() = palletDolliesStandardRequired + palletDolliesFullLocksRequired
}

/**
 * Cross-check figures extracted from LDM totals (KL/AF) or CARGO BRD footer summary (DL).
 */
@Serializable
data class LdmCrossCheck(
    val bagWeightKg: Int? = null,
    val freightWeightKg: Int? = null,
    val mailWeightKg: Int? = null,
    val summaryMailLd3: Int? = null,
    val summaryCargoPmc: Int? = null,
    val summaryCargoPag: Int? = null,
    val summaryCargoLd3: Int? = null,
    val summaryBagsLd3: Int? = null,
    val summaryEmptyUlds: Int? = null,
    val notes: List<String> = emptyList(),
)

/**
 * End-to-end result returned by [LirParser] and consumed by UI, storage, and exporters.
 */
@Serializable
data class ParsedLirResult(
    val airline: Airline,
    val format: DocumentFormat,
    val flightNumber: String,
    val flightDate: String? = null,
    val aircraftReg: String? = null,
    val aircraftType: String? = null,
    val route: String? = null,
    val etaLocal: String? = null,
    val peaStand: String? = null,
    val items: List<UldItem>,
    val bulkItems: List<String> = emptyList(),
    val ldmCrossCheck: LdmCrossCheck? = null,
    val warnings: List<String> = emptyList(),
    val rawText: String,
    val gseReport: GseRequirementReport,
)
