package com.ventario.lir.domain

/**
 * Identifies the operating [Airline] and [DocumentFormat] from raw LIR/CPM/LDM text.
 *
 * Flight headers and message signatures always take precedence over ULD owner suffixes
 * (e.g., KLM KL743 carries Air France-owned pallets in the AFKL pool).
 */
object AirlineDetector {

    private val deltaHeaderRegex = Regex("""(?im)(?:CARGO\s*BRD|>?JLCC\d+/\w+<?|\bFLT\s+\d{2,4}/|\bDL\s?\d{2,4}\b)""")
    private val deltaRowRegex = Regex("""(?m)\b\d{1,2}[LRP]?\s*/\s*(?:AKE|AKY|PMC|PAG)\d+DL\b""")

    private val airCanadaHeaderRegex = Regex("""(?im)(?:OFFLOAD\s+INSTRUCTIONS|\bFIN\s?\d{3,4}\b|\bAC\s?\d{2,4}\b|\bBLK\s+0AC\b|\b\d{2,4}AC\s+LIM\b)""")
    private val airCanadaUldRegex = Regex("""(?m)\b(?:PLA|PMC|AKE|AKY)\d+R7\b""")

    private val klmHeaderRegex = Regex("""(?im)(?:\bKL\s?\d{2,4}\b|\bPH-?[A-Z]{3}\b|\bAMS\s*[-/>]\s*LIM\b)""")
    private val airFranceHeaderRegex = Regex("""(?im)(?:\bAF\s?\d{2,4}\b|\bF-?G[A-Z]{3}\b|\bCDG\s*[-/>]\s*LIM\b)""")

    private val cpmMarkerRegex = Regex("""(?im)(?:^\s*CPM\b|^\s*LDM\b|^\s*-\d{1,2}[LRP]?[/.])""")
    private val offloadCellRegex = Regex("""(?m)^\s*\d{1,2}[LRP]?\s+(?:NIL|(?:PLA|PMC|PAG|AKE|AKY)[A-Z0-9]{4,8})\b""")

    private val uldOwnerSuffixRegex = Regex("""\b(?:PMC|PAG|PLA|P1P|P6P|PAJ|AKE|AKY|AKH|AKN|RKN)[A-Z0-9?\[\]]{3,7}(DL|KL|AF|R7)\b""")

    fun detect(rawText: String): Airline {
        if (rawText.isBlank()) return Airline.UNKNOWN
        val normalized = rawText.uppercase()

        if (deltaHeaderRegex.containsMatchIn(normalized)) return Airline.DELTA
        if (airCanadaHeaderRegex.containsMatchIn(normalized)) return Airline.AIR_CANADA
        if (klmHeaderRegex.containsMatchIn(normalized)) return Airline.KLM
        if (airFranceHeaderRegex.containsMatchIn(normalized)) return Airline.AIR_FRANCE

        if (deltaRowRegex.containsMatchIn(normalized)) return Airline.DELTA
        if (airCanadaUldRegex.containsMatchIn(normalized)) return Airline.AIR_CANADA

        val ownerCounts = uldOwnerSuffixRegex.findAll(normalized)
            .groupingBy { match ->
                when (match.groupValues[1]) {
                    "DL" -> Airline.DELTA
                    "KL" -> Airline.KLM
                    "AF" -> Airline.AIR_FRANCE
                    "R7" -> Airline.AIR_CANADA
                    else -> Airline.UNKNOWN
                }
            }
            .eachCount()

        val topAirline = ownerCounts.maxByOrNull { it.value }
        return if (topAirline != null && topAirline.value > 0) topAirline.key else Airline.UNKNOWN
    }

    fun detectFormat(rawText: String, airline: Airline = detect(rawText)): DocumentFormat {
        if (rawText.isBlank()) return DocumentFormat.GENERIC_LIR
        val upper = rawText.uppercase()

        return when {
            upper.contains("CARGO BRD") ||
                upper.contains("CARGOBRD") ||
                upper.contains(">JLCC") ||
                deltaRowRegex.containsMatchIn(upper) ||
                (airline == Airline.DELTA && upper.contains("A/C POSITION")) -> DocumentFormat.CARGO_BRD

            upper.contains("OFFLOAD INSTRUCTIONS") ||
                Regex("""(?m)\bFIN\s?\d{3,4}\b""").containsMatchIn(upper) ||
                offloadCellRegex.containsMatchIn(upper) ||
                (airline == Airline.AIR_CANADA && upper.contains("[FWD]")) -> DocumentFormat.OFFLOAD_INSTRUCTIONS

            cpmMarkerRegex.containsMatchIn(upper) ||
                airline == Airline.KLM ||
                airline == Airline.AIR_FRANCE -> {
                if (cpmMarkerRegex.containsMatchIn(upper)) DocumentFormat.CPM_LDM else DocumentFormat.GENERIC_LIR
            }

            else -> DocumentFormat.GENERIC_LIR
        }
    }
}
