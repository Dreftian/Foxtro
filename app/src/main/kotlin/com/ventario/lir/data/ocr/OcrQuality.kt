package com.ventario.lir.data.ocr

/**
 * Heuristic quality check for OCR text from a LIR photo. It is deliberately independent of
 * Android so it can be unit-tested and tuned without a device.
 */
object OcrQuality {

    private val lirKeywords = listOf(
        "AKE", "AKY", "PMC", "PAG", "PLA", "LIM", "CARGA", "CARGO",
        "POSTALES", "MAIL", "LCL", "XFR", "STROLLER", "CPM", "LDM",
        "CARGO BRD", "OFFLOAD", "FIN", "ETA",
    )
    private val positionRegex = Regex("""(?m)^\s*\d{1,2}[LRP]?\b""")
    private val numberGroupRegex = Regex("""\d{2,}""")

    /**
     * Higher is better. A normal LIR scores well above [WEAK_THRESHOLD]; a blurry or partial
     * photo scores low and triggers the enhanced OCR passes.
     */
    fun score(text: String, lineCount: Int): Int {
        if (text.isBlank()) return 0
        val upper = text.uppercase()
        val keywordHits = lirKeywords.count { upper.contains(it) }
        val positionHits = positionRegex.findAll(upper).count()
        val numberGroups = numberGroupRegex.findAll(upper).count()
        return keywordHits * 6 +
            positionHits * 3 +
            minOf(lineCount, 40) * 2 +
            minOf(numberGroups, 30)
    }

    fun isWeak(text: String, lineCount: Int): Boolean =
        text.length < 80 || score(text, lineCount) < WEAK_THRESHOLD

    const val WEAK_THRESHOLD = 18
}
