# Ventario PEA — Especificación de Dominio Operativo (Talma / LAP — LIM)

> **Propósito:** Especificación técnica y operativa verificada contra los 8 archivos de referencia de rampa del Aeropuerto Internacional Jorge Chávez (**LIM** / **SPJC**, operado por **LAP — Lima Airport Partners**) para operaciones de asistencia en tierra de **Talma Servicios Aeroportuarios**.
> Este documento es la fuente única de verdad para el parser de LIR/CPM/LDM (`com.ventario.lir.domain`), el motor de cálculo GSE, las pruebas unitarias y la interfaz de usuario.

---

## 1. Contexto Operativo: Talma, LAP y Gestión de PEA en LIM

- **LAP (Lima Airport Partners):** Concesionario y operador del Aeropuerto Internacional Jorge Chávez (`LIM`). Administra las **PEA** (*Posiciones de Estacionamiento de Aeronaves* / *stands*), las plataformas, las calles de rodaje de servicio y el *Manual de Conducción en Plataformas LAP* (normas de enganche, freno de barra de tiro, longitud máxima de trenes de dollies y aseguramiento obligatorio de ULDs).
- **Talma Servicios Aeroportuarios:** Operador de *ground handling* y rampa en `LIM`. Antes de la llegada de la aeronave (`ETA`), el supervisor o agente de rampa recibe el mensaje de carga (**LIR / CPM / LDM / Offload Instructions / CARGO BRD**) y debe dimensionar y posicionar con anticipación el equipo **GSE (*Ground Support Equipment*)** exacto en la **PEA** asignada.
- **Aerolíneas cubiertas:**
  1. **Delta Air Lines (`DL`)** — Sistema `CARGO BRD` (`>JLCC...<`), mezcla de carga (`PMC` + `AKE/AKY - CARGA`), correo (`POSTALES`), equipaje local/transfer (`LCL`, `PRIO LCL`, `XFR`) y bulk (`50`).
  2. **KLM (`KL`)** — Formato IATA `CPM` + `LDM` (Amadeus Altéa FM), típicamente con **alta proporción de pallets y AKEs de carga** (*"KLM son más palet carga"*).
  3. **Air France (`AF`)** — Formato IATA `CPM` + `LDM` (Amadeus Altéa FM), típicamente con **alta proporción de dollys de equipaje/correo** (*"Francés más dollys"*).
  4. **Air Canada (`AC`)** — Formato PDF/tablet `OFFLOAD INSTRUCTIONS` (`EDNO`), diagrama gráfico de bodegas (`FWD`, `AFT`, `BLK`) con pallets `PLA`/`PMC`, contenedores `AKE` y compartimiento bulk `51`.

### 1.1 Alcance operativo: llegadas a LIM

- Todos los LIR que procesa Foxtro son **llegadas a LIM**. La hora de referencia es la **ETA** y el documento se presenta como **descarga de llegada**.
- No se planifican salidas, ETD ni offload de salida. En Air Canada, `ARR` es la referencia; el título literal del PDF puede decir `OFFLOAD INSTRUCTIONS`, pero la operación se interpreta como llegada.
- En Delta, la ETA es la **segunda hora después de `DST`/`LIM`** en la fila `ORG SKED ETD OUT OFF DST SKIN ETA`; `SKED`, `ETD` y `SKIN` no son la hora de llegada.

---

## 2. Catálogo de Equipos GSE y Referencia Visual

Las 4 categorías de equipo que Ventario calcula para el posicionamiento en PEA son:

| Código interno | Nombre operativo en rampa (ES) | Uso asignado | Referencia física (archivos subidos) |
| :--- | :--- | :--- | :--- |
| `PALLET_DOLLY_FULL_LOCKS` | **Porta Palets con TODOS los seguros** | 1) **Medias paletas `PLA`** (60.4"×125"): por su ancho no entran dos en un mismo porta-palet; cada PLA requiere 1 full-lock para fijarla lateralmente.<br>2) **Pares de contenedores `AKE`/`AKY` de carga** (`2 AKE/AKY carga = 1 Porta Palet con todos los seguros`). Si es impar, `ceil(N / 2)` y se emite alerta por el AKE suelto.<br>**No** se usa para `PMC`/`PAG` completos. | `media_1796422288925_84f4e8ef.png` (galvanizado/plateado con rodillos y **seguros amarillos centrales y laterales abatibles**) y `media_1796422352888_59d8f89c.jpg` (azul con rodillos, topes perimetrales y **seguros rojos centrales abatibles**). |
| `PALLET_DOLLY_STANDARD` | **Porta Palets estándar (sin todos los seguros)** | Plataforma de rodillos con topes en extremos para un pallet completo (`PMC`/`PAG`), **sin seguros intermedios/centrales funcionales**.<br>- **Base para todos los `PMC`/`PAG` completos:** 1 pallet = 1 porta-palet estándar.<br>- **KLM/AF `FULL DPL` / `2DPL`:** equivale a **2 pallets completos** y se transporta en **1 dolly grande** = **1 porta-palet estándar**; no sumar un segundo equipo.<br>- **Prohibido** para `AKE`/`AKY` de carga y para `PLA` (riesgo de desplazamiento o caída en plataforma LAP). | Similar a porta palet de rodillos sin juego completo de seguros centrales/intermedios. |
| `CONTAINER_DOLLY` | **Dollys para maletas / contenedores** | **1 Dolly por cada `AKE`/`AKY`** que transporte:<br>- Equipaje (`B`, `BB`, `BF`, `BT`, `BY`, `BB0`/`BBO`, `BF0`/`BFO`, `BF1`, `BT0`, `BT2`, `BY0`, `BY1`, `LCL`, `PRIO LCL`)<br>- Conexiones / Transfer (`XFR`, `BT`)<br>- **Correo en contenedor (`M`, `POSTALES`, `MAIL`)**: el correo en AKE/AKY **sí se cuenta en Dollys** con badge `MAIL / POSTALES` y opción de asignar dolly dedicado de correo. | Dolly portacontenedor giratorio para base LD3 (`AKE`/`AKY`). |
| `BULK_CART` | **Carretas para el Bulk** | Equipaje suelto, coches de bebé (`STROLLER`), sillas de ruedas (`WCHR`, `WCMP`), correo bulk (`INM MAIL`), documentos (`DOC`), `GB` (por confirmar), transfer bulk (`BT`/`INT`) y carga suelta (`C`/`CX`/`BLK`) en compartimientos **`5` / `50` / `51` / `52`**, **excluyendo `NIL`**. | Carreta de equipaje/carga bulk con barandas laterales y lona/freno de barra. |

---

## 3. Reglas Exactas de Negocio y Clasificación

### 3.1 Clasificación de Tipos de ULD (Prefijo de 3 letras)
- **Pallets completos (`PMC`, `PAG`, `P1P`, `P6P`, etc. = 1 `PALLET_DOLLY_STANDARD`):**
  `PMC`, `PAG`, `P1P`, `P6P`, `PAJ`, `PAP`, `PGA`, `PGB`, `PNA`, `PRA`, `PZA`, `QKE` (si es pallet base 88/96x125; cada pallet completo ocupa una plataforma estándar).
- **Media paleta `PLA` (60.4"×125" = 1 `PALLET_DOLLY_FULL_LOCKS`):**
  Por su ancho no entran dos en un mismo porta-palet; cada PLA se fija lateralmente en un full-lock.
- **Contenedores mitad de bodega / LD3 (base 61.5"×60.4"):**
  `AKE`, `AKY`, `AKH`, `AKN`, `AKP`, `AKW`, `AVE`, `DPE`, `DQF`, `RKN` (nota: `RKN` refrigerado puede requerir alerta especial, pero a efectos de huella LD3 ocupa 1 posición de medio ancho).
- **Compartimientos Bulk (no ULD):**
  Posiciones `5`, `50`, `51`, `52`, o sección explícita `BLK`. Si su contenido es `NIL` o vacío (`-51.NIL`), **NO** genera carreta (`0`).
- **Posición doble KLM/AF (`FULL DPL`, `2DPL`, `DPL FULL`):**
  Una sola posición equivale a **2 pallets completos** (`palletUnits = 2`) y se traslada en **1 dolly grande**. Para GSE cuenta como **1 `PALLET_DOLLY_STANDARD`**, no como 2. El sistema emite una alerta informativa `FULL DPL · dolly grande` con la posición.

### 3.2 Reglas de Carga (`CARGO`) vs Equipaje (`BAGGAGE`) vs Correo (`MAIL`) vs Vacío (`EMPTY`/`NIL`)

#### A. Cómo expresa cada aerolínea un `AKE`/`AKY` de Carga (`CARGO`):
1. **KLM (`KL`) y Air France (`AF`) — Formato CPM:**
   - El segmento de carga tras el peso tiene categoría empezando por `C`:
     - Exacto `/C` (ej. `-13L/AKE70746KL/LIM/470/C`)
     - Con SHC `/C.<SHC>` (ej. `/C.CRT.PIL`, `/C.XPH`, `/C.ELM`, `/C.COI.ICE.PER.REQ`, `/C.RNG.XPH`, `/C.PLD/L.XPS`)
     - **`/CX`** (ej. `-14L/AKE12219AF/LIM/175/CX`): **CONFIRMADO matemáticamente contra LDM `FRE 2049`** en `AF500` — `/CX` es carga (*Cargo Express / Transfer Freight*) con peso bruto > tara (`175 kg`) y se suma en `FRE`, **NO** es contenedor vacío `/X`.
   - **Nota sobre contenedores vacíos (`/X`):** Si un ULD tiene únicamente `/X` (sin `C`, y peso cercano a tara 55–85 kg), es un ULD vacío de reposicionamiento (`EMPTY`): un AKE vacío va a 1 Dolly (badge `VACÍO`) y un Pallet vacío va a 1 Porta Palet, nunca confundir con `NIL` (hueco vacío en aeronave = `0` GSE).
2. **Air Canada (`AC`) — Instrucción de descarga de llegada (`EDNO`):**
   - Recuadro `[C]` debajo del serial del ULD (ej. `21 PLA53065R7 LIM` → `C 8/940kg 100%`). En OCR puede leerse como `C`, `[C]`, `(C)` o `C <piezas>/<peso>kg`.
3. **Delta Air Lines (`DL`) — CARGO BRD:**
   - Texto `- CARGA` en la columna derecha `ULD CONTAINER` (ej. `12L/AKE31079DL - CARGA`, `21L/AKY17691DL - CARGA`) y prefijo `FR/` en la columna izquierda `A/C POSITION`.

#### B. Regla matemática de Porta Palets para pallets y `AKE`/`AKY` de carga:
- Sea `P_full = cantidad de pallets completos (PMC, PAG, P1P, etc.)`.
- Sea `P_pla = cantidad de medias paletas PLA`.
- Sea `A_c = cantidad de AKE/AKY clasificados como CARGO`.
- **Fórmula exacta:**
  - `portaPaletsEstandar = P_full` (1 por pallet completo; `FULL DPL`/`2DPL` = 2 pallets equivalentes pero **1** dolly grande)
  - `portaPaletsFullLock = P_pla + ceil(A_c / 2.0) = P_pla + (A_c + 1) / 2` (división entera)
  - **`totalPortaPalets = P_full + P_pla + (A_c + 1) / 2`**
  - **`tieneAkeCargaImpar = (A_c % 2 == 1)`**
- **Regla de Alerta Impar (OBLIGATORIA):**
  - Cada pareja de 2 `AKE`/`AKY` de carga va sobre **1 Porta Palet con TODOS los seguros**.
  - Si `A_c` es **impar** (`A_c % 2 == 1`), `ceil(A_c / 2)` ya reserva el porta palet con todos los seguros adicional para el contenedor suelto, **Y el sistema debe mostrar una alerta explícita**:
    > *"AKE de carga impar: queda 1 AKE de carga suelto (`<POS>/<ULD>`) que ocupa 1 Porta Palet con todos los seguros propio (1/2 ocupado)."*

#### C. Regla de Distinción: Porta Palets con TODOS los seguros vs Estándar (sin todos los seguros):
1. En el cálculo principal de requerimiento de PEA (`setup`):
   - **`portaPaletsEstandar = P_full`**: cada `PMC`/`PAG` completo va en una plataforma estándar.
   - **`portaPaletsConSeguros = P_pla + ceil(A_c / 2)`**: cada `PLA` y cada pareja de `AKE`/`AKY` de carga va en full-lock.
   - No se asigna un full-lock a un `PMC`/`PAG` completo como requerimiento base; se reserva para las cargas que realmente necesitan los seguros.
2. En el **modo de control de inventario de PEA** (cuando el usuario ingresa cuántos `conSegurosDisponibles` y `estandarDisponibles` tiene disponibles en plataforma):
   - Los `portaPaletsPorAkeCarga = ceil(A_c / 2)` y los `PLA` **NO son negociables**: requieren obligatoriamente `PALLET_DOLLY_FULL_LOCKS`. Si `conSegurosDisponibles < portaPaletsConSeguros`, emitir **ALERTA CRÍTICA DE SEGURIDAD**; el estándar no puede cubrir AKE/AKY ni PLA.
   - Si faltan `PALLET_DOLLY_STANDARD` para los `PMC`/`PAG`, se puede usar un full-lock **sobrante** para un pallet completo, verificando topes extremos, nunca para AKE/AKY ni PLA.

#### D. Regla de Dollys para Maletas, Conexiones (`XFR`/`BT`) y Correo (`M`/`POSTALES`/`MAIL`):
- Sea `A_b` = cantidad de `AKE`/`AKY` con equipaje local, prioritario o transferencia:
  - **KL/AF:** cualquier código de equipaje `B`, `BB`, `BF`, `BT`, `BY`, `BB0`/`BBO`, `BF0`/`BFO`, `BF1`, `BT0`, `BT2`, `BY0`, `BY1`.
  - **Splits múltiples en un mismo AKE:** En KL/AF un solo AKE puede combinar varias categorías con sus pesos (ej. `-12R/AKE16753AF/LIM/82/BB/648/BF0.BKE/1` o `-43L/AKE70251KL/LIM/100/BB/36/BT/429/BY1`). **Sigue siendo 1 solo contenedor = 1 solo Dolly**, acumulando todos sus badges (`BB`, `BF0 [PRIO]`, `BT [XFR]`, `BKE/1`).
  - **AC:** `[B]`, `[BF]` (con o sin `PRIO`), `[BB]`, `[BT]`, `[BY]`.
  - **DL:** `- LCL`, `- PRIO LCL`, `- PRIO LCL*MAN`, `- XFR`, `- XFR*MAN WCHR`.
- Sea `A_m` = cantidad de `AKE`/`AKY` con correo:
  - **KL/AF:** `/M` (ej. `11L/AKE02417AF/LIM/352/M`).
  - **DL:** `- POSTALES` / `LM/` (ej. `21R/AKY15045DL - POSTALES`).
  - **AC:** `MAIL` dentro de un AKE/AKY.
- **Regla de Correo en Dollys (OBLIGATORIA):**
  - El correo en contenedor `AKE`/`AKY` **SIEMPRE se suma a Dollys** (`totalDollys = A_b + A_m`), ya que *"el correo puede ir en dollys"* y *"AKE = dice M es correo, es en dolly"*.
  - Cada unidad de `A_m` lleva badge destacado **`MAIL / POSTALES`** con su posición y matrícula (ej. `21R · AKY15045DL` o `11L · AKE02417AF`, `11R · AKE13133AF`).
  - El cálculo expone también el desglose (`dollysEquipaje = A_b`, `dollysCorreo = A_m`) y una opción/toggle de vista: *"Separar Dolly dedicado para Correo/Postales"* (mantiene el total `A_b + A_m`, pero separa visualmente los dollys asignados exclusivamente a correo para despacho directo a rampa postal/aduana).

#### E. Regla de Carretas para el Bulk (`5`, `50`, `51`, `52`, `BLK`):
- Si no existen líneas bulk o todas son `NIL` (ej. `-51.NIL` sin `-52`): `carretasBulk = 0`.
- Si existe al menos un compartimiento bulk con contenido no-`NIL`:
  - **Regla base:** `carretasBulk = 1` si el bulk es solo equipaje/sueltos.
  - **Segunda carreta:** `carretasBulk = 2` si mezcla equipaje con **carga** (`C`/`CX`) o **correo** (`MAIL`/`POSTALES`/`INM MAIL`). Los sobres `DOC` de 1 kg **no** generan carreta propia.
  - **Reglas de alerta y desglose en Bulk:**
    - `STROLLER`: coche de bebé en puerta/bulk (ej. Delta `50 /STROLLER`) → Badge **`STROLLER`** (entrega rápida en puente/puerta).
    - `WCHR` / `WCMP`: silla de ruedas manual o asistida (ej. AF `WCMP/1/5` en Hold 5, o Delta `WCHR` dentro de `42R` AKE) → Badge **`WCHR / SILLA`**.
    - `BKE/1` (`BIKE`): bicicleta (en AF `12R` va dentro de AKE `AKE16753AF` + `SI BIKE/1/12R`, notificar en dolly correspondiente).
    - `E` / `CSU` / `COMAT`: equipo de compañía; emitir alerta para confirmar con tripulación si permanece a bordo o se descarga (ej. AF `-5` con `E.CSU.DOC.WMP`).
    - **Mezcla Bulk Equipaje + Carga/Correo/DOC** (ej. AC `51` tiene `GB` + `DOC` + `INM MAIL` + `BT INT`; KL `52` tiene `BF/BT/BY` + `35 kg C.VR7`; AF `5` tiene `BB/BF` + `C/CX` + `E.CSU.DOC.WMP`): la app muestra `1–2` carretas y recomienda la 2.ª para segregar equipaje de carga/correo.
  - **Air Canada:** la página 2 (`BLK`/bodega 51) es obligatoria; nunca cerrar el cálculo solo con la página 1.

---

## 4. Diccionario Completo de Códigos (IATA AHM 587 / 583, Altéa FM, Delta, Air Canada)

### 4.1 Códigos de Categoría en CPM/LDM (KLM y Air France — Altéa FM / IATA AHM 587 & 510)
| Código | Significado | Clasificación Ventario | Badge / Alerta |
| :--- | :--- | :--- | :--- |
| `C` | General Cargo (también `C.` y `C.<SHC>`, ej. `C.CRT.PIL`) | `CARGO` | `CARGA` |
| `CX` | Cargo Express / Transfer Cargo (no vacío; verificado en `FRE 2049` de AF500) | `CARGO` | `CARGA (CX)` |
| `FULL DPL` / `2DPL` | Posición doble KLM/AF: 2 pallets completos equivalentes | `CARGO` o `BAGGAGE` según su código | `FULL DPL · 1 dolly grande` |
| `M` | Mail (Correo postal en ULD) | `MAIL` (en Dolly si es AKE) | `MAIL / POSTALES` |
| `B` / `BB` / `BB0` / `BBO` | Equipaje local AF/KL. El sufijo es un subtipo Altéa, **no una cantidad** | `BAGGAGE` | `EQUIPAJE` |
| `BC` | Equipaje Business AF/KL | `BAGGAGE` | `BC` |
| `BF` / `BF0` / `BFO` / `BF1` | Equipaje prioritario / First (AF/KL) | `BAGGAGE` + `PRIO` | `PRIO (BF)` |
| `BT` / `BT0` / `BT2` | Equipaje en conexión / transferencia | `BAGGAGE` + `XFR` | `XFR (BT)` |
| `BY` / `BY0` / `BY1` | Equipaje Economy AF/KL | `BAGGAGE` | `BY` |
| `E` / `E.<SHC>` | Equipo extra / COMAT de aerolínea (ej. `E.CSU.DOC.WMP`); **no es carga** | `BULK_EQUIP` en bulk; en AKE/AKY sigue siendo 1 Dolly | `COMAT / E` |
| `N` / `NIL` | Posición vacía sin ULD (`-22P/N`, `-51.NIL`) | `EMPTY_SLOT` | Ignorar (`0 GSE`) |
| `X` (solo) | ULD físico vacío (reposicionamiento, peso = solo tara) | `EMPTY_ULD` | `ULD VACÍO` |

> **Sufijos de categoría:** `BB0`, `BF0`, `BFO`, `BT0`, `BT2`, `BY0` y `BY1` llevan un subtipo Altéa al final; no son piezas, kilos ni una clase distinta. El sufijo **no es NIL**: en KL743/AF500 aparecen en líneas con peso real (`BY0` 826 kg, `BF0` 718 kg, `BB0` 660 kg). No leer `BB0` como Business ni `BF0` como First por el dígito.

### 4.2 Códigos Especiales de Manejo (SHC) y Notas en KLM / Air France
| Código | Significado verificado | Relevancia en PEA |
| :--- | :--- | :--- |
| `CRT` | *Controlled Room Temperature* (+15 °C a +25 °C) | Cadena de frío / Pharma (despacho rápido a almacén) |
| `PIL` | *Pharmaceuticals* (productos farmacéuticos) | Prioridad almacén farmacéutico |
| `XPH` | *Express Pharmaceuticals* | Alta prioridad pharma |
| `XPS` | *Express Cargo* (commodity de carga express) | Paquetería/carga express prioritaria |
| `ICE` | *Dry Ice* (hielo seco, DGR) | Mercancía peligrosa refrigerada |
| `PER` | *Perishable Cargo* | Perecibles |
| `REQ` | *Dangerous Goods in Excepted Quantities* | DGR cantidades exceptuadas |
| `RNG` | *Non-flammable, non-toxic gas* (DGR 2.2) | DGR gas no inflamable |
| `ELM` | *Lithium Metal Batteries (Section II)* | Baterías de litio exceptuadas |
| `COI` | Indicador interno de carga/refrigerado/cadena fría KLM (acompaña `ICE.PER.REQ`) | Revisión cadena fría / documentos |
| `PLD` / `L.XPS` | Configuración de contorno/pallet `PLD` con commodity `XPS` (carga express) en cubierta inferior (`L`) | Pallet cargo prioritario |
| `CSU` | *Catering Supplies Unmanifested* | Suministros de catering (COMAT) |
| `DOC` | Documentos de vuelo / compañía | Entrega rápida despacho/tráfico |
| `WMP` / `WCMP` | Silla de ruedas manual (*Manual Wheelchair*, p.ej. `WCMP/1/5` = 1 silla en bodega 5) | Entrega en puerta / equipaje especial |
| `BKE` / `BIKE` | Bicicleta (ej. `BKE/1` en `12R`, `SI BIKE/1/12R`) | Equipaje sobredimensionado en Dolly `12R` |
| `VR7` / `VR14` | Código variable/versión de restricción/distribución de bodega en Altéa | Informativo de control de carga |

### 4.3 Códigos Delta Air Lines (`CARGO BRD` / `JLCC`)
| Código | Significado | Clasificación Ventario |
| :--- | :--- | :--- |
| `CARGA` + `FR/<kg>` | Carga aérea (*Freight*) en **kg** | `CARGO` |
| `POSTALES` + `LM/<kg>` | Correo postal (*Mail*) en **kg** | `MAIL` (en Dolly si AKE/AKY) |
| `LCL` + `LB/<pcs>` / `LD/<pcs>` / `LG/<pcs>` | Equipaje local destino LIM: `LB` maletas, `LD` pesado, `LG` gate; valores en **piezas** | `BAGGAGE` |
| `PRIO LCL` (+ `*MAN`) + `PB/PD/PG` | Equipaje local prioritario: `PB` maletas, `PD` pesado, `PG` gate; **piezas** | `BAGGAGE` + `PRIO` |
| `XFR` (+ `*MAN`) + `OB/OD/OG` | Equipaje en conexión/transferencia (*offline/online bags*); **piezas** | `BAGGAGE` + `XFR` |
| `WCHR` | Silla de ruedas (*Wheelchair*) dentro de ULD (ej. `42R/AKY02477DL - XFR*MAN WCHR`) | Alerta `WCHR` en ese Dolly |
| `50 /STROLLER` | Coche de bebé + equipaje suelto en Bulk 50 (`LB/LD/OB/OD/PB`) | `BULK_CART` + Alerta `STROLLER` |

> **Pie Delta:** `MAIL: 1LD3`, `CARGO: 05PMC+2LD3` y `BAGS: 08LD3` cuentan **ULD**, no kilos ni piezas. No sumarlos otra vez al detalle de líneas: el correo puede aparecer tanto en la línea `POSTALES` como en el pie `MAIL`.

### 4.4 Códigos Air Canada (instrucción de descarga de llegada / `EDNO`)
| Código | Significado | Clasificación Ventario |
| :--- | :--- | :--- |
| `FIN805 CGHPX B788` | Número de flota (`FIN`), matrícula (`C-GHPX`) y aeronave (`B787-8`) | Cabecera de vuelo |
| `PLA` / `PMC` | Pallets: `PLA` media paleta 60.4"×125" (1 full-lock c/u) / `PMC` 96"×125" (1 estándar) | `PALLET_DOLLY_FULL_LOCKS` para PLA; `PALLET_DOLLY_STANDARD` para PMC |
| `[C]` | Carga (*Cargo*); el formato `8/940kg` significa **8 piezas / 940 kg** | `CARGO` |
| `[B]` | Equipaje local (*Baggage*, con etiqueta de carrusel/lote `LOC 1..6`) | `BAGGAGE` |
| `[BF]` + `PRIO` | Equipaje prioritario (`PRIO`); no implica por sí solo First ni Business | `BAGGAGE` + `PRIO` |
| `NIL` | Posición vacía | `EMPTY_SLOT` (`0 GSE`) |
| `BLK 0AC LIM GB` | Código `GB` de bulk aún **no confirmado** (posible *gate bag*); se mantiene como equipaje de puerta por práctica de estación | `BULK_CART` + revisión |
| `CD 088AC LIM C ... DOC` | Documentos de compañía / carga en bulk (`DOC`) | `BULK_CART` + Badge `DOC` |
| `BCG 5525AC LIM C ... INM MAIL` | Correo internacional / entrante en bulk (`INM MAIL`) | `BULK_CART` + Badge `MAIL` |
| `BLK 0AC LIM BT ... INT` | Equipaje de transferencia internacional en bulk (`BT INT`) | `BULK_CART` + Badge `BT / XFR` |
| `C.M` | Metros cúbicos (volumen en bulk, ej. `0.2 C.M`) | Informativo |

---

## 5. Reglas de Detección de Aerolínea y Parsing (Multi-Formato)

### 5.1 Detección automática de aerolínea (Orden de prioridad)
1. **Priorizar SIEMPRE la cabecera de vuelo** sobre el sufijo de propietario del ULD (porque en KLM `KL743` viajan ULDs propiedad de Air France como `PMC75110AF` y `PAG11128AF`, y en Air France `AF500` pueden viajar ULDs `KL` del pool `AFKL`):
   - **Delta (`DL`)**: Contiene `CARGO BRD` o `>JLCC` o `FLT \d+.*LIM` o líneas `<pos>/(AKE|AKY|PMC)\d+DL`.
   - **Air Canada (`AC`)**: Contiene `OFFLOAD INSTRUCTIONS` (título literal del PDF de llegada) o `FIN\d+` o `AC\d{3,4}` o `BLK 0AC`.
   - **KLM (`KL`)**: Cabecera `KL\d{2,4}` o matrícula `PH[A-Z]{3}` (ej. `KL743/02.PHBVP`).
   - **Air France (`AF`)**: Cabecera `AF\d{2,4}` o matrícula `FG[A-Z]{3}` (ej. `AF500/02.FGSQX`).

### 5.2 Reglas críticas de parsing por formato y tolerancia a OCR

1. **CPM/LDM (`KL` y `AF`):**
   - **Ignorar la sección `LDM` y `SI ` para el conteo de ULDs** (o usar `LDM` solo para metadatos/validación cruzada de pesos y notas como `WCMP/1/5` o `BIKE/1/12R`). Cortar la extracción de posiciones al llegar a `SI `, `LDM`, o `AMS-LIM` / `CDG-LIM`.
   - **Líneas múltiples y partidas:**
     - Una sola línea CPM suele contener **dos posiciones** separadas por `-` (ej. `-12L/AKE97668KL/LIM/452/C.CRT.PIL-12R/AKE95978KL/LIM/150/C.XPH`).
     - Una posición puede continuar en la siguiente línea sin `-` inicial (ej. `BY0`, `/BY1`, `/BF1`, `BKE/1`, `/252/BF0`).
     - **Algoritmo:** Unir líneas de continuación (líneas dentro del bloque `CPM` que no comienzan por `-`, `CPM`, `SI`, `LDM`, ni código de vuelo) a la línea anterior (sin insertar `/` adicional si ya termina en `/`, o con espacio/sin espacio según corresponda), y luego extraer todas las ocurrencias con el patrón:
       `-(?<pos>\d{1,2}[A-Z]?)[/.](?<body>.+?)(?=(?:-\d{1,2}[A-Z]?[/.])|$)`
   - **Tolerancia OCR en seriales:** Si hay reflejo/flash o ruido OCR en un serial (`AKE1????AF`, `AKE13Z44AF`, `0`/`O`, `1`/`I`), conservar el tipo ULD (`AKE`) y la posición (`32L`, `33L`, etc.) como claves primarias para no perder ningún equipo GSE.

2. **Air Canada — instrucción de descarga `EDNO` (`AC`):**
   - **PDF nativo vs Foto de tablet (OCR):**
     - En PDF nativo o OCR de Página 1, cada celda tiene `<POS> <ULD_SERIAL> <DEST>` (ej. `21 PLA53065R7 LIM`) seguido de `[C|B|BF] <pcs>/<wt>kg <pct>%` (y opcionalmente `LOC <n>` o `PRIO`).
     - En OCR de diagrama 2 columnas (`31L` | `31R`), ML Kit puede leer la fila izquierda y derecha juntas o en bloques separados. Usar coincidencia por tokens de posición (`11P`, `12P`, `14L`, `14R`, `21`, `22`, `22P`, `31L`, `31R`, `32L`, `32R`, `33L`, `33R`, `41L`, `41R`, `42P`) seguida de `NIL` o `<ULD_TYPE><SERIAL>` (`(PLA|PMC|PAG|AKE|AKY)[A-Z0-9]{4,8}`).
     - Filtrar texto vertical `D O O R` y el pie legal bilingüe (`AIRCRAFT LOADED IN ACCORDANCE...` / `APPAREIL CHARGE...`).
     - En Página 2 (`BLK`), detectar la cabecera `51` (o `BLK`) y capturar las líneas `- BLK ...`, `- CD ...`, `- BCG ...`.

3. **Delta `CARGO BRD` (`DL`):**
   - Cada fila tiene columna izquierda (`12L FR/492`, `34L LB/33 LD/5 LG/6`) y columna derecha (`12L/AKE31079DL - CARGA`, `50 /STROLLER`).
   - En OCR de tabla, capturar preferentemente los patrones de columna derecha:
     - ULD: `(\d{1,2}[LP R])\s*/\s*([A-Z]{3}[A-Z0-9]+)\s*[-–]\s*(.+)`
     - Bulk: `(5\d)\s*/\s*(.+)`
   - **Hora de llegada:** en `ATL 1610 1610 1610 1636 LIM 2155 2157 7C 3324 279 EB` el orden es `ORG SKED ETD OUT OFF DST SKIN ETA`; la ETA es `2157` (segunda hora tras `LIM`). No usar `SKED`/`ETD` (`1610`) ni `SKIN` (`2155`).
   - Leer opcionalmente el resumen inferior (`MAIL: 1LD3`, `CARGO: 05PMC+2LD3`, `BAGS: 08LD3`, `EMPTY ULDS: NONE`) para validación cruzada automática (si hay discrepancia por OCR, mostrar advertencia de revisión).

### 5.3 Reglas de lectura por aerolínea (guía 2026)

**Air Canada (`EDNO`):**
1. Leer alertas laterales `BROKEN/U/S`, `HAZ`, `LIVE/SPECIAL HANDLING`, `SPECIAL INSTRUCTIONS`; si no son `NIL`, mostrar alerta.
2. Página 1: descartar `NIL`; extraer posición, prefijo (`PMC/PAG/PLA/AKE`), categoría `[C]/[B]/[BF]/[BT]/[M]` y etiquetas `PRIO`/`LOC`.
3. Equipo: `PMC/PAG` → estándar; `PLA` → full-lock 1:1; `AKE + [C]` → full-lock 2:1; `AKE + [B]/[BF]/[BT]/[M]` → dolly.
4. Página 2 (`BLK`/51) obligatoria: separar `BT/INT`/bultos de equipaje de `INM MAIL`/carga `C`; ignorar `DOC` de 1 kg para carretas.

**Delta (`CARGO BRD`):**
1. Validar el pie: `MAIL + BAGS` debe coincidir con los dollys fila por fila; si `EMPTY ULDS != NONE`, sumar esos equipos.
2. Separar por posición: `11–25` FWD; `32–43` AFT; `AKE` y `AKY` son LD3 equivalentes.
3. Clasificar por etiqueta derecha/código izquierdo: `PMC/PAG + FR` → estándar; `AKE/AKY + FR` → full-lock 2:1; `AKE/AKY + LM/POSTALES` → dolly; `LCL/PRIO LCL/XFR` → dolly con PRIO/XFR.
4. Fila `50/BULK`: solo maletas/STROLLER → 1 carreta; si además trae carga/postales → 2 carretas.

**KLM (`CPM + LDM`):**
1. Leer `BAG/FRE/POS/TRA`; `POS=0` significa sin `/M`; `TRA>0` marca tránsito que no se descarga.
2. Separar cada posición L/R por el guion; ignorar sufijo de propietario `KL/AF` y evaluar el prefijo del ULD.
3. `PMC/PAG` → estándar; `AKE /C` → full-lock 2:1; `AKE /BB,/BF,/BF0,/BY0,/BY1,/BT,/BT0` → dolly (1 por ULD, aunque mezcle BT+BY0); `BF/BF0` prioridad.
4. Bulk `-51/-52`: `NIL` se salta; si mezcla equipaje con `/C`, 2 carretas.

**Air France (`CPM + LDM`):**
1. Leer `BAG/FRE/POS` y notas `SI` (`BIKE`, `WCMP`).
2. Ignorar posiciones `/N`; separar L/R; `PMC/PAG` → estándar; `AKE /C` o `/CX` → full-lock 2:1; `AKE /M` → dolly (nunca full-lock); `BB/BB0/BF0/BF1/BT/BT2` → dolly con PRIO/XFR.
3. Bulk `-5`: separar equipaje (`BB/BF` + `WMP`) de carga (`C/CX`) en 2 carretas; alertar si hay `E`/COMAT.

**Errores críticos:** no mezclar `/M`/`POSTALES` con carga; no agrupar dos `PLA`; no contar dos veces un AKE mixto (`-42L/.../BF/18/BT0` = 1 dolly); no olvidar pallets AFT (`31P/32P` KLM, `32P/33P` Delta).

---

## 6. Transcripción Exacta y Cálculo Verificado de los 5 Ejemplos Reales

### Ejemplo 1: Air Canada `AC0088` (`02DEC2026`, `YUL-*LIM*`, B788)
**Archivos fuente:** `media_1796422166409_4498ed51.pdf` (2 págs.) y `media_1796422122008_92313672.jpg`.

#### Transcripción exacta:
```text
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
```

#### Tabla posición por posición y cálculo GSE (`AC0088`):
| Posición | ULD / Carga | Tipo | Categoría | Peso / Detalle | Equipo GSE asignado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `11P`, `12P`, `14L`, `14R` | `NIL` (×4) | — | `EMPTY_SLOT` | — | 0 |
| `21` | `PLA53065R7` | `PLA` | `CARGO` (`[C]`) | 940 kg (8 pcs) | **1 Porta Palet c/ todos los seguros** |
| `22` | `PLA70776R7` | `PLA` | `CARGO` (`[C]`) | 960 kg (1 pc) | **1 Porta Palet c/ todos los seguros** |
| `22P` | `PMC62187R7` | `PMC` | `CARGO` (`[C]`) | 3066 kg (3 pcs) | **1 Porta Palet estándar** |
| `31L` | `AKE67758R7` | `AKE` | `BAGGAGE` (`[B]`) | 735 kg (39 pcs, `LOC 3`) | **1 Dolly** |
| `31R` | `AKE71597R7` | `AKE` | `BAGGAGE` (`[B]`) | 769 kg (41 pcs, `LOC 1`) | **1 Dolly** |
| `32L` | `AKE12518R7` | `AKE` | `BAGGAGE` (`[B]`) | 881 kg (48 pcs, `LOC 5`) | **1 Dolly** |
| `32R` | `AKE34196R7` | `AKE` | `BAGGAGE` (`[B]`) | 762 kg (41 pcs, `LOC 2`) | **1 Dolly** |
| `33L` | `AKE67876R7` | `AKE` | `BAGGAGE` (`[B]`) | 701 kg (37 pcs, `LOC 4`) | **1 Dolly** |
| `33R` | `AKE77616R7` | `AKE` | `BAGGAGE` (`[B]`) | 361 kg (17 pcs, `LOC 6`) | **1 Dolly** |
| `41L` | `AKE40142R7` | `AKE` | `BAGGAGE` (`[BF] PRIO`) | 446 kg (22 pcs, `PRIO`) | **1 Dolly** (badge `PRIO / BF`) |
| `41R`, `42P` | `NIL` (×2) | — | `EMPTY_SLOT` | — | 0 |
| `51` | Bulk (`GB` + `DOC` + `INM MAIL` + `BT INT`) | `BLK` | `MIXED_BULK` | 316 kg (25 pcs, 3.1 C.M) | **1 Carreta Bulk** (alerta: `GB` + `DOC` + `MAIL` + `BT INT`) |

**Totales esperados `AC0088`:**
- **Porta Palets estándar (PMC/PAG):** **`1`** (1 pallet completo `22P PMC62187R7`)
- **Porta Palets con TODOS los seguros (PLA + AKE/AKY):** **`2`** (2 medias paletas PLA: `21` y `22`; 0 AKE carga; sin impar)
- **Total Porta Palets:** **`3`**
- **Dollys para maletas / contenedores:** **`7`** (`7` equipaje, incluye `1 PRIO` en `41L`; `0` correo en AKE)
- **Carretas para el Bulk:** **`1–2`** (bodega `51` mixta: `GB` + `DOC` + `INM MAIL` + `BT INT`; 2.ª recomendada para segregar correo)

---

### Ejemplo 2: KLM `KL743/02.PHBVP` (`AMS-LIM`, B777-300ER)
**Archivos fuente:** `media_1796422204379_093ded6f.jpg` y `media_1796422127185_03d1c90e.jpg`.

#### Transcripción exacta:
```text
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
```

#### Tabla posición por posición y cálculo GSE (`KL743`):
| Posición | ULD / Carga | Tipo | Categoría | Peso bruto (kg) / Códigos | Equipo GSE asignado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `11P` | `PMC22237KL` | `PMC` | `CARGO` | 760 (`C.CRT.PIL`) | **1 Porta Palet estándar** |
| `12L` | `AKE97668KL` | `AKE` | `CARGO` | 452 (`C.CRT.PIL`) | Par AKE Carga #1 (`12L+12R`) → **1 Porta Palet c/ todos los seguros** |
| `12R` | `AKE95978KL` | `AKE` | `CARGO` | 150 (`C.XPH`) | *(va en Par #1 con `12L`)* |
| `13L` | `AKE70746KL` | `AKE` | `CARGO` | 470 (`C`) | Par AKE Carga #2 (`13L+13R`) → **1 Porta Palet c/ todos los seguros** |
| `13R` | `AKE94922KL` | `AKE` | `CARGO` | 470 (`C`) | *(va en Par #2 con `13L`)* |
| `14L` | `AKE96729KL` | `AKE` | `CARGO` | 756 (`C`) | Par AKE Carga #3 (`14L+14R`) → **1 Porta Palet c/ todos los seguros** |
| `14R` | `AKE97356KL` | `AKE` | `CARGO` | 678 (`C`) | *(va en Par #3 con `14L`)* |
| `21P` | `PMC75110AF` | `PMC` | `CARGO` | 1785 (`C`) | **1 Porta Palet estándar** |
| `22P` | `PMC72290AF` | `PMC` | `CARGO` | 1805 (`C`) | **1 Porta Palet estándar** |
| `23P` | `PMC69460AF` | `PMC` | `CARGO` | 1810 (`C`) | **1 Porta Palet estándar** |
| `24P` | `PMC33112KL` | `PMC` | `CARGO` | 2060 (`C.COI.ICE.PER.REQ`) | **1 Porta Palet estándar** (alerta `ICE/PER/REQ`) |
| `25P` | `PMC66225AF` | `PMC` | `CARGO` | 2620 (`C`) | **1 Porta Palet estándar** |
| `31P` | `PAG11128AF` | `PAG` | `CARGO` | 1675 (`C.CRT.PIL`) | **1 Porta Palet estándar** |
| `32P` | `PAG15661KL` | `PAG` | `CARGO` | 1710 (`C.RNG.XPH`) | **1 Porta Palet estándar** (alerta `RNG/XPH`) |
| `34L` | `AKE97711KL` | `AKE` | `BAGGAGE` | 813 (`97 BB / 716 BY0`) | **1 Dolly** |
| `34R` | `AKE97302KL` | `AKE` | `BAGGAGE` | 777 (`97 BB / 680 BY0`) | **1 Dolly** |
| `35L` | `AKE96590KL` | `AKE` | `BAGGAGE` | 777 (`97 BB / 680 BY0`) | **1 Dolly** |
| `35R` | `AKE70450KL` | `AKE` | `BAGGAGE` | 809 (`75 BT / 734 BY0`) | **1 Dolly** (`BT / XFR`) |
| `36L` | `AKE97415KL` | `AKE` | `BAGGAGE` | 826 (`BY0`) | **1 Dolly** |
| `36R` | `AKE98119KL` | `AKE` | `BAGGAGE` | 808 (`BY0`) | **1 Dolly** |
| `41L` | `AKE70013KL` | `AKE` | `BAGGAGE` | 791 (`75 BT / 716 BY0`) | **1 Dolly** (`BT / XFR`) |
| `41R` | `AKE70636KL` | `AKE` | `BAGGAGE` | 755 (`BY0`) | **1 Dolly** |
| `42L` | `AKE97937KL` | `AKE` | `BAGGAGE` | 830 (`812 BF / 18 BT0`) | **1 Dolly** (`BF PRIO` + `BT0 XFR`) |
| `42R` | `AKE98067KL` | `AKE` | `BAGGAGE` | 718 (`BF0`) | **1 Dolly** (`BF0 PRIO`) |
| `43L` | `AKE70251KL` | `AKE` | `BAGGAGE` | 565 (`100 BB / 36 BT / 429 BY1`) | **1 Dolly** (`BT / XFR`) |
| `43R` | `AKE95011KL` | `AKE` | `BAGGAGE` | 594 (`BY1`) | **1 Dolly** |
| `44L` | `AKE70325KL` | `AKE` | `BAGGAGE` | 755 (`BY0`) | **1 Dolly** |
| `44R` | `AKE95446KL` | `AKE` | `BAGGAGE` | 811 (`77 BB / 734 BY0`) | **1 Dolly** |
| `51` | `NIL` | — | `EMPTY_SLOT` | — | 0 |
| `52` | Bulk (`BF/BT/BY` + `C.VR7`) | `BLK` | `MIXED_BULK` | 629 (`227 BF / 113 BT / 254 BY / 35 C.VR7`) | **1 Carreta Bulk** (alerta `35 kg C.VR7` + `BF` + `BT`) |

**Totales esperados `KL743`:**
- **Porta Palets estándar (PMC/PAG):** **`8`** (`6 PMC + 2 PAG` completos, 1 por pallet)
- **Porta Palets con TODOS los seguros (PLA + AKE/AKY):** **`3`** (`ceil(6 / 2) = 3` por los `6` AKE carga; 0 PLA; 0 impar)
- **Total Porta Palets:** **`11`**
- **Dollys para maletas / contenedores:** **`14`** (`14` equipaje: `2 PRIO [42L, 42R]`, `4 XFR [35R, 41L, 42L, 43L]`; `0` correo en AKE)
- **Carretas para el Bulk:** **`1–2`** (bodega `52` mixta: equipaje BF/BT/BY + 35 kg carga `C`; 2.ª recomendada para segregar)

---

### Ejemplo 3: Air France `AF500/02.FGSQX` (`CDG-LIM`, B777-300ER)
**Archivo fuente:** `media_1796422130738_359c17e9.jpg`. *(Nota: en `32L`, `33L`, `34L`, `35L` el reflejo de flash oculta parte de los dígitos centrales de matrícula `AKE`, pero la posición, peso exacto verificado contra LDM `.3/7550` y códigos de carga son 100% legibles).*

#### Transcripción exacta:
```text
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
SI BIKE/1/12R WCMP/1/5

LDM
AF500/02.FGSQX.J14W28Y430.3/12
-LIM.205/230/25/7.0.T18034.1/2977.2/3096.3/7550.4/3885.5/526
.PAX/13/23/424.PAD/0/0/0.WMP/5/1.BKE/12R/1
SI
LIM BAG 13374 FRE 2049 POS 533
```

#### Tabla posición por posición y cálculo GSE (`AF500`):
| Posición | ULD / Carga | Tipo | Categoría | Peso bruto (kg) / Códigos | Equipo GSE asignado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `11L` | `AKE02417AF` | `AKE` | `MAIL` (`M`) | 352 (`M`) | **1 Dolly** (badge **`MAIL / POSTALES`**) |
| `11R` | `AKE13133AF` | `AKE` | `MAIL` (`M`) | 309 (`M`) | **1 Dolly** (badge **`MAIL / POSTALES`**) |
| `12L` | `AKE12586AF` | `AKE` | `BAGGAGE` | 660 (`BB0`) | **1 Dolly** |
| `12R` | `AKE16753AF` | `AKE` | `BAGGAGE` | 730 (`82 BB / 648 BF0 .BKE/1`) | **1 Dolly** (`BF0 PRIO` + `BKE/1`) |
| `14L` | `AKE12219AF` | `AKE` | `CARGO` (`CX`) | 175 (`CX`) | Par AKE Carga #1 (`14L+21L`) → **1 Porta Palet c/ todos los seguros** |
| `14R` | `AKE16343AF` | `AKE` | `BAGGAGE` | 751 (`607 BB / 144 BF0`) | **1 Dolly** (`BF0 PRIO`) |
| `21L` | `AKE15005AF` | `AKE` | `CARGO` | 185 (`C.CRT.PIL.XPS`) | *(va en Par #1 con `14L`)* |
| `21R` | `AKE15669AF` | `AKE` | `BAGGAGE` | 841 (`589 BB / 252 BF0`) | **1 Dolly** (`BF0 PRIO`) |
| `22L` | `AKE14551AF` | `AKE` | `CARGO` | 230 (`C.CRT.PIL`) | Par AKE Carga #2 (`22L+22R`) → **1 Porta Palet c/ todos los seguros** |
| `22R` | `AKE15074AF` | `AKE` | `CARGO` | 370 (`C.ELM`) | *(va en Par #2 con `22L`; alerta `ELM`)* |
| `22P`, `23P`, `24P` | `N` (×3) | — | `EMPTY_SLOT` | — | 0 |
| `25P` | `PMC76511AF` | `PMC` | `CARGO` | 1470 (`C.PLD/L.XPS`) | **1 Porta Palet estándar** |
| `31L` | `AKE12289AF` | `AKE` | `BAGGAGE` | 766 (`BB0`) | **1 Dolly** |
| `31R` | `AKE14225AF` | `AKE` | `BAGGAGE` | 642 (`BB0`) | **1 Dolly** |
| `32L` | `AKE1[????]AF` | `AKE` | `BAGGAGE` | 595 (`BF1`) | **1 Dolly** (`BF1 PRIO`) |
| `32R` | `AKE15209AF` | `AKE` | `BAGGAGE` | 448 (`394 BB / 54 BF1`) | **1 Dolly** (`BF1 PRIO`) |
| `33L` | `AKE[?????]AF` | `AKE` | `BAGGAGE` | 660 (`BB0`) | **1 Dolly** |
| `33R` | `AKE13995AF` | `AKE` | `BAGGAGE` | 645 (`501 BB / 144 BF0`) | **1 Dolly** (`BF0 PRIO`) |
| `34L` | `AKE[?????]AF` | `AKE` | `BAGGAGE` | 730 (`BB0`) | **1 Dolly** |
| `34R` | `AKE16441AF` | `AKE` | `BAGGAGE` | 248 (`BT2`) | **1 Dolly** (`BT2 XFR`) |
| `35L` | `AKE[?????]AF` | `AKE` | `BAGGAGE` | 927 (`801 BB / 126 BF0`) | **1 Dolly** (`BF0 PRIO`) |
| `35R` | `AKE13931AF` | `AKE` | `BAGGAGE` | 501 (`483 BB / 18 BF1`) | **1 Dolly** (`BF1 PRIO`) |
| `36L` | `AKE14847AF` | `AKE` | `BAGGAGE` | 626 (`518 BB / 108 BF0`) | **1 Dolly** (`BF0 PRIO`) |
| `36R` | `AKE12086AF` | `AKE` | `BAGGAGE` | 762 (`BB0`) | **1 Dolly** |
| `42L` | `AKE13386AF` | `AKE` | `BAGGAGE` | 713 (`BB0`) | **1 Dolly** |
| `42R` | `AKE14888AF` | `AKE` | `BAGGAGE` | 380 (`BT2`) | **1 Dolly** (`BT2 XFR`) |
| `43L` | `AKE15302AF` | `AKE` | `BAGGAGE` | 660 (`BB0`) | **1 Dolly** |
| `43R` | `AKE16508AF` | `AKE` | `BAGGAGE` | 689 (`BF0`) | **1 Dolly** (`BF0 PRIO`) |
| `44L` | `AKE15104AF` | `AKE` | `BAGGAGE` | 748 (`BB0`) | **1 Dolly** |
| `44R` | `AKE13937AF` | `AKE` | `BAGGAGE` | 695 (`BB0`) | **1 Dolly** |
| `5` | Bulk (`BB/BF/C/CX/E`) | `BLK` | `MIXED_BULK` | 526 (`273 BB / 10 BF / 4 C / 5 CX / 234 E.CSU.DOC.WMP/1.XPS.VR14`) | **1 Carreta Bulk** (alerta `WCMP/1/5` + `DOC` + `C/CX`) |

**Totales esperados `AF500`:**
- **Porta Palets estándar (PMC/PAG):** **`1`** (`25P PMC76511AF` completo)
- **Porta Palets con TODOS los seguros (PLA + AKE/AKY):** **`2`** (`ceil(4 / 2) = 2` por los `4` AKE carga [`14L, 21L, 22L, 22R`]; 0 PLA; 0 impar)
- **Total Porta Palets:** **`3`**
- **Dollys para maletas / contenedores:** **`24`** (`22` equipaje/XFR + **`2` correo** [`11L, 11R` con badge `MAIL / POSTALES`]; incluye `10 PRIO`, `2 XFR`, `1 BKE/1` en `12R`)
- **Carretas para el Bulk:** **`1–2`** (bodega `5` mixta: `WCMP/1/5`, `DOC`, `CSU`, `C/CX` y `BB/BF`; 2.ª recomendada para segregar)

---

### Ejemplo 4: Delta Air Lines `FLT 0151/16SEP26` (`ATL > LIM`)
**Archivo fuente:** `media_1796422207923_14848758.jpg`.

#### Transcripción exacta:
```text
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
```

#### Tabla posición por posición y cálculo GSE (`DL0151`):
| Posición | ULD / Carga | Tipo | Categoría | Detalle | Equipo GSE asignado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `12L` | `AKE31079DL` | `AKE` | `CARGO` | `FR/492`, `- CARGA` | Par AKE/AKY Carga #1 (`12L+21L`) → **1 Porta Palet c/ todos los seguros** |
| `21L` | `AKY17691DL` | `AKY` | `CARGO` | `FR/496`, `- CARGA` | *(va en Par #1 con `12L`)* |
| `21R` | `AKY15045DL` | `AKY` | `MAIL` | `LM/150`, `- POSTALES` | **1 Dolly** (badge **`MAIL / POSTALES`**) |
| `22P` | `PMC00961DL` | `PMC` | `CARGO` | `FR/794`, `- CARGA` | **1 Porta Palet estándar** |
| `23P` | `PMC90610DL` | `PMC` | `CARGO` | `FR/954`, `- CARGA` | **1 Porta Palet estándar** |
| `24P` | `PMC93572DL` | `PMC` | `CARGO` | `FR/2514`, `- CARGA` | **1 Porta Palet estándar** |
| `25P` | `PMC91005DL` | `PMC` | `CARGO` | `FR/4034`, `- CARGA` | **1 Porta Palet estándar** |
| `32P` | `PMC02679DL` | `PMC` | `CARGO` | `FR/3954`, `- CARGA` | **1 Porta Palet estándar** |
| `34L` | `AKE29031DL` | `AKE` | `BAGGAGE` | `LB/33 LD/5 LG/6`, `- LCL` | **1 Dolly** |
| `34R` | `AKY17559DL` | `AKY` | `BAGGAGE` | `LB/9 PB/25 PD/3 LG/6`, `- PRIO LCL` | **1 Dolly** (`PRIO`) |
| `35L` | `AKY03060DL` | `AKY` | `BAGGAGE` | `LB/29 LD/9 LG/3`, `- LCL` | **1 Dolly** |
| `35R` | `AKE29321DL` | `AKE` | `BAGGAGE` | `LB/21 LD/2 PB/5 PD/1 LG/2`, `- PRIO LCL*MAN` | **1 Dolly** (`PRIO`) |
| `41L` | `AKY02454DL` | `AKY` | `BAGGAGE` | `LB/16 LD/5 PB/7 PD/2 LG/8`, `- PRIO LCL` | **1 Dolly** (`PRIO`) |
| `41R` | `AKE29346DL` | `AKE` | `BAGGAGE` | `LB/28 LD/11 LG/2`, `- LCL` | **1 Dolly** |
| `42L` | `AKE31142DL` | `AKE` | `BAGGAGE` | `OB/21 OD/7 OG/3`, `- XFR` | **1 Dolly** (`XFR`) |
| `42R` | `AKY02477DL` | `AKY` | `BAGGAGE` | `OB/19 OD/6 OG/5`, `- XFR*MAN WCHR` | **1 Dolly** (`XFR`, alerta `WCHR`) |
| `50` | `50 /STROLLER` | `BLK` | `BULK` | `LB/12 LD/1 OB/2 OD/1 PB/8` + `STROLLER` | **1 Carreta Bulk** (alerta `STROLLER` + 24 piezas) |

**Totales esperados `DL0151`:**
- **Porta Palets estándar (PMC/PAG):** **`5`** (`5` pallets `PMC` completos: `22P, 23P, 24P, 25P, 32P`)
- **Porta Palets con TODOS los seguros (PLA + AKE/AKY):** **`1`** (`ceil(2 / 2) = 1` por `12L AKE + 21L AKY`; 0 PLA; 0 impar)
- **Total Porta Palets:** **`6`** (coincide con `CARGO: 05PMC+2LD3`)
- **Dollys para maletas / contenedores:** **`9`** (`8` equipaje/XFR + **`1` correo** [`21R AKY15045DL - POSTALES`]; coincide con `BAGS: 08LD3` + `MAIL: 1LD3`)
- **Carretas para el Bulk:** **`1`** (bodega `50`: 24 piezas + `STROLLER`)

---

### Ejemplo 5: Delta Air Lines `FLT 0151/28SEP26` (`ATL > LIM`, guía 2026)
**Datos de la guía:** 6 PMC (`21P`, `22P`, `23P`, `24P`, `25P`, `33P`), 1 PAG (`32P`), 1 AKY de carga (`11L`, `AKY16655DL`), 1 correo (`11R`, `AKE29644DL - POSTALES`), 7 maletas/XFR (`35L`, `41L`, `41R`, `42L`, `42R`, `43L`, `35R`) y bulk `50` con maletas + carga/postales.

**Totales esperados:**
- **Porta Palets estándar (PMC/PAG):** **`7`** (`6 PMC + 1 PAG` completos)
- **Porta Palets con TODOS los seguros:** **`1`** (1 AKY de carga; sin par)
- **Total Porta Palets:** **`8`**
- **Dollys:** **`8`** (`7` equipaje/XFR + `1` correo)
- **Carretas Bulk:** **`1–2`** (separar maletas de carga/postales si hay despacho distinto)
- **Pie CARGO BRD:** `MAIL: 01LD3`, `CARGO: 06PMC+01PAG+01LD3`, `BAGS: 07LD3`, `EMPTY ULDS: NONE`

> Este quinto caso valida el pie Delta con PMC+PAG, el AKY de carga impar y el bulk mixto. No se usa como muestra visible porque la guía no publica los seriales de los 6 PMC/1 PAG; el test unitario reconstruye solo posiciones y categorías.

---

## 7. Resumen Comparativo para Pruebas de Regresión

| Vuelo | Aerolínea | Pallets (PMC/PAG/PLA) | AKE/AKY Carga | Impar | Porta Palets c/ Seguros | Porta Palets Estándar | Dollys (Equipaje + Correo) | Carretas Bulk |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `AC0088` | Air Canada (`AC`) | 3 (`2 PLA + 1 PMC`) | 0 | No | **2** (`2 PLA`) | **1** (`1 PMC`) | **7** (`7 + 0`) | **1–2** (`51` mixto) |
| `KL743` | KLM (`KL`) | 8 (`6 PMC + 2 PAG`) | 6 | No | **3** (`3 pares`) | **8** (`8 completos`) | **14** (`14 + 0`) | **1–2** (`52` mixto) |
| `AF500` | Air France (`AF`) | 1 (`1 PMC`) | 4 | No | **2** (`2 pares`) | **1** (`1 PMC`) | **24** (`22 + 2 MAIL`) | **1–2** (`5` mixto) |
| `DL0151` 16SEP | Delta (`DL`) | 5 (`5 PMC`) | 2 | No | **1** (`1 par`) | **5** (`5 PMC`) | **9** (`8 + 1 POSTALES`) | **1** (`50`) |
| `DL0151` 28SEP | Delta (`DL`) | 7 (`6 PMC + 1 PAG`) | 1 | **Sí (1 AKY)** | **1** (`1 AKY`) | **7** (`7 completos`) | **8** (`7 + 1 POSTALES`) | **1–2** (`50`) |
| *Caso sintético impar* | *Cualquiera* | *2 (`PMC`)* | *3 (`AKE`)* | **Sí (1 suelto)** | **2** (`ceil(3/2)`) | **2** (`2 PMC`) | *según B/M* | *según 5x* |

> **Nota para `parser-engine` y `verifier`:**
> Añadir siempre un 5.º caso de prueba unitaria con **conteo impar de AKE de carga** (ej. 1, 3 o 5 AKEs con `/C`, `[C]` o `- CARGA`) para validar `ceil(count / 2)`, la bandera booleana `hasOddAkeCargo == true` y la identificación explícita del contenedor suelto en el reporte PEA.
