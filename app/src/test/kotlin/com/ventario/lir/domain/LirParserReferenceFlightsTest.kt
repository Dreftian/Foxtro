package com.ventario.lir.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Regression coverage for the four verified reference flights in docs/DOMAIN_SPEC.md
 * plus the GSE edge cases that drive Talma / LAP PEA staging at LIM.
 */
class LirParserReferenceFlightsTest {

    @Test
    fun ac0088_offloadInstructions_splitsOneStandardAndTwoFullLockPalletDollies() {
        val result = LirParser.parse(SampleLirs.AC0088_RAW)

        assertThat(result.airline).isEqualTo(Airline.AIR_CANADA)
        assertThat(result.format).isEqualTo(DocumentFormat.OFFLOAD_INSTRUCTIONS)
        assertThat(result.flightNumber).isEqualTo("AC0088")

        val report = result.gseReport
        assertThat(report.palletDolliesStandardRequired).isEqualTo(1)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(2)
        assertThat(report.palletDolliesForPallets).isEqualTo(3)
        assertThat(report.palletDolliesForFullPallets).isEqualTo(1)
        assertThat(report.palletDolliesForNarrowPallets).isEqualTo(2)
        assertThat(report.palletDolliesForAkeCargo).isEqualTo(0)
        assertThat(report.totalPalletDollies).isEqualTo(3)
        assertThat(report.containerDolliesRequired).isEqualTo(7)
        assertThat(report.containerDolliesMail).isEqualTo(0)
        assertThat(report.bulkCartsRequired).isEqualTo(1)
        assertThat(report.hasOddAkeCargo).isFalse()
    }

    @Test
    fun fullDpl_countsTwoPalletsButOneLargeDolly() {
        val raw = """
            CPM
            KL743/02.PHBVP
            -21P/PMC22237KL/LIM/760/C
            -22P/FULL DPL/LIM/1805/C
            -23P/2DPL/LIM/900/C
            -51.NIL
        """.trimIndent()

        val result = LirParser.parse(raw)
        val report = result.gseReport
        val fullDpl = result.items.first { it.position == "22P" }
        val twoDpl = result.items.first { it.position == "23P" }

        assertThat(fullDpl.uldType).isEqualTo(UldType.OTHER_PALLET)
        assertThat(fullDpl.category).isEqualTo(LoadCategory.CARGO)
        assertThat(fullDpl.palletUnits).isEqualTo(2)
        assertThat(twoDpl.palletUnits).isEqualTo(2)
        assertThat(report.fullDoublePalletCount).isEqualTo(2)
        assertThat(report.largePalletCount).isEqualTo(5)
        assertThat(report.palletDolliesStandardRequired).isEqualTo(3)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(0)
        assertThat(report.totalPalletDollies).isEqualTo(3)
        assertThat(report.alerts.any {
            it.title.contains("FULL DPL", ignoreCase = true) &&
                it.message.contains("dolly grande", ignoreCase = true)
        }).isTrue()
        assertThat(report.summaryLine).contains("dolly grande")
    }

    @Test
    fun kl743_cpmLdm_splitsEightStandardAndThreeFullLockPalletDollies() {
        val result = LirParser.parse(SampleLirs.KL743_RAW)

        assertThat(result.airline).isEqualTo(Airline.KLM)
        assertThat(result.format).isEqualTo(DocumentFormat.CPM_LDM)
        assertThat(result.flightNumber).isEqualTo("KL743")

        val report = result.gseReport
        assertThat(report.palletDolliesStandardRequired).isEqualTo(8)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(3)
        assertThat(report.palletDolliesForPallets).isEqualTo(8)
        assertThat(report.palletDolliesForFullPallets).isEqualTo(8)
        assertThat(report.palletDolliesForAkeCargo).isEqualTo(3)
        assertThat(report.totalPalletDollies).isEqualTo(11)
        assertThat(report.akeCargoCount).isEqualTo(6)
        assertThat(report.containerDolliesRequired).isEqualTo(14)
        assertThat(report.containerDolliesMail).isEqualTo(0)
        assertThat(report.bulkCartsRequired).isEqualTo(1)
    }

    @Test
    fun af500_cpmLdm_pairsFourCargoAkesOntoTwoFullLockPortaPalets() {
        val result = LirParser.parse(SampleLirs.AF500_RAW)

        assertThat(result.airline).isEqualTo(Airline.AIR_FRANCE)
        assertThat(result.format).isEqualTo(DocumentFormat.CPM_LDM)
        assertThat(result.flightNumber).isEqualTo("AF500")

        val report = result.gseReport
        assertThat(report.palletDolliesStandardRequired).isEqualTo(1)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(2)
        assertThat(report.palletDolliesForPallets).isEqualTo(1)
        assertThat(report.palletDolliesForAkeCargo).isEqualTo(2)
        assertThat(report.totalPalletDollies).isEqualTo(3)
        assertThat(report.akeCargoCount).isEqualTo(4)
        assertThat(report.hasOddAkeCargo).isFalse()
        assertThat(report.containerDolliesRequired).isEqualTo(24)
        assertThat(report.containerDolliesMail).isEqualTo(2)
        assertThat(report.bulkCartsRequired).isEqualTo(1)
    }

    @Test
    fun dl0151_cargoBrd_splitsFiveStandardAndOneFullLockPalletDolly() {
        val result = LirParser.parse(SampleLirs.DL0151_RAW)

        assertThat(result.airline).isEqualTo(Airline.DELTA)
        assertThat(result.format).isEqualTo(DocumentFormat.CARGO_BRD)
        assertThat(result.flightNumber).isEqualTo("DL0151")

        val report = result.gseReport
        assertThat(report.palletDolliesStandardRequired).isEqualTo(5)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(1)
        assertThat(report.palletDolliesForPallets).isEqualTo(5)
        assertThat(report.palletDolliesForFullPallets).isEqualTo(5)
        assertThat(report.palletDolliesForAkeCargo).isEqualTo(1)
        assertThat(report.totalPalletDollies).isEqualTo(6)
        assertThat(report.akeCargoCount).isEqualTo(2)
        assertThat(report.hasOddAkeCargo).isFalse()
        assertThat(report.containerDolliesRequired).isEqualTo(9)
        assertThat(report.containerDolliesMail).isEqualTo(1)
        assertThat(report.bulkCartsRequired).isEqualTo(1)
    }

    @Test
    fun dl0151_cargoBrd_usesEtaColumnInsteadOfSkinOrEtd() {
        val result = LirParser.parse(SampleLirs.DL0151_RAW)

        assertThat(result.etaLocal).isEqualTo("21:57")
        assertThat(result.aircraftReg).isNull()
    }

    @Test
    fun extraEquipmentAke_staysOnADollyInsteadOfBecomingCargo() {
        val raw = """
            CPM
            KL997/01.PHBVP
            -11L/AKE12345KL/LIM/100/E
            -51.NIL
        """.trimIndent()

        val report = LirParser.parse(raw).gseReport

        assertThat(report.akeCargoCount).isEqualTo(0)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(0)
        assertThat(report.containerDolliesRequired).isEqualTo(1)
    }

    @Test
    fun deltaStrollerWithoutReadableBulkPosition_stillRequiresTheBulkCart() {
        val raw = SampleLirs.DL0151_RAW.replace(
            "50  LB/12  LD/1  OB/2  OD/1 PB/8 | 50 /STROLLER",
            "STROLLER",
        )

        val report = LirParser.parse(raw).gseReport

        assertThat(report.bulkCartsRequired).isEqualTo(1)
        assertThat(report.alerts.any { it.title.contains("STROLLER", ignoreCase = true) }).isTrue()
    }

    @Test
    fun deltaStrollerNone_doesNotInventABulkCart() {
        val raw = SampleLirs.DL0151_RAW.replace(
            "50  LB/12  LD/1  OB/2  OD/1 PB/8 | 50 /STROLLER",
            "STROLLER: NONE",
        )

        val report = LirParser.parse(raw).gseReport

        assertThat(report.bulkCartsRequired).isEqualTo(0)
    }

    @Test
    fun oddCargoAke_getsItsOwnFullLockPortaPaletAndExplicitAlert() {
        val raw = """
            CPM
            KL999/01.PHBVP
            -11L/AKE12345KL/LIM/100/C-11R/AKE12346KL/LIM/100/C
            -12L/AKE12347KL/LIM/100/C
            -21L/AKE12348KL/LIM/100/BB/120/BF0
            -51.NIL
        """.trimIndent()

        val report = LirParser.parse(raw).gseReport

        assertThat(report.akeCargoCount).isEqualTo(3)
        assertThat(report.palletDolliesForAkeCargo).isEqualTo(2)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(2)
        assertThat(report.hasOddAkeCargo).isTrue()
        assertThat(report.oddAkeCargoItem?.position).isEqualTo("12L")
        assertThat(report.alerts.any { it.title.contains("impar", ignoreCase = true) }).isTrue()
        assertThat(report.containerDolliesRequired).isEqualTo(1)
        assertThat(report.bulkCartsRequired).isEqualTo(0)
    }

    @Test
    fun nilBulkPosition_neverRequiresABulkCart() {
        val raw = """
            CPM
            KL998/01.PHBVP
            -11P/PMC22237KL/LIM/760/C
            -51.NIL
        """.trimIndent()

        val report = LirParser.parse(raw).gseReport

        assertThat(report.largePalletCount).isEqualTo(1)
        assertThat(report.palletDolliesStandardRequired).isEqualTo(1)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(0)
        assertThat(report.bulkCartsRequired).isEqualTo(0)
    }

    @Test
    fun dedicatedMailDollyToggle_splitsMailFromBaggageDollyCount() {
        val result = LirParser.parse(
            SampleLirs.AF500_RAW,
            inventoryConfig = InventoryConfig(dedicateMailDolly = true),
        )

        val report = result.gseReport
        assertThat(report.containerDolliesMail).isEqualTo(2)
        assertThat(report.containerDolliesRequired).isEqualTo(24)
        assertThat(report.alerts.any { it.title.contains("dedicado", ignoreCase = true) }).isTrue()
    }

    @Test
    fun ocrLetterOInFlightHeader_isNormalizedToDigits() {
        val raw = SampleLirs.AC0088_RAW.replace("AC0088", "ACO088")

        val result = LirParser.parse(raw)

        assertThat(result.airline).isEqualTo(Airline.AIR_CANADA)
        assertThat(result.flightNumber).isEqualTo("AC0088")
    }

    @Test
    fun inventoryShortfall_flagsCriticalDeficitsInsteadOfSilentlyUsingTheWrongDolly() {
        val result = LirParser.parse(
            SampleLirs.DL0151_RAW,
            inventoryConfig = InventoryConfig(
                fullLockPalletDolliesAvailable = 0,
                standardPalletDolliesAvailable = 3,
            ),
        )

        val report = result.gseReport
        assertThat(report.inventoryDeficitCritical).isTrue()
        assertThat(report.palletDolliesStandardFallback).isEqualTo(0)
        assertThat(
            report.alerts.any {
                it.severity == AlertSeverity.CRITICAL && it.title.contains("c/ seguros")
            },
        ).isTrue()
        assertThat(
            report.alerts.any {
                it.severity == AlertSeverity.CRITICAL && it.title.contains("estándar")
            },
        ).isTrue()
    }

    @Test
    fun standardShortfall_canBeCoveredBySurplusFullLockDolliesForFullPalletsOnly() {
        val result = LirParser.parse(
            SampleLirs.DL0151_RAW,
            inventoryConfig = InventoryConfig(
                fullLockPalletDolliesAvailable = 3,
                standardPalletDolliesAvailable = 4,
            ),
        )

        val report = result.gseReport
        assertThat(report.inventoryDeficitCritical).isFalse()
        assertThat(report.palletDolliesStandardFallback).isEqualTo(1)
        assertThat(
            report.alerts.any {
                it.severity == AlertSeverity.WARNING && it.title.contains("full-lock")
            },
        ).isTrue()
    }

    @Test
    fun deltaLeftColumnFrAndLmDriveCategoryEvenWhenRightLabelIsMissing() {
        val raw = """
            >JLCC151/ATL<
            CARGO BRD   FLT 0151/16SEP26 ATL > LIM
            A/C POSITION                   | ULD CONTAINER
            12L FR/492                     | 12L/AKE31079DL - EQUIPAJE
            21R LM/150                     | 21R/AKY15045DL - EQUIPAJE

            MAIL: 1LD3
            CARGO: 0PMC+1LD3
            BAGS: 0LD3
            EMPTY ULDS: NONE
        """.trimIndent()

        val result = LirParser.parse(raw)
        val report = result.gseReport

        assertThat(result.items.first { it.position == "12L" }.category).isEqualTo(LoadCategory.CARGO)
        assertThat(result.items.first { it.position == "21R" }.category).isEqualTo(LoadCategory.MAIL)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(1)
        assertThat(report.containerDolliesRequired).isEqualTo(1)
        assertThat(report.containerDolliesMail).isEqualTo(1)
    }

    @Test
    fun akeAndAkyWithCargoDot_areFullLockAndNeverDolly() {
        val raw = """
            CPM
            KL999/01.PHBVP
            -11L/AKE12345KL/LIM/100/C.
            -11R/AKY12346KL/LIM/100/C.CRT
            -51.NIL
        """.trimIndent()

        val result = LirParser.parse(raw)
        val report = result.gseReport

        assertThat(result.items.first { it.position == "11L" }.category).isEqualTo(LoadCategory.CARGO)
        assertThat(result.items.first { it.position == "11R" }.category).isEqualTo(LoadCategory.CARGO)
        assertThat(report.akeCargoCount).isEqualTo(2)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(1)
        assertThat(report.containerDolliesRequired).isEqualTo(0)
    }

    @Test
    fun deltaDescriptionCDot_isCargoInsteadOfBaggage() {
        val raw = """
            >JLCC151/ATL<
            CARGO BRD   FLT 0151/16SEP26 ATL > LIM
            12L/AKE31079DL - C.
        """.trimIndent()

        val result = LirParser.parse(raw)
        val item = result.items.first { it.position == "12L" }

        assertThat(item.category).isEqualTo(LoadCategory.CARGO)
        assertThat(result.gseReport.palletDolliesFullLocksRequired).isEqualTo(1)
        assertThat(result.gseReport.containerDolliesRequired).isEqualTo(0)
    }

    @Test
    fun cpmBcCategory_isBaggageAndWeightStillAddsUp() {
        val raw = """
            CPM
            KL999/01.PHBVP
            -11L/AKE12345KL/LIM/100/BB/50/BC
            -51.NIL
        """.trimIndent()

        val item = LirParser.parse(raw).items.first { it.position == "11L" }

        assertThat(item.category).isEqualTo(LoadCategory.BAGGAGE)
        assertThat(item.grossWeightKg).isEqualTo(150)
        assertThat(item.specialCodes).contains("BC")
    }

    @Test
    fun airCanadaMailTokenM_isCountedAsMailInsteadOfBaggage() {
        val raw = """
            AC0088
            02DEC2026
            ARR 02:47
            YUL-*LIM*
            31L AKE67758R7 LIM | [M] 2/100kg 100%
            OFFLOAD INSTRUCTIONS EDNO 01 PAGE 1 OF 1
        """.trimIndent()

        val result = LirParser.parse(raw)
        val item = result.items.first { it.position == "31L" }

        assertThat(item.category).isEqualTo(LoadCategory.MAIL)
        assertThat(item.isMail).isTrue()
        assertThat(result.gseReport.containerDolliesMail).isEqualTo(1)
    }

    @Test
    fun af500Route_isReadFromCpmHeaderBlock() {
        val result = LirParser.parse(SampleLirs.AF500_RAW)

        assertThat(result.route).isEqualTo("CDG-LIM")
    }

    @Test
    fun mixedBulk_recommendsSecondCartWithoutChangingRequiredOne() {
        val af = LirParser.parse(SampleLirs.AF500_RAW).gseReport
        val kl = LirParser.parse(SampleLirs.KL743_RAW).gseReport
        val dl = LirParser.parse(SampleLirs.DL0151_RAW).gseReport
        val ac = LirParser.parse(SampleLirs.AC0088_RAW).gseReport

        assertThat(af.bulkCartsRequired).isEqualTo(1)
        assertThat(af.bulkCartsRecommended).isEqualTo(2)
        assertThat(kl.bulkCartsRecommended).isEqualTo(2)
        assertThat(dl.bulkCartsRecommended).isEqualTo(1)
        assertThat(ac.bulkCartsRecommended).isEqualTo(2)
    }

    @Test
    fun dl0151_28sep_splitsSevenStandardPalletsOneCargoContainerAndEightDollies() {
        val raw = """
            >JLCC151/ATL<
            CARGO BRD   FLT 0151/28SEP26 ATL > LIM
            A/C POSITION                   | ULD CONTAINER
            11L AKY16655DL - CARGA
            11R AKE29644DL - POSTALES
            21P PMC00001DL - CARGA
            22P PMC00002DL - CARGA
            23P PMC00003DL - CARGA
            24P PMC00004DL - CARGA
            25P PMC00005DL - CARGA
            32P PAG00001DL - CARGA
            33P PMC00006DL - CARGA
            35L AKE00001DL - LCL
            35R AKY00002DL - XFR
            41L AKE00003DL - LCL
            41R AKE00004DL - LCL
            42L AKE00005DL - PRIO LCL
            42R AKE00006DL - PRIO LCL
            43L AKE00007DL - LCL
            50  LB/12 LM/5 | 50 /BULK

            ORG SKED ETD OUT OFF DST SKIN ETA IN DP SHIP PSG LP
            ATL 1610 1610 1610 1636 LIM 2155 2157 7C 3324 279 EB

            MAIL: 01LD3
            CARGO: 06PMC+01PAG+01LD3
            BAGS: 07LD3
            EMPTY ULDS: NONE
        """.trimIndent()

        val result = LirParser.parse(raw)
        val report = result.gseReport

        assertThat(result.flightNumber).isEqualTo("DL0151")
        assertThat(report.palletDolliesStandardRequired).isEqualTo(7)
        assertThat(report.palletDolliesFullLocksRequired).isEqualTo(1)
        assertThat(report.totalPalletDollies).isEqualTo(8)
        assertThat(report.containerDolliesRequired).isEqualTo(8)
        assertThat(report.containerDolliesMail).isEqualTo(1)
        assertThat(report.bulkCartsRequired).isEqualTo(1)
        assertThat(report.bulkCartsRecommended).isEqualTo(2)
        assertThat(result.warnings.any { it.contains("pallets") }).isFalse()
    }
}
