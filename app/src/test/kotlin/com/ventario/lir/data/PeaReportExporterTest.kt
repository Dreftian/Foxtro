package com.ventario.lir.data.export

import com.google.common.truth.Truth.assertThat
import com.ventario.lir.domain.Airline
import com.ventario.lir.domain.AkeCargoPair
import com.ventario.lir.domain.AlertSeverity
import com.ventario.lir.domain.DocumentFormat
import com.ventario.lir.domain.GseAlert
import com.ventario.lir.domain.GseRequirementReport
import com.ventario.lir.domain.LoadCategory
import com.ventario.lir.domain.ParsedLirResult
import com.ventario.lir.domain.UldItem
import com.ventario.lir.domain.UldType
import org.junit.Test

class PeaReportExporterTest {

    @Test
    fun toShareableText_oddAkeCargoAndMailDedicated_formatsAccurateSpanishReport() {
        val ake1 = UldItem(
            id = "1",
            position = "12L",
            uldSerial = "AKE97668KL",
            uldType = UldType.AKE,
            category = LoadCategory.CARGO,
            grossWeightKg = 452,
            specialCodes = listOf("CRT", "PIL"),
        )
        val ake2 = UldItem(
            id = "2",
            position = "12R",
            uldSerial = "AKE95978KL",
            uldType = UldType.AKE,
            category = LoadCategory.CARGO,
            grossWeightKg = 150,
            specialCodes = listOf("XPH"),
        )
        val ake3Odd = UldItem(
            id = "3",
            position = "13L",
            uldSerial = "AKE70746KL",
            uldType = UldType.AKE,
            category = LoadCategory.CARGO,
            grossWeightKg = 470,
        )
        val mailAke = UldItem(
            id = "4",
            position = "11L",
            uldSerial = "AKE02417AF",
            uldType = UldType.AKE,
            category = LoadCategory.MAIL,
            grossWeightKg = 352,
            isMail = true,
        )
        val bagAke = UldItem(
            id = "5",
            position = "34L",
            uldSerial = "AKE29031DL",
            uldType = UldType.AKE,
            category = LoadCategory.BAGGAGE,
            grossWeightKg = 700,
            isPriority = true,
        )
        val pallet = UldItem(
            id = "6",
            position = "21P",
            uldSerial = "PMC75110AF",
            uldType = UldType.PMC,
            category = LoadCategory.CARGO,
            grossWeightKg = 1785,
        )
        val bulk = UldItem(
            id = "7",
            position = "52",
            uldSerial = "BULK-52",
            uldType = UldType.BULK,
            category = LoadCategory.MIXED_BULK,
            grossWeightKg = 629,
        )

        val result = ParsedLirResult(
            airline = Airline.KLM,
            format = DocumentFormat.CPM_LDM,
            flightNumber = "KL743",
            flightDate = "02DEC",
            aircraftReg = "PHBVP",
            aircraftType = "B777-300ER",
            route = "AMS-LIM",
            etaLocal = "18:40",
            peaStand = "PEA 14",
            items = listOf(pallet, ake1, ake2, ake3Odd, mailAke, bagAke, bulk),
            bulkItems = listOf("52: 227 BF / 113 BT / 254 BY / 35 C.VR7"),
            rawText = "CPM\nKL743/02.PHBVP",
            gseReport = GseRequirementReport(
                palletDolliesFullLocksRequired = 2,
                palletDolliesForPallets = 1,
                palletDolliesForAkeCargo = 2,
                palletDolliesStandardRequired = 1,
                palletDolliesForNarrowPallets = 0,
                palletDolliesForFullPallets = 1,
                palletDolliesStandardFallback = 1,
                hasOddAkeCargo = true,
                oddAkeCargoItem = ake3Odd,
                akeCargoPairs = listOf(
                    AkeCargoPair(pairIndex = 1, first = ake1, second = ake2, isOddSingle = false),
                    AkeCargoPair(pairIndex = 2, first = ake3Odd, second = null, isOddSingle = true),
                ),
                containerDolliesRequired = 2,
                containerDolliesBaggage = 1,
                containerDolliesMail = 1,
                containerDolliesPriority = 1,
                containerDolliesTransfer = 0,
                bulkCartsRequired = 1,
                alerts = listOf(
                    GseAlert(
                        severity = AlertSeverity.WARNING,
                        title = "AKE de carga impar",
                        message = "Queda 1 AKE de carga suelto (13L/AKE70746KL) en 1 Porta Palet c/ todos los seguros.",
                        relatedPositions = listOf("13L"),
                    ),
                ),
                largePalletCount = 1,
                akeCargoCount = 3,
                emptyUldCount = 0,
                inventoryDeficitCritical = false,
                summaryLine = "1 Porta Palet estándar + 2 c/ seguros, 2 Dollys, 1 Carreta Bulk",
            ),
        )

        val text = PeaReportExporter.toShareableText(
            result = result,
            stationLabel = "LIM · Talma / LAP",
            supervisorName = "Carlos Mendoza",
            dedicateMailDolly = true,
        )

        assertThat(text).contains("INFORME DE ARMADO DE PEA — LIM · Talma / LAP")
        assertThat(text).contains("Vuelo: *KL743* · KLM Royal Dutch Airlines (KL)")
        assertThat(text).contains("Posición (PEA): *PEA 14*")
        assertThat(text).contains("Supervisor: Carlos Mendoza")
        assertThat(text).contains("Porta Palets estándar (PMC/PAG): *1* (1 pallet completo)")
        assertThat(text).contains("Porta Palets c/ todos los seguros (PLA + AKE/AKY): *2* (0 PLA + 2 por 3 AKE carga)")
        assertThat(text).contains("Full-lock adicional para cubrir estándar: *1*")
        assertThat(text).contains("Dollys (maletas / contenedores): *2* (1 equipaje + 1 correo) [1 PRIO]")
        assertThat(text).contains("1 dolly(s) dedicado(s) a Correo/Postales")
        assertThat(text).contains("Carretas para el Bulk: *1* (Bodega 52)")
        assertThat(text).contains("Par 1: 12L (AKE97668KL) + 12R (AKE95978KL)")
        assertThat(text).contains("IMPAR: 13L (AKE70746KL) queda suelto")
        assertThat(text).contains("11L · AKE02417AF · 352 kg")
        assertThat(text).contains("[ATENCIÓN] AKE de carga impar:")
    }

    @Test
    fun toJsonAndFromJson_roundTripsParsedLirResultLosslessly() {
        val item = UldItem(
            id = "u1",
            position = "21R",
            uldSerial = "AKY15045DL",
            uldType = UldType.AKY,
            category = LoadCategory.MAIL,
            isMail = true,
            rawLine = "21R LM/150 | 21R/AKY15045DL - POSTALES",
        )
        val original = ParsedLirResult(
            airline = Airline.DELTA,
            format = DocumentFormat.CARGO_BRD,
            flightNumber = "DL0151",
            flightDate = "16SEP26",
            route = "ATL > LIM",
            peaStand = "PEA 08",
            items = listOf(item),
            bulkItems = listOf("50 /STROLLER"),
            rawText = "CARGO BRD FLT 0151/16SEP26 ATL > LIM",
            gseReport = GseRequirementReport(
                palletDolliesFullLocksRequired = 0,
                palletDolliesForPallets = 0,
                palletDolliesForAkeCargo = 0,
                containerDolliesRequired = 1,
                containerDolliesBaggage = 0,
                containerDolliesMail = 1,
                bulkCartsRequired = 1,
                largePalletCount = 0,
                akeCargoCount = 0,
                summaryLine = "0 Porta Palets, 1 Dolly, 1 Carreta Bulk",
            ),
        )

        val serialized = PeaReportExporter.toJson(original)
        val restored = PeaReportExporter.fromJson(serialized)

        assertThat(restored).isEqualTo(original)
    }
}
