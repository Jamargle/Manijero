package com.jamarglex.manijero.cuaderno

/**
 * The local cuaderno store: one versioned aggregate with five always-written sections.
 *
 * ```text
 * cuaderno-store-v4
 * campaigns
 * id|label|startIso|endIso
 * categories
 * id|name
 * gastos
 * id|campaignId|dateIso|categoryId|description|amountCents|jornalDaysMilli|jornalPriceCents|lineCount|(lineName|lineQuantityMilli|lineUnit|linePriceCents)*|split|shareCount|(landId|cents|trees)*|spreadCount|spreadEndedCampaign
 * entregas
 * id|campaignId|landId|dateIso|weightGrams|rendimientoTenths|origin
 * ingresos
 * id|campaignId|dateIso|categoryId|amountCents|split|shareCount|(landId|cents|trees)*
 * ```
 *
 * Every marker is always written, even for an empty section, so an empty store is the six header
 * lines and a reader can tell a complete aggregate from a truncated one. A missing header, a missing
 * or repeated section marker, or markers out of order is not a `cuaderno-store-v4` value at all.
 * `spreadCount` and `spreadEndedCampaign` (a label) close a gasto line and are empty for an ordinary gasto; the
 * stored shares are always the whole gasto's. Older values are still read and never written again:
 * `v3` (the same lines without the two spread fields), `v2` (one `landId` per gasto and ingreso,
 * empty for a general gasto) and `v1` (ingresos also without a category, read with the default one).
 * A general gasto becomes a shared gasto split equally over the lands [migrateGeneralShares] picks
 * from the active lands the caller supplies; with no active land it stays unassigned (no share). `split` is `EQUAL` or
 * `TREES`, and `trees` is empty for `EQUAL`.
 *
 * A record line that cannot be decoded — wrong field count, an invalid date or number, a blank
 * required value, a gasto with no amount source — is skipped whole, as this format has always read.
 * A record whose campaña or category reference is missing is skipped for the same reason. With
 * `requireEveryRecord`, the mode the automatic copies use, one skipped line makes the whole value
 * unreadable, so a partial copy is never offered as a complete one.
 *
 * Absent optional fields are empty, and `origin` is last so a pending prueba never leaves a trailing
 * empty field.
 */
internal object CuadernoStoreFormat {
    private const val HEADER = "cuaderno-store-v4"
    private const val HEADER_V3 = "cuaderno-store-v3"
    private const val HEADER_V2 = "cuaderno-store-v2"
    private const val HEADER_V1 = "cuaderno-store-v1"
    private const val CAMPAIGNS = "campaigns"
    private const val CATEGORIES = "categories"
    private const val GASTOS = "gastos"
    private const val ENTREGAS = "entregas"
    private const val INGRESOS = "ingresos"
    private const val SEPARATOR = "|"
    private const val GASTO_FIXED_FIELDS_V2 = 10
    private const val GASTO_FIXED_FIELDS = 9
    private const val SPREAD_FIELDS = 2
    private const val SHARE_FIELDS = 3
    private const val GASTO_LINE_FIELDS = 4
    private const val ENTREGA_FIELDS = 7
    private const val INGRESO_FIELDS_V2 = 6
    private const val INGRESO_FIXED_FIELDS = 5
    private const val INGRESO_FIELDS_V1 = 5
    private const val CAMPAIGN_FIELDS = 4
    private const val CATEGORY_FIELDS = 2

    private val MARKERS = listOf(CAMPAIGNS, CATEGORIES, GASTOS, ENTREGAS, INGRESOS)

    fun encode(snapshot: CuadernoSnapshot): String {
        val lines = mutableListOf(HEADER)
        lines += CAMPAIGNS
        snapshot.campaigns.forEach { lines += encodeLine(campaignFields(it)) }
        lines += CATEGORIES
        snapshot.categories.forEach { lines += encodeLine(listOf(it.id, it.name)) }
        lines += GASTOS
        snapshot.gastos.forEach { lines += encodeLine(gastoFields(it)) }
        lines += ENTREGAS
        snapshot.entregas.forEach { lines += encodeLine(entregaFields(it)) }
        lines += INGRESOS
        snapshot.ingresos.forEach { lines += encodeLine(ingresoFields(it)) }
        return lines.joinToString("\n")
    }

    /** `true` when [value] is a `v1`, `v2` or `v3` store, which a read must rewrite as `v4`. */
    fun isLegacy(value: String?): Boolean {
        val header = value?.lineSequence()?.firstOrNull()
        return header == HEADER_V3 || header == HEADER_V2 || header == HEADER_V1
    }

    /**
     * The whole aggregate [value] holds, or `null` when it is not one complete store.
     *
     * [migrationLands] is read at most once, and only when an older store holds a general gasto; it
     * may throw, and that failure is not caught here, so a land list that cannot be read never
     * reads as an empty cuaderno.
     */
    fun decode(
        value: String?,
        requireEveryRecord: Boolean = false,
        migrationLands: () -> List<ShareLand> = { emptyList() },
    ): CuadernoSnapshot? {
        if (value.isNullOrEmpty()) return null
        val lines = value.lineSequence().toList()
        val legacy = lines.firstOrNull() == HEADER_V1
        val older = legacy || lines.firstOrNull() == HEADER_V2
        val withoutSpread = lines.firstOrNull() == HEADER_V3
        if (lines.firstOrNull() != HEADER && !older && !withoutSpread) return null
        val lands by lazy(migrationLands)
        val positions = MARKERS.map { marker ->
            val found = lines.indices.filter { lines[it] == marker }
            if (found.size != 1) return null
            found.single()
        }
        if (positions != positions.sorted()) return null
        if (positions.first() != 1) return null
        val sections = positions.mapIndexed { index, start ->
            val end = positions.getOrNull(index + 1) ?: lines.size
            val section = lines.subList(start + 1, end)
            if (section.any { it in MARKERS }) return null
            section
        }

        var skipped = false
        val decodedCampaigns = sections[0].map(::decodeCampaign)
        skipped = skipped || decodedCampaigns.any { it == null }
        val campaigns = mutableListOf<Campaña>()
        decodedCampaigns.filterNotNull().forEach { campaign ->
            val clashes = campaigns.any { stored ->
                stored.label == campaign.label || overlaps(stored, campaign)
            }
            if (clashes) skipped = true else campaigns += campaign
        }
        val campaignIds = campaigns.map { it.id }.toSet()

        val decodedCategories = sections[1].map(::decodeCategory)
        skipped = skipped || decodedCategories.any { it == null }
        val categories = mutableListOf<GastoCategory>()
        decodedCategories.filterNotNull().forEach { category ->
            if (categories.any { it.id == category.id }) skipped = true else categories += category
        }
        val categoryIds = BUILT_IN_GASTO_CATEGORIES.map { it.id }.toSet() + categories.map { it.id }

        val decodedGastos = sections[2].map { line ->
            if (older) decodeLegacyGasto(line) { total, date -> migrateGeneralShares(total, date, lands) }
            else decodeGasto(line, withSpread = !withoutSpread)?.let(LegacyGasto::Kept)
        }
        skipped = skipped || decodedGastos.any { it == null }
        val gastos = decodedGastos.filterNotNull().mapNotNull { (it as? LegacyGasto.Kept)?.gasto }.filter { gasto ->
            val kept = gasto.campaignId in campaignIds && gasto.categoryId in categoryIds
            if (!kept) skipped = true
            kept
        }

        val decodedEntregas = sections[3].map(::decodeEntrega)
        skipped = skipped || decodedEntregas.any { it == null }
        val entregas = decodedEntregas.filterNotNull().filter { entrega ->
            val kept = entrega.campaignId in campaignIds
            if (!kept) skipped = true
            kept
        }

        val decodedIngresos = sections[4].map { if (older) decodeLegacyIngreso(it, legacy) else decodeIngreso(it) }
        skipped = skipped || decodedIngresos.any { it == null }
        val ingresos = decodedIngresos.filterNotNull().filter { ingreso ->
            val kept = ingreso.campaignId in campaignIds &&
                BUILT_IN_INGRESO_CATEGORIES.any { it.id == ingreso.categoryId }
            if (!kept) skipped = true
            kept
        }

        if (requireEveryRecord && skipped) return null
        return CuadernoSnapshot(
            campaigns = campaigns,
            categories = categories,
            gastos = gastos,
            entregas = entregas,
            ingresos = ingresos,
        )
    }

    private fun overlaps(first: Campaña, second: Campaña): Boolean =
        first.start <= second.end && second.start <= first.end

    private fun encodeLine(fields: List<String>): String =
        fields.joinToString(SEPARATOR, transform = ::escapeToken)

    private fun campaignFields(campaign: Campaña): List<String> = listOf(
        campaign.id,
        campaign.label,
        campaign.start.toIsoString(),
        campaign.end.toIsoString(),
    )

    private fun gastoFields(gasto: Gasto): List<String> = buildList {
        add(gasto.id)
        add(gasto.campaignId)
        add(gasto.date.toIsoString())
        add(gasto.categoryId)
        add(gasto.description.orEmpty())
        add(gasto.amountCents?.toString().orEmpty())
        add(gasto.jornales?.personDaysMilli?.toString().orEmpty())
        add(gasto.jornales?.pricePerJornalCents?.toString().orEmpty())
        add(gasto.productLines.size.toString())
        gasto.productLines.forEach { line ->
            add(line.name)
            add(line.quantityMilli.toString())
            add(line.unit)
            add(line.pricePerUnitCents.toString())
        }
        addShares(gasto)
        add(gasto.spread?.count?.toString().orEmpty())
        add(gasto.spread?.endedCampaign.orEmpty())
    }

    private fun MutableList<String>.addShares(record: SharedRecord) {
        add(record.split.name)
        add(record.shares.size.toString())
        record.shares.forEach { share ->
            add(share.landId)
            add(share.cents.toString())
            add(share.trees?.toString().orEmpty())
        }
    }

    /** The split and shares that start at [start]; they must end exactly at the last field. */
    private fun decodeShares(
        fields: List<String>,
        start: Int,
        trailing: Int = 0,
    ): Pair<SplitMode, List<LandShare>> {
        val split = SplitMode.valueOf(fields[start])
        val count = fields[start + 1].toInt()
        require(count >= 0)
        require(fields.size == start + 2 + count * SHARE_FIELDS + trailing)
        val shares = (0 until count).map { index ->
            val first = start + 2 + index * SHARE_FIELDS
            LandShare(fields[first], fields[first + 1].toLong(), fields[first + 2].ifEmpty { null }?.toInt())
        }
        return split to shares
    }

    private fun entregaFields(entrega: Entrega): List<String> = listOf(
        entrega.id,
        entrega.campaignId,
        entrega.landId,
        entrega.date.toIsoString(),
        entrega.weightGrams.toString(),
        entrega.rendimientoTenths?.toString().orEmpty(),
        entrega.origin.name,
    )

    private fun ingresoFields(ingreso: Ingreso): List<String> = buildList {
        add(ingreso.id)
        add(ingreso.campaignId)
        add(ingreso.date.toIsoString())
        add(ingreso.categoryId)
        add(ingreso.amountCents.toString())
        addShares(ingreso)
    }

    private fun decodeCampaign(line: String): Campaña? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == CAMPAIGN_FIELDS)
        Campaña(
            id = fields[0],
            label = fields[1],
            start = requireNotNull(CuadernoDate.parse(fields[2])),
            end = requireNotNull(CuadernoDate.parse(fields[3])),
        )
    }.getOrNull()

    private fun decodeCategory(line: String): GastoCategory? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == CATEGORY_FIELDS)
        val category = GastoCategory(id = fields[0], name = fields[1])
        require(BUILT_IN_GASTO_CATEGORIES.none { it.id == category.id }) { "A built-in id is not a custom category" }
        category
    }.getOrNull()

    private fun decodeGasto(line: String, withSpread: Boolean): Gasto? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size >= GASTO_FIXED_FIELDS)
        val lineCount = fields[8].toInt()
        require(lineCount >= 0)
        val sharesStart = GASTO_FIXED_FIELDS + lineCount * GASTO_LINE_FIELDS
        require(fields.size > sharesStart + 1)
        val (split, shares) = decodeShares(fields, sharesStart, trailing = if (withSpread) SPREAD_FIELDS else 0)
        val spread = if (withSpread) {
            val first = fields.size - SPREAD_FIELDS
            fields[first].ifEmpty { null }?.let { count ->
                SpreadPlan(count.toInt(), fields[first + 1].ifEmpty { null })
            }.also { require(it != null || fields[first + 1].isEmpty()) { "An ending without a spread" } }
        } else {
            null
        }
        val parts = gastoParts(fields, jornalDaysIndex = 6, lineCountIndex = 8, firstLine = GASTO_FIXED_FIELDS)
        Gasto(
            id = fields[0],
            campaignId = fields[1],
            shares = shares,
            split = split,
            date = requireNotNull(CuadernoDate.parse(fields[2])),
            categoryId = fields[3],
            description = fields[4].ifEmpty { null },
            amountCents = fields[5].ifEmpty { null }?.toLong(),
            productLines = parts.first,
            jornales = parts.second,
            spread = spread,
        )
    }.getOrNull()

    /** The product lines and jornales of a gasto line, from the fields around [lineCountIndex]. */
    private fun gastoParts(
        fields: List<String>,
        jornalDaysIndex: Int,
        lineCountIndex: Int,
        firstLine: Int,
    ): Pair<List<ProductLine>, Jornales?> {
        val lineCount = fields[lineCountIndex].toInt()
        val jornalDays = fields[jornalDaysIndex].ifEmpty { null }
        val jornalPrice = fields[jornalDaysIndex + 1].ifEmpty { null }
        require((jornalDays == null) == (jornalPrice == null)) { "Incomplete jornales" }
        val productLines = (0 until lineCount).map { index ->
            val start = firstLine + index * GASTO_LINE_FIELDS
            ProductLine(
                name = fields[start],
                quantityMilli = fields[start + 1].toLong(),
                unit = fields[start + 2],
                pricePerUnitCents = fields[start + 3].toLong(),
            )
        }
        val jornales = if (jornalDays == null) {
            null
        } else {
            Jornales(jornalDays.toLong(), requireNotNull(jornalPrice).toLong())
        }
        return productLines to jornales
    }

    /** A `v1`/`v2` gasto line read: kept (as one land's, as the shared gasto a general one became, or still unassigned). */
    private sealed interface LegacyGasto {
        data class Kept(val gasto: Gasto) : LegacyGasto
    }

    private fun decodeLegacyGasto(
        line: String,
        general: (totalCents: Long, date: CuadernoDate) -> List<LandShare>,
    ): LegacyGasto? {
        // Parsed first, so a land list that cannot be read is never mistaken for a damaged line.
        val parsed = runCatching {
            val fields = line.split(SEPARATOR).map(::unescapeToken)
            require(fields.size >= GASTO_FIXED_FIELDS_V2)
            val lineCount = fields[9].toInt()
            require(lineCount >= 0)
            require(fields.size == GASTO_FIXED_FIELDS_V2 + lineCount * GASTO_LINE_FIELDS)
            val parts = gastoParts(fields, jornalDaysIndex = 7, lineCountIndex = 9, firstLine = GASTO_FIXED_FIELDS_V2)
            val date = requireNotNull(CuadernoDate.parse(fields[3]))
            val amount = fields[6].ifEmpty { null }?.toLong()
            val total = gastoTotal(amount, parts.first, parts.second)
            val draft = Gasto(
                id = fields[0],
                campaignId = fields[1],
                shares = listOf(LandShare(fields[2].ifEmpty { "general" }, total)),
                split = SplitMode.EQUAL,
                date = date,
                categoryId = fields[4],
                description = fields[5].ifEmpty { null },
                amountCents = amount,
                productLines = parts.first,
                jornales = parts.second,
            )
            draft to fields[2].isEmpty()
        }.getOrNull() ?: return null
        val (gasto, isGeneral) = parsed
        if (!isGeneral) return LegacyGasto.Kept(gasto)
        val shares = general(gasto.totalCents, gasto.date)
        return LegacyGasto.Kept(gasto.copy(shares = shares))
    }

    private fun decodeEntrega(line: String): Entrega? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == ENTREGA_FIELDS)
        Entrega(
            id = fields[0],
            campaignId = fields[1],
            landId = fields[2],
            date = requireNotNull(CuadernoDate.parse(fields[3])),
            weightGrams = fields[4].toLong(),
            rendimientoTenths = fields[5].ifEmpty { null }?.toLong(),
            origin = EntregaOrigin.valueOf(fields[6]),
        )
    }.getOrNull()

    private fun decodeIngreso(line: String): Ingreso? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size > INGRESO_FIXED_FIELDS)
        val (split, shares) = decodeShares(fields, 5)
        Ingreso(
            id = fields[0],
            campaignId = fields[1],
            shares = shares,
            split = split,
            date = requireNotNull(CuadernoDate.parse(fields[2])),
            categoryId = fields[3],
            amountCents = fields[4].toLong(),
        )
    }.getOrNull()

    /** A v1 store line has five fields and reads as the default category; v2 has six, strictly. */
    private fun decodeLegacyIngreso(line: String, legacy: Boolean): Ingreso? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == if (legacy) INGRESO_FIELDS_V1 else INGRESO_FIELDS_V2)
        Ingreso(
            id = fields[0],
            campaignId = fields[1],
            landId = fields[2],
            date = requireNotNull(CuadernoDate.parse(fields[3])),
            categoryId = if (legacy) DEFAULT_INGRESO_CATEGORY_ID else fields[4],
            amountCents = fields[if (legacy) 4 else 5].toLong(),
        )
    }.getOrNull()

    /** Escapes one field/identifier of the line format. Shared with the durable purge marker. */
    internal fun escapeToken(value: String): String = value
        .replace("%", "%25")
        .replace(SEPARATOR, "%7C")
        .replace("\n", "%0A")
        .replace("\r", "%0D")

    internal fun unescapeToken(value: String): String = value
        .replace("%0D", "\r")
        .replace("%0A", "\n")
        .replace("%7C", SEPARATOR)
        .replace("%25", "%")
}
