package com.ventario.lir.domain

/**
 * Offline demo samples matching the exact transcriptions in docs/DOMAIN_SPEC.md (Section 6).
 */
object SampleLirs {

    data class SampleLir(
        val id: String,
        val airline: Airline,
        val flightNumber: String,
        val title: String,
        val subtitle: String,
        val rawText: String,
    )

    val AC0088_RAW: String = """
        AC0088
        02DEC2026
        ARR 02:47
        YUL-*LIM*
        FIN805 CGHPX B788
        ALL TIMES IN LOCAL
        ALL WEIGHTS IN KG
        LOAD AGENT
        Dorian Golkiewicz
        905-861-7408
        CONTACT LOAD PRIOR TO ANY DEVIATIONS FROM LI
        WATER PLAN: 55% | WATER ACTUAL: 100%
        SPECIAL INSTRUCTIONS: NIL
        MEL: 21-43-02 | BROKEN/ U/S: NIL
        HAZ: NIL | LIVE/SPECIAL HANDLING: NIL

        OFFLOAD INSTRUCTIONS EDNO 01 PAGE 1 OF 2
        [FWD]
        11P NIL
        12P NIL
        14L NIL | 14R NIL
        21 PLA53065R7 LIM | [C] 8/940kg 100%
        22 PLA70776R7 LIM | [C] 1/960kg 100%
        22P PMC62187R7 LIM | [C] 3/3066kg 100%

        [AFT]
        31L AKE67758R7 LIM | [B] 39/735kg 100% | LOC 3
        31R AKE71597R7 LIM | [B] 41/769kg 100% | LOC 1
        32L AKE12518R7 LIM | [B] 48/881kg 100% | LOC 5
        32R AKE34196R7 LIM | [B] 41/762kg 100% | LOC 2
        33L AKE67876R7 LIM | [B] 37/701kg 100% | LOC 4
        33R AKE77616R7 LIM | [B] 17/361kg 47% | LOC 6
        41L AKE40142R7 LIM | [BF] 22/446kg 61% | PRIO
        41R NIL
        42P NIL

        OFFLOAD INSTRUCTIONS EDNO 01 PAGE 2 OF 2
        [BLK]
        51
        - BLK 0AC LIM GB 2/18kg 0.2 C.M
        - CD 088AC LIM C 1/1kg 0.1 C.M DOC
        - BCG 5525AC LIM C 7/42kg 1.0 C.M INM MAIL
        - BLK 0AC LIM BT 15/255kg 1.8 C.M INT
    """.trimIndent()

    val KL743_RAW: String = """
        CPM
        KL743/02.PHBVP
        -11P/PMC22237KL/LIM/760/C.CRT.PIL
        -12L/AKE97668KL/LIM/452/C.CRT.PIL-12R/AKE95978KL/LIM/150/C.XPH
        -13L/AKE70746KL/LIM/470/C-13R/AKE94922KL/LIM/470/C
        -14L/AKE96729KL/LIM/756/C-14R/AKE97356KL/LIM/678/C
        -21P/PMC75110AF/LIM/1785/C
        -22P/PMC72290AF/LIM/1805/C
        -23P/PMC69460AF/LIM/1810/C
        -24P/PMC33112KL/LIM/2060/C.COI.ICE.PER.REQ
        -25P/PMC66225AF/LIM/2620/C
        -31P/PAG11128AF/LIM/1675/C.CRT.PIL
        -32P/PAG15661KL/LIM/1710/C.RNG.XPH
        -34L/AKE97711KL/LIM/97/BB/716/BY0-34R/AKE97302KL/LIM/97/BB/680/
        BY0
        -35L/AKE96590KL/LIM/97/BB/680/BY0-35R/AKE70450KL/LIM/75/BT/734/
        BY0
        -36L/AKE97415KL/LIM/826/BY0-36R/AKE98119KL/LIM/808/BY0
        -41L/AKE70013KL/LIM/75/BT/716/BY0-41R/AKE70636KL/LIM/755/BY0
        -42L/AKE97937KL/LIM/812/BF/18/BT0-42R/AKE98067KL/LIM/718/BF0
        -43L/AKE70251KL/LIM/100/BB/36/BT/429/BY1-43R/AKE95011KL/LIM/594
        /BY1
        -44L/AKE70325KL/LIM/755/BY0-44R/AKE95446KL/LIM/77/BB/734/BY0
        -51.NIL
        -52/LIM/227/BF/113/BT/254/BY/35/C.VR7
        SI AMS-LIM

        LDM
        KL743/02.PHBVP.C35W24M322.3/11
        -LIM.172/187/8/2.0.T28459.1/3736.2/10080.3/8195.4/5819.5/629
        .PAX/26/23/318.PAD/0/0/1.XPH/32P/0.RNG/32P.REQ/24P.PIL/31P
        .PIL/11P.PER/24P.ICE/24P.CRT/31P.XPH/12R/0.PIL/12L.CRT/12L
        .CRT/11P.COI/24P
        SI CAPT SCHULTE
        AMS-LIM
        SERVICE WEIGHT ADJUSTMENT WEIGHT/INDEX
        ADD
        LIM POTABLE WATER                 903   4.6
        DEDUCTIONS
        NIL
        LIM   BAG 10425    FRE 15986    POS     0    TRA     0
        CHECKED BAGGAGE PIECES LIM 3/T/1/Y/242/B/6 4/F/75/T/4/Y/213/B/3
        LIM 5/F/12/T/6/Y/14
    """.trimIndent()

    val AF500_RAW: String = """
        CPM
        AF500/02.FGSQX
        -11L/AKE02417AF/LIM/352/M-11R/AKE13133AF/LIM/309/M
        -12L/AKE12586AF/LIM/660/BB0-12R/AKE16753AF/LIM/82/BB/648/BF0.
        BKE/1
        -14L/AKE12219AF/LIM/175/CX-14R/AKE16343AF/LIM/607/BB/144/BF0
        -21L/AKE15005AF/LIM/185/C.CRT.PIL.XPS-21R/AKE15669AF/LIM/589/BB
        /252/BF0
        -22L/AKE14551AF/LIM/230/C.CRT.PIL-22R/AKE15074AF/LIM/370/C.ELM
        -22P/N
        -23P/N
        -24P/N
        -25P/PMC76511AF/LIM/1470/C.PLD/L.XPS
        -31L/AKE12289AF/LIM/766/BB0-31R/AKE14225AF/LIM/642/BB0
        -32L/AKE1[????]AF/LIM/595/BF1-32R/AKE15209AF/LIM/394/BB/54/BF1
        -33L/AKE[?????]AF/LIM/660/BB0-33R/AKE13995AF/LIM/501/BB/144/BF0
        -34L/AKE[?????]AF/LIM/730/BB0-34R/AKE16441AF/LIM/248/BT2
        -35L/AKE[?????]AF/LIM/801/BB/126/BF0-35R/AKE13931AF/LIM/483/BB/18
        /BF1
        -36L/AKE14847AF/LIM/518/BB/108/BF0-36R/AKE12086AF/LIM/762/BB0
        -42L/AKE13386AF/LIM/713/BB0-42R/AKE14888AF/LIM/380/BT2
        -43L/AKE15302AF/LIM/660/BB0-43R/AKE16508AF/LIM/689/BF0
        -44L/AKE15104AF/LIM/748/BB0-44R/AKE13937AF/LIM/695/BB0
        -5/LIM/273/BB/10/BF/4/C/5/CX/234/E.CSU.DOC.WMP/1.XPS.VR14
        CDG-LIM
        SI BIKE/1/12R WCMP/1/5

        LDM
        AF500/02.FGSQX.J14W28Y430.3/12
        -LIM.205/230/25/7.0.T18034.1/2977.2/3096.3/7550.4/3885.5/526
        .PAX/13/23/424.PAD/0/0/0.WMP/5/1.BKE/12R/1
        SI
        LIM BAG 13374 FRE 2049 POS 533
    """.trimIndent()

    val DL0151_RAW: String = """
        >JLCC151/ATL<
        CARGO BRD   FLT 0151/16SEP26 ATL > LIM
        A/C POSITION                   | ULD CONTAINER
        12L FR/492                     | 12L/AKE31079DL - CARGA
        21L FR/496                     | 21L/AKY17691DL - CARGA
        21R LM/150                     | 21R/AKY15045DL - POSTALES
        22P FR/794                     | 22P/PMC00961DL - CARGA
        23P FR/954                     | 23P/PMC90610DL - CARGA
        24P FR/2514                    | 24P/PMC93572DL - CARGA
        25P FR/4034                    | 25P/PMC91005DL - CARGA
        32P FR/3954                    | 32P/PMC02679DL - CARGA
        34L LB/33  LD/5  LG/6          | 34L/AKE29031DL - LCL
        34R LB/9   PB/25 PD/3  LG/6    | 34R/AKY17559DL - PRIO LCL
        35L LB/29  LD/9  LG/3          | 35L/AKY03060DL - LCL
        35R LB/21  LD/2  PB/5  PD/1 LG/2 | 35R/AKE29321DL - PRIO LCL*MAN
        41L LB/16  LD/5  PB/7  PD/2 LG/8 | 41L/AKY02454DL - PRIO LCL
        41R LB/28  LD/11 LG/2          | 41R/AKE29346DL - LCL
        42L OB/21  OD/7  OG/3          | 42L/AKE31142DL - XFR
        42R OB/19  OD/6  OG/5          | 42R/AKY02477DL - XFR*MAN WCHR
        50  LB/12  LD/1  OB/2  OD/1 PB/8 | 50 /STROLLER

        ORG SKED ETD OUT OFF DST SKIN ETA IN DP SHIP PSG LP
        ATL 1610 1610 1610 1636 LIM 2155 2157 7C 3324 279 EB

        MAIL: 1LD3
        CARGO: 05PMC+2LD3
        BAGS: 08LD3
        EMPTY ULDS: NONE
    """.trimIndent()

    val AC0088 = SampleLir(
        id = "AC0088",
        airline = Airline.AIR_CANADA,
        flightNumber = "AC0088",
        title = "AC0088 · YUL-LIM",
        subtitle = "Instrucción de descarga · 3 PP (1 estándar + 2 c/ seguros) · 7 Dollys · 1–2 Bulk",
        rawText = AC0088_RAW,
    )

    val KL743 = SampleLir(
        id = "KL743",
        airline = Airline.KLM,
        flightNumber = "KL743",
        title = "KL743 · AMS-LIM",
        subtitle = "CPM/LDM · 11 PP (8 estándar + 3 c/ seguros) · 14 Dollys · 1–2 Bulk",
        rawText = KL743_RAW,
    )

    val AF500 = SampleLir(
        id = "AF500",
        airline = Airline.AIR_FRANCE,
        flightNumber = "AF500",
        title = "AF500 · CDG-LIM",
        subtitle = "CPM/LDM · 3 PP (1 estándar + 2 c/ seguros) · 24 Dollys (2 Correo) · 1–2 Bulk",
        rawText = AF500_RAW,
    )

    val DL0151 = SampleLir(
        id = "DL0151",
        airline = Airline.DELTA,
        flightNumber = "DL0151",
        title = "DL0151 · ATL-LIM",
        subtitle = "CARGO BRD · 6 PP (5 estándar + 1 c/ seguros) · 9 Dollys (1 Postales) · 1 Bulk",
        rawText = DL0151_RAW,
    )

    val all: List<SampleLir> = listOf(AC0088, KL743, AF500, DL0151)

    fun findById(id: String): SampleLir? = all.firstOrNull { it.id.equals(id, ignoreCase = true) }
}
